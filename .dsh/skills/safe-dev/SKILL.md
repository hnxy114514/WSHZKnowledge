---
name: safe-dev
description: 腕上知识汇总的编程纪律清单。动 Java 代码、重构、修 bug、发版前用，防止「改完能编但运行崩」「版本绕晕」「修了 A 坏了 B」。
---

# 安全开发流程（本项目的编程纪律）

这个技能不是教语法，是把「这次发版翻车」暴露出来的毛病固化成检查项。**每一条都要过，不许跳。**

## 1. 动手前：先定回滚点

```bash
cd /d/HZKnowledge
git status -sb          # 工作区有哪些未提交改动
git diff --stat         # 改了多少文件
```

- 改动量超过 3 个文件或 100 行，先 `git add -A && git commit -m "wip: 改前快照"`，崩了能一键回滚。
- 别在「工作区一堆未提交改动」的状态上继续叠新改动——出问题分不清是谁的锅。

## 2. 改代码：一次只做一个主题

- 修 bug / 加功能 / 重构，三件事不同时干。
- 跨设备数据逻辑（同步、合并、计数）不许塞进 UI 回调里，统一放独立类：
  - `.prog` 字节语义 → `WordProgress`（唯一入口）
  - 今日统计与云端 today 协议 → `WordDayStats`（唯一入口）
  - 会话 active/ts/mode 判定 → `WordSession`（唯一入口）
- 新增 prefs 键必须进对应的常量区，不许裸字符串散在 MainActivity 里。

## 3. 验证阶梯（从便宜到贵，一步不许省）

1. **javac 编译**：`bash build/_cc.sh`，只看退出码，期望 0。
2. **桌面单元测试**：纯逻辑（字节、JSON、日期、合并）必须写 `build/_xxx/` 下的桌面测试，用真实 org.json jar：
   ```bash
   javac -encoding UTF-8 -d build/_xxx/classes -cp android.jar 源文件.java 测试.java
   java -cp "build/_xxx/classes;build/_xxx/json.jar;android.jar" 测试类
   ```
   测试要覆盖「对抗场景」：空值、长度不等、旧协议、跨天、两边都改过、幂等，而不只是「正常走一遍」。
3. **完整构建**：`set -a && . local/.publish_env && set +a && bash scripts/build.sh`，再 `aapt2 dump badging` 核对版本号。
4. **发测试版**，让用户实机测。
5. **教训写进 `local/工作技巧.txt`**，改代码同步改 README（C6）。

## 4. 发版前：版本号必须算清楚

- `release.py --pre` **会自己 bump 版本号**：先读它输出的「试用版本号」，不要假设它用 manifest 里的号。
- 手改 manifest 后再跑 release.py，等价于「手动 bump + 脚本再 bump」，容易跳过号。要么只让脚本 bump，要么发完核对。
- 发版三件套：manifest 的 versionName/versionCode（只能递增）→ `changelog.json` 顶部有对应 `v` 条目 → `release.py`。
- 发完必查三样：
  1. `/releases/latest` 对不对（正式版）；
  2. `cloud/beta.json` 指向新版本；
  3. 下载远端 APK，`aapt2 dump badging` 的 versionName/versionCode 与 manifest 一致（工作技巧第 199 条）。
- 旧预发布发一版删一版，测试版始终只留最新一个。

## 5. 反面清单（犯过就记）

- 主线程直接 `WordCloud.push` → `NetworkOnMainThreadException` 被 `catch(Throwable)` 吞掉，显示「上传失败 -1」。
- 只比较 learned 数 → 「只复习」永远同步不过去，必须逐词 `mergeInto`。
- 在 `.prog` 里借字节当临时标记 → 旧包把 due 当标记读，出现「昨天」日期。
- 空会话/旧会话盖掉进行中会话 → 靠 `WordSession.active/expired` 判定，别再手写条件。
- 手上没有测试就宣布「修好了」→ 至少桌面测试 + javac + 构建，否则只能叫「猜好了」。
