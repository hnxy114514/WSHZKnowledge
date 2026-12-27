#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""校验生成副本没有被手改或漂移（W1 门禁）。

只做确定性校验，不生成任何文件：
- dict/books.json 与 app/src/main/assets/dict_books.json 必须逐字节一致；
- app/src/main/assets/data/catalog.json 与 cloud/subject_packs.json 必须逐字节一致；
- catalog 里每一科对应的 cloud zip 必须存在，size/sha256/files 与登记一致；
- 展开数据每科 subject.json 的 rev 必须与 catalog 登记一致。
"""
import hashlib
import json
import os
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets")
DATA = os.path.join(ASSETS, "data")
CLOUD = os.path.join(ROOT, "cloud", "subject_packs")


def same_file(a, b):
    with open(a, "rb") as fa, open(b, "rb") as fb:
        return fa.read() == fb.read()


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def main():
    errors = []
    copies = [
        ("词书清单", os.path.join(ROOT, "dict", "books.json"),
         os.path.join(ASSETS, "dict_books.json")),
        ("科目目录清单", os.path.join(DATA, "catalog.json"),
         os.path.join(ROOT, "cloud", "subject_packs.json")),
    ]
    for label, a, b in copies:
        if not os.path.isfile(a) or not os.path.isfile(b):
            errors.append("%s：源或副本缺失（%s / %s）" % (label, a, b))
        elif not same_file(a, b):
            errors.append("%s：生成副本与源不一致（%s vs %s）" % (label, a, b))
        else:
            print("OK %s 生成副本一致" % label)

    try:
        cat = json.load(open(os.path.join(DATA, "catalog.json"), encoding="utf-8"))
        subjects = cat.get("subjects") or []
    except Exception as e:
        print("生成副本校验失败：catalog 无法解析：%s" % e)
        return 1
    if not subjects:
        errors.append("catalog 没有 subjects")
    seen = set()
    for e in subjects:
        key = e.get("s")
        if not key or key in seen:
            errors.append("catalog 科目 key 缺失或重复：%r" % key)
            continue
        seen.add(key)
        sp = os.path.join(DATA, key, "subject.json")
        zp = os.path.join(CLOUD, key + ".zip")
        if not os.path.isfile(sp):
            errors.append("%s：缺 subject.json" % key)
            continue
        try:
            meta = json.load(open(sp, encoding="utf-8"))
        except Exception as ex:
            errors.append("%s：subject.json 无法解析：%s" % (key, ex))
            continue
        if meta.get("rev") != e.get("rev"):
            errors.append("%s：subject.json rev=%r 与 catalog rev=%r 不一致" %
                          (key, meta.get("rev"), e.get("rev")))
        if not os.path.isfile(zp):
            errors.append("%s：缺云端 zip %s" % (key, zp))
            continue
        if os.path.getsize(zp) != e.get("size"):
            errors.append("%s：zip size=%d 与 catalog size=%r 不一致" %
                          (key, os.path.getsize(zp), e.get("size")))
        if sha256(zp) != e.get("sha256"):
            errors.append("%s：zip sha256 与 catalog 不一致" % key)
        try:
            with zipfile.ZipFile(zp) as z:
                if e.get("files") is not None and len(z.namelist()) != e.get("files"):
                    errors.append("%s：zip 条目数=%d 与 catalog files=%r 不一致" %
                                  (key, len(z.namelist()), e.get("files")))
        except Exception as ex:
            errors.append("%s：zip 无法读取：%s" % (key, ex))
    extra = set(n[:-4] for n in os.listdir(CLOUD) if n.endswith(".zip")) - seen
    if extra:
        errors.append("cloud/subject_packs 存在未登记 zip：%s" % ", ".join(sorted(extra)))
    if errors:
        print("\n生成副本校验失败（%d 项）：" % len(errors))
        for e in errors:
            print("  - " + e)
        return 1
    print("OK 生成副本校验通过：%d 科 zip/catalog/subject.json 一致" % len(seen))
    return 0


if __name__ == "__main__":
    sys.exit(main())
