# 内部笔记

这里不高不对玩家承诺，随上游版本和重构变动。给玩家和整合包作者的稳定参考在 [`docs/`](../docs/)。

## 编年史

- [踩坑与线程安全警戒线](history/known-pitfalls-history.md) — 历史陷阱、控制组红法、线程互锁证据。
- [eco 版本地板推演](history/eco-floor-history.md) — 每一档地板为什么抬、抬级时量到什么。
- [上游请求台账](history/upstream-asks-history.md) — 提过哪些请求、交付形状、我们接了几行。
- [Trinity 失败根因与重写](history/trinity-failure-analysis.md) — 架构选型为什么不成立、四阶段落地与 GameTest 判据。
- [compat Mixin 启动崩溃反馈](history/upstream-feedback-compat-mixin-crash.md) — 未装可选 mod 时无条件注册 Mixin 的崩溃链与修复建议。
- [2026-12-02 开发日志](history/dev-log-2026-12-02.md) — 按"谁会感受到什么"写的一天提交纪要。

## 开发流程与自查

- [AE2 扩展开发经验](dev-process/ae2-extension-playbook.md) — 版本地板怎么定、发布流程、跟上游的三把尺。
- [AE2 原版 GuideME 写法研究](dev-process/ae2-vanilla-guideme-style.md) — 125 页语料的目录/页型统计、标签边界、玩家反馈尺子与我们的改稿顺序。
- [eco 公开接口盘点](dev-process/eco公开接口盘点.md) — 我们引用了 eco 哪些公开类型、哪些没接。
- [给上游要 API 的请求格式](dev-process/upstream-api-request-format.md) — 正文五段怎么写、长证据留哪。
- [配方注册自查](dev-process/recipe-registration-audit.md) — 代码注册、JSON 条件、加载顺序与命名空间核对。
- [标签守卫清单](dev-process/tag-guard-inventory.md) — 哪些标签成员表被守卫钉住、外部包追加时的运行时规则。
- [线程、同步与 IO 审计](dev-process/thread-sync-io-audit.md) — 三条确认问题的实证、eco 口径的更稳方案与复核通过的点。

## 实现原因与字节码推演

- [升格迁移的外观冻结](implementation/migration-appearance-freeze.md) — 档位跟波次走、formed 靠替换会话保住，以及三只 Mixin 为什么能删。
- [外来方块高亮](implementation/blocked-square-highlight.md) — 坐标怎么送到客户端画框，方法引用掀翻专用服务端的坑。
- [升格驱动的粒子](implementation/migration-particle.md) — 原版 dust 八帧的副本、颜色播种与守卫为什么分两处。
- [装配室拒收日志](implementation/assembler-refusal-log.md) — 为什么删日志、eco 21.3.1 批处理推料与同类日志判据。
- [eco 合成执行链](implementation/eco-crafting-execution.md) — 批量探测状态机、64↔32 震荡、布尔反馈缺口与吞吐口径。
- [牛奶灌注彩蛋](implementation/milk-infusion-easter-egg.md) — 2i 彩蛋的配方、机器兼容与功能归属。
- [充能绿晶晶格的放电分支](implementation/charged-lattice-discharge.md) — 直伤 / 闪电两条路径的配置口径、老档默认值不跟改。
- [冷却液超频档](implementation/cooling-rung-legality.md) — 2/6/9 是锚点、中间档在 21.3.3 靠插值生效，8/4 为什么能恢复与守卫。
- [CPU 线程与并行](implementation/crafting-cpu-extensions.md) — 三家上游怎么做、自建执行链为什么没做、最终停在哪。
- [性能基准](implementation/performance-benchmarks.md) — CPU 执行、Jade 悬停、无线唤醒 burst 的实测数据与测法。
- [玩偶 CPU 快速规划路由](implementation/fast-planner-route.md) — 三把旗子的真实落点、用 fallback 计数证路由。

## 机制原文

这六篇是 `docs/mechanics/` 玩家页的源码与现量推演，含类名、守卫与内部原因，不直接发给玩家。

- [无线网络频道上限](mechanism-sources/wireless-channel-ceiling.md)
- [奇点矩阵速率与上限](mechanism-sources/singularity-cell-rates.md)
- [两种接口的 FE 输出](mechanism-sources/powered-interface-fe-output.md)
- [全物品创造元件](mechanism-sources/all-items-creative-cell.md)
- [闪电自产矩阵](mechanism-sources/lightning-self-supply-matrix.md)
- [无限存储的三种架构](mechanism-sources/infinity-storage-architecture.md)

## 发布

- [发布与平台设置](publishing/publishing.md) — 维护者发版清单与平台元数据。
