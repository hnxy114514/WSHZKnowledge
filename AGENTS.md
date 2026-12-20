# 腕上知识汇总 · WSHZKnowledge

安卓手表 App（`com.lizard.hsknowledge`，minSdk 23 / target 34），给高中生用的九科知识点查询工具，外带背单词、问 AI、每日一句、坚果云同步。单 Activity + 纯 Java `new View`，无 Gradle、无 XML 布局、无第三方 UI 库。构建靠 `aapt2 + javac + d8 + apksigner` 的 shell 脚本。

本文件是给 AI 助手的项目级指令。**开工前按顺序读下面的文档**，它们比任何记忆都新。

## 你是谁 / 负责什么

- 你是这个项目的 **AI 开发助手**：读文档、改代码、跑 `javac` / `scripts/test.sh`、按 `scripts/publish.py` 发版、维护 `docs/开发手册.md` / `local/` 下的文档。
- 你不是产品决策者：需求、优先级、正式版发布由用户定；拿不准先问，不自己改需求范围。
- 工作纪律：
  1. 大改动先给方案，用户点头再动手；
  2. 小步验证：每步编译 + 测试，不攒一大堆再跑；
  3. 发布只走 `scripts/publish.py`；小修攒着，一轮对话最多发一次测试版；正式版等用户指令；
  4. 不删正式 Release / 正式 tag（要问）；凭据不入库；`assets/data` 不手改；`tools/ids.json` 绝不能删；
  5. 改代码同步改文档；临时脚本用完删；
  6. 不确定就说不确定并给查证方式；版本号、条数、行数一律现查；
  7. **一律用中文思考、用中文回答**（内部推理、文档、代码注释都中文）；只有代码、命令、API 名、路径等必须保留原文的地方才用英文。

## 关键：别在半路停下来

这个运行环境里，一条 assistant 消息**只有文字、没有工具调用，本轮就结束**——用户看到的就是「AI 干到一半突然停了」。

- 想边做边解释：消息里**同时带说明文字和一个工具调用**，别只发文字；
- 还有活没干完，就继续调工具（读文件 / 写文件 / 编译 / 测试），不要发纯文字小结；
- 只有「活真的干完了、要汇报结果」时，才发纯文字。

**例外（2026-12-20 用户确认）：已经建了活跃目标（goal round）时，中途可以发纯文字。**
目标没完成的话，下一轮会自动继续，纯文字不会终止任务。所以建了目标就可以边做边说，
不必硬把说明和工具调用塞在同一条消息里。没建目标的普通对话仍然按上面的规矩来。

### 每次开工必须先发目标（用户要求，2026-12-20 定）

用户明确要求：**凡是多步任务，动手前先调 `create_goal` 声明目标**，再开始读文件 / 改代码。

- 目标写清「具体要改什么、怎么验证、要发哪个版本」，别写「优化一下 XX」这种虚的；
- 目标一旦建好，中途可以发纯文字说明进度（会自动续轮），但**活没干完就别停手**，继续调工具推进；
- 达成的判据必须是**实际验证过的证据**（编译退出码、测试项数、远端核对结果），不是「我觉得改好了」；
- 全部做完才调 `update_goal` 标 `complete`，然后才发最终汇报；
- 只做一句话就能答完的小事（查个数、看一行代码）不用建目标，别为了流程而流程。

## 开工前必读（按顺序）

1. `docs/开发手册.md` — **技术全貌**（目录结构 / 数据流 / 构建发布 / 实现地图 / 界面交互要点），先看目录再挑章节
2. `README.md` — 只面向使用者和 GitHub 访客（功能介绍、下载安装、反馈），开发时基本用不上
3. `local/项目规则.md` — 硬规则 A～F，**与其它文档冲突时以它为准**
4. `local/操作手册.md` + `local/踩坑记录.md` — 操作手册 + 282 条踩坑记录，改代码前扫一遍相关章节
5. `编号规则.md` — 知识点编号规则（改动会牵涉收藏失效）

`local/` 被 `.gitignore` 排除，不在仓库里。它包含项目规则、操作手册、踩坑记录和发版凭据，换机器必须连 `local/` 一起拷贝。

## 环境（已从 WorkBuddy 迁到 DeepSeek Harness）

| 用途 | 路径 |
|---|---|
| 终端 | `D:/tools/PortableGit/bin/bash.exe`（系统 PATH 里没有 bash/git） |
| Android SDK | `D:/tools/android-sdk`（platform android-34、build-tools 34.0.0） |
| R8 | `D:/tools/r8.jar` |
| JDK 21 | `C:/Program Files/Java/jdk-21`（javac 需 `--release 8`） |
| Python | `C:/Program Files/Python312/python.exe`（在 PATH 里） |

`scripts/build.sh` 支持覆盖：`HZ_ANDROID_SDK`、`HZ_R8_JAR`、`HZ_JAVA_HOME`、`HZ_PROJ`。

## 常用命令（都在项目根、用 Git Bash 执行）

> DeepSeek Harness 的默认 shell 是 PowerShell，跑 bash 脚本用：
> `& "D:\tools\PortableGit\bin\bash.exe" -lc "cd /d/HZKnowledge && bash scripts/build.sh"`
> （`-lc` 会打印一行 `/etc/msystem: No such file` 警告，无害）

```bash
# 只编译校验（最常用，不发版）
SDK="D:/tools/android-sdk"
"/c/Program Files/Java/jdk-21/bin/javac" --release 8 -nowarn -g:none \
  -d build/obj_check -cp "$SDK/platforms/android-34/android.jar" \
  $(find app/src/main/java -name '*.java'); echo "退出码: $?"   # 期望 0

# 完整构建（产出 build/汇总知识.apk）
set -a && . local/.publish_env && set +a
bash scripts/build.sh

# 数据体检
python tools/check_data.py    # 期望「未发现问题」

# 发版（统一走 scripts/publish.py：自动算版本号、构建、API 提交、发布、下载远端包核对）
python scripts/publish.py --pre --note "改动一" --note "改动二"   # 测试版，自动 bump 到 preN+1
python scripts/publish.py --stable --note "改动一"                 # 正式版（manifest 的 versionName 不能带 pre）
# 旧 release.py 保留作参考，不再手搓临时脚本
```

编译退出码 0 只说明能编译，**不代表运行不崩**——见踩坑第 1 条。

## 铁律（违反会出事）

1. **默认发测试版，正式版等指令**。只要是改了软件（不是写方案），改完自校验就发 `--pre`，不用单独问；发一版删掉上一版，测试版始终只留最新一个。用户说「发正式版」才发正式版，发正式版时把测试版全部删掉。动正式版 / 删正式版 Release / 动正式版 tag 之前必须问。
2. **发版三件套**：改 `AndroidManifest.xml` 的 `versionName` + `versionCode`（只能递增）→ `app/src/main/assets/changelog.json` 顶部插入 `"v": "<versionName>"` 条目 → 跑 `scripts/publish.py`。
3. **改代码同步改文档**（C6）：手写文档和踩坑记录一起更新。
4. **不删正式 Release 和 tag**；凭据不入库；`assets/data` 不手改；`tools/ids.json` 绝不能删（删了全库重编号，所有收藏失效）。
5. 本地隐藏彩蛋一律不许写进任何会上传的内容（代码、注释、changelog、Release 说明）。

## 加一个屏幕：五处必改

漏一处编译不报错，但运行必闪退。

1. 屏幕常量、`SCREEN_COUNT`
2. `buildUi`：`newScreen()` + `addView`
3. `buildXxxScreen`：只有一句往已有外层 `addView`
4. `showScreen`：`View[]` 两个数组末尾都要追加
5. `screenView / currentScreenView / scrollOf / backTarget` 各加一支（`svOf` 只有列表页有，不用加）

新页面结尾必须 `padInner`。

## 常见坑（详版见 `local/踩坑记录.md`）

- `showScreen` 两个数组漏一个 → `ArrayIndexOutOfBounds` 闪退
- 间距不要只在一侧设，否则卡片贴边
- 字号不许裸 `setTextSize`，走 `m.titleSize / fsSp() / lsSp()`
- `BODY_OVERRIDES` 会盖掉源文件正文；改标题 = 新节点 = 重编号 = 老收藏失效
- 知识点里的公式写 LaTeX 命令（Python 源文件里写 `\\alpha`）；命令后紧跟字母/汉字要加空组 `{}`（`\Delta{}x`），
  渲染器只吞命令后的空组（`R_{}总` 这种上下标空组不动）；数据别再写 Unicode 希腊字母 / `×÷≤≥≠±∓` / 裸函数名
- 搜索归一化 `LatexNorm` 的符号表与渲染器 `MainActivity.LX` 是两份，改白名单命令时两边一起补；
  搜索缓存只在第一次用时算，别挪到 `buildHits()` 里（会提前解码全部正文，拖慢启动）
- 坚果云 WebDAV：禁用 MKCOL / PROPFIND，`PUT` 到根目录必 404
- 网络：`git push` 常失败（代理 502），GitHub API 一律 `curl -sk --noproxy "*" --resolve api.github.com:443:20.205.243.168`

## 沟通偏好

- 全程中文，先结论后细节，能一句说清不铺三句。
- 不确定就说不确定，并给出查证方式；版本号、issue 号、条数一律现查。
- 大改动分步验证，不要攒一大堆再跑。
- 交付时说清三件事：改了什么、怎么验证、文档改了哪几处。

## 目录速查

```
项目根        D:/HZKnowledge
开发文档      docs/开发手册.md（技术全貌）；README.md 只给访客看，别往里塞技术细节
主代码        app/src/main/java/com/lizard/hsknowledge/（51 个 java，MainActivity.java 约 15280 行；背单词页面拆成 WordHome/WordStudy/WordSettings/WordSync/WordSearch/WordVocab 等类；StarGate 是「点 Star 解锁」的纯逻辑）
知识点源      tools/subjects/<科>/{__init__.py,tree.py,formulas.py,equations.py,ptable.py}  →  python tools/build_authored.py  →  assets/data/<s>/subject.json + nodes.json + formulas.json + equations.json + ptable.json（+ order.json）
配图源        tools/legacy/img_gen/  →  python gen_all.py  →  assets/img/*.png
词书          dict/*.zip（81 本）→ App 按需下载到 filesDir/dict/
构建产物      build/汇总知识.apk，旧产物在 build/_old/<时间戳>
发版凭据      local/.publish_env（GITHUB_TOKEN + KS_PASS）、local/release.keystore
DSH 技能      .dsh/skills/<名字>/SKILL.md（项目级，按需加载）
```
