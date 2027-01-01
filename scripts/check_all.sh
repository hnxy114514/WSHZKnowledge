#!/usr/bin/env bash
# 全量门禁：编译、桌面测试、数据体检、生成副本和密钥备份边界。
set -euo pipefail
cd "$(dirname "$0")/.." || exit 2

SDK="${HZ_ANDROID_SDK:-${ANDROID_HOME:-${ANDROID_SDK_ROOT:-D:/tools/android-sdk}}}"
JAVA_HOME_USE="${HZ_JAVA_HOME:-${JAVA_HOME:-/c/Program Files/Java/jdk-21}}"
AND="$SDK/platforms/android-34/android.jar"
JAVAC="$JAVA_HOME_USE/bin/javac"
if [ ! -f "$AND" ]; then echo "找不到 android.jar：$AND"; exit 2; fi
if [ ! -x "$JAVAC" ]; then echo "找不到 javac：$JAVAC"; exit 2; fi

echo "== 代码健康门禁 =="
python tools/check_code_health.py

echo "== 内容源 schema 校验 =="
python tools/content_schema.py
echo "== 从内容源重建生成区（W5：build/generated/data；只读检查前先保证是最新生成物）=="
python tools/build_authored.py

echo "== 生成副本校验 =="
python tools/check_generated.py
echo "== 密钥备份边界校验 =="
python tools/check_secret_boundary.py
echo "== 数据体检 =="
python tools/check_data.py
echo "== 注释体检 =="
python tools/check_notes.py

echo "== 全量 javac =="
OUT="build/checkclasses"
rm -rf "$OUT"
mkdir -p "$OUT"
mapfile -t FILES < <(find app/src/main/java -name '*.java' -print | sort)
"$JAVAC" --release 8 -nowarn -g:none -d "$OUT" -cp "$AND" "${FILES[@]}"

echo "== 桌面测试 =="
HZ_ANDROID_SDK="$SDK" HZ_JAVA_HOME="$JAVA_HOME_USE" bash scripts/test.sh
echo "== 离线下载回归 =="
ABSOUT="$(cd "$OUT" && pwd -W 2>/dev/null || pwd)"
"$JAVAC" --release 8 -encoding UTF-8 -d "$OUT" -cp "$AND;$ABSOUT" tools/tests/net/DownloadTest.java
"$JAVA_HOME_USE/bin/java" -cp "$ABSOUT;$AND" com.lizard.hsknowledge.DownloadTest "$OUT"
echo "check_all 通过"
