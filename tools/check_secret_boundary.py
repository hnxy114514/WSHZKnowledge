#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""W2 门禁：本地密钥/令牌必须被 Android 备份与换机迁移排除。"""
import os
import sys
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
XML = os.path.join(ROOT, "app", "src", "main", "res", "xml")
SECRETS = {"ai_api_secret.xml", "gh_secret.xml"}


def local(tag):
    return tag.split("}")[-1]


def check(path, scopes):
    errors = []
    root = ET.parse(path).getroot()
    for scope in scopes:
        containers = [root] if scope is None else [
            n for n in root.iter() if local(n.tag) == scope]
        if not containers:
            errors.append("%s 缺 %s" % (os.path.basename(path), scope))
            continue
        for c in containers:
            got = set(n.get("path") for n in c.iter()
                      if local(n.tag) == "exclude" and n.get("domain") == "sharedpref")
            for s in sorted(SECRETS):
                if s not in got:
                    errors.append("%s/%s 未排除 %s" % (os.path.basename(path), scope or "full", s))
    return errors


def main():
    errors = []
    errors += check(os.path.join(XML, "backup_rules.xml"), [None])
    errors += check(os.path.join(XML, "data_extraction_rules.xml"), ["cloud-backup", "device-transfer"])
    ma = open(os.path.join(ROOT, "app", "src", "main", "java", "com", "lizard",
                           "hsknowledge", "MainActivity.java"), encoding="utf-8").read()
    if 'GH_SECRET_PREF = "gh_secret"' not in ma or 'getSharedPreferences(GH_SECRET_PREF' not in ma:
        errors.append("MainActivity 的 gh_token 没有走独立 gh_secret prefs")
    if errors:
        print("密钥备份边界校验失败：")
        for e in errors:
            print("  - " + e)
        return 1
    print("OK 密钥备份边界：ai_api_secret / gh_secret 均已从备份和换机迁移排除")
    return 0


if __name__ == "__main__":
    sys.exit(main())
