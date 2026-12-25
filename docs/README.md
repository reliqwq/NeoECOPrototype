# Neo ECO Prototype 文档

## 玩家与整合包

本节目录面向玩家与整合包作者的稳定参考：可执行的配方产物、可观察的机器速率、KubeJS 可注册内容、物品 id 写法，以及对应页面的入口。

- [KubeJS 扩展指南](guides/kubejs.md) — 自定义矩阵、配方修改、工作站合成，含可复制的[示例脚本](guides/kubejs-example.js)。脚本 builder 的类型名与必填参数属于稳定入口；可选参数只增不改；数值含义稳定，默认值可能随版本调整。
- [全机器配方总览](guides/配方总览.md) — 191 条配方，按制作途径分块，含每条配方的 JSON 路径与所需 mod。
- [L1 处理器装配室](guides/processor-assembler-recipes.md) — 两台机器的区别、JSON 格式、压印器推导规则、KubeJS 配方增删与服务端配置。

## 机制

本节仅记录玩家可操作、可观察的数值与规则，不解释实现原因；实现细节记录于 [`_internal/`](../_internal/)。

- [无限存储：各存储载体的分工](mechanics/infinite-storage.md) — 无限存储矩阵、无限供给矩阵与全物品创造元件的分工，以及拒收规则。
- [无线网络频道](mechanics/wireless-channels.md) — 192 频道容量、搭建步骤、距离与增幅卡规则、每条链路的耗电。
- [自产矩阵的速率与上限](mechanics/singularity-cell-rates.md) — 30 秒 120 个的产出节奏、配置范围，以及常见用途的积累时间。
- [接口的 FE 输出](mechanics/interface-fe-output.md) — 两档接口的 FE 速率、仅推送不接收、仅方块形态具备输出。
- [全物品创造元件](mechanics/creative-cell.md) — 供应的命名空间范围与拒收规则。
- [闪电自产矩阵](mechanics/lightning-matrix.md) — 两档闪电的补货节奏、配置项与配方。

## 开发者

内部笔记记录于同仓库 [`_internal/`](../_internal/) 与 [`internals/`](internals/) 目录：编年史、发布流程、开发自查、字节码推演与机制原文。该目录不承载兼容承诺，仅记录当前实现与撤销条件。给上游的发稿格式、版本地板推演与线程审计记录均在该目录下。

`internals/` 下的排障记录：

- [装配室预览格借走配方原料引用](internals/assembler-preview-alias.md) — 拆机后供应器拒推的根因：预览 inventory 清空时把共享的 Ingredient stack 改成空气。
- [装配室九宫格改成手动装料](internals/assembler-hand-feed.md) — 只读预览格改成真输入栏，放料自动按输入反查配方开工；与 AE2 推料路径并存。
- [无线链路唤醒突发的迭代删除](internals/wireless-links.md) — 拆飞线一端引发的 CME 与 1.5.7 修复、1.5.2-hotfix1 回移植。
- [升格卡与合成任务的忙态防护](internals/upgrade-busy-guard.md) — 升格拆集群会吞掉正在跑的合成批次；running 与并行容量的判据区别。
- [普通挖掘接口保留配置的掉落物 id](internals/interface-preserve-drop.md) — 手搓 saveAdditional 漏了 BLOCK_ENTITY_DATA 的 id，第三方给接口 BE 挂数据后存盘崩溃。
- [线缆接口的子网 capability](internals/interface-part-capabilities.md) — AE2 的 part capability 按精确类查找，线缆供能接口漏注册 GENERIC_INTERNAL_INV 与 ME_STORAGE 导致子网接口隐身。
