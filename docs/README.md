# Neo ECO Prototype 文档

按读者分三块：给玩家/整合包的指南、给开发者/接坑人的机制说明、以及项目编年史。

## 玩家与整合包

- [KubeJS 扩展指南](guides/kubejs.md) — 自定义矩阵、改配方、工作站合成，附可复制的 [示例脚本](guides/kubejs-example.js)。
- [全机器配方总览](guides/配方总览.md) — 所有方块与物品的合成路径。
- [装配室配方](guides/processor-assembler-recipes.md) — 处理器装配室能吃哪些配方。

## 机制与接口

- [AE2 扩展开发经验](internals/ae2-extension-playbook.md) — 版本地板怎么定、发布流程、跟上游的三把尺。
- [无线网络频道上限](internals/wireless-channel-ceiling.md) — 频道上限写在哪只节点上，三家上游各自怎么绕。
- [奇点矩阵速率与上限](internals/singularity-cell-rates.md) — L1 自产元件的产出与饱和口径。
- [性能基准](internals/performance-benchmarks.md) — CPU 执行、Jade 悬停、无线唤醒 burst 的实测数据与测法。
- [eco 公开接口盘点](internals/eco公开接口盘点.md) — 我们引用了 eco 哪些公开类型、哪些没接。
- [给上游要 API 的请求格式](internals/upstream-api-request-format.md) — 正文五段怎么写、长证据留哪。
- [无限存储的三种架构](internals/infinity-storage-architecture.md) — eco 无限域、listing 通知链、寂静盘的跨类型账本。
- [牛奶灌注彩蛋](internals/milk-infusion-easter-egg.md) — 2i 彩蛋的实现说明。
- [充能绿晶晶格的放电分支](internals/charged-lattice-discharge.md) — 直伤 / 闪电两条路径的配置口径，以及老档默认值不会自动跟改的坑。
- [标签守卫清单](internals/tag-guard-inventory.md) — 哪些标签成员表被守卫钉住、哪些只是包含式检查，以及它们拦的是谁。
- [配方注册自查](internals/recipe-registration-audit.md) — 代码注册、190 个 JSON、可选依赖条件、加载顺序与命名空间 Hygiene 的核对结果。
- [升格迁移的外观冻结](internals/migration-appearance-freeze.md) — 晶阵"立刻成型"是哪条主动写入、为什么还要 Mixin 保住、跟 #21 请求的关系。
- [外来方块高亮](internals/blocked-square-highlight.md) — 升格盘点拒绝时怎么把坐标送到客户端画框，以及方法引用掀翻专用服务端的坑。
- [升格驱动的粒子](internals/migration-particle.md) — 原版 dust 八帧的原样副本 + 自己的 ParticleType，为什么后期改图不牵连别的粒子，以及服务端守卫为什么照不到客户端资源。
- [全物品创造元件](internals/all-items-creative-cell.md) — 一份清单跨物品/流体/音乐三种 key 类型，命名空间口径与多类型 cell 的两个声明点。
- [闪电自产矩阵](internals/lightning-self-supply-matrix.md) — ae2lt 两档闪电按 30 秒补 30，额度持久化与可选依赖隔离。
- [装配室拒收日志](internals/assembler-refusal-log.md) — eco 21.3.1 的批处理推料为什么让拒收日志刷屏、删它的理由，以及按 tick 路径加日志的判据。
- [eco 合成执行链](internals/eco-crafting-execution.md) — 21.3.1 的批量探测状态机、64↔32 震荡的成因、普通 ICraftingMachine 的布尔反馈缺口，以及吞吐数字怎么读。
- [冷却液超频档的合法性](internals/cooling-rung-legality.md) — eco 只映射 2/6/9，冰淇淋 8、细雪 4 为什么让大集成标记成功却不消耗，以及钉住档位集合的守卫。
- [两种接口的 FE 输出](internals/powered-interface-fe-output.md) — 白产 180/4.8k FE/t 的定位、只推不收防两台互刷、只方块版有、预算怎么均分。
- [AE2 原版 GuideME 写法](internals/ae2-vanilla-guideme-style.md) — 125 页原版语料的目录/页型/标签统计、21.1.1 能用的标签边界、玩家反馈尺子，以及我们 19 页的密度台账和改稿顺序。
- [线程、同步与 IO 审计](internals/thread-sync-io-audit.md) — 工作线程写 attachment、弱引用补给集合、跨维度会话键三条实证，以及复核通过的点。

## 项目编年史（内部）

- [踩坑与线程安全警戒线](history/known-pitfalls-history.md) — 历史陷阱、控制组红法、线程互锁证据。
- [eco 版本地板推演](history/eco-floor-history.md) — 每一档地板为什么抬、抬级时量到什么。
- [上游请求台账](history/upstream-asks-history.md) — 提过哪些请求、交付形状、我们接了几行。

## 发布

- [发布与平台设置](publishing.md) — 发布渠道与流程。
