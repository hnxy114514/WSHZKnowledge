---
name: hz-add-screen
description: 给腕上知识汇总加/改屏幕（页面）。用户要加新页面、改屏幕跳转、改排版间距字号时用。
---

# 加一个屏幕

**五处必改，漏一处编译不报错、运行必闪退。** 先读 `README.md` 里"加屏幕"章节和 `local/工作技巧.txt` 的相关条目。

1. **常量**：`S_XXX = N`，并把 `SCREEN_COUNT` +1
2. **`buildUi`**：`newScreen()` + `addView` 把新屏挂进去
3. **`buildXxxScreen`**：只有一句「往已有外层 `addView`」，不要在里面再 `newScreen()`
4. **`showScreen`**：两个 `View[]` 数组**末尾都要追加**新屏
5. **四个辅助方法各加一支**：`screenView`、`currentScreenView`、`scrollOf`、`backTarget`

`svOf` 只有列表页有，新页不是列表就不用加。新增后屏序号必须与原顺序衔接，插中间要改所有后续序号。

## 渲染约定

- 每个页面**结尾必须 `padInner`**，否则底部内容贴边
- 间距不要只在一侧设，居中的东西两侧都设
- 字号不许裸 `setTextSize`，用 `m.titleSize` / `fsSp()` / `lsSp()`（跟随用户字体设置）
- 颜色走主题量，别写死 `0xFF...`

## 必查的坑

- `showScreen` 两个数组漏一个 → `ArrayIndexOutOfBoundsException` 闪退
- `SCREEN_COUNT` 没改 → 越界
- 新页在 `buildUi` 里 `newScreen` 两次 → 重复挂载
- 改返回键：`backTarget` 漏加 → 返回直接退出 App
- 改标题 = 新节点 = 重编号 = 老用户收藏失效；能不动的标题别动

## 验证

1. `javac --release 8` 退出码 0
2. 真机/模拟器逐个点：进得去、退得回、滚动到底不贴边、字号设置里调大不溢出
3. 返回键连按到主界面不闪退
4. 改过跳转的，把相邻几屏都点一遍
