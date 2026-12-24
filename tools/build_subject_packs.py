# -*- coding: utf-8 -*-
"""把非内置科目的数据目录打成可下载包，并生成内置目录清单。

输入：tools/build_authored.py 刚生成好的 app/src/main/assets/data/<s>/（九科齐全，供构建/体检）。
输出：
  assets/data/catalog.json      随 APK 走的科目清单（三科 bundled + 六个可下载的 size/sha256）
  cloud/subject_packs.json      同一份清单的远端副本（App 更新检查时读 raw）
  cloud/subject_packs/<s>.zip   六个科目的整包（解压后直接是 subject.json + knowledge/...）
内置：chinese / math / english 三科，不入 pack，仍随 APK 的 assets/data/<s>/ 走。
"""
import hashlib
import json
import os
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "app", "src", "main", "assets", "data")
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
    """确定性 zip：固定时间戳/属性，同样数据每次字节一致，sha 才能当版本号。"""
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
    order = json.load(open(os.path.join(DATA, "order.json"), encoding="utf-8"))["order"]
    subjects = []
    total = 0
    for oe in order:
        s = oe["s"]
        e = {"s": s, "name": oe.get("name", s), "bundled": s in BUNDLED}
        if not e["bundled"]:
            nf, size, sha = zip_subject(s)
            e["size"] = size
            e["sha256"] = sha
            e["files"] = nf
            total += size
            print("%-10s %3d files %7.1f KB  %s" % (s, nf, size / 1024.0, sha[:12]))
        subjects.append(e)
    cat = {"v": 1, "subjects": subjects}
    txt = json.dumps(cat, ensure_ascii=False, separators=(",", ":"))
    for p in (CAT_ASSET, CAT_REMOTE):
        os.makedirs(os.path.dirname(p), exist_ok=True)
        with open(p, "w", encoding="utf-8", newline="\n") as f:
            f.write(txt)
    print("catalog -> %s + %s" % (CAT_ASSET, CAT_REMOTE))
    print("packs: %d, total %.1f KB" % (len(subjects) - len(BUNDLED), total / 1024.0))


if __name__ == "__main__":
    main()
