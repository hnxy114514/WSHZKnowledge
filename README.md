# 腕上知识汇总（WSHZKnowledge）

> 信息更新时间：2026-12-03（文档整理核对，未改代码；上一次内容更新为 2026-11-17 诗词逐句换行与海水性质）
> 校对时间：2026-11-19 01:20（对照当前代码逐节核对：屏幕数 23、切页显示时序、列表缓存与定位、右滑路径、`rebuildUi` 标记、发版脚本直连、问 AI 知识点推荐、思考开关、感谢名单分页与标签规则、API 模型列表持久化、译文流程与进度统计、对话参数自由输入、网页暗色、显示调节重做、问 AI 字号基准、生物实验条目、例行体检、诗词换行、海水性质、重点标注密度、译文与例题分块、注释编号体检、题库质量清理与全覆盖）
> 复核时间：2026-11-23 07:20（v4.0.0：知识库预编译成二进制并懒解码正文/附加内容、页面懒建、数据去空白（1.47 MB）、
> 日志落盘与启动打点、测试通道三候选取高、清掉 ViewTreeObserver 崩溃隐患、修正数学「根式与分数指数幂」公式；
> 数据仍是 342 分组 / 1572 叶子 / 1914 编号，注释 728 组 1406 条）
> 复核时间：2026-11-26 20:10（v4.1.0：新增背单词五个页面（主页 / 学习 / 搜词 / 词书设置 / 错词本），
> 屏幕数 29，搜词在线走有道、离线搜全部已下载词书；设置页按用途重新分组并加「清理缓存」，
> 右滑返回不再误触长按；知识库数据未变）
> 复核时间：2026-11-26 22:45（v4.1.6：搜单词新增「最近搜索」，本地存储补 `word_search_hist`；
> MainActivity.java 17612 行，知识库数据未变）
> 复核时间：2026-11-27 02:35（v4.1.7：背单词改按本地日历日跨天，「开始背单词」与到期词在午夜后即刷新；
> MainActivity.java 17636 行，知识库数据未变）
> 复核时间：2026-12-02（v4.2.0：背单词分复习 / 学习两阶段，进度各算各的；中途退出不再被误判成「背完了」；
> 新增 S_WORD_SYNC 云端同步（坚果云）：同步每本词书进度、打卡天数、每天新词数、背到哪了，
> 逐本取更推进的一份；MainActivity.java 18150 行，屏幕数 30）
> 复核时间：2026-12-02（v4.2.1：弹窗确认按钮挪到右边、取消放左边；地理「洋流的分布规律」加世界洋流分布图；
> 化学 8.2 补「等体积酸碱混合的 pH 判断」；MainActivity.java 18156 行，数据 342 分组 / 1573 叶子 / 1915 编号）
> 复核时间：2026-12-02（v4.2.2：看图页「关闭」移到屏幕正上方、底部提示分两行，两者 2 秒无操作自动隐藏；
> MainActivity.java 18196 行，知识库数据未变）
> 复核时间：2026-12-02（v4.2.3：背单词设置新增「背单词提醒」，当天没背时启动弹一次，点「去背单词」直接进；
> MainActivity.java 18224 行，知识库数据未变）
> 整理核对：2026-12-03（全库文档核对，未改代码：屏幕数统一为 30、MainActivity 18224 行、
> 配图 58 张、叶子 1573 / 编号 1915，清掉 v4.0.0 段重复的两行与「四处」旧说法）
> 复核时间：2026-12-06（v4.4.1：背单词长按「开始背单词」开追加轮——混合取词（到期优先 + 新词补满，不碰未到期词）、
> 每天最多 3 轮（含第一轮）、轮内进度本地保存中途退出接着背；只复习/错词本不算轮；MainActivity.java 15128 行）
> 复核时间：2026-12-07（v5.0.0pre1：五类正文页（知识点详情/语文译文/例题/单词弹窗/每日一句）右下角加蓝色「问 AI」按钮——
> 点了带着当前内容进聊天页，问题自己填；聊天页顶部显示「来自《X》」；模板走科目 aiTemplate 或默认模板；MainActivity.java 13967 行）
> 复核时间：2026-12-05（v4.2.12：学习节奏（每天新词/复习上限）也进云同步，换设备自动带过来；拉到新节奏后设置页/主页即时刷新）
> 复核时间：2026-12-05（v4.2.11：背单词「清空背诵记录」现在会同步到云端——每本书记一个清除时间戳，谁清得晚按谁清，清完不会再被云端旧进度盖回来；今日数据变化时主页自动重绘；同步逻辑重整）
> 复核时间：2026-12-05（v4.2.10：背单词今日数据（新词/复习/记住了/今天没记住的词）也云同步；主页今日行改成「新词 10/20 · 复习 10/20」+「记住 15/20（今天新学的）」）
> 复核时间：2026-12-04（v4.2.9：背单词统计新增「记住了」——新词首见就点「认识」且没点过模糊/不认识算记住，之后复习点错移出）
> 复核时间：2026-12-06（v4.3.4pre14：测试页重做——自动检查 17 项分组 + 结果历史（最近 10 次，单独页查看）+ 手动流程 3 项；科目 features 真正生效（Subject 解析 features、英语入口按 features 显示）；MainActivity.java 15131 行）
> 复核时间：2026-12-06（v4.3.4pre8：科目按钮数据驱动——英语「背单词」由科目文件 features 声明，不再写死；语文「每日一句」入口独立到 assets/data/daily.json，不再塞在知识点树里；MainActivity.java 15151 行）
> 复核时间：2026-12-06（v4.3.4pre6：阶段三——更新选版语义化 Semver / 今日队列 ReviewQueue / 学习节奏 Rhythm / 更新选版 UpdatePolicy 拆成纯逻辑模块并配桌面单测；MainActivity.java 15103 行）
> 复核时间：2026-12-05（v4.2.13：同步合并统一走 mergeBook，所有分支先拉云端逐词合并再回写；
> known 一边未学取 OR；会话 ts / 切书复位；MainActivity.java 18537 行，知识库数据未变）
> 复核时间：2026-12-05（v4.3.0：正式版；今日统计/会话收口到 WordDayStats / WordSession，
> MainActivity.java 18473 行、WordCloud.java 959 行；拆分路线见 docs/拆分规划.md）
> 复核时间：2026-12-05（v4.3.1：MainActivity 再拆出 Http / DailySentence / DictDownloader / ApkUpdater 四个模块（功能无变化），
> MainActivity.java 18152 行）
> 复核时间：2026-12-05（v4.3.2pre3：背单词 UI 拆分第一刀——错词本页独立为 WordVocabScreen；
> 第二刀——自动同步/自动推送/会话序列化独立为 WordSyncController；MainActivity.java 17859 行）
> 复核时间：2026-12-05（v4.3.3：正式版；背单词界面拆分完成（主页/学习页/设置页/搜索页/同步页各自独立成文件，
> 功能不变）+ 修测试通道把同号正式版误判为更新；MainActivity.java 15119 行，知识库数据未变）
> 复核时间：2026-12-05（v4.3.3pre3：背单词界面拆分完成——主页/学习页/设置页/搜索页/同步页各自独立成文件，
> 功能不变；MainActivity.java 15119 行）
> 复核时间：2026-12-04（v4.2.8：错词本页面说明文字改成新规则的说法）
> 复核时间：2026-12-04（v4.2.7：背单词加「每天复习」上限（默认 50，可调）、「已掌握」改 21 天、
> 复习排队按到期早/lapse 多、模糊间隔减半；错词本合并成「错词本」（今天段只读 + 反复忘段）；
> MainActivity.java 18446 行，知识库数据未变）
> 复核时间：2026-12-04（v4.2.6：背单词新增「今日回顾」——背完可把当天答错/模糊的词单独再过一遍，
> 不占每日新词配额、不计打卡，主页和完成页都有入口；图片全屏的返回按钮与提示改贴顶/贴底；
> MainActivity.java 18446 行，知识库数据未变）
> 复核时间：2026-12-07（文档债清理：发版入口统一改为 `publish.py`；行数 / 条数 / 目录树按现查更新；未改代码）
> 复核时间：2026-12-10（v5.1.3：物理 13.3 光学修好折射定律里 sinθ 的角标，补「光的频率、波长与速度」「折射中的视深与视高」「激光的特性与应用」三条；
> 13.4 修好氢原子能级 E₁ 的角标；数据 342 分组 / 1576 叶子 / 1918 编号，MainActivity.java 14253 行；`check_data.py` 新增「疑似下标漏写」检查）
> 复核时间：2026-12-13（v5.1.4：修「手表背完单词按钮变灰、手机同账号却还亮着」——`planDone` 与当天轮数 `rounds`
> 并入今日云同步块（同一天取 max/或、跨天作废、旧客户端缺字段不抹），`canonToday` 补 `rounds`/`reviewed` 让同步后主页会重绘；
> 顺带补 `unbind` 与「清空背诵记录」漏清的 `reviewed`/`round` 键；数据未变）
> 复核时间：2026-12-13（v5.1.5：从学习页退出（返回键 / 右滑 / 「‹ 返回」）时推一次并提示同步结果——
> 成功「已同步云端的进度」、失败「同步失败：原因」；8 秒内刚推过只报结果不重复打网络，未绑定坚果云不提示；
> MainActivity.java 14258 行，数据未变）
> 复核时间：2026-12-13（v5.1.6：修「手表第一轮背完按钮变灰、手机同账号却还蓝」——按钮颜色改成只看
> 「今天背完几轮 `rounds` + 有没有一轮正在进行 `active`」，两者都进 today 块同步；`active` 以轮数大的一方为准，
> 背完不会被旧设备的「进行中」粘住；长按开轮后一个词都没背就退出不算开轮；顺带修并发同步把「今日数据变了」
> 标记吃掉、导致主页不刷新；MainActivity.java 14261 行，数据未变）
> 复核时间：2026-12-13（v5.2.0：关于页「分享给同学」的二维码改成打包进 APK 的静态图 `assets/qr_share.png`，
> 去掉 api.qrserver.com 联网生成与 filesDir 缓存，打开即显示、离线可用；隐私政策删掉该第三方服务条目，
> 协议版本 2→3（升级后首次启动重新同意一次）；图片 300×300、约 0.6 KB；数据未变）
> 复核时间：2026-12-16（v5.2.1：关于页「用户协议」「隐私政策」两个按钮合并成一个「用户协议与隐私政策」入口——
> 全文本来就是同一篇、两个按钮点开是同一页（issue #74）；`showLegalTextDialog()` 去掉没用上的参数；数据未变）
> 复核时间：2026-12-16（v5.2.1 补充：修更新包残留——`downloaded_tag` 写成 `"v" + tag`，而 tag 本身带 v，
> 变成 `vv5.2.0`，装完新版后 `update.apk` 永远匹配不上、不删；写入改用 `tagWithV(useTag)`，
> 比较前统一 `stripV` 兼容旧标记。注意磁盘大头不是更新包：助记图缓存上限 20 MB + 发音缓存上限 5 MB、
> 词书 JSON 最大 18.4 MB（专八），更新包固定名最多残留 1 个约 4.2 MB）
> 复核时间：2026-12-16（v5.2.1 补充 2：知识库正文行首的无序列表符号「-」改为「·」——`mdFold` 里加列表转换，
> 原来「- Mg^{2+}」这种和负号分不清；规则要求符号后有空白，`-15℃` 这类负号、`**加粗**` 不受影响）
> 复核时间：2026-12-16（v5.2.1 补充 3：表冠滚动适配——`CrownScroll` 纯逻辑 + `OverScrollScrollView.onGenericMotionEvent`
> + `MainActivity.dispatchGenericMotionEvent` 兜底 + `onKeyDown` 兼容方向键；AI 网页版不拦；日志 `CROWN` 记录事件类型；
> MainActivity.java 14335 行，数据未变）
> 复核时间：2026-12-16（v5.2.1 补充 4：设置 →「表冠调整」新页（表冠开关 / 反方向 / 速度滑条，复用 `toggleRow` 和 `sliderRow`）；
> 表冠滚动改直接 `scrollBy`、默认中档 18% 屏高，修连续转表冠卡顿；方向可反向；MainActivity.java 14429 行，数据未变）
> 复核时间：2026-12-16（v5.2.1 补充 5：表冠滚动改帧驱动平滑（`CrownScroll.frameStep` + `Choreographer`：
> 事件只累加目标位置、每帧走剩余量的 30%，连续事件不打断动画，修「一格一跳」；切页 / 手指按下停动画）；
> 开「震动反馈」时表冠每格轻震一下（复用 `vibrate()` 的 60ms 节流）；`CROWN` 日志限流 300ms 一条；
> MainActivity.java 14507 行，数据未变）
> 复核时间：2026-12-16（v5.2.1 正式版 / build 396：5.2.1 测试线的全部改动转正——协议入口合并、update.apk 清理、
> 列表符号「·」、表冠适配与设置页「表冠调整」、帧驱动平滑滚动 + 表冠震动；测试版已清空；数据未变）
> 复核时间：2026-12-17（v5.2.2pre3：数据目录重构——知识库改成一科一个文件夹
> `assets/data/<s>/subject.json` + `nodes.json`（`order.json` 仍在 data 根）；`build_authored.py` / `gen_cache.py` /
> `check_data.py` / `loadData` 非缓存路径 / `CustomSubjects`（兼容旧 `custom/*.json`）/ `TestScreen` / `build.sh` 同步改；
> 顺带修复 `gen_cache.py` 少写 features / aiTemplate、App 读缓存一直失败退回 JSON 的潜伏 bug；
> 内容逐项一致（342 分组 / 1576 叶子 / 1918 编号）；发版脚本 `publish.py` 也补上了「删除的文件能同步到远端」和
> 中文 / 空格路径的提交（`git status -z` + tree `sha=null`）；MainActivity.java 14610 行）
> 复核时间：2026-12-17（v5.2.2pre4：按要求移除测试版的「录屏演示」（正式版从未包含），删除 `DemoPlayer` 及
> MainActivity / AiChatScreen 里的演示钩子；回到 41 个 java、MainActivity.java 14510 行，数据和功能不变）
> 复核时间：2026-12-18（v5.2.2pre5：LaTeX 准备（P2-A）——内容格式规范补 LaTeX 子集与本期迁移范围；
> `check_data.py` 新增非规范写法统计（当前 Unicode 希腊字母 1119 处、`×÷≤≥≠±∓` 303 处、裸函数名 335 处，先只统计）；
> 渲染器与体检白名单补齐并同步（`\Gamma` `\Xi` `\Upsilon`、长箭头、化学可逆箭头、`\mathbb` / `\ce` 等包装命令、`\binom` 等）；
> 数据未改；MainActivity.java 14510 行）
> 复核时间：2026-12-18（v5.2.2pre6：LaTeX 数据规范化（P2-B）——九科源文件里的 Unicode 希腊字母、
> `×÷≤≥≠±∓`、裸函数名（sin/cos 等）全部迁成 LaTeX 命令（`tools/latex_migrate.py`，可重入），
> 生成数据的非规范写法体检已转严格并归零；`build_authored` 内部先还原成旧写法喂 `latexify` / `fracify`、
> 输出前再迁回命令，显示内容不变；渲染器支持命令后的空组 `{}` 分隔（`\Delta{}x`），
> 顺手修正 2 处旧数据 `\sin` 后直接跟希腊字母被吞掉的问题；342 分组 / 1576 叶子 / 1918 编号；
> MainActivity.java 14516 行）
> 复核时间：2026-12-18（v5.2.2pre7：LaTeX 搜索归一化（P2-C）——新增纯类 `LatexNorm`，
> 全局搜索与节内搜索都先归一化再比较（命令→显示符号、去空白/格式、转小写；搜「θ」命中 `\theta`、
> 搜「×」命中 `\times`、搜「sin」命中 `\sin`，「H2O」也能命中 `H_{2}O`）；只影响匹配不改显示；
> 搜索缓存放进 `Node.searchName()` / `searchBody()` 懒加载，不增加启动开销；
> 新增 LatexNormTest 30 条，脚本测试 20 组 331 项；42 个 java、MainActivity.java 14531 行；数据未改）
> 复核时间：2026-12-18（P3-1/P3-2/P3-3 未发版：公式汇总管线 `tools/formulas.py` + 共用 `latex_spec.py`，
> 数学公式数据 13 组 148 条（`math.py` 的 `FORMULAS` + `FEATURES=["formula"]`，产物 `math/formulas.json`），
> 新增纯类 `FormulaData`（解析 / 按科缓存 / 归一化搜索，134 行）+ FormulaDataTest 28 条；
> 测试 21 组 359 项；43 个 java、MainActivity.java 14531 行）
> 复核时间：2026-12-18（P3-4 未发版：新增纯类 `SubjectEntryPolicy`（features → 顶部入口按钮规格，
> 54 行；wordbook 两个 + formula / equations / ptable 预留）+ SubjectEntryPolicyTest 20 条；
> 测试 22 组 379 项；44 个 java）
> 复核时间：2026-12-18（P3-5 未发版：公式页上线——新屏 `S_FORMULA`（35，`SCREEN_COUNT` 36）+
> `FormulaScreen`（209 行，懒加载 `formulas.json` / 名称公式说明归一化搜索 / 章节分组卡片）+ 科目页
> 顶部入口栏通用化（按 `SubjectEntryPolicy` 出按钮，英语背单词/搜单词不变，数学显示「公式汇总」）；
> 45 个 java、MainActivity.java 14569 行；测试 22 组 379 项）
> 复核时间：2026-12-18（v5.2.2pre8：数学「公式汇总」上线——数学科目页顶部新增入口，按教材章节
> 148 条公式（13 组），公式页可搜名称 / 说明（归一化，支持 θ、× 等符号），LaTeX 渲染分式 / 根号 / 上下标；
> 本批只上线数学，物理 / 化学 / 生物后续再接；45 个 java、MainActivity.java 14569 行；测试 22 组 379 项）
> 复核时间：2026-12-18（v5.2.2pre9：公式页按反馈重做——真机反馈「点入口卡很久」→ 改回 `SvList`
> 分页（不再一次建 148 张卡片）；「不想一直翻」→ 先列 13 个章节（章名后带条数），点章节进该章公式，
> 章内不保留搜索框、返回回章节列表、右滑同样本页内换层；字号放大（公式 `fsSp()`、名称 +1、说明不再小到
> 看不见）；`SvList` 行的缓存 key 含 query、清搜索框时屏蔽 watcher 防重复 bind；方案同步改写 §5；
> 45 个 java、MainActivity.java 14583 行；测试 22 组 379 项）
> 复核时间：2026-12-19（v5.2.2pre10：修复下角标被裁掉——`applyMarkup` 对含上下标的段落加
> `ScriptLinePad`（`LineHeightSpan`，行高按字号扩 30%：下标扩 descent、上标扩 ascent），
> 公式卡片和知识点正文里 `S_{1}` 这类下标不再只显示上半截；卡片高度跟着变大、公式字号不变；
> MainActivity.java 约 14610 行；测试 22 组 379 项）
> 复核时间：2026-12-19（v5.2.2pre11：章内公式进页面不再先空后跳——`FormulaScreen.rebuildRows` 先置
> `SvList.syncFirstRender = true` 再 `bind`，首屏行同步铺好才定位；`syncFirstRender` 改包内可见；
> MainActivity.java 约 14617 行；测试 22 组 379 项）
> 复核时间：2026-12-19（v5.2.2pre12：② 公式页右滑返回补预览 + 定位——`previewTarget` 章内返回 -1，
> `preparePrev` 走同页换层（拍快照 + 先 `backToChapters` 渲染上一级），`resetSwipe` 没滑够回滚章内并恢复位置；
> 返回章节列表时命中 `SvList` 缓存 → `restore()` 回原位置（不再回顶）；
> ① 源文件按科拆目录：`tools/subjects/<科>/__init__.py`（NAME/FEATURES）+ `tree.py`（TREE）+
> `formulas.py`（FORMULAS），`build_authored` / `formulas` / `check_notes` / `apply_review` /
> `latex_migrate` / `build.sh` 同步支持（回退旧单文件）；
> MainActivity.java 14663 行；测试 22 组 379 项）
> 复核时间：2026-12-19（v5.2.2pre13：物理公式汇总上线——`physics/formulas.py` 13 组 / 138 条
> （直线运动、相互作用、牛顿运动定律、曲线运动与万有引力、机械能、动量、电场、恒定电流、磁场、
> 电磁感应、交变电流、热学、振动波光与原子），`FEATURES=["formula"]`；数学 13 组 148 条 + 物理 13 组 138 条
> 共 26 组 286 条；README 里旧的 `tools/subjects/*.py` 路径改成新目录写法；MainActivity.java 14663 行）
> 复核时间：2026-12-19（v5.2.2pre14：化学公式汇总上线——`chem/formulas.py` 11 组 / 129 条（按化学知识点树
> 11 章：物质的量、化学物质及其变化、金属及其化合物、非金属及其化合物、物质结构与元素周期律、
> 化学反应与能量、化学反应速率与平衡、水溶液中的离子平衡、有机化合物、化学实验、物质结构与性质（选考）），
> `FEATURES=["formula"]`；只收计算公式，化学方程式留给 P4；公式共 37 组 415 条
> （数学 13/148 + 物理 13/138 + 化学 11/129）；MainActivity.java 14663 行，未改 Java）
> 复核时间：2026-12-19（v5.2.2pre15：生物公式汇总上线——`bio/formulas.py` 8 组 / 95 条（按生物知识点树
> 8 章：细胞的分子组成、细胞的结构、细胞的代谢、细胞的生命历程、遗传的分子基础、遗传规律与变异、
> 生物进化与稳态、生态系统与实验），`FEATURES=["formula"]`；公式共 45 组 510 条
> （数学 13/148 + 物理 13/138 + 化学 11/129 + 生物 8/95）；MainActivity.java 14663 行，未改 Java）
> 复核时间：2026-12-19（v5.3.0 正式版 / build 412：5.2.2 测试线的全部改动转正——数据目录重构、
> LaTeX 规范化与搜索归一化、数学 / 物理 / 化学 / 生物四科公式汇总（45 组 510 条）；测试版已清空；
> 公式共 45 组 510 条，MainActivity.java 14663 行）
> 复核时间：2026-12-19（v5.3.1pre1：化学方程式汇总上线（P4）——`chem/equations.py` 14 组 / 187 条
> （钠、铝、铁、铜、氯、硫、氮、硅及其化合物、化学反应与能量、电化学、烃、烃的衍生物、
> 生物大分子与合成高分子、化学实验），化学科目页顶部新增「化学方程式」入口；新增 `tools/equations.py`
> 校验并写 `data/chem/equations.json`；纯类 `ChemEqData`（142 行）+ `ChemEqScreen`（324 行）；
> MainActivity.java 14743 行、47 个 java；测试 23 组 406 项）
> 复核时间：2026-12-19（v5.3.1pre2：化学元素周期表上线（P5）——`chem/ptable.py` 118 种元素
> （z/sym/zh/mass/group/period/category/config/valences），化学科目页顶部新增「元素周期表」入口；
> 18 列 × 7 周期 + 镧系 / 锕系两行的自绘网格（`PtableScreen` 578 行），点元素弹详情；
> 顶部 ⅠA…0 族号 + 左侧 1–7 周期号、空白格极淡底加小点、右下角类别图例；
> 表冠方向默认取反（真机轴值与视觉相反），设置里「反方向」可用于改回；
> 化学方程式：无机用「带条件等号」`\xequal{条件}`、有机用箭头、可逆用 ⇌；
> 公式页 / 方程式页卡片右下角都有「问 AI」（复用 `addAiRow`）；方程式只在运算符处断行；
> 电子排布用教材简化式（`[Ar] 3d^{6} 4s^{2}`）；表格自己接管触摸，斜着 / 横着 / 竖着都能拖，原地轻点才弹详情；
> 只用触摸、表冠不接管，周期表页关掉右滑返回；`tools/ptable.py` 校验并写 `data/chem/ptable.json`；
> 纯类 `PtableData`（158 行）；MainActivity.java 14777 行、49 个 java；测试 24 组 427 项）
> 复核时间：2026-12-20（v5.4.0 正式版 / build 436：5.3.1 测试线的全部改动转正——化学方程式汇总
> （14 组 187 条，无机用带条件等号、有机用箭头、可逆用 ⇌，等号上方画反应条件并且随条件自适应变宽）、
> 元素周期表（118 种元素，全屏自绘网格 + 族号/周期号 + 空白格小点 + 类别图例 + 浮现返回键 + 圆屏安全区）、
> 公式断行规范化（FormulaWrap 纯类：公式汇总 / 方程式 / 问 AI 回复 / 知识点正文都不再拆化学式与数字单位）、
> 表冠默认方向改正、看图页补圆屏左右安全区；测试版已清空；MainActivity.java 14960 行、
> 50 个 java、测试 25 组 447 项）
> 复核时间：2026-12-20（v5.5.0pre1：点 Star 解锁功能——新增纯类 `StarGate`（三态判定 / 作者豁免 / 每日提醒），
> `Http.isStarred`（204=已点、404=没点）与 `Http.setStar`（PUT / DELETE，空 body 防 411）；
> 七个入口加门禁（问 AI 的 API 模式、背单词、公式汇总、化学方程式、元素周期表、语文译文、例题），
> 判定只读本地 prefs 的 `gh_starred`，解锁后离线可用；`showStarDialog` 复用 confirmAction 的视觉骨架 +
> 滚动容器；启动时每天首次打开主动弹一次，功能入口被拦时**每次点击都弹完整弹窗**（用户 2026-12-20
> 改：只弹 toast 像「点了没反应」）；GitHub 用法改用 `starGate(feature, onPass)`；
> 协议版本 3→4（`legal.txt` 补 GitHub 登录令牌与「一键 Star」条款、第三方服务补 Star），升级后重新同意一次；
> MainActivity.java 15283 行、51 个 java、测试 26 组 489 项）
> 复核时间：2026-12-20（v5.5.0pre2：修「每天新词」误判——全新下载词书、没进过背单词页时点
> 「每天新词」会提示「这本书已经背完了」。根因三处叠加：`WordProgress.stats(null,0)` 的未学数也是 0、
> 设置页直接拿 `wordStats()[2] <= 0` 当结论、设置页从不调 `ensureWordIndex()` 而该函数只看
> `wordIdxReady` 不看内存里是哪本书。修法：新增 `wIdxBookId` 让就绪判断带书名（切书兜底）、
> `dropWordIndex()` 统一丢弃内存索引与进度（下载完成 / 切书两处 / 删书 / 清空记录）、
> 判定条件收进纯函数 `WordProgress.statsUsable()`（可单测）、`askDailyNew` 先 `ensureWordStats()`
> 且拿不到时提示「词书还没准备好」而不是「已经背完了」；顺带修 `reloadCurBookProgress` 在
> 未加载时静默丢掉云端进度；MainActivity.java 15335 行、51 个 java、测试 26 组 497 项）
> 复核时间：2026-12-20（v5.5.0pre3：修 GitHub 登录报「unexpected end of stream」——连接被中途关闭时
> 只试一次就失败，且 `netErr()` 关键词表没有 stream/reset/closed，英文原文连同 `Address@xxxx` 内部
> 对象名直接弹给用户。修法：新增 `Http.postOAuth`（只走直连、网络层异常重试 2 次、业务错误不重试，
> OAuth 端点绝不能过镜像）与 `Http.isNetworkError`（纯函数可单测）；`netErr()` 补中断类关键词并兜底拦
> okhttp / address@；`startDeviceLogin` 拆出 `doStartDeviceLogin`，直连探测不通时先弹确认框说明
> 「登录必须直连，先换网络或开代理」；`pollDeviceToken` 换 token 也走 postOAuth；
> Http 纳入测试编译；MainActivity.java 15362 行、51 个 java、测试 27 组 517 项）
> 这两个时间只用来**辅助**判断本文档是否可能过时；内容是否仍成立、某段是否适用于眼前问题，请以当前代码与实际运行为准，自己判断。

面向手表（腕上穿戴设备）的高中九科知识点汇总 App。内置语文、数学、英语、物理、化学、生物、政治、历史、地理九门科目的知识清单与配图，支持行内数学公式排版（分数、根号、上下角标、向量可嵌套）与人工标注的重点高亮，并具备基于 GitHub Release 的 APK 覆盖更新。

v4.1.0 起英语科目里多了「背单词」：词书按需下载（81 本、15.3 万词条），先复习到期词、再学新词，三档评分 + 间隔复习、错词本、打卡、发音与助记图；进度和「背到第几轮、第几个」可同步，换设备接着背；「搜单词」有网查有道（中英文都行），没网就在所有已下载词书里按前缀（英文）或释义（中文）搜。

---

## 科目按钮与每日一句入口（v4.3.4pre10）

- 科目页的入口按钮由科目文件 `features` 声明：`wordbook` = 背单词/搜单词（英语 `tools/subjects/english/__init__.py` 里 `FEATURES = ["wordbook"]`，构建时写进 `subject.features`），页面只读声明，不再写死科目 id。
- 每日一句入口是**语文知识点树里的原位节点**：`CH-04-03-03`（每日一句）下 `261105-CH-04-03-03-001/002`，
  节点带 `action:"daily"` + `daily:"phil"/"poem"` 声明，渲染到「4.3 古诗文背诵」那一级页面时在原位置显示；
  源文件只写 `daily`，`action:"daily"` 由 `build_authored.py` 补（重建时不会丢）；
  不再单独放 `daily.json`，入口不占新编号、不进搜索和收藏，点按钮进每日一句界面。
- `action` 字段是通用声明：哪个层级的哪个位置是特殊按钮，由节点在树里的位置决定（当前支持 `daily`，后续扩展 `wordbook` 等）。

## 目录结构

```
WSHZKnowledge/
├── app/                              Android 工程
│   ├── src/main/
│   │   ├── java/com/lizard/hsknowledge/
│   │   │   ├── MainActivity.java        UI + 数学排版引擎 + 更新 + 反馈（14253 行）
│   │   │   ├── Http.java                一次性 HTTP 请求/下载小文件（157 行）
│   │   │   ├── DailySentence.java       每日一句取句（44 行）
│   │   │   ├── DictDownloader.java      词书下载/解压/建索引（148 行）
│   │   │   ├── ApkUpdater.java          APK 下载：直连 + 镜像，进度/取消（135 行）
│   │   │   ├── WordCloud.java           背单词云同步：坚果云 WebDAV（936 行）
│   │   │   ├── Semver.java              版本号解析与比较（纯 Java，桌面可单测）
│   │   │   ├── ReviewQueue.java         今日队列：到期/新词/上限/排序（纯 Java，桌面可单测）
│   │   │   ├── Rhythm.java              学习节奏：每天新词/复习上限 + 云端同步字段
│   │   │   ├── UpdatePolicy.java        更新选版：正式/测试通道取哪个 tag（纯 Java）
│   │   │   ├── WordProgress.java        背单词 .prog 进度格式读写与统计（274 行）
│   │   │   ├── WordDayStats.java        背单词今日统计：计数器/清单/云端 today 协议（450 行）
│   │   │   ├── WordSession.java         背单词会话判定：进行中/过期/模式（34 行）
│   │   │   ├── WordVocabScreen.java     背单词错词本页：今天不认识的 + 反复错的词两段（217 行）
│   │   │   ├── WordDoneScreen.java      背单词「今天背了的词」页：今天新学的 + 今天复习的两段（164 行）
│   │   │   ├── WordSyncController.java  自动同步/自动推送/会话 JSON（216 行）
│   │   │   ├── WordSettingsScreen.java  背单词设置页：节奏/发音/词书管理（609 行）
│   │   │   ├── WordSyncScreen.java      背单词云同步页：账号绑定/手动+自动同步（321 行）
│   │   │   ├── WordHomeScreen.java      背单词主页：今日任务/打卡/入口（374 行）
│   │   │   ├── WordStudyScreen.java     背单词学习页：卡片/四选一/评分/轮状态（778 行）
│   │   │   ├── WordSearchScreen.java    搜单词页：离线多书 + 在线有道（951 行）
│   │   │   ├── AiChatScreen.java        问 AI 聊天页：消息/流式/历史/引用（1285 行）
│   │   │   ├── AiScene.java             问 AI 场景模板与引用变量（81 行）
│   │   │   ├── TestScreen.java          测试版快速测试页：分组检查 + 历史 + 手动流程（402 行）
│   │   │   ├── TestHistory.java         测试结果历史（内存，最近 10 次，41 行）
│   │   │   ├── CustomSubjects.java      自定义科目目录扫描与解析（62 行）
│   │   │   ├── ContentValidator.java    导入文件格式校验（67 行）
│   │   │   ├── DevToolsScreen.java      开发者工具（导出诊断包等，199 行，仅测试版）
│   │   │   ├── SyncPolicy.java          同步清单的纯构造（49 行）
│   │   │   ├── DictFiles.java           词书路径与 .prog 读写（37 行）
│   │   │   ├── OverScrollScrollView.java 圆屏内容过滚滚动容器（列表与正文共用，方屏过滚为 0）
│   │   │   ├── ApkFileProvider.java     APK 覆盖安装用的 ContentProvider
│   │   │   ├── EquationParser.java      行内公式/上下标的纯解析（171 行）
│   │   │   ├── LatexNorm.java           搜索用 LaTeX 归一化（P2-C：命令→符号、去格式、转小写；104 行）
│   │   │   ├── FormulaWrap.java          公式断行规范化（原子/混排两种模式；167 行）
│   │   │   ├── FormulaData.java         公式汇总纯逻辑（P3-3：解析 / 按科缓存 / 归一化搜索；134 行）
│   │   │   ├── SubjectEntryPolicy.java  科目页入口策略（P3-4：features → 按钮规格；54 行）
│   │   │   ├── FormulaScreen.java       公式汇总页（P3-5：SvList 分页 + 章节列表 / 章内公式两层；315 行）
│   │   │   ├── ChemEqData.java          化学方程式纯逻辑（P4：解析 / 按科缓存 / 归一化搜索；142 行）
│   │   │   ├── ChemEqScreen.java        化学方程式页（P4：SvList 分页 + 分组列表 / 组内方程式两层；324 行）
│   │   │   ├── PtableData.java          元素周期表纯逻辑（P5：解析 / 按 z 排序 / 搜索 / 网格行列；158 行）
│   │   │   └── PtableScreen.java        元素周期表页（P5：全屏自绘网格 + 族/周期号 + 空白格 + 浮现返回键 + 图例；578 行）
│   │   ├── assets/
│   │   │   ├── data/                    九科知识库：order.json + <科目>/subject.json + nodes.json（构建时生成，勿手改；
│   │   │   │                            有公式的科目还多一个 formulas.json；化学还有 equations.json、ptable.json）
│   │   │   ├── kb_cache.bin             九科知识库的预编译缓存（gen_cache.py 生成，启动优先读它）
│   │   │   ├── dict_books.json          81 本词书的清单（id / 名称 / 词数 / 大小 / 文件名）
│   │   │   ├── word_pics.txt            助记图索引（词头 → 图床相对路径，1162 条）
│   │   │   ├── changelog.json           更新日志（App 内更新日志页 + Release 正文都取它）
│   │   │   └── img/                     配图 PNG（56 张由 tools/legacy/img_gen 生成，少量原图直接放入，
│   │   │                                清单见 tools/legacy/README.md；不要直接改 png 像素）
│   │   ├── res/                         资源（图标、样式、字符串）
│   │   └── AndroidManifest.xml          版本号、权限、Provider 声明
│
├── tools/                             日常在用的脚本与数据源（这里的东西每次构建/都可能用到）
│   ├── subjects/                       九科源文件（唯一需要手改内容的地方）
│   │   ├── <科目>/                    每科一个目录：__init__.py（NAME / FEATURES）
│   │   │   ├── tree.py               知识点树 TREE（递归节点）
│   │   │   ├── formulas.py           公式汇总 FORMULAS（有公式的科目才有：数学 / 物理 / 化学 / 生物）
│   │   │   └── equations.py          化学方程式 EQUATIONS（目前只有化学）
│   │   │   └── ptable.py             元素周期表 PTABLE（目前只有化学）
│   │   ├── chinese/ math/ english/ physics/ chem/ bio/ politics/ history/ geography/
│   │   └── （语文的必背 60 篇、作文素材已整块内联在 chinese/tree.py；旧的 ext_*.py 归档在 tools/legacy/）
│   ├── build_authored.py               构建数据：递归 TREE → assets/data/<s>/subject.json + nodes.json + order.json（含去重、分数化、定稿、编号 v3）
│   ├── latex_migrate.py                把源文件里的 Unicode 数学写法迁成 LaTeX 命令（P2-B；build_authored 也导入其 normalize/migrate）
│   ├── formulas.py                     公式汇总（P3）：读各科 FORMULAS、校验、输出 data/<s>/formulas.json（build_authored 调用）
│   ├── equations.py                    化学方程式（P4）：读各科 EQUATIONS、校验、输出 data/<s>/equations.json（build_authored 调用）
│   ├── ptable.py                       元素周期表（P5）：读 PTABLE、校验、输出 data/chem/ptable.json（build_authored 调用）
│   ├── latex_spec.py                   LaTeX 白名单与文本体检（P3 抽出，check_data.py / formulas.py 共用）
│   ├── gen_cache.py                    把 assets/data/<s>/subject.json + nodes.json 预编译成 assets/kb_cache.bin（每次构建必跑）
│   ├── gen_books.py                    由词书清单生成 assets/dict_books.json（书名 / 词数 / 大小）
│   ├── merge_books.py                  合并 / 重命名词书 zip，统一成 `<id>.zip`
│   ├── gen_pics.py                     由助记图源数据生成 assets/word_pics.txt（词头 → 相对路径）
│   ├── check_data.py                   数据体检：编号/标题/正文/加粗/LaTeX/附加块/公式（只读，构建后跑一次）
│   ├── check_notes.py                  注释体检：「译文」块里 ①②③ 的编号体系、词条落点、先后顺序（只读）
│   ├── bei60_more_q.py                 必背 60 篇的手录例题题库（题干 / 答案 / 出处），纯数据
│   ├── apply_more_q.py                 把上面那份题库追加进 chinese.py 的「例题」块，答案逐空回查正文
│   ├── sample_review.py                抽查抽样：分层抽 100 条（排除不该改写的），记录写 local/抽取记录.json、原文导到 build/_review/
│   ├── apply_review.py                 抽查改写落盘：按「科目+标题」替换 body，并把该条编号日期改成当天
│   ├── drop_nodes.py                   按标题删除源文件里的条目（人工判定重复后清理用）
│   ├── migrate_ex_to_extra.py          一次性迁移：源文件旧 "ex" 写法 → 新 "extra" 块（只搬字符串，不改内容）
│   ├── gen_thanks.py                   生成感谢名单的静态备份 cloud/thanks.json（发版后需手动跑）
│   ├── img_map.py                      配图绑定表：科目 + 分组名关键词 + 标题关键词 → 图片文件名
│   ├── ids.json                        节点编号台账 v3（构建时读写，必须随仓库保留）
│   └── legacy/                         老工具归档：现在流程不跑、特殊需求才翻出来（见下方说明）
│       ├── README.md                   每个归档脚本是什么、什么时候会用、怎么跑
│       ├── img_gen/                    配图生成（common.py + 每张图一个脚本 + gen_all.py）
│       ├── make_icon.py                生成应用图标（表盘 + Emoji 书本，输出 5 个 dpi）
│       ├── emoji_src/open_book.png     图标用的书本 Emoji 源图（Fluent Emoji, MIT）
│       ├── hl_kit.py                   批量标重点辅助（export 缺标条目 / apply 回写）
│       ├── ext_bipei60.py / ext_zuowen.py  语文扩展数据的旧稿（正文已并入 chinese.py，改这里不进 App）
│       └── apply_trans.py              必背 60 篇译文的旧落盘脚本（写向上面那份旧稿，已封存）
│
├── cloud/
│   ├── beta.json                       测试通道的版本号（publish.py 发预发布时写入，走 raw 镜像）
│   ├── version.json                    更新兜底用的版本号（App 拉不到 GitHub API 时读它）
│   ├── update.json                     云端更新包（构建时生成，App 侧兜底数据）
│   └── thanks.json                     感谢名单的静态备份（API 全不通时 App 读它）
├── dict/                              81 本词书 zip（`<id>.zip`，App 里按需下载）+ books.json 原始清单
├── docs/
│   ├── 交接文档.md                      早期交接（历史快照，不再更新，勿当现行说明）
│   └── word-memorize-plan.html         背单词功能方案（设计阶段文档；实现细节以代码与本文为准）
├── local/                             本地私密文件（凭据、keystore、备忘），已被 .gitignore 排除
├── scripts/build.sh                   无 Gradle 构建脚本（aapt2 + javac + d8 + apksigner）
├── scripts/publish.py                 统一发布入口：算版本号 + 写 manifest/changelog + 构建 + badging 核对 + Git Data API 提交 +
│                                      tag/Release/上传 + 写 cloud 清单 + 删旧预发布 + 远端核对
│                                      （`--pre` 测试版 / `--stable` 正式版 / `--dry-run` 只算号）
│                                      （curl 走 `--noproxy '*'` + `--resolve` 钉真实 IP 直连，绕过本机 hosts 劫持/坏代理）
├── scripts/release.py                 旧发布脚本，保留作参考（发版已统一走 publish.py）
├── 编号规则.md                         递归节点编号规则（日期段在最前 + 日期继承流程）
├── .gitignore                          排除签名密钥、产物、缓存、归档
└── README.md                           本文件
```

未入库的本地目录（已 gitignore，按需清理）：

- `build/`：**纯构建产物**（obj / dex / 中间 apk / 日志），每次构建重建，可以随时整个删掉。
  脚本一律不放这里——历史上 `build/check_data.py`、`build/patch_*.py` 二十多个一次性补丁脚本混在这里，
  清一次 build 就全丢，且多数早已失效，v2.9.3 已把仍在用的搬到 `tools/`、一次性工具归档到 `tools/legacy/`。
- `local/`：发布凭据、签名 keystore、本地备忘（含 `local/backup/` 的笔记旧备份），不进仓库。

---

## 数据流（一条链路）

```
tools/subjects/<科>/tree.py  （九科递归节点树，人工维护，只写内容不写编号；每科一个目录）
  └ 语文的特殊板块也在 chinese/tree.py 里：2.4 必背 60 篇（正文 + 译文 + 例题）、
    4.3 作文素材（人物 60 / 语段 60 / 每日一句）。v3.12.0 起不再外挂 ext_*.py
        │  build_authored.py（唯一格式；源文件里不写 id / 日期 / star）
        ▼
app/src/main/assets/data/<s>/subject.json + nodes.json  （每科一个文件夹：描述 + nodes 递归树，构建时生成）
        │  打包进 APK
        ▼
App 启动时在子线程用 parseSubject 递归解析，主线程先显示开屏；主界面用「导航栈 + 通用列表页」渲染
```

词书是另一条链路（v4.1.0）：

```
仓库 dict/<id>.zip ──App 里按需下载──▶ filesDir/dict/<id>.json（JSON Lines）
                                        ├ <id>.idx   （词头 + 行偏移，下载时建一次）
                                        └ <id>.prog  （每词 8 字节进度）
                                             ▼
                                    背单词（S_WORD_STUDY）/ 搜单词（S_WORD_SEARCH）
                                    云端同步（S_WORD_SYNC）──▶ WordCloud：进度 + 背到哪了
```

改完 `subjects/*.py` 或 `build_authored.py`，跑 `python tools/check_data.py` 做一次体检：
查编号重复 / 标题重复 / 空正文 / 加粗与花括号配对 / 未被排版引擎支持的 LaTeX 命令 /
`\frac` 参数完整性 / 上下标写法（含「希腊字母后直接跟数字」这种漏写 `_{}` 的角标），
并核对编号里的科目码与日期。
只改了「译文」块时，再跑一次 `python tools/check_notes.py`：查 ①②③ 的编号体系
（组内从 ① 起还是整篇连排，不许混用）、词条在不在对应原文句里、词条先后顺序与编号是否一致。
`build_authored.py` 分数化（`fracify`）时分子分母的边界扫描对 `()`、`[]`、`{}` 三种括号都要做
深度保护，否则带下标的分式会被拆坏（历史坑，见《工作技巧》踩坑 23）。
`check_data.py` 的「非规范 LaTeX 写法」自 P2-B 起是严格检查：源文件不写 Unicode 希腊字母、
`×÷≤≥≠±∓` 或裸函数名（sin/cos/...）；仓库里已有内容可用 `python tools/latex_migrate.py --apply` 批量迁移（幂等）。
源文件是 Python 字符串，命令要写成转义 `\\alpha`；命令后紧跟字母或汉字时加空组隔开（`\\Delta{}x`），
渲染器只吞命令后的空组 `{}`（`R_{}总` 这类上下标空组仍保留）。
公式汇总的源在 `tools/subjects/<s>/formulas.py` 的 `FORMULAS`；`build_authored.py` 调
`tools/formulas.py` 校验并写 `data/<s>/formulas.json`，`check_data.py` 复用同一套校验；
独立检查可跑 `python tools/formulas.py --check`。化学的公式汇总只收计算公式（物质的量、浓度、pH、
平衡常数、电化学、热化学等），化学方程式是 P4 的独立数据（`chem/equations.py` 的 `EQUATIONS` →
`tools/equations.py` → `data/chem/equations.json`，独立检查 `python tools/equations.py --check`；
`eq` 字段不用 `\ce`，条件 / 现象都写在 `note` 里）。
元素周期表的源在 `tools/subjects/chem/ptable.py` 的 `PTABLE`（118 条）；`build_authored.py` 调
`tools/ptable.py` 校验并写 `data/chem/ptable.json`，独立检查 `python tools/ptable.py --check`；
页面是自绘网格，只用触摸，表冠在周期表页不接管滚动。
`build_authored.py` 的 `to_node` / `to_extra_block` 会先用 `latex_migrate.normalize_text` 还原成旧写法，
让 `latexify` / `fracify` / 去重 / 编号走原来的逻辑，`assign_ids` 之后再迁回命令输出。
搜索已接入 `LatexNorm` 归一化（P2-C）：全局搜索与列表内搜索都先把查询和文本归一化
（命令→显示符号、去掉空白/格式符、转小写），搜「θ」能命中 `\theta`、搜「H2O」能命中 `H_{2}O`。

配图走另一条独立的链：

```
tools/legacy/img_gen/  （common.py + 每张图一个 <图片名>.py + gen_all.py）
        │  直接运行某个脚本 / 或 gen_all.py
        ▼
app/src/main/assets/img/*.png  （58 张 = 56 张脚本生成 + 2 张用户原图）
        │  打包进 APK
        ▼
知识点详情页展示，双击可全屏缩放
```

那 2 张原图（化学_5.2_周期表、地理_4.4_洋流分布）没有生成脚本，直接放文件；
仍需在 `tools/img_map.py` 绑定到具体知识点，否则不会出现在页面上。

重点高亮链（已内联，不再有单独文件）：

```
tools/subjects/*.py 正文里的 **片段**
        │  build_authored.py 原样带过
        ▼
App 渲染为琥珀金加粗（applyMarkup 处理 **）
```

附加内容链（例题、译文共用一套结构，挂在叶子节点上，不算下级层级）：

```
tools/subjects/*.py 的叶子节点带 "extra" 字段（放在 body 同级）：
  "extra": [{
      "name": "例题", "unit": "道", "mark": "例",     ← 按钮名 / 计数单位 / 列表短标记
      "items": [                                     ← unit 留空 → 按钮只写 name
          {"lines": [                                ← mark 留空 → 列表不跟短标记
              {"tag": "题干",       "text": 题干, "tone": "head"},
              {"tag": "答案与解析", "text": 解析, "tone": "body"}]}
      ]}]
        │  build_authored.py 的 to_extra_block 逐行过 latexify，文案一个字不改
        ▼
assets/data/<s>/nodes.json 的叶子带 "extra" 数组
        │  App parseNode 解析进 Node.extras
        ▼
列表行标题后带「（mark）」短标记（例/译，来自数据；mark 为空就没有）；
详情页底部按块数生成按钮（有 unit 是「name · 组数 unit」，unit 空就只写 name）；
点进通用附加内容页：一组一张卡，卡内每行 = 数据给的 tag + 文本，按 tone 决定字号与颜色。
```

**这套结构的关键是「界面不认识内容」**：UI 里没有「例题」「译文」「答案与解析」任何一个字，
它只知道「块 → 若干组 → 每组若干行，每行有 tag / text / tone」。所以：

- 加一类新内容（比如「赏析」「背景」），只写数据，界面一行不用改；
- 改按钮名、改标签文案、改分组单位，只改数据，不用发版逻辑；
- tone 只有三种语义：`head`（主体，大号加粗）、`body`（正文，小一号）、`note`（注释，更小更暗）。
  具体字号颜色在 `toneTextSize()` / `toneTextColor()` / `toneChipColor()` 一处定义。

**必背 60 篇的译文和例题**用的是同一套结构、但**分成两个块、两个按钮**：
「译文 · N 句」（`mark` 译）在前，「例题 · N 道」（`mark` 例）在后。
（v3.12.0 曾把两者并成一块「例题和译文」省一次点击，v3.12.1 按用户要求又拆开——
做题和查译文是两件事，合并后一组是「一句原文」还是「一道题」也说不清，数字没法写。）

- 译文组三行：`原文` / `译文` / `注释`。
- 例题组两行：`题干` / `答案与解析`，题干统一以「补写出下列句子中的空缺部分。」开头，空格用全角 `＿＿`。
- 例题的答案有一道机械校验：每一空必须逐字出现在该篇 `body` 里（`tools/apply_more_q.py`），
  对不上就报错跳过。手录题库见 `tools/bei60_more_q.py`，结构是 `{篇名: [(题干, '答案1；答案2', 出处)]}`，
  题干空数与答案段数不等也会被拦下。
- `unit` 留空时按钮只写块名（当前没有这种块，留着是防止漏写 `unit` 时按钮出现「· 12 」这种空数字）。

注释的带圈编号（①②③）**按组内从 ① 起**顺排，顺序必须与词条在原文中出现的先后一致；
原文行和 `body` 里都**不放角标**，圆圈只出现在注释行里。

例题内容四条硬规矩：
- 题目必须是**真实高考真题或地区模拟题**，不自己编造；答案与解析由助手生成，但要尽量正确。
- 来源标注格式统一：真题「（某年 高考·某卷）」、模拟题「（某年 模拟·某地区某模拟）」，不写网站。
- 选择题必须带选项、答案、解析三样，缺一不可。
- **需要配图的例题，图片不许自己生成**：用原题的图，或直接截取整张原题的图。

编号链（构建时生成并持久化）：

```
tools/subjects/*.py  →  build_authored.py 的 assign_ids()  →  tools/ids.json（编号台账 v3）
                                                            →  写进 assets/data 的每个节点 id
```

规则见《编号规则.md》。要点：分组 `<科目码>-<各级序号>`；叶子 `<日期>-<父分组编号>-<本级序号>`，
**日期段在最前**。编号只做稳定标识，UI 判断层级只看 `children`、绝不靠编号段数。
序号一经分配永不重排，`tools/ids.json` 必须随仓库保留。
大版本重排时 `assign_ids()` 会从旧 `items` 继承原日期，否则「今日新增」会列出全部条目。

感谢名单链（唯一需要联网的内容）：

```
GitHub issues（带「已修复 / 已处理」标签）
        │  App 拉取 → 按提交人聚合 → 关于页「感谢名单」
        ▲
        └── 兜底：cloud/thanks.json（tools/gen_thanks.py 生成，发版后手动跑一次，
                                     推到 main 之后 raw 才读得到，发版必须推代码）
```
取数顺序见「启动时的通道探测」与「感谢名单的取数兜底」两节。

---

## 开发工作流

### 1. 修改知识点内容

只改 `tools/subjects/<科>/tree.py`，它是 `TREE = [ Node ... ]` 的**递归节点树**：

```python
TREE = [
    {"name": "第一板块 现代文阅读", "children": [
        {"name": "1.1 论述类文本阅读", "children": [
            {"name": "论证思路与结构分析", "body": "…"},
        ]},
    ]},
]
```

- 有 `children` = 分组节点，否则 = 叶子知识点；**层级随便套几层**，UI 自动识别，不用改代码。
- 源文件只写内容：`id` / `d` / `star` / 日期都由 `build_authored.py` 生成，**不要手写编号**。
- 公式按 LaTeX 子集写（`\frac`、`\sqrt`、`\alpha`、`\sin` 等）；源文件是 Python 字符串，命令要写 `\\`；
  命令后紧跟字母或汉字用空组隔开（`\\Delta{}x`）。不要写 Unicode 希腊字母、`×÷≤≥≠±∓` 或裸函数名（sin/cos/...）。
- 想加一整块新内容：往 `TREE` 里加一个分组节点即可；想再分一层，给它套一层 `children`。
- 改完跑 `python tools/build_authored.py` 重新生成 `assets/data/<s>/subject.json + nodes.json`，再构建 APK。


### 2. 修改 / 新增配图

配图代码在 `tools/legacy/img_gen/`：每张图一个 `<图片名>.py`，共享绘制能力在 `common.py`。
要改某张图，只编辑对应的那个脚本，单独运行即可只重新生成它：

```bash
cd tools/legacy/img_gen && python m_quad.py  # 只重新生成「数学_3.1_二次函数.png」
python gen_all.py                           # 需要全部重生成时跑这个
```

脚本会把 PNG 直接写到 `app/src/main/assets/img/` 下的对应文件名，跑一次构建就打包进去了。

**新增一张「原图」**（照片、表格截图这类脚本画不出来的）：把 png 直接放进 `app/src/main/assets/img/`，
在 `tools/img_map.py` 加一行绑定（科目 / 分组关键词 / 标题关键词 / 图片名），
再到 `tools/legacy/README.md` 的配图清单里登记这是原图。三步缺一不可——
不绑定就不会出现在页面上，不登记下次没人知道它不是脚本产物。

### 3. 修改 App 代码（UI / 排版引擎 / 更新逻辑）

改 `app/src/main/java/.../MainActivity.java`，然后重新构建。
动手前先看上面的《App 端实现地图》：屏幕表、SvList 分页、导航栈、存储键、每日一句流程都在那里，
照着改就行，不用先通读代码。新增一屏要同步改**至少五处**——常量 / 根布局创建 / 两个 `View[]` 数组 /
两个 switch / `backTarget` 与 `scrollOf`，完整清单见「加一屏的完整步骤」；
**漏一处编译不报错，运行期才炸**（v4.1.9 云端同步页就漏了数组，点进去直接闪退）。

### 4. 修改重点高亮

重点高亮不再单独维护，直接在 `tools/subjects/*.py` 的正文里用 `**要标亮的原文片段**` 包起来即可，App 会渲染成琥珀金加粗。构建时如果 `**` 不成对会报异常。

**标亮密度要克制**：每条正文只标 1~3 个真正的核心结论/易错点，加粗字符占比目标 15%~30%、硬上限 40%。
满屏加粗在手表上就是一片黄，等于没有重点（详见《工作技巧》第 162 条）。写完用正则算一次占比自查。

标亮范围内的 `rac{}`、`\sqrt{}`、`ec{}`、`^{}`、`_{}` 会一起被标亮。这些是自绘的 `ReplacementSpan`，
不会自动继承 `ForegroundColorSpan` / `StyleSpan`，标亮状态由 `applyMarkup(src, hl)` 显式传进 `InlineSpan`。
改这块时记得：新增任何自绘 span 都要跟着传 `hl`，否则又会出现「旁边文字亮了、公式没亮」。

### 5. 给知识点加附加内容（例题 / 译文 / 以后的新类型）

**只动数据，不动 Java。** 在叶子节点上加 `extra`：

```python
{"name": "劝学（荀子）", "lvl": 0, "body": """…原文…""",
 "extra": [{"name": "译文", "unit": "句", "mark": "译", "items": [
     {"lines": [{"tag": "原文", "text": "君子曰：学不可以已^{①}。", "tone": "head"},
                {"tag": "译文", "text": "君子说：学习是不可以停止的。", "tone": "body"},
                {"tag": "注释", "text": "① 已：停止。", "tone": "note"}]},
     …
 ]}]}
```

- `name` 就是按钮文字的前半段（「译文」→ 按钮「译文 · 15 句」；`unit` 留空则只写块名）；
- `unit` 是计数单位（「句」「道」「首」），`mark` 是列表行里的短标记（「译」「例」，留空就不标）；
- 一组的每一行有 `tag`（行首小标签，可留空）、`text`（正文）、`tone`（`head` / `body` / `note`）。
- 一个节点可以有多个块，详情页会按顺序排出多个按钮——必背 60 篇就是「译文」「例题」两块两个按钮。

规则：
1. **原文行和正文里都不放角标**；注释行自己带 ①②③，编号在组内从 ① 起顺排，
   顺序要与词条在原文里出现的先后一致 —— 这两条由 `tools/check_notes.py` 查。
2. 译文按高考翻译的标准写：直译为主、字字落实，判断句、定语后置、名词作动词都要在译文里体现。
3. 注释只注难懂的字词（通假、活用、特殊句式、古今异义、生僻字读音），不逐字解释；
   词条写「字」不写整句，并列字词用「、」连（如「日、月：名词作状语」）。
4. 写完跑 `python tools/build_authored.py` + `python tools/check_data.py` + `python tools/check_notes.py`：
   `check_data.py` 校验结构与「原文能否按顺序对上正文」，`check_notes.py` 查注释编号与落点。
5. 补译文**直接改 `tools/subjects/chinese/tree.py`** 里该篇的 `"extra"`（`"译文"` 块的 `items`），一行一组三行。
   v3.12.0 起 `chinese.py` 不再加载 `ext_*.py`，旧的 `python tools/apply_trans.py <文件>` 落盘链
   已归档到 `tools/legacy/`（它写向 `legacy/ext_bipei60.py`，写了也不进 App），别再照旧流程走。
   改完照样跑第 4 条的三个体检。历史流程（v3.6～v3.11 期间用它写译文）见《工作技巧》第 152 条。

---

### 6. 抽查完善知识点（逐条 / 按章节两种粒度）

不是全库重写，而是**定期随机抽一批、逐条人工打磨**：

1. 抽样（脚本只做抽样，不碰内容）：从九科源文件分层随机抽 100 条，
   排除每日一句入口、2.4 必背 60 篇原文、优美语段原文（这三类不该改写）。
   抽过的记进 `local/抽取记录.json`（本地、不入库），下次按「科目+标题」排除，**不会重复抽到同一条**。
2. 逐条读原文，判断四类问题并改写：**内容空泛**（只有几句口号）、**有错**（公式/史实/概念）、
   **缺重点**（没有 `**...**` 标注）、**排版糊成一团**（长句不换行，手表上没法读）。
3. 改写结果写在 `build/_review/editN.txt`，格式是：

   ```
   @@@ <科目key> | <条目标题>
   <新正文，多行原样写，不需要转义>
   ```

   科目 key 用源文件名：`chinese` / `math` / `english` / `physics` / `chem` / `bio` / `politics` / `history` / `geography`，
   语文的必背 60 篇、作文素材也都在 `chinese` 里（v3.12.0 起 `ext_bipei60`、`ext_zuowen` 已并入 `chinese.py`，
   旧文件归档在 `tools/legacy/`，改它们不会生效）。
4. 落盘：`python tools/apply_review.py build/_review/editN.txt`（预演）→ 加 `--write` 真正写入。
   它会自动把正文里的 `\` 转义成 `\\`（源文件不是 raw 字符串），
   并把 `tools/ids.json` 里该条的**日期段改成当天**（序号不动），这样「今日新增」能看到这批改动。
5. 重建 + 体检：`python tools/build_authored.py` → `python tools/check_data.py`。
6. 如果构建日志出现「合并 A <= B」，说明两条被判为重复、正文被拼接：
   **要人工读一遍拼接结果**，把重复表述合并掉；确认是同一知识点后，
   用 `python tools/drop_nodes.py <源文件> "多余的标题" --write` 删掉多余那条。

抽查的重点是**内容与排版**，不是字数：一行一个要点、关键结论单独成行、公式独占一行，
手表小屏上「扫一眼就能抓住结构和重点」。

**按章节抽查（另一种粒度）**：随机抽 20 个「末级分组」（直接带知识点的那层，每章 3~10 条），
把整章所有条目一起通读。比逐条抽更容易看出三类问题：**整章都空泛**、
**同章内几条互相重复或自相矛盾**、**列举类只写了一半**（说明方法、检验试剂、历史阶段）。
抽过的章节单独记在 `local/抽取记录.json` 的 `chapter_batches`（按 path 排除，下次不重复抽），
里面逐章写了检查条数、改了哪几条、发现什么问题。落盘、重建、体检的步骤跟上面完全一样。

**发现硬错误要顺手全库扫同类，不能只改抽中那一条**：2026-11-06 那一批就在抽样之外
还修了「或」被写成 `\frac{is}{was}` 这种分数（英语 8 处）、绝对值分子被 `\frac` 截断
（数学 6 处），以及显微镜物像方向、菠菜叶下表皮、幂函数奇偶性判据等知识性错误。
同一章里若有 4 条以上讲同一件事，不要删条目（会动编号、收藏和编号链），
改写成互补角度：定义 / 题型 / 易错点 / 公式选用各管一条。

2026-11-07 第 4 批按条抽查又补了 72 条（另外 28 条本来就合格，逐条检查后保持原文）。
这一批的典型问题：列举项缺一（工业区位五种指向型漏了「劳动力指向型」）、
独立性检验不给临界值、文言实词只列 20 个字却不给义项，以及 `\frac` 嵌进下标
（`a_{n+\frac{1}}{a_{n}}`）、「互斥事件一般不平衡」这类看着像对的硬错误。
`build/_review/part4-*.txt` 是抽样原文、`edit-b4-*.txt` 是人工改写稿，抽查结果逐条记在台账里。

注意一个落盘坑：`tools/ids.json` 的 key 是**LaTeX 化之后**的标题
（例如 `Fe、Fe_{2}+、Fe_{3}+ 的转化`），而源文件标题是 `Fe、Fe2+、Fe3+ 的转化`。
`apply_review.py` 按源标题匹配日期，遇到这种条目会报「台账里没找到叶子，日期未改」，
必须手动把那条编号日期改成当天，否则「今日新增」里看不到它。

**还有一个构建期覆盖层**：`tools/build_authored.py` 的 `BODY_OVERRIDES` 会把同标题的正文
盖成旧版本。2026-11-07 发现抽查补写的 7 条正好在这张表里，源文件改了、重建和 `check_data`
都通过，App 里却还是旧正文（2.13.0 发出后核对成品数据才发现）。已删掉这 7 条冲突定稿；
第 5 批抽查又删了 3 条（诗歌意象的把握／烃的分类／国际关系与外交政策），目前表里剩 20 条。
**改正文前先确认标题不在 `BODY_OVERRIDES` 里**；若在，先删表里的条目再改源文件。
收尾不能只信 `check_data`（它只校验结构，不比对正文），还要从生成的
`assets/data/<s>/nodes.json`（最好直接从 APK 里读）抽查几条新正文确实在。

---

### 7. 跑桌面测试（改纯逻辑必跑）

`bash scripts/test.sh`：十几秒跑完 22 组 379 项断言（版本比较、复习队列、节奏、更新选版、会话、进度合并、
今日统计、LaTeX 搜索归一化等），不连设备。
首次运行会下载 org.json 到 `build/testlib/`；退出码 0 = 全过。
测试类在 `tools/tests/`，新增纯逻辑时先写测试、再登记到 `scripts/test.sh` 的 TESTS 列表。

## 构建与发布

签名密码不写入仓库，通过环境变量传入。

### 只构建

```bash
KS_PASS=你的签名密码 bash scripts/build.sh
```

产物：`汇总知识.apk`。全程约 20 秒（v3.12.5 之前是 98 秒）。

提速靠两处，改动都在构建链上，别随手删：

- **数据源没变就跳过生成**（`build.sh` 第 1 步）：按「9 个科目文件 + `build_authored.py` + `latex_migrate.py` + `formulas.py` + `latex_spec.py` + `ids.json`」的
  内容哈希做指纹（不看 mtime，git 切分支会改 mtime），与上次成功的比对，相同就跳过，
  省掉固定 75 秒。产物少于 9 个 subject.json 时强制重跑。改 Java、改文档时收益最大。
- **去重剪枝**（`build_authored.py` 的 `_sim_cached`）：原来是全库两两跑 `difflib`（16 万次、73 秒）。
  先用 ratio 的严格上界（长度上界 + 字符多重集交集上界，阈值 0.62）剪掉不可能命中的对子，
  判定结果与直接算完全一致（实测 10 个产物文件 md5 逐个相同）。这一步把 75 秒压到 1.5 秒。
- **产物不写空白**（v3.12.8）：`assets/data/<s>/subject.json + nodes.json` 用 `separators=(",", ":")` 输出，一行到底。
  原来 `indent=1` 让文件里约 27% 是空格和换行，去掉后九个文件 2.02 MB → 1.47 MB，
  手表上的解析时间同比减少。这些文件是产物、没人手改，可读性不重要。

### 一键发布（构建 + Release + 上传 APK）

```bash
set -a && . local/.publish_env && set +a
python scripts/publish.py --pre --note "改动一" --note "改动二"   # 测试版，自动 bump 到 preN+1
python scripts/publish.py --stable --note "改动一"                 # 正式版
python scripts/publish.py --dry-run --pre --note "试算"            # 只算版本号，不写文件、不构建、不发布
```

`publish.py` 是唯一发版入口，`release.py` 保留作参考、不再走它。测试版改完自校验就能发，
正式版等用户指令。脚本按固定顺序做九件事：

1. 读 `AndroidManifest.xml` 算新版本号（测试版自动递增 `preN`，正式版用 manifest 的 `versionName`）；
2. 写回 manifest，并在 `changelog.json` 顶部插入本版条目；
3. 跑 `scripts/build.sh` 构建；
4. `aapt2 dump badging` 核对本地包的 versionName / versionCode；
5. 用 GitHub Git Data API 提交代码（不走 git 传输，避开代理；只提交改动过的文件，**不是** `git add -A`；
   删除的文件也会从远端树里删掉，中文 / 空格路径也能提交）；
6. 建 tag → 建 Release → 上传 APK；
7. 写 `cloud/beta.json`（测试版）/ 额外写 `cloud/version.json`（正式版）；
8. 清理旧预发布：测试版删同线旧 `preN`，正式版删全部预发布（**只删 Release，tag 保留**）；
9. 自动核对：下载远端 APK 跑 badging、查 `releases/latest`、查 `beta.json`。

任何一步失败打印 FAIL 并退出 1，不会假成功。`--fast` 跳过第 9 步的远端包下载核对，省 20~40 秒；
`--note` 至少给一条，`--tests` 可指定本版复测项（写 `assets/test_scope.json`）。

**预发布（`--pre`）**：Release 标成 `prerelease`，**不写** `cloud/version.json`
（App 查的 `/releases/latest` 由 GitHub 服务端排除预发布，普通用户收不到这一版）；
但代码**会**提交推送——这点和旧 `release.py` 不同（旧脚本预发布不推代码）。
只有设置里把「接收测试版」打开的机器才会去查 `releases` 列表 / `beta.json` 拿到它。

版本号由脚本自己推：`5.0.1` → `5.0.1pre1` → `5.0.1pre2`（`versionCode` 同样 +1），不用手改 manifest。
脚本还会按远端已有 tag 避开两种坑：同线 `preN` 不顺延、以及「同号正式版已发布时同号 pre 永远比它旧」。

**测试版发一版删一版**（用户 2026-12-02 定）：发新 pre 时脚本自动删掉同线上一版，列表里始终只有最新一个测试包；
**发正式版时**再把剩下的测试版一并清空。两种清理都**只删 Release、保留 tag**，git 历史不受影响。
正式版只做新建，不删旧 Release / 旧 tag（用户定，脚本目前也确实不删正式版）。

---

## 版本号规范（语义化）

格式 `X.Y.Z`，只改三处之一：

- 第 1 位 `X`：非常大的结构性改动；
- 第 2 位 `Y`：资料库新增内容（知识点、配图、高亮、例题）；
- 第 3 位 `Z`：功能新增、界面调整、修 bug（小功能也走这一位）。
- **进位清零**：Y 加 1 → Z 清零；X 加 1 → Y、Z 都清零（如 2.1.5 加内容 → 2.2.0）。

改 `AndroidManifest.xml` 的 `versionName`（`versionCode` 同步 +1 即可，仅作整数递增，不参与比较）。App 内更新比较用的是 `versionName` 与 Release 的 tag。

**测试版号**：正式版号后面加 `preN`，一轮一个数字——`3.12.5` → `3.12.5pre1` → `3.12.5pre2`。
`compareSemver` 先比三段数字，三段相同再比 `pre` 序号：**同号的正式版大于任何 pre**，
`pre1 < pre2`。不递增这个数字的话，第二轮的包装上去也收不到更新提示（三段数字一样）。
`publish.py --pre` 会自动改 manifest（pre 号 +1、`versionCode` +1），不用手写；
`--stable` 用 manifest 当前的 `versionName` 发正式版（不能带 pre），`versionCode` +1。
`compareSemver` 的这段逻辑别删——它是测试通道能一轮轮收到更新的唯一依据。

**正式版已发后再修 bug**：直接 `--pre` 就行。脚本会先看该 `base` 线的正式版是否已发布，
已发布就把补丁位 +1（如已发 `4.1.0`，再 `--pre` 得到 `4.1.1pre1`），
避免发出一个永远收不到的 `4.1.0pre1`（`compareSemver` 认为 `pre < 正式版`）。
版本号只增不减；发错了就删掉那条 pre Release 重来。

---

## 云端更新机制

- App 启动时后台静默检查，设置页「检查更新」可手动触发。
- 取版本号（每一级都优先走启动时测出的通道，见下一节）：
  1. `api.github.com/.../releases/latest`，失败换能转发 API 的镜像；
  2. 同时读静态文件 `cloud/version.json`（`publish.py` 发正式版时按 `versionName` 自动写入；测试版不写）；
  3. **两边交叉比对，取更新的那个**。镜像普遍缓存 API 响应，只信 API 会在刚发完版时拿回上一个版本。
     这个交叉比对只在**正式通道**生效；**测试通道**下 `version.json` 只作 API 全挂时的兜底、不参与比大小——
     否则同号的正式版（如 4.3.3）会按「正式版 > 测试版」盖掉 4.3.3pre3，误把正式版推给测试通道。
- **测试通道**（设置页「接收测试版」，默认关闭）：打开后**正式版通道照查**，再额外加两个候选，
  三者比 `versionName` 取最高的那个：
  ① `releases/latest`（正式版，最稳、带更新说明）；
  ② `releases?per_page=1`（实时，含预发布，但 20KB 且未认证每小时 60 次额度，手表上常连不上）；
  ③ `cloud/beta.json`（发预发布时由 `publish.py` 写入，几十字节、走 raw 镜像，最省流量）。
  **注意 ② 和 ③ 只是补充，永远不能盖掉比自己新的正式版**——早期版本把「测试通道拿到就直接用」写成了短路，
  结果正式版比缓存里的预发布新时，开了测试版的人反而收不到更新（v3.12.7 修）。
  **raw 有几分钟 CDN 缓存**：`beta.json` 刚写完读到的还是上一版，删掉文件后缓存也会继续返回旧内容，
  所以正式发版时把它写成当前正式版 tag（指向一个肯定存在的包），而不是删掉。
- 关着测试通道时行为与以前完全一致；`/releases/latest` 由 GitHub 服务端排除预发布，普通用户永远看不到测试包。
- API 请求一律带 `?nocache=<当前毫秒>` 穿透镜像缓存；Release 资源名必须与 tag 对得上才采用其下载地址，否则按 tag 拼 URL。
- 用 `versionName` 与最新 tag 做语义化比较（`compareSemver`：先比三段数字，再比 `preN` 序号——
  同号的正式版大于任何 pre，`pre1 < pre2`，测试版才能一轮轮收到更新）。
- 有新版 → 先申请「安装未知应用」权限 → 下载 APK → 触发覆盖安装。
- 下载源顺序（`MainActivity.MIRRORS`，前缀 + 原地址）：直连 → gh-proxy.com → ghproxy.net → ghfast.top → gh.llkk.cc → github.moeyy.xyz。任一源 15 秒内拿不到 150KB 即判定「太慢」自动切换下一个。
- 屏幕中央有进度卡片，实时显示百分比、已下载/总大小、当前下载源；卡片不拦截点击，可边下边用；卡片底部有「取消」，点后立即断开当前下载连接并关闭进度卡片，不等读超时。
- 同一版本下载过一次即复用本地 `filesDir/update.apk`（`apk_tag` 记录版本），不重复下载。
- 发现新版本先弹「更新说明」弹窗：标题给出版本号，中间是可滚动的更新内容（来自 Release 正文，`trimNotes()` 去掉 Markdown 记号并截到 900 字；内容区限高 `min(dp(190), 屏高*0.45)`，太小会显示不全），下方三个入口：「立即更新」「稍后」「查看历次更新日志」。
- 点「稍后」会把版本号记进 `skip_version`：之后开机自动检查不再打扰同一版本，手动点「检查更新」仍会提示。
- 点「立即更新」时如果还没有「安装未知应用」权限，先去授权；`onResume` 检测到权限已给就自动接着下载（`pendingDownload`），不用再点一次检查更新。
- **下载前会再确认一次是不是最新**（最多等 6 秒）：弹窗弹出到点按钮之间可能又发了新版，确认到更新的就改下那个，避免下到上一个版本。

### 弹窗的绘制注意（所有弹窗通用）

- 卡片整块**不要开软件层**（`setLayerType(LAYER_TYPE_SOFTWARE)`）。层里的内容跟不上内层 `ScrollView` 的滚动，滑起来会留下上一帧的文字（残影）。
- 滚动时靠 `OnScrollChangedListener` 调 `box.invalidate()` 整块重绘；`ScrollView` 关掉过滚动与淡出边（边缘拖影）。
- 窗口背景透明的同时要显式 `setFormat(PixelFormat.TRANSLUCENT)`，否则合成器按不透明窗口处理，滚动时更容易留残影。
- 这三样统一封装在两个方法里，**新增弹窗一律调它们，别自己再写一遍**：
  - `tuneDialogWindow(dlg)`：设 `TRANSLUCENT` 像素格式 + 透明背景。
  - `tuneDialogScroll(sc, card)`：关过滚动与淡出边 + 滚动时整块 `invalidate`。
- **弹窗里的确认按钮要放在滚动区外面**：编辑反馈弹窗曾把「保存修改」放进 `ScrollView` 内部，
  类型选择占几行、描述框再占几行，按钮被顶到屏幕下方看不见，用户反馈「没有确认按钮」。
  现在编辑弹窗是「竖排容器 = 上面可滚动的内容区 + 底部固定的操作条」，按钮永远可见。
- **滚动区必须有不透明背景色**（`sc.setBackgroundColor(...)`）：背景透明时滚动只重画脏区，
  上一帧的像素留在原地就是残影。
- **窗口格式必须在 `show()` 之前设**（`tuneDialogWindow(dlg)` → `dlg.show()`）：
  `setFormat(PixelFormat.TRANSLUCENT)` 在窗口真正创建时才生效，show 之后再设是无效的，
  窗口已经按不透明格式建好，合成器只重画脏区 → 残影。
  这是「更新弹窗没残影、编辑弹窗有残影」的根本差别：更新弹窗的顺序天生是对的，编辑弹窗写反了。
- **弹窗里有 EditText 时要管输入法**（`tuneDialogInput(dlg)`）：
  `SOFT_INPUT_STATE_ALWAYS_HIDDEN` 别一打开就弹键盘挡住内容；
  `SOFT_INPUT_ADJUST_NOTHING` 让键盘弹出时窗口不变尺寸——否则弹窗整体跳动，
  跳动过程中合成器只重画脏区，于是「拖影 + 闪」一起出现（表屏小，键盘还会挡住弹窗）。
- **滚动区限高用 LayoutParams 固定高度**，别重写 `onMeasure` 传 AT_MOST：
  AT_MOST 下内容高度由子 view 决定，滚动时重绘范围算不准。
- **圆屏上的矩形弹窗要收窄**（`sizeDialog()` 里圆屏用 0.78 屏宽）：矩形的左右角会伸到圆弧外，
  内容被裁、按钮点不到（用户反馈「好像漏出来一点点，但点不到」）。
- **选项按钮按 3 列排**：5 个反馈类型按 2 列排 3 行，最后一行会被屏幕下缘裁掉。
  3 列 2 行正好放得下（类型区 94dp，能装进 0.30 屏高的滚动区），也不需要给整行加圆屏安全边距
  （加了反而把格子压窄，4 个字放不下）。

### 启动时的通道探测（全局共用）

- `onCreate` 里后台起 `startRouteProbe()`，并发试探两条通道：
  - **API 通道**：直连 `api.github.com/zen` + `API_MIRRORS`；
  - **raw/github 通道**：直连 `cloud/version.json` + `MIRRORS` 全量镜像。
- 取「能连通且耗时最短」的那个前缀，存 `prefs` 的 `route_api` / `route_raw`；下次启动先套用上次结果，同时后台再测一次刷新。
- 全不通时存 `none`，`apiBase()` / `rawBase()` 退化为直连，行为与探测前一致。
- **公开请求**走 `apiBase()` / `rawBase()`：更新检查、感谢名单、头像。原来的「逐个镜像重试」逻辑保留在后面当兜底。
- **涉及身份判断或写操作的请求一律直连**（`apiAuthedBase()` 恒返回空串）：`/user`、登录、
  提交 / 编辑 / 撤回 / 删除反馈。
  - 原因：镜像（gh-proxy.com 等）**按 URL 缓存响应、会忽略 `Authorization` 头**。实测同一 `/user`：
    直连返回本人账号，走镜像返回的是 `aeroheaven1` / `HHPLow`；带伪造的无效 token 走镜像**仍然**返回 `HHPLow`——
    镜像根本没看 token。`/user` 是「凭 token 返回当前用户」的接口，走镜像必然串成别人的账号。
  - 曾经出过「个人主页显示成别人账号」的 bug：探测打的是公开接口 `api.github.com/zen`，镜像能转发就算通道可用，
    于是带鉴权的 `/user` 也走了镜像。
  - 这条规矩对所有带 token 的接口都适用，别为了「能连上」把 token 交给第三方镜像站。
- 公开数据的**读**请求（我的反馈列表、反馈评论）走 `readIssues()`：优先 `apiBase()`，再直连、
  再 `API_MIRRORS` 逐个回退——这些接口返回公开仓库内容，镜像忽略 token 也不会串号。
- 探测结果出来后浮一个底部气泡「已连接服务器 · 直连 / 镜像域名」，淡入停留 1.8 秒自动移除，不拦截操作，也不弹任何界面。
- 首启显示调节引导页时不弹气泡（避免盖住「完成」按钮）。**注意**：点「完成」走的是
  `applyDisplayChange(S_SETTINGS)` → `rebuildUi()` 就地重建，**不会重跑启动流程**，
  所以这次启动不会再补弹气泡；源码里那句旧注释仍写着「recreate 会重跑」，按代码为准。
- 手动重测：设置 → 其他 → 「重新连接服务器」（`startRouteProbe(true)`）。不沿用上次结果，全部候选重测一遍，
  下面那行实时显示「GitHub 接口：直连 / 镜像域名 / 未连通；文件与头像：…」，检测中显示「正在检测各条线路…」，
  成败都弹气泡（失败是「没连上服务器，稍后再试」）。网络切换后用它最省事。
- 登录相关 POST（`device/code`、`oauth/access_token`）与提交反馈仍走直连，不经过镜像，避免把 token 交给第三方；
  **写操作绝不自动重试**（重试 POST 会重复建 issue），改为保留草稿 + 明确提示。
- 网络失败会自愈：启动时没网探到 `none`，进反馈页会再测一次（60 秒内最多一次）；读请求全失败也触发 `reProbeIfNeeded()`。
  `netErr()` 把异常翻成「没连上 GitHub，检查网络后重试 / 登录已过期，去个人页重新登录」；
  `httpGetAuthed()` 会读出 4xx 的错误体，不再只丢一句「加载失败」。
- 个人主页的账号名以直连返回的为准（本地只当缓存）。老版本若已把别人的账号名存进 `prefs`，
  升级后进入个人页会自动更正，并清掉按旧账号名存的头像缓存文件。

### 感谢名单的取数兜底

- 取数顺序：启动时测出的最优通道（`apiBase()`）→ 直连（5 秒超时）→ `API_MIRRORS` 里能转发 API 的镜像 → 静态备份 `cloud/thanks.json`（走 `MIRRORS` 全量镜像）。整轮 25 秒总时限。
- **必须分页拉全**（`fetchAllClosed()`）：接口一页最多 100 条，只拉第一页的话 issue 超过 100 条就会漏人、条数也会少。`tools/gen_thanks.py` 同样是翻页取全。
- **条数只认「已修复 / 已处理」标签**：关闭 issue 时**必须打标签**，否则那条不算采纳、本人条数会少算。
  历史上有 3 条已关闭但漏标（#33 / #43 / #44），导致有人 7 条只显示 5 条，已补标。这是数量对不上的头号原因。
- `cloud/thanks.json` 由 `tools/gen_thanks.py` 生成；`publish.py` 目前**不**自动刷新它，发版后要手动跑一次并提交；内容是最小 issues 数组（只带 `user.login` 与一条已修复标签），App 端复用同一个 `parseThanks()`，解析逻辑不分叉。
- 整轮重试有 25 秒总时限；全都拿不到就用 `prefs` 里上次成功的结果（`thanks_cache`）兜底，并提示「网络不通，下面是上次加载的名单」，下次进页面会重新试。
- 头像同样加了镜像兜底（只多试前两个，不为一张图干等）。

---

## 更新日志（App 内）

- 数据源：`app/src/main/assets/changelog.json`（随 APK 打包，离线可看），结构 `{"version":1,"log":[{"v":"2.0.0","d":"10-28","items":["…"]}]}`，按版本倒序排列。
- 入口：设置 → 关于 → 「更新日志」；当前版本那一栏用高亮底色并标注「当前」。
- **发版纪律**：每次出包前先在 `changelog.json` 的 `log` 数组**最前面**插入本版条目（版本号与 `versionName` 一致），否则新版本在更新日志里查不到。只写用户能感知的变化，一条一句话，不写内部实现。
- **不设条数硬上限，但要合并同类**（2026-12-03 用户定）：同一功能一轮测试里改过几次，只留最后的结果；
  「这一版专门修 XX」「暂未生效」这类过程描述删掉。写到二十几条说明在记提交日志，不是在写给用户看。
- Release 正文由 `publish.py` 用同一批 `--note` 生成，与 `changelog.json` 里该版本的条目**是同一份文字**；
  条目挂在哪个版本号下见《项目规则》E6（要求记在下一个正式版名下），当前脚本按实际版本号（含 `pre`）写，两处尚未对齐。
- 正式版发布前把「【测试版专用】…」这类条目删掉：正式用户看到的应该是他们要用的功能，而不是我们自测留下的东西。

---

## 反馈功能（App 内提交 Issue）

- 登录入口：设置 → 「个人主页」（显示头像、昵称，可退出登录）；反馈页未登录时点状态行或提交会自动跳过去。
- 反馈入口：设置 → 常用 → 反馈与建议。
- 登录用 GitHub Device Flow：`MainActivity.GH_CLIENT_ID` 硬编码 OAuth App 的 client_id，scope 为 `public_repo`。
- 流程：点登录 → 取 8 位授权码 → 自动复制到剪贴板并弹原生对话框 → 反馈页显示固定网址二维码（`assets/qr_login.png`，内容 `https://github.com/login/device`）+ 大号授权码，手机扫码后输码授权（手表浏览器支持不佳，作为备选按钮）→ 手表每 5 秒轮询 → 成功后 token 存 SharedPreferences（`gh_token` / `gh_login`）。
- 二维码是静态图片，不含授权码：授权码每次不同，静态图只承载固定网址，用户扫完照表上的码输入。
- 提交：`POST /repos/<repo>/issues`，正文自动附带版本号、机型、Android 版本、圆/方屏、最近浏览的知识点路径。
- **反馈类型按「用户看到什么现象」分类**，每类下面有一行说明随选中项实时变化，用户不用猜：
  显示问题（公式错位、显示不全、残影、缩放没生效、按钮找不到）/ 内容有误（答案、史实、公式写错）/
  闪退卡顿 / 功能建议 / 其他问题。
  旧反馈里的类型名（`公式显示` 等）由 `parseIssueType()` 映射到新分类，历史记录照样能编辑。
  登录与提交都走直连，不经镜像（请求里带 token，不给第三方）；提交失败保留草稿，
  用 `netErr()` 给出「没连上 / 登录过期」的明确提示。
- 「我的反馈记录」：拉取 `issues?creator=<自己>&state=all`，走 `readIssues()`（探测通道 → 直连 → API 镜像回退），
  列表显示状态与日期，点开看正文 + 最新回复；**加载失败那一行可以点着重试**。
- 状态约定（靠 label、state 与正文标记）：有 `已修复` 标签 → 已修复；正文含「提交者已撤回」→ 已撤回；
  issue 已关闭 → 已处理；有 `处理中` 标签 → 处理中；否则 待处理。处理一条反馈时：先打 `处理中`，修完补评论 + 打 `已修复` + 关闭。
- **自己发的、还没受理（待处理）的反馈可以改或撤**：打开那条反馈，底部会出现「编辑这条反馈」「撤回这条反馈」。
  - 编辑：弹窗里改类型与描述，保存时整体覆盖 GitHub 上的标题和正文（`updateIssue`）。
    弹窗结构是「标题 → 可滚的类型选择 → 常驻的输入框 → 底部固定按钮条」：
    输入框与按钮都必须在滚动区**外面**，否则屏小的时候它们被内容顶到可视区外，用户会以为没有输入框、没有确认按钮。
  - 撤回：正文末尾追加一行「（提交者已撤回 · 时间）」并把状态置为 CLOSED（`updateIssue` + `state: CLOSED`），列表里显示成「已撤回」，跟「已处理」区分开。
  - 已被受理（处理中 / 已修复 / 已关闭）或不是自己发的，就不显示这两个按钮，避免改到正在处理的内容。
- **项目所有者（@hnxy114514）可以删除任意一条反馈**：打开任意反馈底部有「删除这条反馈（开发者）」，删前弹确认框。
  REST 没有删 issue 的接口，必须走 GraphQL 的 `deleteIssue`，需要仓库写权限；失败时把 GitHub 返回的原因直接提示出来。
- 上面三个操作都走 GraphQL（`POST https://api.github.com/graphql`，直连带 token，认证头用 `Bearer`），
  issue 的 `node_id` 从列表接口带回来直接用。改完会重新拉一次列表（`mineDirty` 标记，回到列表页时触发）。

---

## App 端实现地图（不读代码先看这一节）

Android 端 **一个 Activity、多个 Java 文件**（v4.3.3 起背单词各页拆成独立文件）：
`MainActivity.java`（14253 行，界面骨架、数学排版引擎、更新、反馈、科目浏览、本地存储）、
`WordCloud.java`（背单词进度与「背到哪了」的云同步：坚果云 WebDAV，只用 GET / PUT / DELETE——
Android 的 HttpURLConnection 不支持 MKCOL / PROPFIND；文件必须落在用户指定的已有文件夹里
（PUT 到 /dav/ 根目录返回 404），默认「我的坚果云」；账号与应用密码只存本机设置，网络操作全在后台线程）、
`WordProgress.java`（背单词 .prog 进度格式的读写与统计：每词 8 字节，改格式只改这一处）、
`WordDayStats.java`（背单词今日统计）、`WordSession.java`（会话判定）、
`Semver.java` / `ReviewQueue.java` / `Rhythm.java` / `UpdatePolicy.java`（纯逻辑，桌面可单测）、
`Http.java` / `DailySentence.java` / `DictDownloader.java` / `ApkUpdater.java`（网络与下载）、
`WordVocabScreen.java` / `WordSyncController.java` / `WordSettingsScreen.java` / `WordSyncScreen.java` /
`WordHomeScreen.java` / `WordStudyScreen.java` / `WordSearchScreen.java`（背单词各页与同步）、
`OverScrollScrollView.java`（圆屏内容过滚的滚动容器）、
`ApkFileProvider.java`（把下载好的安装包以 content:// 交给系统安装器）。
没有第三方 UI 库，**没有 XML 布局**，除主题与开屏底图外的所有界面都是代码里 new 出来的 View。
所以改界面 = 改这个文件里的 `buildXxxScreen()` / `renderXxx()`，不需要找 layout 文件。

### 启动流程与开屏（v2.9.2 起）

```
系统先画 windowBackground
  └ AppTheme.Splash → res/drawable/splash_bg.xml（黑底 + 居中图标）
     这一步在 Activity 创建之前就完成，所以从点图标开始就不是黑屏
        ▼
MainActivity.onCreate：只做很快的事
  ├ 读 prefs（字号 / 缩放 / 滑动返回 / 震动 / 科目顺序）
  ├ showBootSplash()   自绘开屏：图标 + 转圈 + 「正在载入知识库…」
  └ bootLoad()         起子线程去读数据
        ▼
子线程：cleanupOldApk() → loadData() → loadMarks() → loadOrderKeys()
        ▼
回主线程 bootFinish()：补足最短显示时长 BOOT_MIN_MS = 320ms（数据读太快也让 logo 亮一下）
        ▼
enterApp()：buildUi() 建主界面（setContentView 换掉开屏）→ 定首屏
          → startRouteProbe() 探测网络通道 → checkUpdate() → installCrashHandler()
          → 700ms 后问候语 → 1600ms 后每日一句自动刷新
```

- **主线程不干重活**：九科 JSON（1918 节点）全在子线程解析；`loadData` / `loadMarks` / `loadOrderKeys`
  只写内存字段、不碰任何 View，所以可以安全地放在子线程。
- **启动读预编译缓存**（v3.12.8）：`tools/gen_cache.py` 在构建时把 `assets/data/<s>/subject.json + nodes.json` 预编译成
  `assets/kb_cache.bin`（1.35 MB，固定顺序的 int/str，格式见脚本头部注释），App 启动先读它、直接建 Node，
  跳过 JSON 词法分析。读失败、versionCode 不匹配都回退 JSON（最坏只是慢，不会崩）——
  解析成功后还会往 `filesDir` 落一份同样的缓存，下次连 assets 都不用开。
  缓存头里的 versionCode 必须和 APK 一致，所以 `build.sh` 第 1.6 步每次都要重跑 `gen_cache.py`
  （约 0.5 秒，不能跟着「数据没变就跳过」一起跳）。
  **踩过的弯路**：先用 `android.util.JsonReader` 流式读 JSON，实测在这台手表上反而更慢
  （2830ms vs org.json 的 2608ms），已回退。要再提速只能往「少解析」的方向走，别再试流式解析。
- **启动耗时打点**：`bootLoad` 与 `enterApp` 会往日志里写四行 `[BOOT]`（cleanup / loadData / 各科解析 /
  buildUi / 首屏），开启「记录日志」后反馈里就能带出来。看这里判断卡在哪一步：
  例如 `loadData 2608ms` 说明瓶颈在解析，`buildUi 100ms` 说明界面构建已经不成问题。
  每科解析耗时后面还会跟一行 `解析统计：科目 9 · 分组 342 · 叶子 1576`——
  **这三个数必须和构建日志一致**，不一致就是解析器读漏了。
- 子线程不能直接碰 View：加载异常记到 `loadError`，进主界面后再提示（`toast()` 内部会切主线程，但别依赖）。
- 开屏是纯 View（ImageView + ProgressBar + 一行字），创建只要几毫秒，能立刻上屏；
  它是 `setContentView` 的第一份内容，主界面建好后被 `setContentView(root)` 顶掉。
- 窗口底色全程是 `C_BG`（纯黑），换内容不会白闪。

### 界面骨架：34 个「屏幕」叠在一个 FrameLayout 里

`buildUi()` 建一个 `root`（FrameLayout），往里 add 33 个 `newScreen()`（LinearLayout，位置 `fp()` 铺满），
同一时刻只有一个 `VISIBLE`。切页不是跳 Activity，而是在 `showScreen()` 里把目标页先隐藏、渲染 + 定位完成后
再淡入显示（见「打开 / 返回页面的过程」），这样中间不会露出空页面或黑底。

屏幕常量与「第几个」强绑定，**顺序不能乱**：

| 值 | 常量 | 页面 | 怎么建 / 怎么画 |
|---|---|---|---|
| 0 | S_SUBJECT | 主页（科目 + 每日问候 + 入口） | `buildSubjectScreen()` / `renderSubjects()` |
| 1 | S_NODE | 通用节点列表（任意层级） | `renderNodes()` → `bindNodes()` |
| 2 | S_DETAIL | 知识点正文 | `openDetail()` |
| 3 | S_SETTINGS | 设置 | `buildSettingsScreen()` |
| 4 | S_SEARCH | 全局搜索 | `refreshGlobalSearch()` |
| 5 | S_FEEDBACK | 反馈（提 issue） | `buildFeedbackScreen()` |
| 6 | S_MYFEEDBACK | 我的反馈 | `renderMine()` |
| 7 | S_PROFILE | 个人主页（GitHub 账号） | `renderProfile()` |
| 8 | S_CHANGELOG | 更新日志 | `buildChangelogScreen()` |
| 9 | S_ABOUT | 关于 | `buildAboutScreen()` |
| 10 | S_DISPLAY | 调节显示 | `buildDisplayScreen()` |
| 11 | S_TODAY | 今日新增 | `renderToday()` |
| 12 | S_EXTRA | 附加内容（例题 / 译文…） | `openExtra()` |
| 13 | S_FAV | 我的收藏（第一级：按科目） | `renderFav()` |
| 14 | S_HIST | 最近浏览 | `renderHist()` |
| 15 | S_FAV_SUB | 某科目的收藏（第二级） | `renderFavSub()` |
| 16 | S_DAILY | 每日一句 | `renderDaily()` |
| 17 | S_SENT | 每日一句的收藏 / 浏览记录 | `renderSent()` |
| 18 | S_AI_WEB | 问 AI（DeepSeek 网页版） | `buildAiWebScreen()` → `aiWebLoad()` |
| 19 | S_AI_HUB | 问 AI 设置（模式开关 + 两个入口） | `buildAiHubScreen()` → `renderAiHub()` |
| 20 | S_AI_API_CFG | API AI 设置 | `buildAiApiScreen()` → `renderAiApi()` |
| 21 | S_AI_WEB_CFG | DeepSeek 网页版设置 | `buildAiWebCfgScreen()` → `renderAiWebCfg()` |
| 22 | S_AI_CHAT | API AI 对话 | `buildAiChatScreen()` → `renderAiChat()` |
| 23 | S_ORDER | 首页科目排序（设置页的子页） | `buildOrderScreen()` → `renderOrder()` |
| 24 | S_WORD_HOME | 背单词主页（今日任务 + 打卡） | `buildWordHomeScreen()` → `renderWordHome()` |
| 25 | S_WORD_STUDY | 背单词（卡片 / 四选一） | `buildWordStudyScreen()` → `renderWordStudy(finished)` |
| 26 | S_WORD_SEARCH | 搜单词（在线有道 / 离线多书） | `buildWordSearchScreen()` → `renderWordSearch()` |
| 27 | S_WORD_SETTINGS | 背单词设置（我的词书 / 下载） | `buildWordSettingsScreen()` → `renderWordSettings()` |
| 28 | S_WORD_VOCAB | 错词本 | `buildWordVocabScreen()` → `renderWordVocab()` |
| 29 | S_WORD_SYNC | 云端同步（坚果云账号 / 自动 + 手动同步） | `buildWordSyncScreen()` → `renderWordSync()` |
| 30 | S_TEST | 快速测试页（仅测试版显示入口） | `TestScreen.build()` → `TestScreen.render()` |
| 31 | S_DEV_TOOLS | 开发者工具（仅测试版，导出诊断包等） | `DevToolsScreen.build()` → `DevToolsScreen.render()` |
| 32 | S_LEGAL | 用户协议与隐私政策（首次启动强制全屏页） | `buildLegalScreen()` → `renderLegal()` |
| 33 | S_WORD_DONE | 今天背了的词（今天新学的 / 今天复习的） | `buildWordDoneScreen()` → `renderWordDone()` |

`SCREEN_COUNT = 34`。下面这些位置必须同步改，**别只数个数，逐条对**（数量随页面是否带列表、是否要记滚动位置而变化）：
① 常量与 `SCREEN_COUNT`；② `showScreen()` 里**两个** `View[]` 数组——右滑分支的 `ss` 和正常分支的 `screens`
（**下标即常量值**，只改一个的话，右滑返回会取到错页甚至越界）；
③ `screenView(s)` 的 switch；④ `currentScreenView(s)` 的 switch（右滑预览用）；
⑤ `backTarget()`（返回去哪）与 `showScreen()` 里的渲染分支；
⑥ `scrollOf(s)`（不写就不记滚动位置，从这一页返回时会弹回顶端）。
`svOf(s)` 只对有列表的页返回 `SvList`，没有列表的页（例如问 AI）走 `default: null` 就是对的，不用加。

### 页面内容是懒建的（v3.12.6 起）

`buildUi()` 只建首屏链路要用的那几个页面（主页、节点列表、正文、附加内容、设置），
其余页面（WebView、AI 对话与三个设置页、显示调节、关于、更新日志、反馈、个人主页、今日新增、
科目排序、背单词主页 / 学习 / 搜词 / 词书设置 / 错词本 / 云端同步、快速测试、开发者工具、用户协议）
**首次进入时才建内容**，由 `ensureScreenBuilt(s)` 在 `showScreen()` 开头补上。

- 只延后「内容」，屏幕 View 本身仍在 `buildUi()` 里 `newScreen()` + `addView()`，
  所以 `screens[]` 下标、右滑预览、`backTarget` 全都不受影响——这是选懒建而不是「按需创建整页」的原因。
- `buildUi()` 开头会把 `screenBuilt[]` 全部清空；`rebuildUi()`（改字号时整树重建）之后再进页面会重新建。
- 往这些页面里加东西，注意字段在**首次进入前是 null**：所有跨页引用都要判空
  （例如 `aiWebView`、`displayInner`、`chatInputBtn`）。
- 收益：手表上 `buildUi` 从约 1 秒降到 100ms（实测日志 `[BOOT] buildUi 100ms`）。

### 加一屏的完整步骤

1. 在常量后面加 `S_XXX = 34`，`SCREEN_COUNT` 改 35；
2. `buildUi()` 里 `xxxScreen = newScreen(); ... root.addView(xxxScreen, fp());`；
3. **两个** `View[]` 数组末尾都加 `xxxScreen`（`showScreen()` 的右滑分支 `ss` 与正常分支 `screens`，顺序必须和常量值一致）；
4. `screenView()` / `currentScreenView()` 各加一个 `case S_XXX:`；`svOf()` 只有列表页才需要加；`scrollOf()` 凡是有滚动容器的都要加；
5. `backTarget()` 里写返回去哪，`showScreen()` 里加 `else if (s == S_XXX) renderXxx();`；
6. 需要从主页进就在 `buildSubjectScreen()` 加一行入口；
7. **渲染末尾调 `padInner(xxxInner)`**：圆屏上下各留 25% 屏高（`overDist()`），方屏自动不做事。
   不调的话首尾内容滑不到屏幕中央、最后一行点不着（S_ORDER 第一版就漏了这条，圆屏底部点不到 ▼）；
8. 若这一页要从懒建名单里走（内容重、首屏用不到），把 `buildXxxScreen()` 从 `buildUi()` 里挪到
   `ensureScreenBuilt()` 的 `switch` 里，并在 `screens[]` 里保持原位。字段在首进前是 null，跨页引用要判空。

### SvList：唯一的列表实现

不用 ListView/RecyclerView，全部是 `SvList`：**外层 `OverScrollScrollView` + 竖排 LinearLayout，一行就是一个普通 View**。

- `addHead(view)` 把返回键、标题、搜索框放进滚动区顶部，**跟着内容一起滚**（不固定占位）。
- `bind(RowSource, key)` 交给它一个「有多少行 + 第 i 行长什么样」的对象，它负责分页：
  首屏 `first = 12` 行，滚到还剩约一屏续载 `page = 24` 行，**每帧只追加 `chunk = 6` 行**。
  参数是按手表定的：一屏五六行，12 行够铺两屏，6 行在 16ms 内画得完，滚动不掉帧。
  - **层缓存**：`bind(key, src)` 按 key（层级路径 + 搜索词）缓存「已渲染的行 + 离开时的滚动位置」，
    最多 6 层（`rowCache`）。返回上一层命中缓存就直接复用行、`restore()` 回原位置，不重新渲染、不回顶端。
    只缓存首屏，续载出来的行不缓存。
  - **同步首屏开关** `syncFirstRender`：右滑预览换层时置 true，本次 `bind` 一次性把首屏行铺满再露出预览，
    否则预览会先空一帧再分帧加载（用户看到的「闪一下」）。正常进入仍走分帧，避免一次塞太多行掉帧。
  - **就绪回调** `onReady` / `fireReady()`：首屏渲染完 + 定位到位才回调，`showScreen()` 用它来显示页面。
- 行是「分批补」的列表（如今日新增）：`sv.fill = ...` 里补数据，`start()` 会先 fill 再渲染；
  **bind 之前要先 fill 一批**，否则 `RowSource.size()` 是 0，首次进来空白。
- 搜索结果与今日新增受 `HIT_LIMIT = 400` 限制（一次最多 400 行），超了标题会注明。
- `enter()` 进页面时跳过顶部占位把第一个内容贴顶；`restore()` 回 `savedY`（缓存里存的离开位置），
  只有「返回上一级」才恢复，正向点进一律回默认位置。`savedY < 0` 时直接就绪、**不定位**（内容本就在位）。
- 圆屏才有上下 25% 屏高的透明占位（`makeScrollSpacer()`），方屏不加；内容不满一屏时 `fitSpacers()` 自动收掉。
- **定位一律 `sc.post()` 延迟滚动，绝不用 `OnPreDraw` / `OnGlobalLayout` 这类每帧监听器**：
  圆屏（overDist≠0）上监听器会启动即崩，方屏 overDist=0 直接返回所以不崩——历史上 v3.4.2 / v3.4.4 两次闪退都是这个根子。

### 数据模型只有一个 Node

```java
Node {
  String id, name;            // 编号、标题
  String body;                // 叶子正文（单段，多行用 \n）
  List<Node> children;        // 非空 = 分组节点
  List<ExtraBlock> extras;    // 附加内容块：例题、译文…按钮名与标签全由数据给
                              //   ExtraBlock { name, unit, mark, items }
                              //   ExtraItem  { lines }
                              //   ExtraLine  { tag, text, tone(head/body/note) }
  int star; String img, d;    // 星级、配图、加入日期
  String daily;               // 非空 = 每日一句入口（phil / poem）
  Node parent; Subject subj;  // 父链与所属科目（路径、收藏页都要用）
  int savedY;                 // 离开时记下列表位置
  boolean isLeaf() { return children.isEmpty(); }
  String path();              // 面包屑：科目 › … › 自己，由父链现算
}
```

**层级判断只看 `children`，绝不看编号段数**。所以数据里三层、四层、五层混着都行，UI 一行不用改。

### 导航：一个栈 + 一个通用列表页

- `curSubject` 当前科目；`navStack` 从科目根走到当前分组的节点链；`curNode` 当前列表页展示的是谁的 children。
- `openNode(n)`：`n.isLeaf()` → 开详情；否则压栈、`renderNodes()`、留在此页。
- `nodeBack()`：用户自己点进的层逐层弹栈；退到「从外部入口进来时的深度」就直接回那一页，否则回主页。
- `openNodeFrom(n, back)`：从搜索 / 收藏 / 历史 / 今日跳进来时，先把祖先链补进 `navStack`
  （面包屑和详情页返回才有得退），同时记下 `nodeEntryBack`（该回哪一页）和 `nodeEntryDepth`（补了几层）。
  **补进来的祖先链不算用户走过的层级**：从收藏点进「必背 60 篇」，一次返回就回我的收藏，
  不会先退到「第二板块 古诗文阅读」「语文」再绕回收藏（反馈 #37）。用户在这之后自己点进的子分组仍逐层退。
  `previewTarget()` 的 -1 判定、面包屑「首页 / 科目名」的清理、`openSubject()` 的重置都要跟着这套规则改。
- 面包屑 `currentPath()` + `setPath()` 按栈动态拼，有几级几段，每段带 `pathSpan` 可点跳回那一层；
  最后一段灰字不可点。
- 切页与显示时序在 `showScreen()`：**先把目标页渲染完、定位好，再显示**（详见「界面交互要点」的
  「打开页面的过程」）。显示时新页淡入 + 旧页淡出，交叉渐变 320ms；右滑返回的跟手预览动画是独立的
  另一套（`dispatchTouchEvent` / `preparePrev`），不在这里。问 AI 网页页（`S_AI_WEB`）跳过淡入，
  直接满不透明显示（网页不能在透明层里初始化，否则首帧丢失、淡入结束一片黑）。
  没有 `pageDepth()` / `slideNodeList()` 了——切页方向动画和节点页换层轻动画都已删除。

### 渲染：正文与重点高亮

正文一律走 `applyMarkup(text)`：它认两种写法——
`**加粗**` → **加粗 + 琥珀金 `C_HI`**（就是「标重点」）；`$...$` 里的公式 → 自绘 span（分数、根号、上下标、向量）。
新增任何自绘 span 都要把「当前是否在标亮区间」显式传下去，否则会出现「旁边字亮了、公式没亮」。

### 本地存储一览（都在 SharedPreferences `settings` 里）

| 键 | 内容 | 说明 |
|---|---|---|
| `fav_ids` | 收藏的节点编号（逗号分隔） | 稳定编号，跳过 6 位日期段 |
| `hist_ids` | 浏览过的节点编号 | 最多 `HIST_MAX = 50`，`pushHistory()` 维护 |
| `daily_pool` | 本地号 → 句子原文（JSON） | 每日一句专用，不存知识点编号 |
| `daily_fav` | 收藏的本地号列表 | 有序，最新在前 |
| `daily_hist` | 浏览过的本地号 | 最多 `DAILY_HIST_MAX = 50` |
| `daily_day_phil` / `daily_day_poem` | 上次自动刷新的日期（yyMMdd） | 两类各自记 |
| `downloaded_tag` | 已下载的版本标记 | 用来判断安装包是否可以删 |
| `subject_order` | 主页科目顺序 | |
| `font_size` / `list_size` / `title_size` / `sub_size` / `ui_scale` | 显示设置 | 改完必须重建界面 |
| `display_tuned` | 是否已完成首次显示调节 | false 时启动进 S_DISPLAY |
| `word_book` | 当前选用的词书 id | 对应 `filesDir/dict/<id>.json` |
| `word_daily_new` | 每天新词数（1～200） | 背完转灰，长按可超额 |
| `word_accent` / `word_auto_speak` / `word_mute` / `word_show_pic` | 发音口音、自动朗读、静音、显示助记图 | 静音与自动发音互斥 |
| `word_new_day` / `word_new_cnt` | 今天已学的新词数（按天重置） | 和 `word_daily_new` 一起决定按钮灰不灰；存的日期是**本地日历日序号**（见下节），本地 00:00 翻页即归零 |
| `word_ci_last` / `word_ci_streak` / `word_ci_hist` | 打卡：上次日期 / 连续天数 / 最近 30 天 | 格子只表示「打过几天」，不标日期；`last == today - 1` 才算续签，所以日期序号必须保证 +1/-1 是相邻日 |
| `word_quiz` | 当前是不是四选一模式 | 复习出四选一，新词仍用卡片自评 |
| `word_search_hist` | 最近点开过的搜词结果（JSON 数组） | 最多 20 条、最新在前、忽略大小写去重；只存词，不存释义 |

收藏页两级：`S_FAV` 只列「有收藏的科目 + 每日一句」，点科目进 `S_FAV_SUB` 倒序平铺，每行带短路径小字。
所有节点行右侧都有收藏星（每日一句入口行例外，句子在页面里收藏）。

### 背单词与搜单词（v4.1.0）

**词库文件**（都在 `filesDir/dict/`，词书按需下载，仓库 `dict/` 里是 `<id>.zip` 源包）：

| 文件 | 内容 | 注意 |
|---|---|---|
| `<id>.json` | 解压后的 JSON Lines，一行一个词条 | 原库格式，正文与例句都在里面 |
| `<id>.idx` | `HWZ1`：词头 + 每行字节偏移 + 长度 | 下载时顺序流式扫一遍生成；**不能用 `RandomAccessFile.readLine()`**，它每次只读一个字节，19 MB 的词书要几十秒 |
| `<id>.prog` | 进度，每词 8 字节（0 ease / 1-2 interval / 3-4 due / 5 reps / 6 lapse / 7 保留） | 首次全 0，长度对不上就当新书；第 7 字节（错词本连续认识计数）v5.0.2 起闲置，保留位置不改格式 |
| `voice/` | 发音 mp3 缓存 | 上限 5 MB，`trimCache()` 按最久未用删 |
| `pic/` | 助记图缓存 | 上限 20 MB；设置页「清理缓存」清的就是 `voice/` + `pic/`，词书与 `.prog` 一概不碰 |

**复习算法（v4.2.7）**：档位 1 / 2 / 4 / 7 / 15 / 30 / 60 天。「认识」升一档；
「模糊」取 `max(1, 当前 / 2)`（间隔减半、最低 1 天），逾期太久从今天重新算（不会直接从今天跳下一档，避免又一下拖出上百个）；
「不认识」进重来池（本次最多 3 轮）并 `lapse + 1`。`interval >= 21`（到 30 天档，连对 6 次）才算「已掌握」。
学习节奏页可调「每天新背」（1～200）和「每天复习」（0～300，默认 50）：复习按到期日早、`lapse` 多优先，
每天最多做上限数量，超出的保持原到期日顺延到第二天（当天已复习的也计入上限）。

**错词本（`S_WORD_VOCAB`）**：页面总名「错词本」，里面两段（v5.0.2 拆开、v5.1.0 定名）——
「今天不认识的」= 当天点过「不认识 / 模糊」的词（prefs `word_review_<bookId>` + `word_review_day`，跨天作废），
可以「刷这些词」；「反复错的词」= `lapse >= 2` 的长期清单，可以「刷反复错的词」。
两段刷词都**不会移出**：今天段留到第二天自动清空，反复错的词留到用户点右侧「移出」为止
（只有按钮、没有长按：手表上用户不会去猜长按）。
移出 = 整词归零（清 interval / due / reps / lapse）并把词号写进云端清理清单立刻上传，
否则云同步会按「云端 lapse 更大」把词捞回来。刷词复用学习页，不计打卡、不动每日新词配额。
两段各用一个卡片框（左侧彩色竖条：蓝=今天不认识的、红=反复错的词），视觉上分开；
两段允许重叠：今天忘到两次的词两边都会出现。主页入口写作「错词本（今天 X · 反复 Y）」。

**刷词机制（v5.1.1 重构）**：刷词不再用 mode 数字区分（原 mode 2/4/5/6 已合并）。
入口统一是 `openWordStudyBrush(src, ids)`，src 只作来源标识（relearn / miss / learned / reviewed），
队列统一走 `ReviewQueue.fromIds()`（去重、滤越界、保持清单顺序，不排序不截断不计复习计划）。
`mode` 只留给学习流程：0 混合 / 1 只复习 / 3 追加轮。
刷词轮**本地保存、本地恢复**（同一 src 才接，重进接着刷），**云端不推也不拉**
（`buildSessionJson` 刷词返回 null）；加新来源只需写页面 + 一个清单函数。

**今天背了的词（`S_WORD_DONE`，v5.1.1 起）**：主页「开始背单词」下方入口，两段卡片与错词本同一套样式——
「今天新学的」（绿）= 今天第一次学到的词（`word_new_ids_<bookId>`，即 today 的 `newIds`）；
「今天复习的」（青）= 今天评到的旧词（`word_reviewed_<bookId>`）。
两段**不重叠**：今天新学的词不进复习段（`markReviewed` 里按 `reviewNewIds()` 排除），
所以「刷今天的词」不会把新词混进复习清单。

**按钮颜色与长按追加轮（v4.4.1 起，v5.1.6 起按「轮次 + 进行中」跨设备一致）**：
颜色只看今天背完几轮（`rounds`）和有没有一轮正在进行（`active`）——
- 蓝：`rounds == 0`（第一轮还没开始）或 `active == 1`（开了新一轮还没背完）；
- 灰：`rounds >= 1 && active == 0`（当前轮背完了）。
一轮背完按钮转灰，**长按**开下一轮；3 轮都背完长按提示「明天再来」。
两个字段都在云端 today 块同步（`rounds` 取大并夹到 3；`active` 以轮数大的一方为准、轮数相同才取或，
避免背完后被旧设备的「进行中」粘住），换设备颜色一致。
**误触不算开轮**：长按开轮后一个词都没背就退出，`saveLocalRound` 不保存（`pos <= 0`），`active` 也不置位，
主页仍是灰的，不会白开一轮。
一轮 = 固定一批词（追加轮大小跟「每天新背」设置，默认 20 个），混合取词：当天到期的复习词优先（不受「每天复习」上限约束），
不够再用新词补满（突破每日新词额度，但不碰今天不该复习的词——间隔曲线和「已掌握」判定不受影响）。
每天最多 3 轮（含默认第一轮）；只复习 / 错词本 / 刷今天的词都不算轮。中途退出再进接着这一轮背剩下的（`word_round_state`，
**仅限当天**：`day` 不是今天就清掉、从新的一轮开始，并提示「昨天那轮没背完」；云端会话同样带 `day` 校验。
`WordStudyScreen.saveLocalRound/restoreLocalRound`），不会重新抽词；轮次存 `word_round_cnt`，参与今日块同步（取大）。

**预加载（v5.1.2 起）**：每渲染一张卡，后台把「下一个词」的助记图和发音下到缓存——
`WordStudyScreen.peekNext()` 复刻 `nextCard()` 的取词分支（队列 → 重来池 → 切学习阶段，只看不切），
再交给 `MainActivity.prefetchWordAssets()` 只下载、不解码不播放。受「显示助记图」「自动发音 + 非静音」
开关约束，离线不取，缓存命中跳过，用 `prefetching` 集合防重复下载；失败静默。

**背完预计（v4.4.3 起）**：主页打卡格子下方显示「按每天 X 个新词，预计还要 Y 天背完」
（`Eta.daysLeft(未学数, wordDailyNew)` 向上取整）；改「每天背多少新词」的弹窗里，输入框下方实时重算
（`apiInputDialog` 的 `InputTip` 回调）。

**同步与今日数据（v4.2.10–v4.2.13）**：`manifest.json` 除 `learned` 外还有 `today`（每本当天新学 / 复习 / 未记住 / **今天复习过的词 reviewed** + 日期）、
`rhythm`（每日新背/复习上限 + 时间戳）、`clearedAt`（清空记录时间戳）、`cleanup`（预置词清理清单）；
「今天没记住」按书存 `word_review_<bookId>`，日期键 `word_review_day_<bookId>`（v4.2.13 起按书分开，旧全局键只读兼容）；
「今天新学的词号」按书存 `word_new_ids_<bookId>`，日期键 `word_new_ids_day_<bookId>`——**判断清单是否跨天必须用清单自己的日期键**，
不能用 `word_new_day`（那是新词计数的日期；`rateWord` 里计数先写，用错会让清单继承昨天、越滚越大）；
「今天复习过的词」按书存 `word_reviewed_<bookId>`，日期键 `word_reviewed_day_<bookId>`（v5.1.1 起，跨天作废）；
手动移出错词本时会顺手从这份清单删掉该词，但云端 today 清单按并集合并，展示时再按「进度已归零」滤一层；
会话恢复前校验 `ts`（超过 2 天忽略）、`day`（必须今天，跨天不续背）与下标范围，切书 / 删书 / 清空会复位会话，避免上一本书的位置带进新书。

**换天口径（v4.1.7）**：`todayDay()` 返回「设备本地日历日的天数序号」
（`(now + TimeZone.getDefault().getOffset(now)) / 86400000`），本地 00:00 翻页，
**不是**「距上次背满 24 小时」。以前写的是 `System.currentTimeMillis() / 86400000`，
那是 UTC 整天数、换日点等于北京时间早上 8 点，所以日历上已经第二天了，配额没归零、
「开始背单词」还是灰的、到期复习词也出不来。这一处口径同时管着：今日新词配额归零
（`wordNewToday()`）、组队列的到期判断、`countDue()`、完成页「明天要复习 N 个」
（`todayDay() + 1`）、打卡连续天数（`last == today - 1`），以及 SM-2 写进每个词 `.prog` 的 `due`。
**不要**改成 `yyyyMMdd` 整数：跨月时「今天 - 1」是个不存在的日期，连续打卡和复习间隔都会断；
每日一句的 `todayTag()`（`yyMMdd`）只管自己的跨天判重，两套口径别混着用。
旧数据不迁移：本地 08:00 之后写入的 UTC 日号与新口径完全一致，只有凌晨 00:00～08:00
写入的差 1 天（最多让那批词提前一天到期），批量改 `.prog` 反而容易把到期日改错。
`wordHomeDayTag` 记首页上次重绘的本地日历日，`onResume()` 发现日期变了、且当前还停在
`S_WORD_HOME` 就重画一次（runnable 里再判一次，避免同一天重复重绘），
所以过了午夜不切页也能看到按钮变亮、当天新词和到期复习一起回来。

**搜单词两条路**：
- 有网：有道 `dict.youdao.com/suggest`（前缀联想，中英文都行，返回中文或英文候选）+ `jsonapi`（完整词条：音标、多词性释义、双语例句）。
  免 key、免登录，但没有对外承诺，所以**请求失败就退回本地搜索**，并静默 60 秒不再试网络。
- 没网：**所有已下载词书**一起搜。英文按前缀（每本书内二分，再汇总去重，右侧标书名）；
  中文按释义反查（逐行字节预筛 → 命中行才解析 JSON 确认，扫到 20 条或 8 秒即停）。
- 多书索引在后台线程建一次（词头 + 行号 + 偏移），指纹 = 书 id + 词书大小 + 索引大小，变了才重建；
  点开只按偏移读命中的那一行，不整本解析。
- 详情弹窗本地与联网**共用** `showDictCard(head, phone, lines, sents)`，不要再写第二套版式。
- **最近搜索（v4.1.6）**：只记「真正点开过词条」的词（`word_search_hist`，20 条上限、最新在前、忽略大小写去重，只存词不存释义），
  打字过程中的字母碎片不入历史；在线查词失败或空结果也不写，避免留下点不开的死词。
  中文多结果最终走 `openOnlineWord(选中的词)`，记的就是选中的英文词。
  历史区块插在搜词页状态行与结果区之间，**输入框为空才显示**，整块随页面滚动、不另做内层滚动容器；
  点一条回填输入框并跳过 350ms 防抖立即搜，长按删单条，「清空」走 `confirmAction()` 二次确认。
  「清理缓存」不碰这份历史（那一项只删 `dict/voice/` + `dict/pic/`）。

**云同步（v4.2.4 起无感）**：坚果云 WebDAV，同步三类文件——每本词书 `<id>.prog`、`session.json`（背到哪了）、
`manifest.json`（每本已学词数 + 打卡 + 每天新词数 + **今天的今日块**：新词/复习计数、今日清单、
背完没 `planDone`、当天轮数 `rounds`）。只用 GET / PUT / DELETE（约束见上）。
今日块同一天合并规则：计数取 max、清单取并集、`planDone` 取或（1 优先）、`rounds` 取 max 并夹到 3；
`active`（今天有没有一轮正在进行）以轮数大的一方为准、轮数相同才取或——背完一轮后 `active` 必须归 0，
不能按「取或」让旧设备的进行中状态永远粘住；
跨天整块作废，不把昨天的「已背完 / 3 轮 / 进行中」带到今天。旧客户端没有 `planDone`/`active` 字段时不动本地，不会把它抹掉。

- 触发：App 回到前台（30 秒节流）、进入背单词主页（20 秒节流）、离开 / 进入学习页、学习页切后台；
  **不用手动点「立即同步」**，切设备后打开 App / 进背单词页就自动接上。
  从学习页退出（返回键 / 右滑 / 「‹ 返回」）会推一次并 toast 结果：成功「已同步云端的进度」、失败「同步失败：原因」；
  8 秒内刚推过（背完那一刻已自动推）就只报结果、不重复打网络；没绑定坚果云不提示。
- 方向（v4.2.13 起统一走 `mergeBook`）：每本都先拉云端 `.prog` 与本地逐词合并，再按合并结果回写内存 / 云端，
  不再「本地已学多就整本推」；合并规则「更推进者胜」（间隔大 > 到期晚 > reps 多 > lapse 少），
  known 一边没学过取 OR、两边都学过才 AND；对方词 due 在今天/明天且 lapse 更大时，旧大间隔不算数；学习时长取大。
  「只复习」不增加已学数，旧逻辑会直接跳过，现在复习完也会同步。清单回写用「本地 ∪ 云端取 max」，
  读清单失败（HTTP 非 200/404）直接报错、**不拿本地覆盖云端**（旧版会在这里把云端进度清空）。
- 会话：`active`（队列还有没走完）才参与合并；云端 `active` 且 `ts` 更新才拉，
  手机从没背过不会推空会话，把手表进行中的会话覆盖掉。
- 拉完刷新：停在 `S_WORD_HOME` / `S_WORD_SYNC` 就重绘并 `reloadCurBookProgress()`；
  正在学习页只刷进度、不打断当前卡片。

**测试包的预置词（v4.2.4pre3 起已移除）**：以前 `seedTestReviewWords()` 只在 `versionName` 带 `pre` 时种 6 个复习词
（方便试四选一与错词本），结果污染了真实设备并随云同步扩散到手机。现在预置逻辑已删除，改为「清理清单」：
设备上残留的 `seed_<id>` 记录会把对应词归零，并通过 `manifest.json` 的 `cleanup` 字段告知其它设备，
所有设备 `sync` / `push` 时都会把这些词归零，假进度不会在设备之间来回弹。
**手动移出错词本走的是同一套清理清单**（v5.0.2 起）：移出后立即写 `word_cleanup_pending` 并后台
`flushCleanup` 上传，不等下一次自动同步——只清本地的话，下次合并会按云端更大的 `lapse` 把词捞回来。

### 每日一句（联网取句 + 本地文本收藏）

- 接口：一言 `https://v1.hitokoto.cn/?{分类}&encode=json&charset=utf-8`；
  哲思美句 `c=k&c=d`，古诗文 `c=i`。免费、免登录。返回取 `hitokoto` / `from` / `from_who`
  （`null` 字符串要过滤掉，否则界面上会显示「—— null」）。
- 每类至少备 `DAILY_WANT = 10` 条：取不够继续取，去重；取不到就提示重试，**绝不编句子**。
  句子只放内存 `dailyMem`（本次运行有效），不写盘、不进 assets。
- 每天第一次打开 `checkDailyForToday()` 各刷一批；页面里「换一批」手动刷。
- 手动刷新是一套「可撤销」流程：`startDailyRefresh()` 把当前这批存进 `dailyBackup`、页面切成加载态
  （固定加载块：转圈 + 取消；此时翻页/收藏/换一批先隐藏，避免误点）；
  拉到新句子 → 换新 + 清备份；点取消或拉取失败 → 还原备份。`dailySeq` 用来丢弃已取消的在途结果，
  避免「取消了结果又回来」。
- 收藏与历史存「本地号 + 原文」：`ensureDailyNo()` 找同文本的号、没有就取当前最小空号；
  取消收藏或历史被挤出后 `dropDailyIfUnused()` 在无人引用时把文本从 `daily_pool` 删掉，号随之空出复用。
- 界面：句子卡片和加载块都是**固定 head**，翻页只改文字，不重建列表 —— 否则页面会跳回顶部。

### 设置页：按用途分组 + 清理缓存

- 分组顺序：**显示 / 学习 / 问 AI / 账号与反馈 / 更新与维护 / 关于**。加新设置前先想「用户会在哪一组下面找它」，
  别顺手往「其他」里塞——v4.1.0 之前「背单词设置」挂在「问 AI」标题下面、「个人主页」和「首页科目排序」混在「其他」里。
- 入口行统一走 `settingsEntry(text, icon, color, bold, listener)`，说明行统一走 `settingsHint(text, afterToggle)`。
  以前每个入口各写一遍 TextView 样式，加一行就多一套，字号与内边距很容易走样。
- 「清理缓存」只删 `dict/voice/` 和 `dict/pic/`（发音与助记图，都能重新下），
  词书正文、`.idx`、`.prog`、收藏一概不碰；点击先弹确认并写明当前占用，清完 `renderSettings()` 刷新那行小字。
- 删之前先 `stopVoice()`：正在播放时文件被占用，删不掉。

### 在线更新与安装

1. `checkUpdate()` 拉 GitHub Release，比对 `versionName`，弹窗展示更新说明；
2. 确认后 `downloadApkWithMirrors()` 依次试「直连 + 几个镜像」，下到 `files/update.apk`（先写 `.tmp` 再改名）；
   **下载前先删掉上一次的旧包**，避免占空间、装错版本；
3. 写完记 `downloaded_tag = v<新版>`，再拉起安装器；
4. `installApkWithRetry()`：等界面稳定、**要求窗口已拿到焦点**才 `startActivity` 安装；
   拿不到焦点每 400ms 重试，最多 4 次，仍不行就 `pendingInstall` 等回到前台再装；
5. `ApkFileProvider.query()` 要返回真实的文件名和大小，返回 null 时个别系统会认为 URI 无效、直接不弹安装器；
6. `cleanupOldApk()` 在下次启动时清理：版本号已经等于 `downloaded_tag` 说明装上了，删包；顺带清掉残留 `.apk` 与 `.tmp`。

### 显示设置为什么必须重建界面

字号是 `Metrics` 快照、尺寸走 `dp()`（含 `uiScale`），都是**建界面时就算进控件**的，
光电改变量界面看起来完全没变。所以调完必须重建——但用 `rebuildUi()` **就地重建**（重新 `buildUi()` 再 `showScreen(backTo)`），
**不要用 `recreate()`**：那会把 Activity 整个销毁重建，窗口背景先露出开屏图、还要再走一遍启动流程，
用户看到的就是「调完显示退出来闪一下黑屏」。

`buildUi()` 会换掉整棵 View 树，**所有列表都变成新建的空容器**，所以 `rebuildUi()` 必须调
`resetLazyContentMarks()` 把全部「内容已填充」标记打回去，否则新容器一直是空的
（早期漏 `subjectDirty` 导致主页整屏黑、滑动无效；v3.6.2 漏 `chatDirty` 导致问 AI 对话页不跟随显示大小）。
这个统一入口在「界面交互要点 → 显示调节」里列了完整清单，新增同类标记一律加进去。

---

## 界面交互要点

### 打开 / 返回页面的过程（渲染完成再显示）

单 Activity，所有页都是 `root` 里的子 View。打开或返回一页按这个顺序，目的是**绝不露出「空页面 → 内容突然出现」或顶部占位先闪一下**：

1. `showScreen(s)` 先记下离开页的滚动位置，把目标页设 `INVISIBLE`（不绘制、不占交互），其余页收起但**旧页暂时留着**当背景。
2. 渲染目标页内容（各页的 `renderXxx()` / `bind()`）；圆屏同时把滚动定位到「跳过顶部占位、内容贴顶」或返回时的离开位置。
3. 定位走 `sc.post()` 延迟滚动；列表是分帧渲染的，等首屏铺满 + 定位到位后由 `SvList.fireReady()` 触发 `onReady` 回调。
4. `reveal` 回调里才把目标页设 `VISIBLE`：新页淡入 + 旧页淡出，交叉 320ms，淡出结束把旧页 GONE。
   `reveal` 幂等（只显示一次），且**带 `postDelayed(reveal, 200)` 兜底**——返回到「已渲染过、不重新 bind」的页时没有渲染回调，
   没有这个兜底页面会永久停在 `INVISIBLE`（表现为返回没反应 / 黑屏，v3.4.11 修过）。
5. 例外：启动首屏（开屏盖着）、右滑返回预览已归位（`shown` 成立）、问 AI 网页页 → 直接显示，不隐藏也不淡入。

**右滑返回是另一条轻量路径**：`preparePrev()` 在拖动时就把要退回的那一页渲染好、摆在离开时的位置并露出预览；
松手 `finishSwipe()` → `handleBack()` 前置 `swipeNavigating` 标志，让 `showScreen()` 走「只确认可见性、不重新 bind、
不重新定位」的分支——**预览是什么样，退出后就停在什么样**，避免列表被清空重载或弹回顶端。

- **圆屏滚动安全区**：圆屏页面无上下黑边（`newScreen` 上下 padding 归零，只留左右），滚动范围与安全区
  都由滚动容器自己承担；方屏不受影响。
  - **所有列表都是 ScrollView**（`SvList`：外层 `OverScrollScrollView` + 竖排 `LinearLayout`，一行就是一个
    普通 View），不再用 ListView——边界回弹统一走系统 `overScrollBy` / `springBack`，与设置页、详情页手感一致。
  - **顶部标题/搜索框随内容滚动**：返回键、标题、搜索框都作为列表头（`addHead`）放进滚动区，
    详情页、例题页的标题/路径放进滚动区 `inner` 第一项，随内容一起滚。
  - **首尾占位 + 定位**：圆屏列表在上下各放一段透明占位（`makeScrollSpacer()`，高 25% 屏高），
    让首尾内容能滑到屏幕中间；进入页面时跳过顶部占位、第一个内容贴最顶端。
    方屏 `overDist()=0`，不加占位。
  - **内容不足一屏时占位自动收掉**（`fitSpacers()`）：这时本来就滚不动，留着只会让顶部空一大块；
    续载把内容撑过一屏时同步补偿滚动位置，画面不会突然往下跳。
  - **分页渲染**：首屏 12 行，滚到还剩约一屏时续载下一批 24 行，每帧只追加 6 行，滑动不顿；
    「今日新增」这种数据不是一次到位的，由 `fill` 先补数据再渲染。命中再多一次也只渲染 400 行
    （`HIT_LIMIT`），再多会让手表吃不消，标题会注明「先列出前 400 条」。
  - **不能在外层 `newScreen` 上加安全区 padding**：外层 padding 固定、内容进不去，会永久留黑边（踩过坑）。
  - **正文页同样要加占位**：关于、更新日志、反馈、个人主页、显示调节这几页也是滚动容器，
    统一在渲染完调 `padInner()` 补上下占位、进入时 `scrollToTop()` 跳过顶部占位。
    只给列表加、漏掉这几页的话，它们就没有上下留白（用户反馈过「有的列表根本没有空白占位」）。
  - **内容不满一屏时底部占位会自动加厚**（`fitSpacers()`）：不补的话可滚动范围为 0，顶部占位等于白加，
    首尾内容照样划不到屏幕中间。
- 每页的「‹ 返回」是随内容滚动的第一项，不固定占用顶部空间；系统返回键/手势始终可用。
  - **只有返回上一级才回到离开时的位置**（`goBack()` 打标记 + `SvList.restore()`）；
    之后再正向点进同一页一律回到默认位置（顶部），不会停在半中间。
- **问 AI**：主页「新增知识点（今日）」下面多一行「问 AI」；设置主页里只放一个「问 AI」入口。
  - 网页页整屏是 DeepSeek 网页版，**登录、密钥、模型、对话记录全由网页自己管**；
    App 不为网页模式保存任何密钥、不读聊天内容、不写日志（API 模式的密钥是本机自填，单独存放，见下）。
  - **设置分三级**：设置 → 问 AI → 一个模式切换开关（DeepSeek 网页版 / API AI）+ 两个按钮
    （「API AI 设置」「DeepSeek 网页版设置」）。三个子页全用既有的
    `OverScrollScrollView + roundPadScroll + padInner + scrollToTop` 那套圆屏占位，不另起做法；
    模式存在 `ai_mode`，主页「问 AI」按当前模式分流。
  - **API AI（自行配置）**：走 OpenAI 兼容接口，地址、密钥、模型都由用户自己填，不预置任何密钥。
    页面结构是「状态摘要 → 服务商预设（DeepSeek 官方 / OpenAI 官方 / 自定义）→ 地址 / 密钥 / 模型 →
    拉取模型列表 / 测试连接 → 对话参数（温度、上下文轮数、最大回复长度、思考强度）」。
    - 两个验证入口：`GET /models` 拉模型列表（成功弹滚动列表选，模型多的服务商也不溢出屏幕）；
      `POST /chat/completions` 发一句「只回复两个字：收到」、`max_tokens=16`，回报耗时与回复内容。
      失败按 HTTP 码翻译成人话并附服务端原话（401 密钥不对 / 404 地址不对提示可能要带 `/v1` /
      429 额度用尽 / 5xx 服务端故障 / 超时 / 域名解析不了 / SSL 失败）。
    - **模型名只有一个本地变量**（`prefs` 的 `api_model`），两种改法都放在**设置页**：
      拉过列表就从滚动列表里选（列表底部还有「手动输入模型名」），没拉过就直接手填。
      **拉取到的列表另存 `api_models` 并随 `saveApiConfig()` 一起落盘**，`loadApiConfig()` 启动时读回——
      之前只存当前模型名、列表是纯内存变量，杀掉重进列表就空了，对话页顶部按钮会退化成手填框。
      切换服务商预设或改接口地址时 `aiApiModels.clear()` 后跟着 `saveApiConfig()`，本地列表同步清掉，
      免得显示别家的模型。
    - **对话页顶部的模型按钮只负责从列表里切**（`showApiModelPicker(after, false)` 不带手输入口）；
      列表为空时只提示去设置页拉取/手填，不再弹任何输入框。改名字统一在设置页，不在对话里。
    - **密钥安全**：单独存在 `ai_api_secret` 这个 prefs 文件里，`backup_rules.xml` 与
      `data_extraction_rules.xml` 把它从云备份和换机迁移里排除；落盘前做异或 + Base64 混淆
      （只为不让明文躺在备份文件里，不当作加密）。不写日志、不上传。
    - 地址只允许 `https://`（明文 http 会让密钥在网络里裸奔，清单也没开明文通道）；
      请求不跟随重定向，避免 `Authorization` 被带到别的域。
    - 手表键盘难打，输入弹窗带「粘贴」（读剪贴板第一项）与「清空」；
      输入框用 `TYPE_TEXT_VARIATION_URI`，避免首字母自动大写把地址写坏；
      弹窗走 `tuneDialogInput()`，键盘弹出时窗口不跳动。
    - **对话页（S_AI_CHAT）**：顶部的「返回 / 当前模型 / 清空」做成随列表滚动的**内容头**，
      不钉在最顶上——圆屏顶边是圆弧，钉死的按钮会落在圆弧外点不到；底部输入条居中、
      下边留 `roundSafe`，同样避开圆弧。消息列表用既有的 `OverScrollScrollView + padInner`
      上下各留 25% 屏高占位。
      - 流式：`POST /chat/completions` 带 `stream:true`，按行读 SSE（`data:` / `[DONE]`），
        `delta.content` 追到当前气泡，`delta.reasoning_content` 显示成灰色的「思考：…」，
        80ms 节流刷新；网关不支持流式、直接回整段 JSON 时也能解析。
      - **度量按墨迹、不按字体行高**：`inkTop()` / `inkBottom()` 用 `getTextBounds` 拿真实字高。
        `FontMetrics.ascent` 是整行字体上沿（约 0.9em），而 x、a 这类字母只有 0.5em 高；
        拿行高当依据，根号横线会飘在字母上方很远、分式分子分母会上下各空一大截（v3.2.0 真机现象）。
      - **公式与知识点同一套渲染**：AI 回复过 `applyMarkup()`（和知识点详情页同一个入口），
        所以 `\frac{}{}`、`\sqrt{}`、`\sqrt[n]{}`、`^{}`、`_{}`、`**重点**` 都会被真正画成
        分数、根式、上下标，而不是原样显示源码。用户自己发的消息保持纯文本（免得一个下划线被当成下标）。
      - **底部两个按钮**：`发消息`（主）与 `取消`（生成中才出现），比例 2:1，取消隐藏时主按钮吃满。
        整条宽度按圆几何限制：按钮下沿离屏幕底 d 时可用宽度是 `2·√(2Rd−d²)`，取
        `min(可用宽, cap)` 并居中，所以贴着屏幕下沿也不会伸到圆弧外，全程不需要滚动。
      - **根号用字体字形**：`drawText("√")` 后按需要的上下高度纵向 `canvas.scale`，再补一条横线到被开方数；
        自拼三条线调不出正确的勾（方向、斜度都靠猜），字体字形是设计师调好的。
      - **上下标节点没有 kids**：`inkTop/inkBottom` 必须按类型分派，type 1/2 读 `s`；
        否则任何含 `^`/`_` 的公式都会在度量时越界，被兜底成原文。
      - **根号几何**：`bot = base + 0.10em`（不能用字体 descent，那是行距预留量，会让腿伸成 ∫）；
        V 形短横 0.06–0.30·hook、最低点 0.02·hook、回笔到 0.62·hook，顶边取 `max(墨迹, 0.52em)+0.08em`。
      - **兜底要保住内容**：`InlineSpan` 记住原文；度量失败按原文宽度留位、绘制失败画原文，
        宽度 ≤0 或 >4000 也退回原文；异常写 `render.log`（4KB）并随反馈一起提交。
      - **公式渲染三层兜底**：`safeMarkup()` 包解析（失败退回纯文本、超 12000 字不排版）、
        `InlineSpan.getSize()` 包度量、`InlineSpan.draw()` 包绘制。任何一层出问题都只降级，
        不会因为一条回复把 App 崩掉；崩溃堆栈无论如何都写 `crash.log`（留最近 8KB）。
      - **没有 WebView 自动改用 API 模式**：启动读配置时 `WebView.getCurrentWebViewPackage()==null`
        就切到 API 模式并落盘，界面铺好后延迟 1.2 秒提示；「问 AI」页的开关会被禁用并说明原因。
      - **知识点相关推荐（API 模式独有，v3.4.16 起只有这一套）**：开场白要求模型在回答**最后单独一行**
        输出 `【相关:词1|词2|词3】`（2~6 个词、每个 2~6 字、竖线分隔、不解释）。这一行**不给用户看**：
        `stripRelatedTag()` 在渲染前整行剔掉（流式写到一半时连半截一起藏住）。
        答完后 `computeRelated()` 在后台线程算一次，按两条来源凑最多 3 个：
        ① `rankKnowledge()` 用关键词打分（复用 `kbScore`，多个词命中同一节点累加分数、分组再减 120）；
        ② 没有关键词时兜底 `rankKnowledgeByText()`，看「提问 + 回答正文」里直接出现了哪些标题（长标题优先）。
        `REL_STOP` 过滤掉「公式/方法/性质/区别」这类泛词，否则会命中一堆不相干的标题。
        结果显示在气泡底部「相关知识点」，点一下 `openNodeFrom(node, S_AI_CHAT)` 跳过去；折叠回答时一起收起。
        **v3.4.16 起取消了行内的【知识:标题】下划线链接**——两套并存会重复出现 6 个。
        旧回答里残留的【知识:…】由 `stripKbTags()` 去掉外壳、只留文字，不会再变链接。
        注意：**不要把知识点库塞进 prompt 去让模型挑**——那才是真烧 token，这里只让它吐十来个字。
      - **「思考」开关的行为**（v3.4.16 修正）：关掉时，生成过程中只显示一句「思考中…」（正文一出就撤），
        **不会漏出思考内容**；流式刷新 `chatPush()` 里必须再判一次 `chatShowThink`，否则会被无条件显形。
        切换开关走 `reloadChatWithSpinner()`：整段对话换成转圈、260ms 后整页重建——
        因为关掉时思考块根本没建，只翻可见性做不到「历史对话跟着变」。
        转圈同时把滚动位置的变化盖住，省掉一套位置恢复逻辑；连点用 `chatReloadGen` 代际号只认最后一次。
      - **n 次根**：`\sqrt[3]{x}` 的次数输出成 `^{3}`，由渲染器画成上标；否则只是一个普通数字
        贴在根号前，看着像「3√x」而不是立方根。
      - **行首符号不当负号**：模型爱用「- 」做列表，横杠紧贴公式会被读成一元负号（`- a+b≥2ab`）。
        `fixListMarks()` 在渲染前把「行首 + 后跟空白」的 `-` / `*` 换成「•」，
        `-1 ≤ x`、`a-b` 这类真正的负号和减法不动；开场白里也要求列表用「•」、公式单独成行不加符号。
      - **格式要在开场白里约定**：`CHAT_SYSTEM_PROMPT` 明确要求用 `$...$` 包公式、
        `\frac{分子}{分母}`、`\sqrt{被开方数}`、`a^{2}`、希腊字母写 `\alpha`，
        一行一个公式、不用 aligned/array 环境。渲染器只认这些结构，不约定就只能显示源码。
        另外 `latexToText` 兼容 `\( \)`、`\[ \]` 这类定界符（直接丢掉，不留在正文里）。
      - **截断可见**：读流时记 `finish_reason`，等于 `length` 或没收到 `[DONE]` 就断流，
        都标 `truncated`，气泡下出现「继续」（把断点前的正文留在上下文里让它接着写），
        并 toast 提示。
    - **上下文轮数 / 最大回复长度由用户自己填数字**（v3.6.1 起，原来是点一下循环切档位、上限只有 2048 字）：
      默认 8 轮与 1024 字，可填范围 1～50 轮、128～32768 字，越界直接提示并拒存。
      输入框让系统输入法切数字键盘（`TYPE_CLASS_NUMBER`），再叠一层 `InputFilter` 兜住粘贴进来的非数字；
      **不是自绘键盘**。新值存 `api_ctx_num` / `api_max_num`；老版本存的是档位下标
      （`{4,8,16}` / `{256,512,1024,2048}`），`loadApiConfig()` 里做了一次换算，升级不回退。
      请求里 `max_tokens` 用这个整数，`chatContext(rounds)` 按 `rounds×2` 条消息取历史。
      - **所有文本字段都过 `jsonStr()`**：Android 的 `org.json` 里 `optString` 遇到 JSON null
        会返回字面量 "null"（不是空串、也不吃默认值），流式每块都带 `"content": null` 占位，
        直接拼就会刷出一长串 null。`jsonStr` 先 `has()` 再 `isNull()` 再兜一次 "null" 判断。
      - 请求体分三档降级：全参数（含 `reasoning_effort`）→ 去掉思考强度 → 只留模型和消息。
        有些网关见到不认识的参数直接 400，逐档降级才不会因为一个可选参数把对话卡死。
      - 上下文：一条 system（要求回答简短）+ 最近 N 轮问答（N 取设置里的 4/8/16），
        空消息和非 user/assistant 的节点不参与组包。
      - **思考过程默认不显示**：顶部「思考 开/关」控制，状态存 `chat_show_think`。
        关着时只留一句「思考中…」，正文一到就撤掉；开着时显示灰色的「思考：…」。
        这个开关只管显示，和设置里的「思考强度」（发给接口的 `reasoning_effort`）是两回事。
      - 交互：点底部一行弹输入框（多行、`tuneDialogInput` 保证键盘不把弹窗顶飞）；
        回复中显示「停止」（断连接、保留已收到的部分并标「（已停止）」）；
        长按气泡复制；失败气泡给「重试」；顶部「清空」需确认。
      - 会话**只在内存**里：退出 App 就没了，不写盘、不上传。
  - 「重新登录」收在「DeepSeek 网页版设置」里，只清网页登录态，带确认弹窗，不动收藏和知识点；
    那一页还有醒目的检测提示：**没有系统 WebView 组件就用不了，默认手表已带**。
  - 默认 UA 会被网页挡住，所以固定用正常浏览器 UA。贴的那层脚本**只做一件事：去掉「下载 APP」入口**；
    输入框和按钮一律保持网页默认比例，不改尺寸。网页是动态页面，元素会被重画，
    所以除了挂监听反复贴，还在加载完成后延时补两次；链接里带应用商店 / APK 的也在跳转层拦掉。
    **脚本绝不能隐藏容器**：老版本命中入口后会向上爬父元素再 `display:none`，DeepSeek 首屏外层
    容器文字很短，一路爬到 `body` / `#root`，整页被藏掉 → 只剩纯黑底，就是「闪一下然后黑屏」。
    现在只隐藏命中的小叶子元素自身，排除 `html/body/#root/#app/main`，加尺寸和子节点限制、
    最多隐藏 12 个的保险丝，以及「根节点被藏了就立刻恢复」的自检。
  - 「DeepSeek 网页版设置」里多了**「隐藏网页里的下载 APP 入口」开关**（默认开，存在 `ai_web_hide_dl`）。
    关掉后 App 一个字都不注入，网页完全原样；网页一打开就黑屏时先关它做对照，能立刻分清是脚本
    还是别的原因。关掉会重载网页，把上一版隐藏过的元素放回来。
  - **网页页没有任何按钮**：顶部工具条（返回 / 刷新 / 小箭头）已全部删除，只剩一条 3dp 的加载进度线。
    **双指手势只给圆屏手表**（`aiTwoGestureEnabled()` = `m.round`）：裁切版的意义是避开圆屏四角，
    手机方屏没有这回事，退出直接按系统返回键，不需要长按。方屏上事件不拦、提示不弹、设置页换成方屏文案。
    - 双指轻点两下：在「裁切版」和「原版」之间切换。裁切版 = 四边留 `roundSafe` 避开圆屏四角；
      原版 = 安全区清零、网页铺满整屏。这是**安全区开关**，和「网页缩放：自动 / 更小 / 原样」
      是两回事，互不影响（用户特意强调过别把两者混为一谈）。
    - 双指长按 2 秒：退出问 AI（`goBack(aiWebBack)`），仅圆屏。
    - 双指序列从第二指按下到最后一指抬起由 `dispatchTouchEvent` 统一接管，期间事件不下发网页，
      避免误触按钮；接管时给子 View 补一个 `ACTION_CANCEL`，告诉网页这一串触摸作废，
      否则网页会继续等自己的长按计时、弹出「复制 / 全选」气泡。WebView 自带缩放也关掉，免得抢手势。
      状态存 `ai_web_crop`，切换会重算安全区与缩放尺寸，**不重载网页**、不打断登录和对话。
    - **网页里的复制 / 全选 / 自动填充全关掉**（纯 Android API，不注入 DOM）：`AiWebView` 重写
      `performLongClick()` 吃掉长按、`startActionMode()` 返回 null（不出选择手柄和复制菜单条），
      再配 `setSaveFormData(false)`、`setSavePassword(false)`、
      `IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS`、`setLongClickable(false)`、关触感反馈。
    - 提示三处：进页面居中浮层（两行，一行一要点）——第一次安装后首次进入停 6 秒，
      之后每次只闪 1 秒（存在 `ai_hint_seen`）；切换时提示当前模式；
      「DeepSeek 网页版设置」里常驻一份说明并显示当前模式。错误页会先收起浮层，别盖住文字。
    右滑返回在这一屏仍可用（起手区收到左 20dp、距离加到 64dp，避免网页横滑误触）。
    **系统返回键照常可用**：`dispatchKeyEvent` 在分发前拦下 `KEYCODE_BACK`、直接走 `onBackPressed`，
    不看网页有没有持有焦点。问 AI 页的返回一律退出这一屏，不再先退网页历史——网页是单页应用，
    历史一直在加，`canGoBack()` 长期为 true，以前按返回只是网页内部翻一页，看上去像没反应。
  - 加载中有进度条，失败给一句人话和「重试」，不会卡在空白页。
  - **这一屏跳过切页淡入动画**：网页视图不能在 alpha 0 的淡入层里初始化，否则首帧丢失、
    淡入结束就一片黑；`loadUrl` 也等这一屏完成一次布局后再发起。网页 / 错误层 / 进度条 /
    手势提示的层级在建界面时一次排好，运行时不再 `bringToFront()`，免得反复重排打断首次绘制。
    这一条只管「首次绘制」；修完还黑屏，元凶是注入脚本把页面根节点藏了（见上面那条）。
    排查先用设置里的开关做对照，别反复回头改淡入动画。
  - **网页跟随暗色（v3.6.2）**：App 主题是亮色 Material 且没有 `values-night`，
    WebView 跟随系统时网页会亮着，跟 App 的暗色风格割裂。做法是**只给这个 WebView 一个夜间 Context**：
    `ContextThemeWrapper(this, getTheme())` + `applyOverrideConfiguration()` 把 `uiMode` 设成
    `UI_MODE_NIGHT_YES`，于是网页里 `prefers-color-scheme: dark` 成立，网站「跟随系统」自动变暗。
    不用裸 `createConfigurationContext`（不带 Activity 身份，厂商 WebView 弹键盘/取 token 会出问题）；
    构造失败回退原生 Context、再失败才走错误层，**绝不因这个功能让网页打不开**。
    同时关掉系统算法反色（API 33+ `setAlgorithmicDarkeningAllowed(false)`，
    29~32 `FORCE_DARK_OFF`），避免网站暗色之上再反一次把图片和品牌色糊掉；调用都包在 try/catch 里。
    开关存 `ai_web_dark`（默认开），在「问 AI → 网页版设置」里可关掉做对照；切换时调
    `buildAiWebScreen()` 重建 WebView（该方法开头 `removeAllViews()`，重复调用幂等）。
    网页主题若存在自己 localStorage 里而不读媒体查询，这招可能不生效——需要真机验证，
    不行再单独评估注入（但注入有把根节点藏掉导致黑屏的前科，别轻易上）。
  - **网页显示缩放**：手表圆屏的 CSS 宽度往往只有 200dp 出头，而网页把 viewport 写死成
    `width=device-width, initial-scale=1, user-scalable=no`，登录框、人机验证弹窗、侧边栏
    都会超出屏幕被裁掉，UI 也挤成一团；系统双指缩放和 `setInitialScale()` 都会被这句覆盖，改不动。
    做法是**纯 Android View 变换、零注入**：把 WebView 控件按更宽的尺寸排版（让网页以为有
    320dp 宽），`setPivotX(0)/setPivotY(0)` 后用 `setScaleX/Y` 整体缩回手表屏幕，
    触摸坐标由系统自动逆变换。`setUseWideViewPort` 保持 `false`，别再叠一层 WebView 内部缩放。
  - **圆屏安全区（复用既有的 `roundSafe`）**：网页页不能用列表页的左右缩进
    （`newScreen()` 的 `sidePad`），否则容器比缩放后的网页窄，右边被裁、输入框被截断；
    这一页把缩进清零。四角再给网页容器四边加 `m.roundSafe + dp(2)` 的 padding
    （圆屏 = 短边 × 0.146，方屏为 0），网页、错误层、进度条、手势提示一起内缩，
    左上角和右上角的按钮才落在圆弧内点得到。缩放尺寸一律按「安全区内的可用宽高」算：
    `LayoutParams = (availW/k, availH/k)`、`scale = k`，视觉尺寸恰好等于可用区，不会再溢出。
    内容矩形四角要满足 `a²+b² ≤ R²` 才都在圆内，改数值后照这条验一遍。
    缩放按屏幕宽度自动算，屏幕越窄缩得越多；「DeepSeek 网页版设置」里可切「自动 / 更小 /
    原样」，切档就地生效、不重载网页。侧边栏关闭按钮被裁到屏幕外也是同一个原因，
    显示缩放属于零注入，不碰网页 DOM，所以「关掉下载入口开关后完全不注入」这条仍然成立。
- **右滑返回**：设置 → 显示 → 「右滑返回」可开关（默认开）。起手点须在屏幕左侧 1/4 内，向右拖动时当前页跟手右移、下方露出上一级页面的实时预览（视差 32%）；松手超过 46dp 即滑出并切页，不足则两页一起回弹。主页不触发；在输入框内起手需从最左 18dp 内且滑 80dp 以上（避免拖动光标误触）。
  - **预览页必须是「真会落到的那一页」**（`previewTarget()`），不能直接用 `backTarget()`：
    节点页还有用户自己点进的层时（`navStack.size() > nodeEntryDepth`）返回是**本页内换层**，
    已从外部入口进来、退到入口深度时（`nodeEntryBack >= 0`）返回是**那一页**。
    以前这里一律按「回主页」预览，于是拖的时候看到主页、松手却跳到另一页（用户反馈：
    「先回到主页，然后再跳到上级页面」）。
  - 本页内换层没有现成的上一页可露：把当前画面拍成快照（`snapshot()`）顶在上面当「被拖走的页」，
    底下渲染上一级。此时走 `syncFirstRender` 同步铺满首屏（不空一帧），并用层缓存里存的
    「离开这一层的滚动位置」`restore()` 回去——不是 `enter()` 回顶端。
    没滑够就恢复层级 + 重建列表 + 恢复滚动位置（`swipeSame` 分支，同样同步渲染首屏）。
  - **渲染时清空搜索框会触发监听、导致列表被绑定两次**：`renderNodes()` 里 `itemSearchBox.setText("")`
    要用 `nodeRefreshLocked` 锁住 `refreshNodes()`，否则第二次 `bind` 时缓存已被取走、
    只能重新分帧加载（预览空白闪一下、位置也丢回顶端）。回弹还原搜索词时同样要锁住再 `bindNodes()` 一次。
  - 松手切页前，预览页先 `setTranslationX(0)` 并 `cancel()` 掉动画；切页走 `swipeNavigating` 轻量路径，
    不重新渲染、不重新定位，所以预览的位置就是最终位置。
  - **拖动字号/缩放滑块时右滑返回不介入**（`sliderTouching` 标志），避免调滑块调着调着退出页面。
- **全屏看图时右滑不生效**，只能点屏幕上方的「关闭」（居中，不是左上角）；
  「关闭」与底部两行提示在 2 秒无操作后一起淡出，手指一碰就回来
  （图内支持双指缩放、单指拖动、双击定点缩放）。
- 个人主页：设置 → 「其他」里，未登录显示「登录 GitHub」，登录后显示圆形头像 + @昵称 + 真实名字；头像会缓存到本地，离线也能显示。
- 全局搜索：结果项第一行是标题、第二行是短路径小字（「科目 › … › 直接父级」，深层也不丢归属）；右侧 ✕ 清空关键词；从详情返回会保留关键词与结果。
  - **搜索归一化（P2-C）**：全局搜索与节内搜索比较前都过纯类 `LatexNorm.norm()`——渲染器支持的
    符号/函数命令换成显示字符（`\theta`→θ、`\times`→×、`\le`→≤、`\sin`→sin），其它结构命令
    （`\frac`、`\sqrt`、`\text`…）只丢命令名，再去掉空白和格式符 `**` / `{}` / `_` / `^` / `$` / `&` 并转小写；
    只影响匹配，不改显示文本。搜「θ」能命中 `\theta`，「H2O」能命中 `H_{2}O`，大小写也不敏感。
  - 归一化结果缓存在 `Node.searchName()` / `Node.searchBody()`，第一次搜索才解码计算，不拖慢启动；
    `LatexNorm.SYM` 的符号表与 `MainActivity.LX` 保持一致（加白名单命令时两处一起补）。
  - **分组（章节标题）也能搜到**：`buildHits()` 除了叶子（`allHits`）再收一份 `allGroups`，
    搜索时先扫分组再扫叶子，结果里分组排前面、第二行小字带「分组」前缀。
    点分组行直接进到那一层的列表（`openNodeFrom(n, S_SEARCH)`，返回回到搜索结果）。
    **分组只列它自己**，不把它下面所有知识点一起铺开——搜「古诗文」会刷上百条，手表上没法看。
  - 命中数写法：两边都有命中时写「命中 12 条（分组 3 · 知识点 9）」。
  - 踩过的坑：索引只收叶子，导致「必背」「名篇名句」这种章节名一条都搜不出来（真实反馈）。
- **通用节点列表页（UI 动态层级）**：主页点科目进 `S_NODE`，靠节点的 `children` 自动判断
  下面还有几级——有下级就压栈继续列，是叶子就开详情页。层级深度完全由数据决定，
  3 级 / 4 级 / 5 级并存都不用改代码；原来的 `S_BLOCK → S_CHILD → S_ITEM` 三个固定屏已合并。
  - 导航栈 `navStack` 记录从科目根走到当前分组的路径，返回时逐层弹栈，栈空回主页。
    面包屑按栈动态拼（几级就几段），每段可点跳回对应层；列表页节内搜索支持按后代内容匹配分组。
  - 从收藏 / 搜索 / 历史 / 今日跳进节点时，`openNodeFrom()` 会先补齐祖先链，
    保证详情页面包屑与返回都有得退；`nodeEntryBack` 记住来源页，退出时回到那一页而不是主页。
- **我的收藏**：统一**一套** `favIds`（分组节点与叶子知识点都能收藏），页面改成两级：
  - 第一级只列「有收藏的科目」（带各科目收藏数），点科目才进 `S_FAV_SUB`；
  - 第二级把该科目的收藏内容**倒序平铺**，每行下面一行小字标出它在哪一层（短路径）。
  - **长按取消收藏是全局的，不是只有「每日一句」**：第一级长按科目 = 清空该科目的收藏（先确认），
    长按「每日一句」= 清空句子收藏（先确认）；第二级长按任意一条 = 取消这一条（`clearFavOne()`，
    不弹确认，取消完该科目空了自动退回第一级，不留空列表）；句子列表（收藏模式）长按也是取消这一条。
    新增可收藏的对象时，长按取消同样要接上——`row.setOnLongClickListener` 挂在行容器上，
    行的子 TextView 不抢触摸，所以不会被点击吃掉。
  - 第二级顶部也有灰字「长按可取消这一条」（`grayTip()` 与第一级同一套样式），否则这条操作没人能发现。
  - 所有中间分组节点的列表行右侧**都带收藏星**，详情页叶子标题右侧也带星；
    左侧同宽透明占位保证标题居中。`toggleFav()` 统一读写，不再分章/块/知识点三套 prefs。
- **必背 60 篇（全文）**：语文「第二板块 古诗文阅读 › 2.4 必背 60 篇（全文）」，
  按统编教材册次分五组（必修上/必修下/选择性必修上中下），共 60 条：文言文 20（必修 10 + 选必 10）
  + 诗词曲 40。每条正文是教材要求背诵的**节选全文**（不是古籍全篇），生僻字、多音字在正文里
  就地注音，写法是「字（拼音）」，随数据一起打包。
  注意与 2.3「名篇名句与文化常识」区分：2.3 只剩文化常识、名著、称谓、纪年、地名、科举六条，
  不再收名句（v3.12.0 删掉了那 6 条笼统的「重点句子背诵·…」——挑几句名言摆在那里，既不考也没法背），
  名句现在只在 2.4 每篇的例题里按题出现。
  **诗词曲 39 首正文逐句换行**（v3.9.0，#53）：在句号 / 问号 / 叹号后断行，
  如《虞美人》「春花秋月何时了？/ 往事知多少。/ …」；文言文保持原段落不拆。
  注意 `check_data.py` 比对译文原文时**忽略正文换行**（已归档的 `apply_trans.py` 也是这么比的）——
  换行只是排版，否则诗词一换行译文就误报对不上。
  **60 篇每篇都有一个「译文 · N 句」块，也都有「例题 · N 道」块**（v3.12.1 拆回两个按钮）：
  - 译文组三行：原文 / 译文（高考直译口径）/ 注释（只注难词）。
    注释行自带 ①②③，**按组内从 ① 起顺排**，顺序要与词条在原文中出现的先后一致；
    原文行和正文里都不放角标，圆圈只属于注释行。
  - 例题组两行：题干 / 答案与解析。题干统一以「补写出下列句子中的空缺部分。」开头，
    填空处用全角 `＿＿`（半角 `_` 会被 `check_data.py` 当成非法上下标）。
  - 例题只收**理解性默写**。两个来源：
    ① Reciter 开源子库（`comprehensions` 472 题 + `universal` 里各篇的 `comprehensions` 段），
       去重后 214 题落在本库 23 篇上，这是 v3.12.1 的存量；
    ② 剩下 37 篇公开题库只有挖空、没有理解性默写，**v3.12.2 逐篇上网找真题与各地模拟题**，
       共补 188 题（`tools/bei60_more_q.py` 人工录入，`python tools/apply_more_q.py` 校验，`--write` 落盘）。
    **v3.12.0 曾用 `realmorro369-arch/ChineseExam` 补足题量，v3.12.1 全部删掉**——
    那批是「概括内容 → 默写整段」，答案动辄七八十字（如《石钟山记》118 字），是默写整段，不是理解性默写。
    现在 402 道题 889 个空，单空平均 5.77 字、最长 15 字，符合高考口径。
  - 手录题的**唯一硬门槛**：答案每一空必须逐字出现在该篇正文里（`tools/apply_more_q.py` 去注音、去标点后比对），
    对不上就报错跳过。网上抄来的题异文很多——「契阔谈讌」库里是「䜩」、「胡越」库里是「吴越」、
    「鳏寡孤独」库里是「矜、寡、孤、独」——宁可少一条，不能把错字带进背诵库。
    每条题都写清出处（如「2025·山东聊城·二模」「2024届·湖北鄂东南省级学校联盟·高三二模」）。
  - 不拿挖空题冒充，也不自己编题；找不到真题的篇目就留着空。
  进度（v3.12.2）：60 篇译文齐全（927 组原文、其中 728 组带注释、注释条目 1406 条），
  例题 402 道覆盖全部 60 篇（最少 3 道、中位 5 道、最多 25 道）；
  文言文 20 篇、诗词曲 40 篇都做了，诗词按一联一组切分。
  补译文现在**直接改 `chinese.py`**（v3.12.0 起不再外挂 ext_*.py）；
  旧的落盘链 `build/_review/trans_*.py` → `apply_trans.py` 预演 → `--write` 已随脚本归档到
  `tools/legacy/`，只能在 `legacy/ext_bipei60.py` 那份旧稿上生效，不会再进 App。历史步骤见《工作技巧》第 152 条。
- **作文素材**：语文「第四板块 写作 › 4.3 作文素材」，三部分：
  - 人物素材 60 条：一人一条，同一人物的多件事迹合并进同一条，标题写成「人物名·他做的事」，
    正文分【事迹】【常用主题】两段，方便直接搬进议论文。
  - 优美语段 60 条：全部是名家原文段落（朱自清《匆匆》《春》《背影》《荷塘月色》、史铁生《我与地坛》
    《秋天的怀念》、老舍《济南的冬天》、郁达夫《故都的秋》、鲁迅《从百草园到三味书屋》、宗璞《紫藤萝瀑布》、
    刘成章《安塞腰鼓》、茅盾《白杨礼赞》），编号命名，正文末尾标出处，不是自撰。
- **每日一句（联网取句 + 本地文本收藏）**：入口在「写作 › 作文素材 › 每日一句」，分「哲思美句」「古诗文」两类。
  - 句子**不在 assets 里**，App 端调一言接口 `https://v1.hitokoto.cn/?c=…&encode=json` 实时取：
    哲思美句用 `c=k&c=d`（哲学/文学），古诗文用 `c=i`（诗词）。接口免费、无需注册登录。
  - 每次取至少 10 条（`DAILY_WANT`），多了不嫌多，少了继续取；取不到就提示重试，**绝不编句子**。
  - **当天这批要落盘**（`daily_last_phil` / `daily_last_poem`，句子之间用 `\u0001` 分隔——
    句子正文里有换行，不能用逗号/换行当分隔符）。启动时 `loadDailyMem()` 读回 `dailyMem`。
    以前只放内存，退出再进来页面就空了，用户以为句子被删（真实反馈）。
  - 进页面时按 `daily_day_*` 判断「今天取过没」：取过就直接显示盘上这批，不再请求；
    跨天/首次才自动取一批。取不到时先把上次那批垫上并提示「网络没连上，这是上次那批」，
    别把页面卡在「正在拉取」——自动刷新失败以前会一直转圈。
  - 每天第一次打开 App 自动各刷一批（`checkDailyForToday`，两类各记 `daily_day_*`）；
    **在后台挂着过夜、第二天回到前台**也要刷（`onResume` 里比对 `dailyCheckedTag`）。
    页面里另有「换一批」按钮可随时手动刷新，以及上一句 / 下一句翻看。
  - 收藏与浏览记录**不存知识点编号**，而是「本地号 + 句子原文」：
    `daily_pool`（号 → 文本）、`daily_fav`（收藏的号，有序）、`daily_hist`（浏览的号，最多 50）。
    号在 `ensureDailyNo()` 里分配，优先复用当前空着的最小的号；取消收藏或历史被挤出后，
    `dropDailyIfUnused()` 会在没人引用时把文本从 pool 里**彻底删掉**，号随之空出来给新句子用，
    避免本地越攒越多。
  - 「我的收藏」第一级会多出一行「每日一句 · N 条」，「最近浏览」里也有一行入口；
    句子列表点一下复制整句，收藏模式长按取消收藏。
- **最近浏览**：打开过的叶子自动记进主页「最近浏览」，最新的排最上面，**最多 50 条**
  （`HIST_MAX`，超出自动清掉最旧的），页面顶部有一行文字把这条例明出来。
  - 收藏与历史都存**稳定编号**（跳过编号里的 6 位日期段），日期变了也不丢；
    查不到的编号（条目已删）自动跳过。
- **新增知识点（今日）**：主页「设置」上方，**严格按设备当天日期**匹配节点编号首段的日期
  （`yyMMdd`，见《编号规则.md》），只显示当天那一批，标题「今日新增 · N 条」。
  叶子解析出的 `d` 字段即该日期；整库重排编号时必须从旧台账继承日期，否则会一次列出全部条目。
  当天确实没有新增时标题是「今日暂无新增」，下面给一个「看看最近一批（MM-DD）」的入口，
  点了才去看历史上最近的一批，标题同步改成「最近新增（MM-DD）· N 条」——
  **不能默认拿历史批次顶替当天**，否则日期永远是错的（曾经 29 号还挂着 28 号的内容）。
  `todayFallbackOn` 记着当前是不是在看历史批次，跨天进页面会强制回到「只看今天」。
  列表分页渲染：首屏 12 行，滚到还剩约一屏时续载下一批 24 行，只往已有内容尾部追加、不重建整表。
- **显示调节（设置 → 显示）**：v3.6.2 重做。主区**只有一个「显示大小」档位滑块**
  （很小 / 小 / 标准 / 大 / 较大 / 特大 / 最大，对应 `DISPLAY_STEPS` 的 0.85~1.40），
  选一档文字、按钮、间距、图标一起变；单独调四类字号收进「高级」折叠区，默认收起。
  底层仍存 `ui_scale`，老用户的设置不丢；`displayStepIndex()` 把任意历史值归到最近档位。
  - 去掉了旧版「放大预览卡片」那套（`applyLiveScale` / `applyPreview`）：它只拉伸不重排，
    跟松手后的真实结果对不上，反而误导。现在松手即 `applyDisplayChange()` 就地重建，所见即所得。
  - `ui_scale` **必须同时作用在间距和字号两条线上**：
    间距、图标、圆角统一走 `dp()`（内部乘 `uiScale`）；字号统一走 `Metrics` 的派生值
    （`titleSize` / `subtitleSize` / `backSize` / `secTagSize`，构造时已乘）与 `fsSp()` / `lsSp()`。
  - 新增任何文字都要用上面这几个入口，不能直接 `setTextSize(常量)`，否则又会出现「间距变大了、字没变」。
  - **正文页「问 AI」（v5.0.0 起）**：知识点详情、语文译文、例题、单词弹窗、每日一句的正文卡右下角各有一个蓝色小胶囊「问 AI」；
    点了把当前内容（name/body、原文/译文、题目/解析、单词/释义、句子）带进聊天页，用户自己输入问题；顶栏显示「来自《X》」，发一条后消失。
    模板优先级：系统固定规则 > 科目 `aiTemplate`（内置九科/自定义内容）> 场景默认模板 > 引用内容 > 用户问题。
  - **问 AI 对话页（API 模式）有专用字号方法** `chatBodySize()` / `chatBarSize()` / `chatTinySize()`，
    绑 `fsSp()`（正文字号）与 `lsSp()`（列表字号），下限也乘 `uiScale`。
    以前全用 `m.subtitleSize`（说明小字 11sp）再套 `Math.max(9f, …)` 的固定 9sp 下限：
    小档位被钳死完全不变、标准→大只差 1sp，用户以为「显示大小对问 AI 没用」（v3.6.3 修）。
    **凡是给文字设固定下限 `9f`，都要写成 `9f * uiScale`**，否则缩放一定在这一档失效。
    输入栏高度 `barH` 也要跟着字号算（`max(dp(38), chatBarSize()*2.6)`），不然最大档会把字挤扁。
  - **改了缩放必须重建界面**：字号是 `Metrics` 的快照、控件尺寸在创建时量好，
    光改变量不重建，界面看起来完全没变。统一走 `applyDisplayChange(backTo)`：保存 + `rebuildUi(backTo)`
    就地重建（**不是 `recreate()`**）+ 回到指定页。
  - **`rebuildUi()` 必须调 `resetLazyContentMarks()`**：视图树整个换掉后，所有「内容已填充」标记
    都要作废，漏一个就是某个页面空白。`showScreen` 里靠 `chatDirty / subjectDirty / lastQuery /
    mineDirty / thanksLoaded / changelogFilled / todayBuiltFor` 判断要不要重绘，新增同类标记一律加到这个统一入口。
    v3.6.2 修的「调完显示大小问 AI 对话页不跟着变」就是漏了 `chatDirty`。
  - 滑块提交不能只靠 `onStopTrackingTouch`：部分手表 ROM「点一下档位」不发这个回调，
    值改了却不重建。`sliderRow()` 里加了 `ACTION_UP` 兜底，`post` 到下一帧再判断
    `released` 标志，避免和正常松手重复提交两次（会重建两遍）。不消费触摸事件，拖动照常。
  - 返回键（「‹ 返回设置」）也要走 `applyDisplayChange`，否则拖完直接返回，设置就白改了。
  - **问 AI 网页版是第三方网页**，显示大小管不到它；它的缩放在「问 AI → 网页版设置」里单独调。
- **科目顺序（设置里那排 ▲▼）**：`renderSettings()` 会**保住当前滚动位置**再重绘。
  以前末尾无条件 `scrollToTop()`，点一次上下箭头整页就弹回最上面，用户得重新往下滑才能接着调。
  现在只有「进入设置页」（`showScreen(S_SETTINGS)` 里显式调用）才回顶部，页内改排序 / 切开关都停在原处。
  新增页内重绘时别再自己调 `scrollToTop`，否则这个毛病会回来。
- **危险操作确认框只有一套**（`confirmAction(title, msg, okText, okColor, yes)`）：
  深色圆角卡片 + 主操作按钮 + 下面一行「取消」，删除反馈、撤回反馈、清空某科收藏全用它。
  不要再用 `AlertDialog` 的 `setPositiveButton/setNegativeButton`：手表上按钮会挤到一起，
  而且「取消收藏」这种文案会被读成「取消」，用户本想放弃却点了确认（真实反馈过）。
  主操作文案要能一眼看出是「执行」：例如「确认取消收藏」「确认删除」，跟「取消」拉开差别。
- **附加内容（例题 / 译文）**：数据里带 `extra` 的知识点，列表标题后跟块给的短标记（`mark`，如「（例）」「（译）」）；
  **块不给 `mark` 就不跟标记**（`mark` 为空即跳过，60 篇现在都给了，所以都跟）；
  点进知识点，正文最下面按块生成按钮，文字全部来自数据：拼成「译文 · 51 句」「例题 · 25 道」，
  `unit` 留空则只写块名（当前没有这种块，留着防止漏写 `unit` 时出现「· 12 」这种空数字）；
  点开进入同一个附加内容页：一组一张卡，卡内按行渲染「数据给的标签 + 文本」，
  页顶副标题显示块名。返回回到详情页。加新类型只写数据，界面不动。
- **路径面包屑**：顶部按导航栈动态拼，**有几级就几段**（不再固定「首页 › 科目 › 章 › 节」）——
  点「首页」直接回主页，点科目回到该科目顶层，点中间任一段就截断栈跳回那一层；
  最后一段是当前所在层级，灰字不可点。**长按任意「‹ 返回」按钮也能一步回主页**（会提示「已回到首页」）。
  用 `ClickableSpan` + 自写触摸判定（按下到抬起几乎没位移才算点击），不用 `LinkMovementMethod`，
  否则手指在标题上起手滑动会被吃掉、滑不动；起手时还要 `requestDisallowInterceptTouchEvent(true)`，
  手指真滑动了再放开，否则滚动容器会把 UP 吃掉、点了没反应。
- **显示调节首次引导**：没存过「已调节」标记的用户首次启动会先看到显示调节页，
  点「完成，开始使用」进主页；v3.6.2 起也能点「跳过，用默认大小」直接进。返回键不放行；确认过不再出现。
- **文字一律居中**：按钮、列表项、标题、说明小字都居中；只有详情页正文长段落、更新说明条目、更新日志的「· 」条目
  和输入框（搜索框、反馈描述）保持靠左。
  - **带图标的按钮**必须在右侧补一个同宽的透明占位（`applyIcon()` 里已做）：
    TextView 会把「图标 + 文字」当整体居中，不补占位的话文字会被左侧图标顶偏，看着就不在按钮正中。
  - 新增任何说明文字记得 `setGravity(Gravity.CENTER)`，只有真正的长段落和输入类控件才留 `TOP|START`。
- **提示气泡（全局唯一）**：所有提示都走 `showBubble()` —— 屏幕底部居中、圆角深色卡片、白字，
  淡入 160ms、停留 1.9s、淡出 280ms，不拦操作。
  `toast()` 只是它的别名，`showCard()`（启动问候等统一提示）也走它。
  **不许再用系统 `Toast.makeText`，也不许另做一套居中浮层** —— 之前三套样式并存，一眼看得出不统一。
  全局只保留一个 `bubbleView`：新提示直接换文字并重新计时，不叠加；已经可见时不再从透明淡入，避免闪。
- **连接状态气泡**：通道探测出结果后浮「已连接服务器 · 直连 / 镜像域名」，失败浮「没连上服务器，稍后再试」。
  设置 → 其他 → 「重新连接服务器」可随时重测。


---

## 注意事项

- `app/src/main/assets/data/` 是**生成物**，不要手改，改源文件后重新构建。
- `assets/img/` 以 `tools/legacy/img_gen` 的脚本为源（56 张）；**允许少量用户提供的原图直接放入**
  （目前 2 张：化学_5.2_周期表、地理_4.4_洋流分布），但必须在 `tools/img_map.py` 绑定，
  并在 `tools/legacy/README.md` 登记是哪几张。两类都不直接改 png 像素：脚本图改脚本重跑，原图换新图重放。
- 签名密钥 `release.keystore` 和 GitHub Token 都**不能入库、不能外泄**。
- 发布新版本必须同时改 `versionName` 并推代码，否则 App 检测不到更新。
- **改代码要同步改文档**：动了目录结构、数据流、联网方式、编号规则、界面交互的，同一个改动必须把本文件里对应的章节一起改；
  文档里写死的张数、行数、域名这类事实也要跟着更新（历史上出现过「56 张图」「约 2000 行」这类过时描述）。
  用户能感知的变化还要进 `app/src/main/assets/changelog.json`。
- **素材署名**：应用图标中的书本图形取自 Microsoft Fluent Emoji（MIT License），由 `tools/make_icon.py` 合成圆形表盘后输出。
