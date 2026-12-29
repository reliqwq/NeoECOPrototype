# 随 jar 分发的旧外观资源包

`src/main/resources/legacy_art/` 就是游戏资源包界面里那个「Neo ECO Prototype legacy art」，随 jar 一起走，由 `NeoECOPrototypeClient#onAddPackFinders` 注册。它按 `v1.2.8` 的 blockstates、模型、贴图整棵切出来，玩家开/关切换回旧外观，不用另外下载。

重切走 `python tools/legacy_pack.py <tag>`，脚本从 tag 里 `git archive` 出 `assets/neoecoprototype/{models,textures,blockstates}`，再按 `DROP` 表删掉不该回退的条目。所以**直接手工从 `legacy_art/` 删文件不够，必须同步往 `DROP` 里加条目**，否则下一次重切会把它们带回来。`prune_drop` 会报 `absent`，就是用来发现哪条已经对不上旧 tag 的。

回退包保留整套旧 blockstates，是因为 MC 按属性子集匹配 variant key：新版本给方块加了属性，旧 key 依然能接住，不会解析成空。反过来说，如果某个版本删了方块属性，就得重切一次，旧 key 里那个不存在的属性会被丢弃，方块就真的不显示了。

2026-12-29 从回退包里拿掉 L1 供能接口和 L1 样板供应器，踩到一个连带坑：`textures/block/green_pattern_provider_alternate_front.png` 只在旧包里，主树用的是 `green_pattern_provider.png`，没有 `_alternate_front`。只删 7 张贴图、留着旧模型，样板供应器的正面会紫黑缺图。所以这 18 个文件（2 份 blockstate、9 个模型、7 张贴图）整套删掉，两块在开/关回退包时都走主树现版外观；`DROP` 表同步加了这 18 条，`THIRD_PARTY_NOTICES.md` 的 PNG 计数从 525 改到 518（回退包 143 → 136 贴图）。

改完用 `legacy_pack.check_self_contained()` 看 blockstate → model 有没有断链，`check_states_still_resolve()` 看 variant 有没有漏组合，再比对 jar 里的 `legacy_art/` 条目和 `THIRD_PARTY_NOTICES.md` 的计数。回退包模型引用的贴图允许落在主树或上游 jar（比如 `ae2:part/interface_sides`），资源包是叠加加载的，不必强求自包含。
