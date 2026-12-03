---
name: hz-content
description: 改腕上知识汇总的知识点内容（九科知识点、配图、词书）。用户要加/改/删知识点、改译文、动编号或配图时用。
---

# 改知识点内容

内容源是 `tools/subjects/*.py`（递归树），**不是** `assets/data/*.json`——后者是构建产物，手改会被覆盖。

## 流程

```bash
cd /d/HZKnowledge
python tools/build_authored.py     # subjects/*.py → assets/data/*.json（约 75 秒）
python tools/check_data.py         # 期望「未发现问题」
python tools/check_notes.py        # 改过译文/注释才需要
```

改完按需重新构建 APK（见 `hz-build`）。

## 硬规矩

- `tools/ids.json` **绝不能删**：它保存全部编号分配，删了全库重编号，老用户收藏全部失效
- `BODY_OVERRIDES` 会覆盖源文件正文，改正文前先确认目标节点没被 override
- 改标题 = 新节点 = 重新编号；能不改标题就别改
- 编号规则见 `编号规则.md`，新知识点要连续编号
- 配图源在 `tools/legacy/img_gen/`，跑 `python gen_all.py` 生成到 `assets/img/`（56 张脚本生成 + 2 张原图）
- 词书在 `dict/*.zip`（81 本、153009 词条），App 按需下载，别打进 assets

## 验证

- `check_data.py` 未发现问题
- 抽 3～5 个改动点，在 App 里真机点进去看：标题、正文、编号、配图都对
- 老收藏还能打开（抽查一条改动前就存在的收藏）
- 改过译文的跑 `check_notes.py`
