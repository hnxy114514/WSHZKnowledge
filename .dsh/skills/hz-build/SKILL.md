---
name: hz-build
description: 构建 / 编译校验腕上知识汇总 App。改完 Java 或数据后要验证能不能编、要出 build/汇总知识.apk 时用。
---

# 构建 HZKnowledge

不用 Gradle。`scripts/build.sh` 是唯一构建入口：aapt2 → javac → d8 → 组装 APK → zipalign → apksigner。

## 只做编译校验（最常用，约 20 秒）

```bash
cd /d/HZKnowledge
SDK="D:/tools/android-sdk"
"/c/Program Files/Java/jdk-21/bin/javac" --release 8 -nowarn -g:none \
  -d build/obj_check -cp "$SDK/platforms/android-34/android.jar" \
  $(find app/src/main/java -name '*.java'); echo "退出码: $?"
```

退出码 0 即通过。javac 的 deprecation 警告可忽略，stderr 有输出不代表失败——**只看退出码**。

## 完整构建

```bash
cd /d/HZKnowledge
set -a && . local/.publish_env && set +a     # 需要 KS_PASS 才能签名
bash scripts/build.sh
```

产物 `build/汇总知识.apk`（约 4.1MB，assets 73 个）。旧产物会挪到 `build/_old/<时间戳>/`，脚本只保留最近两组。

## 流程要点（要改脚本或查错时看）

1. 算数据指纹（`build_authored.py`、`tools/ids.json`、`tools/subjects/*.py` 的 md5）决定是否重建数据，约 75 秒
2. `python tools/check_notes.py` 译文/注释体检
3. `python tools/gen_cache.py` 生成 `kb_cache.bin`（缓存头写死 versionCode）
4. `dict/books.json` → `assets/dict_books.json`；`python tools/gen_pics.py` 生成配图
5. `aapt2 compile` → `aapt2 link`
6. `javac --release 8` → 打 `classes.jar` → R8 D8（`--min-api 23`）
7. 组装未签名 APK，`kb_cache.bin` 用 ZIP_STORED 不压缩
8. `zipalign -f -p 4` → `apksigner sign --ks local/release.keystore --ks-key-alias hskey`

## 常见失败

- `aapt2: command not found` / `android.jar` 不存在：`D:/tools/android-sdk` 被挪了，用 `HZ_ANDROID_SDK=... bash scripts/build.sh` 覆盖
- `KS_PASS` 未设置：忘了 `set -a && . local/.publish_env && set +a`
- 数据没更新：指纹没变时 build.sh 会跳过重建，改完 `tools/subjects/*.py` 记得确认 stamp 变了
- `rm -rf build/_old` 之类被安全策略拦：确认目标路径就是 `build/_old`，再放行
- 编过但装机闪退：看 `local/工作技巧.txt` 踩坑第 1 条，多半是 `showScreen` 两数组不一致

## 验证清单

- [ ] `javac --release 8` 退出码 0
- [ ] `python tools/check_data.py` 输出「未发现问题」
- [ ] APK 大小没离谱变化（对比上一版）
- [ ] 真机/模拟器装上能进主界面
