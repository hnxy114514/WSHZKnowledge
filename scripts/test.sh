#!/bin/bash
# 桌面单元测试：纯 Java 逻辑（版本比较、复习队列、节奏、更新策略、会话、进度、今日统计），
# 不依赖设备；改完数据类/发布逻辑先跑这个，十几秒出结果。
#
# 用法：bash scripts/test.sh
# 退出码：0 全过，1 有失败，2 编译/下载失败。
set -u
cd "$(dirname "$0")/.." || exit 2
SDK="${HZ_ANDROID_SDK:-D:/tools/android-sdk}"
AND="$SDK/platforms/android-34/android.jar"
JAR="build/testlib/json-20231013.jar"
OUT="build/testclasses"
SRC="app/src/main/java/com/lizard/hsknowledge"
JAVA_HOME_USE="${HZ_JAVA_HOME:-${JAVA_HOME:-/c/Program Files/Java/jdk-21}}"
JAVAC="$JAVA_HOME_USE/bin/javac"
JAVA="$JAVA_HOME_USE/bin/java"

if [ ! -f "$AND" ]; then
  echo "找不到 android.jar：$AND"
  exit 2
fi
if [ ! -f "$JAR" ]; then
  mkdir -p build/testlib
  echo "== 下载 org.json（首次需要，之后复用）=="
  curl -fsSL --noproxy "*" -o "$JAR" \
    "https://repo1.maven.org/maven2/org/json/json/20231013/json-20231013.jar" \
    || { echo "下载 json jar 失败：$JAR"; exit 2; }
fi

rm -rf "$OUT"
mkdir -p "$OUT"
echo "== 编译 =="
"$JAVAC" --release 8 -encoding UTF-8 -nowarn -d "$OUT" \
  -cp "$AND;$JAR" \
  "$SRC/WordProgress.java" "$SRC/WordDayStats.java" "$SRC/WordSession.java" \
  "$SRC/Semver.java" "$SRC/ReviewQueue.java" "$SRC/Rhythm.java" "$SRC/BubbleQueue.java" "$SRC/SubjectUpdatePolicy.java" "$SRC/SubjectDownloadBatch.java" "$SRC/SubjectDownloadProgress.java" "$SRC/ScreenRegistry.java" "$SRC/TaskTracker.java" "$SRC/SubjectStore.java" "$SRC/SubjectPackInstaller.java" "$SRC/UpdatePolicy.java" \
  "$SRC/SyncPolicy.java" "$SRC/DictFiles.java" "$SRC/ContentValidator.java" "$SRC/CustomPackMerge.java" "$SRC/CustomPacks.java" \
  "$SRC/EquationParser.java" "$SRC/LatexNorm.java" "$SRC/FormulaWrap.java" "$SRC/LatexArgs.java" "$SRC/FormulaEngine.java" "$SRC/FormulaData.java" "$SRC/ChemEqData.java" "$SRC/PtableData.java" "$SRC/SubjectEntryPolicy.java" \
  "$SRC/Eta.java" "$SRC/RoundState.java" \
  "$SRC/AiClient.java" "$SRC/AiContext.java" "$SRC/AiScene.java" \
  "$SRC/LegalGate.java" "$SRC/StarGate.java" "$SRC/AboutInfo.java" "$SRC/CrownScroll.java" \
  "$SRC/Http.java" \
  tools/tests/*.java
if [ $? -ne 0 ]; then
  echo "编译失败，先修编译错误"
  exit 2
fi

FAIL=0
ABSOUT="$(cd "$OUT" && pwd -W 2>/dev/null || pwd)"
for t in SemverTest ReviewQueueTest RhythmTest BubbleQueueTest SubjectUpdatePolicyTest SubjectDownloadBatchTest SubjectDownloadProgressTest ScreenRegistryTest SubjectPackInstallerTest UpdatePolicyTest WordSessionTest WordProgressTest WordDayStatsTest SyncPolicyTest DictFilesTest ContentValidatorTest CustomPackMergeTest CustomPacksTest TaskTrackerTest EquationParserTest LatexNormTest FormulaWrapTest FormulaEngineTest FormulaDataTest ChemEqDataTest PtableDataTest SubjectEntryPolicyTest EtaTest RoundStateTest AiClientTest AiContextTest AiSceneTest LegalGateTest StarGateTest AboutInfoTest CrownScrollTest HttpRetryTest; do
  echo "== $t =="
  "$JAVA" -cp "$ABSOUT;$JAR;$AND" "com.lizard.hsknowledge.$t"
  if [ $? -ne 0 ]; then FAIL=1; fi
done

echo
if [ $FAIL -eq 0 ]; then
  echo "全部通过"
else
  echo "有失败项，见上面 FAIL 行"
fi
exit $FAIL
