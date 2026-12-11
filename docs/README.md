# Neo ECO Prototype 文档

## 稳定边界

这里给玩家和整合包作者的是可依赖的参考：配方能做出什么、机器多快、KubeJS 能造哪些东西、物品 id 怎么写。

Mixin、守卫断言、执行链状态机、粒子实现、内部 NBT 键和上游类名不是对外承诺。它们随上游版本和重构变动，记录在同仓库的 [`_internal/`](../_internal/) 里，不在这里。版本地板 `[21.3.1,)` 是发布承诺，但地板背后的字节码读数不是。

游戏内的 GuideME 手册是给玩家的另一份入口，这里的东西有变动时会同步过去。

## 玩家与整合包

- [KubeJS 扩展指南](guides/kubejs.md) — 自定义矩阵、改配方、工作站合成，附可复制的[示例脚本](guides/kubejs-example.js)。脚本 builder 类型、参数与数值都是稳定入口。
- [全机器配方总览](guides/配方总览.md) — 191 条配方，按制作途径分块，含每条的 JSON 路径与所需 mod。
- [L1 处理器装配室](guides/processor-assembler-recipes.md) — 两台机器的区别、JSON 格式、压印器推导规则、KubeJS 增删配方、服务端配置。

## 机制

只写玩家能操作、能观察到的数值与规则。

- [无限存储：哪种盘存哪种东西](mechanics/infinite-storage.md) — 无限存储矩阵、无限供给矩阵、全物品创造元件的分工。
- [无线网络频道](mechanics/wireless-channels.md) — 192 频道、搭建步骤、距离与增幅卡、每条链路耗电。
- [自产矩阵的速率与上限](mechanics/singularity-cell-rates.md) — 30 秒 120 个、配置范围、攒够常见用途要多久。
- [接口的 FE 输出](mechanics/interface-fe-output.md) — 两档接口的 FE 速率、只推不收、只方块版有。
- [全物品创造元件](mechanics/creative-cell.md) — 供应哪些命名空间的东西、拒收规则。
- [闪电自产矩阵](mechanics/lightning-matrix.md) — 两档闪电的补货节奏、配置与配方。

## 开发者

内部笔记在 [`_internal/`](../_internal/)：编年史、发布流程、开发自查、字节码推演和机制原文。那里没有兼容承诺，只有当前实现和撤销条件。给上游的发稿格式、版本地板推演、线程审计记录都在那一棵下面。
