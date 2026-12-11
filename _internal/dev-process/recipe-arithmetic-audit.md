# 配方行为与算术边界审计（2026-12-11 第四轮）

前三轮分别审了线程/同步/IO、架构与发布面、资产与数据闭合。这一轮看行为层：配方匹配、消耗与产物守恒，加上整数算术边界和异常降级路径。范围是两个配方类（`DissociationRecipe`、`ProcessorAssemblerRecipe`）、装配室与解离器的执行路径、以及全源码的除法 / 溢出 / catch 形状。**不改代码**。

## 结论

没有确认新的缺陷。几条路径的算术和守恒都做得很完整，比常见的 mod 实现更严：

**解离器消耗与产物（`MeteoriteDissociatorBlockEntity`）**：启动时按 `hasFluids → hasEnergy(simulate) → hasEnergy(apply) → drain → extractItem` 顺序，能量先模拟后实扣，避免"扣了 FE 却发现网格不够、白扣一次"。`hasEnergy` 里 FE 侧 `(int) Math.min(wantedFe, Integer.MAX_VALUE)` 封顶，超出部分从 AE 网格补，单次 cost 超过 int 上限也不会截断。产物走 `insertOrSpill`：输出槽塞不下就地 `Block.popResource` 掉在机器上方，不吞。`finishRun` 先把 `runningRecipe` 存成 id 而不是回查输入——核心已被消耗，回查会查不到而静默不出产，这个坑代码里明确绕开了。

**配方权重归一（`DissociationRecipe`）**：构造器拒绝空表、超 12 产物、NaN、总和 ≤0；归一化时把浮点余数交给最后一项，保证累计和恰好为 1，`roll` 的累计走不会掉出末端；`chosen == null` 还有兜底。`draws`/`perHit` 的 codec 限 1-64 / 1-640，`maxPerProduct()` 最大 40960，不会 int 溢出。现有 GameTest `dissociationTableLoadsAndNormalises` 覆盖了 1/1/1 归一、同种子确定性、全零拒绝、超量产物拒绝。

**装配室（`SimplifyAssemblerJob` + `SimplifyStonecuttingAssemblerBlockEntity`）**：`requestedRuns` 用取模校验输出能被每轮产量整除，不整除直接拒；`consumeJobInputs` 用 `Math.addExact`/`multiplyExact` 配 `catch (ArithmeticException)` 防溢出，`supplied != demanded` 保证不多拿少拿，`reserved` 用 `IdentityHashMap` 防同一 counter 被重复预留；可选 ingredient 用 `input.isValid` 判定，兼容 eco 的 component-insensitive 包装。产物守恒是完整的：`total - ejected - rest` 的 surplus 经 `deliverSurplus` 先入 AE 网格、塞不下再掉实体，不丢产物。`canRun` 把 L1 限成单 run、EC9 读配置 cap，run 数被压在 int 范围内，后面的 `multiplyExact` 安全。

**匹配算法（`ProcessorAssemblerRecipe.matchesUnits`）**：带回溯的一对一二分匹配，正确处理重复 ingredient 和带替代项的 unit（unit 是"一种物品"而非"一个槽"，AE2 会合并重复项）；规模 3-4，无性能隐患。`assign` 失败后复位 `taken[]`，无状态污染。

## 算术边界逐项复核

扫了 25 处除法，逐项确认分母来源：

- `EnergizedEnergyCellBlockEntity:61` 的 `getAECurrentPower()/maximum`：`maximum <= 0` 早退，无除零。
- `GuiGrooveAlignment` 两处 `(count+perRow-1)/perRow`：`perRow` 来自 switch 常量（1/2/3/9）或 `Math.max(1, count)`，不可能为 0。
- `ProcessorAssemblerScreen` 的进度百分比：`max > 0` 三元保护。
- `SimplifySingularityCellItem.bankOf`：`interval` 配置下限 60、上限 1<<24，不为 0；乘法有 `batches > Long.MAX_VALUE/batch` 上溢保护。
- `DissociationRecipe` 的 `weight/total`、`ProcessorAssemblerRecipes` 的除法：分母都在各自构造/Match 路径里先校验为正。

## 异常降级

生产代码里**没有** `catch (InterruptedException)`；GameTest 里的四处都正确调了 `Thread.currentThread().interrupt()` 恢复标志。上一轮记的 `TrinityCraftingExecutor` 中断标志瑕疵，实际落点在 GameTest（`NeoECOPrototypeGameTests.java:8892`），已经恢复，不用再改。

生产侧吞掉的 7 处异常都是"解析失败给默认值"的合理降级：`SimplifyTrinityControllerBlockEntity` 的任务字符串解析（给 0 / 无效目标 / 中文错误提示）、`LinkOutline` 的畸形脉冲（画出已解析的端点）、`StorageMatrixBuilder` 的非 storage kind（fall through 到 family material）、`FixedBlockEntityRenderersMixin` 的非标准缓存布局（返回 null 走兜底）、`TrinityCraftingExecutor` 的非法 item id（target=null）。都带注释说明为什么不抛。

## 一个观察项（不是缺陷）

**解离表负权重没被拒**。`DissociationRecipe` 的 `WEIGHTS_CODEC` 用裸 `Codec.DOUBLE`，构造器只拒 NaN 和总和 ≤0，不拒单个负数。写 `A:2, B:-1` 时总和为 1，归一化后 B 的 share 是 0（被 `Math.max(0, ...)` 截断），A 的 share 是 2.0——B 永远抽不中，A 独占全部产物，不崩溃也不产错物，只是"配置写错被静默吞掉"。写 `A:3, B:-1, C:-1` 时中间的 B share 为 -1，累计走倒退但 A 的 3.0 早已截获所有 pick，B 同样抽不中。

用纯计算探针复现了这个行为（不碰生产代码）：三种权重形状下 roll 的输出分别是全 A、全 A、正常的三分之一分布。影响面是整合包作者手改配方表时的输入校验，不是玩家可触发的崩溃，也没有错误产物风险。按 AGENTS §7"权重是份额不是概率"的精神，拒绝负份额更干净，但收益低、且要配控制组测试，优先级低于已有的两个低优先级项（`EnergizedMEChestScreen` 资源缺失 NPE、KubeJS 静态表运行时重载）。留给后续决定是否补 `Codec.doubleRange(0, ...)`。

## 验证

- `JAVA_HOME=F:/java ./gradlew test --offline`：66 份 XML、249 个测试，0 失败 0 错误，BUILD SUCCESSFUL（本轮没改代码，任务显示 6 up-to-date 是预期）。
- 负权重探针是纯 Python 复刻构造器归一 + roll 累计走，没有调用或修改生产代码，也没有落进 `tools/`。
- 本轮没有改任何源码、资源、构建脚本；没有控制组——结论是"实现已覆盖"，不是"修了什么"，按 AGENTS §9 不构造假红。
