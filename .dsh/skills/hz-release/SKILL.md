---
name: hz-release
description: 给腕上知识汇总发版：改版本号、写 changelog、跑 release.py 上传 GitHub Release。用户说"发版""发一版""推上去"时用。
---

# 发版 HZKnowledge

**正式版必须等用户明确指令**。测试版可以改完就发，但发一版要删上一版（脚本有 `cleanup_prereleases`，别手动删正式版）。

## 三件套（缺一件就别跑脚本）

1. `app/src/main/AndroidManifest.xml`：`versionName` 提升、`versionCode` **只能递增**
2. `app/src/main/assets/changelog.json`：顶部插入 `{"v": "<新versionName>", ...}`，items 措辞与 Release 正文一致
3. 跑 `python scripts/release.py`

```bash
cd /d/HZKnowledge
set -a && . local/.publish_env && set +a

python scripts/release.py --pre      # 测试版（自动 bump 到 4.2.3pre1、pre2…）
python scripts/release.py            # 正式版
python scripts/release.py --promote  # 预发布转正
```

## release.py 做的事

读 manifest 版本 → 调 `bash scripts/build.sh`（注入 KS_PASS）→ 建 tag `v{versionName}` 的 Release → 上传 APK → 写 `cloud/beta.json` → 非 pre 时刷新 `cloud/version.json`、`cloud/thanks.json`（`tools/gen_thanks.py`）→ `git add -A` + commit + push → 清理预发布（正式版留 20 个）。

## 网络（必看）

`git push` 经常失败（本机代理返回 502）。GitHub API 一律钉 IP 直连：

```bash
curl -sk --noproxy '*' --resolve api.github.com:443:20.205.243.168 ...
curl -sk --noproxy '*' --resolve uploads.github.com:443:20.205.243.161 ...
```

`release.py` 的 `http()` 已经这么写了，别改成普通 curl。

## 凭据

`local/.publish_env` 里是 `GITHUB_TOKEN`（带 repo 权限的 PAT，约 90 天过期）和 `KS_PASS`。**不入库、不外传**。`local/` 在 `.gitignore` 里，`release.py` 内部有 `git add -A`，所以别把 `local/`、`build/` 移出 ignore。

## 常见坑

- `--pre` 假定当前还没发正式版：当前是 4.2.3 时，先手动把 manifest 升到 4.2.4 再发 pre
- `--pre` 不会自动删上一版预发布，自己确认 `cleanup_prereleases` 跑到了
- `cloud/version.json` 必须由脚本写，别手改
- 版本号只能往上走，绝不复用
- 上传前本地验一下签名和 versionCode，避免推上去装不上

## 交付话术

说清：新版本号多少、changelog 改了哪几条、Release 链接、有没有删旧的预发布。
