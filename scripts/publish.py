# -*- coding: utf-8 -*-
"""
腕上知识汇总 · 统一发布脚本

用法（在项目根）：
    python scripts/publish.py --pre  --note "改动一" --note "改动二"    # 测试版（自动 bump 到 preN+1）
    python scripts/publish.py --stable --note "改动一"                   # 正式版（manifest 的 versionName 不能带 pre）
    python scripts/publish.py --dry-run --pre --note "试运行"            # 只算版本号，不写文件、不构建、不发布

它做的固定动作（顺序）：
    1. 读 manifest，算出新版本号（测试版自动递增 preN，正式版用 manifest 的 versionName）
    2. 写回 manifest + changelog 顶部插入条目
    3. bash scripts/build.sh 构建
    4. aapt2 dump badging 核对本地包版本号
    5. Git Data API 提交代码（不走 git 传输，避开代理问题）
    6. 建 tag → 建 Release → 上传 APK
    7. 写 cloud/beta.json（测试版）或 cloud/beta.json + cloud/version.json（正式版）
    8. 删旧预发布：测试版删同线旧 pre；正式版删全部预发布
    9. 自动核对：下载远端 APK 跑 badging、查 latest、查 beta.json

任何一步失败打印 FAIL 并退出 1，不会“假成功”。
"""
import base64
import datetime
import hashlib
import io
import json
import os
import re
import subprocess
import sys
import tempfile
import time

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MANIFEST = os.path.join(ROOT, "app/src/main/AndroidManifest.xml")
CHANGELOG = os.path.join(ROOT, "app/src/main/assets/changelog.json")
APK = os.path.join(ROOT, "build/腕上知识汇总.apk")
REPO = "hnxy114514/WSHZKnowledge"
API = "https://api.github.com"
RESOLVE = ["--resolve", "api.github.com:443:20.205.243.168"]
APT_PATH = os.environ.get("HZ_AAPT2") or "D:/tools/android-sdk/build-tools/34.0.0/aapt2.exe"
GIT = os.environ.get("HZ_GIT") or r"D:\tools\PortableGit\cmd\git.exe"
BASH = os.environ.get("HZ_BASH") or r"D:\tools\PortableGit\bin\bash.exe"
# 不提交的目录：本机工具、构建产物、凭据、临时目录；docs/archive/ 放方案/过程文档，只在本机留存
SKIP_PREFIX = (".dsh/", "build/", "local/", "docs/archive/", ".git/")
FAST = False  # --fast：只列表第一页、跳过远端包下载核对


class Fail(Exception):
    pass


def run(cmd, cwd=ROOT, timeout=600):
    r = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True,
                       encoding="utf-8", errors="replace", timeout=timeout)
    if r.returncode != 0:
        raise Fail("命令失败(%s): %s\n%s" % (r.returncode, " ".join(cmd), (r.stderr or "")[-800:]))
    return (r.stdout or "") + (r.stderr or "")


def curl(args, timeout=180):
    r = subprocess.run(["curl", "-sk", "--noproxy", "*", "--max-time", str(timeout)] + args,
                       capture_output=True, text=True, encoding="utf-8", errors="replace")
    return r.returncode, (r.stdout or ""), (r.stderr or "")


def load_token():
    env = os.path.join(ROOT, "local/.publish_env")
    if not os.path.exists(env):
        raise Fail("缺少 local/.publish_env")
    for ln in io.open(env, encoding="utf-8").read().splitlines():
        if "GITHUB_TOKEN=" in ln:
            t = ln.split("GITHUB_TOKEN=", 1)[1].strip().strip("'\"")
            if t:
                return t
    raise Fail("local/.publish_env 里没有 GITHUB_TOKEN")


def api(method, path, body=None, token=None, timeout=120):
    args = RESOLVE + ["-H", "Authorization: token " + token,
                      "-H", "Accept: application/vnd.github+json"]
    if body is not None:
        fd, tmp = tempfile.mkstemp(suffix=".json")
        with io.open(fd, "w", encoding="utf-8") as f:
            json.dump(body, f, ensure_ascii=False)
        args = args + ["-X", method, API + path, "--data-binary", "@" + tmp]
        code, out, err = curl(args, timeout)
        os.remove(tmp)
    else:
        args = args + ["-X", method, API + path]
        code, out, err = curl(args, timeout)
    if code != 0:
        raise Fail("API %s %s 失败: %s" % (method, path, (err or out)[:400]))
    if not (out or "").strip():
        return {}   # 204 No Content（删除类请求）是成功，不是失败
    try:
        return json.loads(out)
    except Exception:
        raise Fail("API 返回非 JSON: %s" % (out or err)[:400])


def git(*args):
    r = subprocess.run([GIT, "-C", ROOT] + list(args), capture_output=True, text=True,
                       encoding="utf-8", errors="replace")
    return r.returncode, (r.stdout or "") + (r.stderr or "")


TEXT_SUFFIXES = (".java", ".kt", ".py", ".md", ".txt", ".json", ".xml", ".sh",
                 ".js", ".css", ".html", ".yml", ".yaml", ".properties", ".csv")


def normalize_upload_bytes(path, raw):
    """API 上传读的是工作区，不是 Git 索引；Windows autocrlf=true 会把 LF 变 CRLF。
    文本文件统一回 LF，否则远端 blob 和本地 Git 树会只差换行符。"""
    name = os.path.basename(path).lower()
    if (path.lower().endswith(TEXT_SUFFIXES) or name in (".gitignore", ".gitattributes", "license")) \
            and b"\x00" not in raw:
        return raw.replace(b"\r\n", b"\n")
    return raw


def sync_local_main(token):
    """发布/API 提交完成后，把本地 main 对齐到远端同一个提交。

    网络慢时普通 fetch 会因 1KB/s 阈值断开；这里用 --depth=1 + lowSpeedLimit=0。
    不强制推送、不改 tag；只做发布收尾的本地对齐。
    """
    code, out = git("status", "--porcelain")
    if code != 0 or (out or "").strip():
        print("  本地工作区有未提交改动，不对齐（避免丢掉非发布改动）")
        return False
    try:
        head = api("GET", "/repos/%s/commits/main" % REPO, token=token).get("sha", "")
    except Exception as e:
        print("  本地对齐失败：取远端 main 失败：%s" % e)
        return False
    code, out = git("-c", "http.lowSpeedLimit=0", "-c", "http.lowSpeedTime=999999",
                    "-c", "http.version=HTTP/1.1", "fetch", "--depth=1", "origin", "main")
    if code != 0:
        print("  本地对齐失败（git fetch）：\n" + out[-500:])
        return False
    code, out = git("rev-parse", "origin/main")
    got = (out or "").strip().splitlines()[-1] if (out or "").strip() else ""
    if code != 0 or not got or got != head:
        print("  本地对齐失败：origin/main=%s，远端 main=%s" % (got, head))
        return False
    code, out = git("reset", "--hard", "origin/main")
    if code != 0:
        print("  本地对齐失败（git reset）：\n" + out[-500:])
        return False
    print("  本地 main 已对齐远端 %s" % got)
    return True


def read_manifest():
    t = io.open(MANIFEST, encoding="utf-8").read()
    m = re.search(r'android:versionName="([^"]+)"', t)
    c = re.search(r'android:versionCode="(\d+)"', t)
    if not m or not c:
        raise Fail("manifest 里找不到 versionName/versionCode")
    return t, m.group(1), int(c.group(1))


def write_manifest(text, ver, code):
    text = re.sub(r'android:versionName="[^"]+"', 'android:versionName="%s"' % ver, text, count=1)
    text = re.sub(r'android:versionCode="\d+"', 'android:versionCode="%d"' % code, text, count=1)
    io.open(MANIFEST, "w", encoding="utf-8", newline="\n").write(text)


def write_changelog(ver, notes):
    d = json.loads(io.open(CHANGELOG, encoding="utf-8").read())
    entry = {"v": ver, "d": datetime.date.today().strftime("%m-%d"), "items": notes}
    log = d.get("log") or []
    # 同版本已存在就替换，避免重复条目
    log = [e for e in log if e.get("v") != ver]
    log.insert(0, entry)
    d["log"] = log
    io.open(CHANGELOG, "w", encoding="utf-8").write(json.dumps(d, ensure_ascii=False, indent=1) + "\n")


def remote_pre_list(token, base):
    """返回远端同 base 线的所有 preN 序号。"""
    out = []
    page = 1
    while page <= (1 if FAST else 5):
        rels = api("GET", "/repos/%s/releases?per_page=100&page=%d" % (REPO, page), token=token)
        if not rels:
            break
        for r in rels:
            tag = r.get("tag_name", "")
            m = re.match(r"^v" + re.escape(base) + r"pre(\d+)$", tag)
            if m:
                out.append(int(m.group(1)))
        if len(rels) < 100:
            break
        page += 1
    return out


def looks_pre(ver):
    return re.search(r"pre\d+$", ver) is not None


def pre_num(ver):
    m = re.search(r"pre(\d+)$", ver)
    return int(m.group(1)) if m else 0


def base_of(ver):
    return re.sub(r"pre\d+$", "", ver).rstrip("-")


def bump_patch(ver):
    """4.3.3 → 4.3.4（测试版必须从比已发正式版更高的补丁版本开始）。"""
    parts = ver.split(".")
    if len(parts) != 3:
        raise Fail("版本号格式不对: " + ver)
    try:
        p = int(parts[2])
    except ValueError:
        raise Fail("版本号格式不对: " + ver)
    return "%s.%s.%d" % (parts[0], parts[1], p + 1)


def released_at_least(token, base):
    """base 这个正式版是否已经发布（远端 latest 的正式版号 >= base）。"""
    try:
        rel = api("GET", "/repos/%s/releases/latest" % REPO, token=token)
        t = (rel.get("tag_name") or "").lstrip("v")
        if not t or looks_pre(t):
            return False
        a = [int(x) for x in t.split(".")[:3]]
        b = [int(x) for x in base.split(".")[:3]]
        return a >= b
    except Fail:
        return False


def git_changed_files():
    # -z：文件名不转义（中文 / 空格路径拿到原样），删除（D）也一起列——远端树要用 sha=null 删掉
    _, out = git("-c", "core.quotepath=false", "status", "--porcelain", "-z", "-uall")
    files = []
    toks = out.split("\0")
    i = 0
    while i < len(toks):
        entry = toks[i]
        i += 1
        if len(entry) < 3:
            continue
        xy = entry[:2]
        path = entry[3:]
        if "R" in xy or "C" in xy:
            i += 1                   # rename/copy 的 -z 格式：目标路径后面还跟着原路径
        if not path:
            continue
        # 删除（D / 索引里是 D）必须照做：SKIP_PREFIX 是「本地有但不想上传」用的，
        # 可是这些文件以前已经传上去了，不显式删就永远留在远端。
        # 典型：.dsh/ 后来进了 .gitignore，但早期已被 commit 过，git rm --cached 之后
        # 远端仍留着，必须靠 sha=null 才删得掉。
        deleted = xy.strip() == "D" or xy == "D " or ("D" in xy and not os.path.exists(os.path.join(ROOT, path)))
        if not deleted and path.startswith(SKIP_PREFIX):
            continue
        full = os.path.join(ROOT, path)
        if os.path.exists(full) and not os.path.isfile(full):
            continue
        files.append(path)

    # 发布前按开发纪律提交过 WIP 时，git status 是干净的；只收 status 会把
    # W4b 这类「已提交但还没推送」的源码漏在本地，远端 main 与 APK 不一致。
    # 因此再把 origin/main..HEAD 的已提交差异并进来（工作区改动仍由上面收集）。
    code, base = git("merge-base", "--is-ancestor", "origin/main", "HEAD")
    if code == 0:
        code, committed = git("-c", "core.quotepath=false", "diff", "--name-only", "-z",
                              "origin/main..HEAD")
        if code == 0 and committed:
            for path in committed.split("\0"):
                if not path or path.startswith(SKIP_PREFIX):
                    continue
                files.append(path)

    # 去重：同一路径可能既出现在「已暂存删除」（D）又出现在「未跟踪」（??）里
    # （git rm --cached 之后文件还在磁盘上）。按首次出现保留——删除项排在前面，
    # 所以留下的是 D，远端才会真的删掉。
    seen = set()
    out_files = []
    for f in files:
        if f in seen:
            continue
        seen.add(f)
        out_files.append(f)
    return out_files


def staged_deleted():
    """索引里标成删除（D）的路径集合。git rm --cached 之后它们不在索引里，
    但磁盘上文件还在——所以不能用 os.path.isfile 判断要不要删远端。"""
    _, st = git("-c", "core.quotepath=false", "status", "--porcelain", "-z", "-uall")
    out = set()
    toks = st.split("\0")
    i = 0
    while i < len(toks):
        e = toks[i]
        i += 1
        if len(e) < 3:
            continue
        xy, p = e[:2], e[3:]
        if "R" in xy or "C" in xy:
            i += 1
        if "D" in xy:
            out.add(p)
    return out


def api_commit(token, files, message):
    ref = api("GET", "/repos/%s/git/ref/heads/main" % REPO, token=token)
    parent = ref["object"]["sha"]
    commit = api("GET", "/repos/%s/git/commits/%s" % (REPO, parent), token=token)
    base_tree = commit["tree"]["sha"]
    # 「要删哪些」必须看 git 索引，不能看磁盘：git rm --cached 之后文件还好好躺在
    # 工作目录里（这正是它的用法），按 os.path.isfile 判断会把删除当成「仍要上传」，
    # 结果远端一个都没删掉（2026-12-20 词书清理踩到的坑）。
    deleted = staged_deleted()
    entries = []
    for f in files:
        if f in deleted or not os.path.isfile(os.path.join(ROOT, f)):
            # 删除：Git Data API 里用 sha=null 表示从树里去掉
            entries.append({"path": f, "mode": "100644", "type": "blob", "sha": None})
            continue
        raw = io.open(os.path.join(ROOT, f), "rb").read()
        raw = normalize_upload_bytes(f, raw)
        b = api("POST", "/repos/%s/git/blobs" % REPO,
                {"content": base64.b64encode(raw).decode(), "encoding": "base64"}, token=token)
        entries.append({"path": f, "mode": "100644", "type": "blob", "sha": b["sha"]})
    tree = api("POST", "/repos/%s/git/trees" % REPO,
               {"base_tree": base_tree, "tree": entries}, token=token)
    if "sha" not in tree:
        raise Fail("建 tree 失败: %s" % str(tree)[:400])
    cm = api("POST", "/repos/%s/git/commits" % REPO,
             {"message": message, "tree": tree["sha"], "parents": [parent]}, token=token)
    api("PATCH", "/repos/%s/git/refs/heads/main" % REPO,
        {"sha": cm["sha"], "force": True}, token=token)
    return cm["sha"]


def build():
    print("== 构建 ==")
    out = subprocess.run([BASH, "-lc",
                          "cd %s && set -a && . local/.publish_env && set +a && bash scripts/build.sh" % ROOT],
                         capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=600)
    if out.returncode != 0:
        raise Fail("构建失败:\n%s" % ((out.stdout or "") + (out.stderr or ""))[-1500:])
    if not os.path.exists(APK):
        raise Fail("构建后没有找到 %s" % APK)
    print("  APK", os.path.getsize(APK), "字节")


def badging(apk_path):
    out = run([APT_PATH, "dump", "badging", apk_path])
    m = re.search(r"versionName='([^']+)'", out)
    c = re.search(r"versionCode='(\d+)'", out)
    if not m or not c:
        raise Fail("badging 解析失败")
    return m.group(1), int(c.group(1))


def write_test_scope(ver, tests):
    """--tests all = 全部可测（不写 scope）；--tests E003,E007 = 只测这些；不给 = 本版无复测项。"""
    p = os.path.join(ROOT, "app/src/main/assets/test_scope.json")
    obj = {"since": ver}
    if tests is None:
        obj["scope"] = []
    elif tests.strip().lower() != "all":
        obj["scope"] = [t.strip() for t in tests.split(",") if t.strip()]
    with io.open(p, "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps(obj, ensure_ascii=False, indent=0))


def put_content(token, path, obj):
    cur = api("GET", "/repos/%s/contents/%s" % (REPO, path), token=token)
    content = base64.b64encode(json.dumps(obj, ensure_ascii=False).encode()).decode()
    return api("PUT", "/repos/%s/contents/%s" % (REPO, path),
               {"message": "发布 " + obj.get("tag", ""), "content": content, "sha": cur["sha"]}, token=token)


def get_content_json(token, path):
    d = api("GET", "/repos/%s/contents/%s" % (REPO, path), token=token)
    return json.loads(base64.b64decode(d["content"]).decode("utf-8"))


def delete_release_and_tag(token, rel):
    tag = rel.get("tag_name", "")
    try:
        api("DELETE", "/repos/%s/releases/%d" % (REPO, rel["id"]), token=token, timeout=60)
        print("  删 Release", tag)
    except Fail as e:
        print("  删 Release 失败(可忽略):", e)
    if tag:
        import urllib.parse
        try:
            api("DELETE", "/repos/%s/git/refs/tags/%s" % (REPO, urllib.parse.quote(tag, safe="")),
                token=token, timeout=60)
            print("  删 tag", tag)
        except Fail as e:
            print("  删 tag 失败(可忽略):", e)


def all_releases(token):
    out = []
    page = 1
    while page <= (1 if FAST else 5):
        rels = api("GET", "/repos/%s/releases?per_page=100&page=%d" % (REPO, page), token=token)
        if not rels:
            break
        out.extend(rels)
        if len(rels) < 100:
            break
        page += 1
    return out


def main():
    args = sys.argv[1:]
    if not args or ("--pre" not in args and "--stable" not in args):
        print(__doc__)
        return 2
    is_pre = "--pre" in args
    dry = "--dry-run" in args
    # --fast：跳过「下载远端包再核对」和列表翻页（省 20~40 秒；版本号、latest、beta 仍核对）
    fast = "--fast" in args
    global FAST
    FAST = fast
    t0 = time.time()
    notes = []
    tests = None
    i = 0
    while i < len(args):
        if args[i] == "--note" and i + 1 < len(args):
            notes.append(args[i + 1])
            i += 2
        elif args[i] == "--tests" and i + 1 < len(args):
            tests = args[i + 1].strip()
            i += 2
        else:
            i += 1
    if not notes:
        print("FAIL: 至少给一个 --note \"这次改了什么\"")
        return 2

    token = load_token()
    text, ver, code = read_manifest()

    if is_pre:
        base = base_of(ver) if looks_pre(ver) else bump_patch(ver)
        # 同号正式版一旦发布，同号 pre 就永远比它旧（compareSemver 正式版 > pre），
        # 更新检查收不到。所以 base 的正式版已经发布时，测试版再升一个补丁版本。
        if released_at_least(token, base):
            base = bump_patch(base)
        local_n = 0
        if looks_pre(ver) and ver.startswith(base + "pre"):
            local_n = pre_num(ver)
        remote_ns = remote_pre_list(token, base)
        mx = max(remote_ns) if remote_ns else 0
        if local_n > 0 and local_n > mx:
            # 上次发布中途失败：manifest 已经 bump 过、但远端还没有这个 pre，沿用当前版本号
            n = local_n
            new_code = code
        else:
            n = mx + 1
            new_code = code + 1
        new_ver = "%spre%d" % (base, n)
    else:
        if looks_pre(ver):
            raise Fail("正式版要求 manifest 的 versionName 不带 pre，现在是 " + ver)
        new_ver = ver
        new_code = code + 1

    print("计划发布: %s / versionCode %d（当前 %s / %d）" % (new_ver, new_code, ver, code))
    if dry:
        print("dry-run：不写文件、不构建、不发布")
        return 0

    write_manifest(text, new_ver, new_code)
    write_changelog(new_ver, notes)
    write_test_scope(new_ver, tests)
    print("已写入 manifest、changelog 与测试范围")

    build()
    bad_ver, bad_code = badging(APK)
    if bad_ver != new_ver or bad_code != new_code:
        raise Fail("本地包版本号不对: %s/%d，应为 %s/%d" % (bad_ver, bad_code, new_ver, new_code))
    print("  本地包 badging 核对通过: %s/%d  [%.1fs]" % (bad_ver, bad_code, time.time() - t0))

    # 本地留一个提交（远端用 API 提交，两边内容一致）。只加要提交的文件，
    # 不能用 git add -A，否则 .dsh/skills 这类本机工具会被一起提交。
    files = git_changed_files()
    if not files:
        raise Fail("没有需要提交的文件")
    # 删除项绝不能进 git add —— 那会把 `git rm --cached` 的删除**撤销**掉：
    # 加了 -f 之后文件被重新放回索引，commit 出来的树里它还在，远端自然删不掉
    # （2026-12-20 第一次清理失败就是这个原因）。
    # 也绝不能给仍存在的文件加 -f：那会把 .gitignore 挡住的 .dsh/、AGENTS.md 又塞回去。
    deleted_set = staged_deleted()
    to_add = [f for f in files
              if f not in deleted_set and os.path.isfile(os.path.join(ROOT, f))]
    if to_add:
        code, out = git("add", "--", *to_add)
        if code != 0:
            raise Fail("git add 失败:\n%s" % out[-800:])
    # 删除也要进本地提交：工作区删除（ D）没被上面 git add 带上，会导致本地 commit 的树和
    # API 提交的树不一致、工作区变脏，sync_local_main 就会拒绝 reset。用 rm --cached 只动索引，
    # 不会把 git rm --cached 之后还在磁盘上的文件重新加回索引（--ignore-unmatch 兼容已暂存删除）。
    del_list = sorted(deleted_set)
    if del_list:
        code, out = git("rm", "--cached", "--ignore-unmatch", "--", *del_list)
        if code != 0:
            raise Fail("git rm --cached 失败:\n%s" % out[-800:])
    attribution = "\n\nCo-Authored-By: Warp <agent@warp.dev>"
    code, out = git("commit", "-m", ("发布 %s" % new_ver) + attribution)
    if code != 0:
        raise Fail("git commit 失败:\n%s" % out[-800:])
    print("== 提交代码（API）==")
    sha = api_commit(token, files, ("发布 %s：%s" % (new_ver, notes[0])) + attribution)
    print("  commit", sha)

    tag = "v" + new_ver
    print("== 建 tag ==")
    try:
        api("DELETE", "/repos/%s/git/refs/tags/%s" % (REPO, tag), token=token, timeout=60)
    except Fail:
        pass
    api("POST", "/repos/%s/git/refs" % REPO, {"ref": "refs/tags/" + tag, "sha": sha}, token=token)

    print("== 建 Release ==")
    body = "### " + tag + "\n" + "\n".join("- " + x for x in notes)
    rel = api("POST", "/repos/%s/releases" % REPO, {
        "tag_name": tag, "name": tag, "body": body,
        "draft": False, "prerelease": is_pre}, token=token)
    rid = rel["id"]
    print("  release", rid, "prerelease =", is_pre)

    print("== 上传 APK ==")
    code2, out, err = curl(["-X", "POST",
                            "-H", "Authorization: token " + token,
                            "-H", "Content-Type: application/vnd.android.package-archive",
                            "--data-binary", "@" + APK,
                            "https://uploads.github.com/repos/%s/releases/%d/assets?name=HZKnowledge-%s.apk"
                            % (REPO, rid, tag)], timeout=300)
    if code2 != 0 or not out:
        raise Fail("上传失败: " + (err or out)[:400])
    try:
        asset = json.loads(out)
    except Exception:
        asset = {}
    print("  资产:", tag, "id=%s  [%.1fs]" % (asset.get("id"), time.time() - t0))

    print("== 更新版本清单 ==")
    put_content(token, "cloud/beta.json", {"version": new_ver, "tag": tag})
    if not is_pre:
        put_content(token, "cloud/version.json", {"version": new_ver, "tag": tag})

    print("== 清理旧预发布 ==")
    for r in all_releases(token):
        if not r.get("prerelease"):
            continue
        if r.get("tag_name") == tag:
            continue
        delete_release_and_tag(token, r)

    print("== 自动核对（已用 %.1fs）==" % (time.time() - t0))
    fails = []
    if is_pre:
        b = get_content_json(token, "cloud/beta.json")
        if b.get("version") != new_ver or b.get("tag") != tag:
            fails.append("beta.json 不对: %s" % b)
        latest = api("GET", "/repos/%s/releases/latest" % REPO, token=token)
        if latest.get("tag_name", "").startswith("v" + new_ver):
            fails.append("latest 不应指向预发布")
    else:
        latest = api("GET", "/repos/%s/releases/latest" % REPO, token=token)
        if latest.get("tag_name") != tag:
            fails.append("latest = %s，应为 %s" % (latest.get("tag_name"), tag))
        b = get_content_json(token, "cloud/beta.json")
        v = get_content_json(token, "cloud/version.json")
        if b.get("version") != new_ver or v.get("version") != new_ver:
            fails.append("beta/version.json 不对: %s / %s" % (b, v))
        for r in all_releases(token):
            if r.get("prerelease"):
                fails.append("还有预发布没删: " + r.get("tag_name", ""))

    # 远端包核对：优先用上传接口返回的 size + sha256 digest，不下载 4MB（省 30 秒左右）。
    # 只有旧版 API 没给 digest 时才回退下载核对。
    local_size = os.path.getsize(APK)
    digest = (asset or {}).get("digest", "") or ""
    size = (asset or {}).get("size")
    if size != local_size:
        fails.append("远端资产大小 %s 与本地 %d 不一致" % (size, local_size))
    if digest:
        h = hashlib.sha256()
        with open(APK, "rb") as f:
            for chunk in iter(lambda: f.read(1024 * 1024), b""):
                h.update(chunk)
        if digest != "sha256:" + h.hexdigest():
            fails.append("远端资产 digest 与本地包不一致: " + digest)
        else:
            print("  远端资产核对通过: size=%s, digest=sha256 一致（未下载包）" % size)
    elif FAST:
        print("  --fast：跳过远端包下载核对（latest/beta 已核对）")
    else:
        tmp = os.path.join(tempfile.gettempdir(), "hz_check_%s.apk" % new_ver)
        code3, out, err = curl(["-L", "-o", tmp,
                                "https://github.com/%s/releases/download/%s/HZKnowledge-%s.apk"
                                % (REPO, tag, tag)], timeout=300)
        if code3 != 0 or not os.path.exists(tmp) or os.path.getsize(tmp) < 1000000:
            fails.append("远端 APK 下载失败")
        else:
            rv, rc = badging(tmp)
            print("  远端包 badging: %s/%d（%d 字节）" % (rv, rc, os.path.getsize(tmp)))
            if rv != new_ver or rc != new_code:
                fails.append("远端包版本号 %s/%d 与预期 %s/%d 不一致" % (rv, rc, new_ver, new_code))
            os.remove(tmp)

    if fails:
        print("\nFAIL:")
        for f in fails:
            print("  -", f)
        return 1
    if not sync_local_main(token):
        print("\nFAIL: 发布已完成，但本地 main 未能对齐远端；网络恢复后请手动 fetch/reset")
        return 1
    print("\nPASS: %s 已发布，远端包/Release/beta 全部核对通过（总耗时 %.0f 秒）"
          % (new_ver, time.time() - t0))
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except Fail as e:
        print("\nFAIL:", e)
        sys.exit(1)
