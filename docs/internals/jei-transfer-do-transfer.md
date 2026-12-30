# JEI 传输处理器的 doTransfer 与预览发包

Issue #22：打开 AE2 样板编码终端后，仅仅在 JEI 里查看 L1 处理器装配室的配方、不点「+」，多人服就把玩家踢成 `disconnect.exceeded_packet_rate`；单人因为本地没有发包频率限制看不出来。问题出在 `ProcessorAssemblerTransferHandler.transferRecipe` 把最后两个参数误读成了 `simulate, handleErrors`，并用 `if (!simulate)` 决定要不要调用 AE2 的 `EncodingHelper.encodeProcessingRecipe`。

JEI 19.57 的 `IRecipeTransferHandler` 签名最后两参实际是 `maxTransfer, doTransfer`，`javap -v` 的局部变量表里第六个参数就叫 `doTransfer`，默认方法 `transferRecipe(IRecipeTransferContext, boolean)` 也是把它原样转给六参方法。`RecipeTransferButtonController.updateState()` 刷新「+」按钮状态时走 `RecipeTransferService.getTransferRecipeError()`，传的是 `(false, false)`；也就是说每次打开配方、切焦点、刷新按钮都在做一次"能否填入"的探测。旧代码的 `!false` 恒真，于是探测也真填了终端。

AE2 的 `EncodingHelper.encodeBestMatchingStacksIntoSlots` 对 `getProcessingInputSlots()` 和 `getProcessingOutputSlots()` 每一格发一个 `InventoryActionPacket(SET_FILTER, ...)`，连空槽也发，一次就是 9 + 3 = 12 个包，刷新几次就撞上服务端频率上限。修正只动参数名和判断：仅在 `doTransfer` 为真时调用 `EncodingHelper`，原料校验（空 tag 报用户错误）仍留在预览阶段，L1 和 EC9 两个分类共用这个 handler，一并生效。

`ProcessorAssemblerTransferHandlerTest` 用静态探针钉住这条边界：预览 `(false, false)` 时 `EncodingHelper` 与 `PacketDistributor` 零调用；点击 `(false, true)` 时按三份独立输入槽（含两份相同 ingredient，不合并）调用编码入口。探针停在 `EncodingHelper` 而不是让它真跑到底，是因为纯 JUnit 没有绑定 `ae2:wrapped_generic_stack`，AE2 的 `GenericStack.wrapInItemStack` 会在那里 NPE；发包本身由 AE2 负责，边界守住即可。

顺手扫过全仓 `@Override` 里带 boolean 参数的 23 个方法：除这里之外，名字叫 `simulate` 的只剩各处 `IItemHandler.insertItem` / `extractItem`（`TrinityReturnItemHandler` 按 `simulate ? Actionable.SIMULATE : Actionable.MODULATE` 转给 AE2，另几处是只读空库存），语义都是真模拟；`MeteoriteDissociatorBlockEntity.ReceiveOnlyBuffer.pay(int, boolean)` 是自家方法，唯一调用点传 `!apply` 也对齐；eco 的 `IHostPanelTextureProvider.getPanelTexture(..., active, hovered)`、`NEBlockEntity.updateState(boolean)` 等不含 simulate 语义。JEI/EMI 目录里带布尔参数的覆写只有本类这一处。
