# 上游请求与交付台账 (Upstream Requests History)

📌 阅读须知：
本文档记录了 Neo ECO Prototype 向 eco 等上游项目提交的 Issue / PR 历史，以及最终的交付形状与本仓的接入情况。
注意：本文档是历史快照，不代表上游的实时状态。在准备发送新的上游请求之前，必须重新运行符号核对（类级、成员级、构造子级三把尺）。

## 🚨 仍活着的硬性约束（请勿重蹈覆辙）

驱动器满光 / cullface 不要再提：机制已被证伪（block_light / sky_light 不会让面自发光，两条渲染路径都会重算并覆盖顶点 lightmap）。原测量记录仍有效，见 上游请求稿/NEO_ECO_AE_DRIVE_LIGHT_REPORT.md。

输出仓标题暂由我们自己覆写：eco 基线（21.3.x）仍写死 block.neoecoae.output_hatch。我们通过覆写 SimplifyFluidOutputHatchBlock.createUI 传入自己的标题（代价是一处会漂的手抄）。FluidHatchPanelTitleContractTest 钉住了这个行为；一旦上游补了同一条改动，守卫会红，届时必须删掉我们的覆写，而不是留双份。

已撤回 / 作废的稿子不要再发：

- NEO_ECO_AE_TYPE_CAP.md（我们已砍大宗标记）
- NEO_ECO_AE_CPU_LIST_REPORT.md（eco 已实现）
- NEO_ECO_AE_DRIVE_LIGHT_REPORT.md（机制证伪）

## 📋 核心请求台账（按时间倒序）

| Issue / 请求 | 求什么 | 状态 | 交付形状 | 我们的接入情况 |
|---|---|---|---|---|
| issue 待发（12-09） | 自定义 ICraftingMachine 的批量容量反馈口 | 待用户发 GitHub issue | 未交付；稿在 `上游请求稿/ECO_MACHINE_BATCH_CAPACITY_API.md` | 不上游的改动则维持多机轮转扩容，机器上限保持 64；判据见 `_internal/implementation/eco-crafting-execution.md` |
| #21 | 冻结多方块外观的原生 API | CLOSED 12-05（自己关单，零交付） | 21.3.1-beta4 的 NEBlockEntity 仍是原样子：`updateState` / `updateCluster` / `setFormed` / `updateMultiBlock` 都不读 `isBuildInProgress()`，也没有 `shouldRefreshAppearance()`。三方案一条没落。 | 保留 3 只 Mixin（MigrationHostTick / MigrationHostState / MigrationPartAppearance），7 个注入方法、14 处实际注入点。上游补齐后按类头撤销条件整组删。 |
| #165 | 工作站 colormap 输出 namespace | CLOSED 11-19 | 21.2.19 接受 namespace:path palette key | WorkstationPaletteSource 委托上游 source；删本地副本，保留静态 alias。 |
| #156 | 元件工作台宿主 API | CLOSED 11-10 | 提供 IECOConfigurableCellHost 等，21.2.16 首装 | 两条 implements + 面板第五个动作 + 守卫。 |
| #155 | 输入仓面板标题 | CLOSED 11-05 | 仅落输入仓（从方块取描述键） | 输入仓 0 行；输出仓我们自己覆写 createUI 撑住。 |
| #154 | 单盘存储优先级 | CLOSED 11-05 | 驱动解析与 RPC 不再绑死 eco 宿主 | 已接：偏移存盘上、挂载 = 主机 + 偏移。 |
| #153 | 合成确认页 CPU 档位角标 | CLOSED 11-04 | 一条 default + 哨兵 0→-1 | 两只枚举覆写 + 把 5 只 tier 注册进 NERegistries.ECO_TIER。 |
| #152 | 合成主机溢出档与并行阶梯 | CLOSED 11-12 (未交付) | 零交付。calculateOverclock 逐字节相同。 | 已拍板：F1 并行阶梯按我们自己的数字定稿，不再等上游。 |
| #151 | 动作栏 ABI | CLOSED 11-04 | 正式版恢复 13 参便利构造子（[13, 14] 并存） | 0 行——我们已按 14 参编译。 |
| #143 | 流体罐字段类型 | CLOSED 10-28 | 21.2.12 加了 getFluidTankHandler() 访问器 | 三处读全部换过去，用 HatchTankAccessorContractTest 钉住。 |
| #136 | 迁移自匹配吞样板 | CLOSED 10-25 | 三条都在 21.2.11 落地 | 行为面没跑过；重开需装回子类、答 true、补守恒测试、翻守卫。 |
| #128 | 样板迁移源开关 | CLOSED 10-23 | 新增 allowsPatternMigrationSource() 默认 false | 曾覆写 true，实测吞样板后撤回。现保持 false。 |
| #127 | IECOTier 缺 idle power / 构建定义 / 面板 | CLOSED 10-24 | 三条全落在 21.2.10 | 撤掉 3 只 Mixin；改用 ECOPowerProfiles + tier 覆写 + provider。 |

## 🔍 关键 Issue 踩坑复盘

**1. #152 的教训：不要替上游做数值平衡**

我们曾提过两档并行核心数值，被上游读出“低档想变强、来要资源”的意味，7 天后被协作者以“没说清为什么低档要和高档一样快”关掉。

结论：F1 并行阶梯按我们自己的数字定稿，不再等上游。

**2. #153 的教训：接口接上了，为什么还是显示 EC0？**

第一坑：守卫只扫了 SimplifyTier，而实际问的是 SimplifyCraftingTier。

第二坑：eco 的 Mixin 是用 NERegistries.ECO_TIER.getId(tier) 转 int 的。我们的普通枚举不在注册表里，返回 -1，导致覆写一次都不会被调。

最终解法：用 RegisterEvent 把 5 只 tier 注册进去，守卫先断言 byId(getId(tier)) == tier 再断 glyph。

**3. #155 的现状：半成品交付**

eco 只修了输入仓（改成从方块取描述键），输出仓仍硬编码。我们目前只能覆写 createUI 撑着。

**4. #143 的教训：字段变更是字节码破坏**

eco 21.2.11 把 ECOFluidInputHatchBlockEntity.tank 的声明类型从 FluidTank 换成了它自己的 LongFluidTank。这导致按旧版编译的附属在运行时直接 NoSuchFieldError。

解法：21.2.12 上游加了 getFluidTankHandler() 访问器。我们所有读取全换过去。

**5. #151 的现场：record 加分量 = 断点**

eco 21.2.15-beta 把 StorageHostActionUI$Config 从 13 个分量改成 14 个。虽然没删东西，但这直接导致 record 构造子签名变更，我们编译出的旧 13 参 invokespecial 一运行就报 NoSuchMethodError。

解法：上游恢复了 13 参构造子；我们已按新代码编好了。

**6. #136 的陷阱：为什么我们不要开迁移源开关？**

PatternStorageHost 同时被“可写目标缓存”和“源池闸门”收集。如果附属答 true，同一个容器就会同时出现在两处。报告路径 containsPatternInDomain 不排除来源格，导致“全网唯一副本”匹配到自己（吞样板）。

解法：我们自己的母线永远答 false（addonPatternBusStaysOutOfTheMigrationSourcePool）。

**7. #21 的教训：自己关单不等于上游交付**

#21 在 12-05 被我们自己按“完成”关掉，但 eco 那边一行没改。12-06 对着本地 `neoecoae-21.3.1-beta4.jar` 量过：`NEBlockEntity` 的方法表里没有 `shouldRefreshAppearance`，`updateState` / `updateCluster` 字节码里也没有 `isBuildInProgress` 调用；`isBuildInProgress()` 只存在于三个宿主 BE 和 `MultiBlockBuildController.Host`，重算路径根本不读它。所以升格期间要保持 `cluster=null`、外观 `formed=true`，还是只能靠那三只 Mixin 撑着。

这类“等不到就自己关”的单，状态要写清零交付，别和 #156、#127 那种真交付混在一起。三只 Mixin 的类头都留了撤销条件：哪天上游让重算路径认 `isBuildInProgress`，或者给出外观钩子，整组删掉，不要留双份。

## 📝 其他关键机制补充

CraftingServiceMixin.onGetRequestedAmount：曾经的死钩子（只改局部变量没改返回值）。上游已修，现为 @WrapOperation。

eco 21.2.10 没装闪电科技（ae2lt）会崩溃：上游作者重传修掉了（新 md5 444dcfc...）。解决方式是把 getstatic LightningKey.HIGH_VOLTAGE 挪进了独立小类，并加了 loaded("ae2lt") 判断。

IECOTier 缺 idle power 时的坑：getComponentIdlePower() 只在 tier != null 时替换基数。当时 20 台 BE 的 tier == null，单靠 tier 覆写会退回 eco 的 16.0。落法是 ECOPowerProfiles 命名空间 provider。

## 📌 #152 与 #151 的教训：Issue 必须简明扼要，拒绝大段水字

我们曾给上游提过包含大量公式、数值推演和长表格的 Issue（比如 #152 最初的正文高达 17KB，#151 高达 12KB）。结果就是维护者根本抓不住核心诉求，甚至可能导致 Issue 被直接关闭或搁置（如 #152 零交付关闭）。

最终定下的规矩：以后所有给上游的请求稿，一律先写精简版。格式固定为：一条现象 + 偏移读数 + 请求 bullet。

绝对不要在正文里做长表、发长篇大论的推导过程（这些留在本地草稿里自己看）。

经过精简后（#151 压到 2.5KB，#152 压到 6.8KB），沟通效率才真正提上来。F1 并行阶梯最终也不再等上游，直接按我们自己的数字定稿。
