# -*- coding: utf-8 -*-
"""把九科都打成同一格式的科目包，并生成目录清单 / 内置种子包。

输入：tools/build_authored.py 刚生成好的 app/src/main/assets/data/<s>/（九科齐全，供构建/体检）。
每科 zip 解压后直接是 subject.json + knowledge/ + examples/ + modules/（没有顶层目录）。

输出：
  assets/data/catalog.json      随 APK 走：九科的 bundled/rev/updated/minApp/size/sha256/files
  cloud/subject_packs.json      同一份清单的远端副本（App 更新检查时读 raw）
  cloud/subject_packs/<s>.zip   九科整包（内置三科也可从远端单独更新）
  assets/seed/<s>.zip           仅 chinese / math / english：APK 内置 seed，首次启动解压到私有目录
内置三科只是“预置种子、不可删除”，不是“不能更新”。内容版本 rev 以 subject.json 为准，
这里的 catalog 只是把 rev 和 zip 校验信息抄出来供 App 不必下载整包就能比较版本。
"""
import hashlib
import json
import os
import shutil
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "app", "src", "main", "assets", "data")
SEED = os.path.join(ROOT, "app", "src", "main", "assets", "seed")
CLOUD = os.path.join(ROOT, "cloud", "subject_packs")
CAT_ASSET = os.path.join(DATA, "catalog.json")
CAT_REMOTE = os.path.join(ROOT, "cloud", "subject_packs.json")
BUNDLED = ("chinese", "math", "english")


def digest(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        while True:
            b = f.read(1024 * 1024)
            if not b:
                break
            h.update(b)
    return h.hexdigest()


def zip_subject(key):
    """确定性 zip：固定时间戳/属性，同样数据每次字节一致，sha 才能当包校验。"""
    sdir = os.path.join(DATA, key)
    out = os.path.join(CLOUD, key + ".zip")
    tmp = out + ".tmp"
    files = []
    for dp, _dirs, fns in os.walk(sdir):
        for fn in fns:
            full = os.path.join(dp, fn)
            rel = os.path.relpath(full, sdir).replace(os.sep, "/")
            files.append((rel, full))
    files.sort()
    with zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for rel, full in files:
            zi = zipfile.ZipInfo(rel, (2026, 1, 1, 0, 0, 0))
            zi.compress_type = zipfile.ZIP_DEFLATED
            zi.external_attr = 0o644 << 16
            with open(full, "rb") as f:
                z.writestr(zi, f.read())
    os.replace(tmp, out)
    return len(files), os.path.getsize(out), digest(out)


def main():
    os.makedirs(CLOUD, exist_ok=True)
    os.makedirs(SEED, exist_ok=True)
    order = json.load(open(os.path.join(DATA, "order.json"), encoding="utf-8"))["order"]
    subjects = []
    total = 0
    for oe in order:
        s = oe["s"]
        meta = json.load(open(os.path.join(DATA, s, "subject.json"), encoding="utf-8"))
        rev = meta.get("rev")
        if not isinstance(rev, int) or rev <= 0:
            raise SystemExit("%s 的 subject.json 缺 rev，先跑 build_authored.py" % s)
        bundled = s in BUNDLED
        nf, size, sha = zip_subject(s)
        if bundled:
            shutil.copyfile(os.path.join(CLOUD, s + ".zip"), os.path.join(SEED, s + ".zip"))
        e = {"s": s, "name": meta.get("name", s), "bundled": bundled,
             "rev": rev, "updated": meta.get("updated", ""),
             "minApp": meta.get("minApp", 0),
             "size": size, "sha256": sha, "files": nf}
        subjects.append(e)
        total += size
        print("%-10s r%-3d %3d files %7.1f KB  %s%s" % (
            s, rev, nf, size / 1024.0, sha[:12], "  seed" if bundled else ""))
    cat = {"v": 1, "subjects": subjects}
    txt = json.dumps(cat, ensure_ascii=False, separators=(",", ":"))
    for p in (CAT_ASSET, CAT_REMOTE):
        os.makedirs(os.path.dirname(p), exist_ok=True)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            f.write(txt)
    print("catalog -> %s + %s" % (CAT_ASSET, CAT_REMOTE))
    print("packs: %d, total %.1f KB; seeds: %d" % (len(subjects), total / 1024.0, len(BUNDLED)))


if __name__ == "__main__":
    main()
