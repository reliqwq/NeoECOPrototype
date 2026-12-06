# 充能绿晶晶格的放电分支

潜行右键充能绿晶晶格会消耗它并扣 5 点血，两条分支只有视觉不同：

- 直接扣血：无闪电，伤害源仍是 `DamageSources.lightningBolt()`，死亡消息和抗性口径跟闪电一致。
- 召唤闪电：实体伤害设 0（扣血已由调用方做过），一半普通、一半带 `ae2lt.natural_weather_lightning` NBT 键，供闪电科技的自然天气收集器识别。

分支由服务端配置 `charged_crystal_lattice.discharge_injury_chance` 决定，单位是十分之一：`0` 必召唤闪电，`10` 必直接扣血；`injuredBranch` 用 `random.nextInt(10) < current(...)`。2026-12-06 reliqwq 说「惩罚太大了，概率改成 80 受伤」，默认值从 `9`（90% 直伤）改成 `8`（80% 直伤，20% 闪电）。按钮本身没有 UI，改的是默认常量和配置注释。

**老档不会自动跟随默认值。** NeoForge 已经写出的配置文件里若显式存着 `discharge_injury_chance=9`，改 jar 里的默认值不会覆盖它；要手动改成 `8` 或删掉那一行。`ServerConfigBeforeLoadedTest.theChargedLatticeDischargeShipsAtEightTenths` 钉住常量、配置键默认值和未加载时的 `current(...)` 返回值；`ChargedLatticeTooltipTest` 钉住物品上的第二行 tooltip，那行文案仍是「引雷概率较低」。配置滑块的两端由 `NeoECOPrototypeGameTests` 的那条 GameTest 用 0/10 两个边界验。
