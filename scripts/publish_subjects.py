#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""只更新科目资料/云端科目包，不发 App 新版本。

不读/改 AndroidManifest，不写 changelog，不建 tag/Release，只把云端数据文件提交到 main。
用法（仓库根，先跑过 tools/build_subject_packs.py）：
    python scripts/publish_subjects.py
    python scripts/publish_subjects.py --dry-run
    python scripts/publish_subjects.py --message "资料更新：..."
"""
import argparse
import os
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import publish as P

ROOT = os.path.dirname(HERE)

# 白名单：只放科目资料和与之对应的云端包/文档；App Java、manifest、changelog 一律不碰
PREFIXES = (
    "app/src/main/assets/data/",
    "cloud/subject_packs/",
    "tools/subjects/",
    "docs/",
    "README.md",
)
FILES = (
    "cloud/subject_packs.json",
    "cloud/version.json",
    "cloud/update.json",
    "tools/ids.json",
    "tools/check_data.py",
    "scripts/publish_subjects.py",
)


def allowed(path):
    if path in FILES:
        return True
    return any(path.startswith(p) for p in PREFIXES)


def git(*args):
    return subprocess.run(["git", "-c", "core.quotepath=false"] + list(args), cwd=ROOT,
                          capture_output=True, text=True, encoding="utf-8", errors="replace")


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument("--dry-run", action="store_true", help="只列出要提交的资料文件，不提交")
    ap.add_argument("--message", default="资料更新（不发版）", help="Git commit 说明")
    args = ap.parse_args()

    files = [f for f in P.git_changed_files() if allowed(f)]
    if not files:
        print("没有待提交的科目资料。")
        return 0
    for f in files:
        print(("删除 " if not os.path.isfile(os.path.join(ROOT, f)) else "修改 ") + f)
    if args.dry_run:
        print("dry-run：未提交（%d 个文件）" % len(files))
        return 0

    try:
        P.run([P.BASH, "scripts/check_all.sh"], timeout=900)
    except P.Fail as e:
        print("资料发布前全量门禁失败：\n%s" % e)
        return 1

    token = P.load_token()
    sha = P.api_commit(token, files, args.message)
    print("远端资料 commit", sha)

    # 本地也留一个提交（不含 App 代码改动；其它未列入白名单的改动继续留在工作区）
    add = git("add", "--", *files)
    if add.returncode != 0:
        print("git add 失败：\n" + add.stderr)
        return 1
    cm = git("commit", "-m", args.message)
    if cm.returncode != 0:
        print("本地提交失败：" + (cm.stderr or cm.stdout)[-700:])
        return 1
    print("本地提交完成:", (cm.stdout or "").splitlines()[0] if cm.stdout else "")
    st = git("status", "--porcelain")
    if st.returncode == 0 and not (st.stdout or "").strip():
        if not P.sync_local_main(token):
            print("本地 main 未对齐远端（材料已提交，可检查网络后手动 fetch/reset）")
            return 1
    else:
        print("工作区还有未提交改动，未自动对齐本地 main；先提交/清理后再对齐")
    return 0


if __name__ == "__main__":
    sys.exit(main())
