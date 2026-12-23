# 普通挖掘接口保留配置：掉落物必须带方块实体 id

2026-12-23 的一例整合包崩溃（AQS，ECOP 1.5.8）把这条钉死了。玩家把 `neoecoprototype:simplify_powered_me_interface` 放到地上，Molecular Manipulator 往方块实体里写了队伍 UUID（`NeoForgeData.molecularmanipulator_recipe_team`），随后用普通镐子挖掉。方块进掉落物、落到快捷栏第 6 格，存档时炸在 `Saving entity NBT`：

```
java.lang.IllegalStateException: Missing id for entity in: {
  NeoForgeData: {molecularmanipulator_recipe_team: [I; ...]},
  fuzzy_mode: "IGNORE_ALL",
  priority: 0
}
```

`InterfacePreserveDrop.attachState` 原来自己搭 NBT：`iface.saveAdditional(tag, registries)` 然后 `CustomData.of(tag)` 塞进 `DataComponents.BLOCK_ENTITY_DATA`。坏在 `saveAdditional` 只写自定义内容，**不写 `id`**——原版 `BlockEntity.saveWithId` 才调 `saveId` 把 `BlockEntityType.getKey(getType())` 写进 `"id"`。而 `BLOCK_ENTITY_DATA` 这个组件序列化用的是 `CustomData.CODEC_WITH_ID`，它在 `CODEC.validate(...)` 里要求 tag 必须有 `id`。只要 BE 有任何额外数据，掉落物就带上这个组件，存盘时必然抛异常；空 tag 时旧代码提前返回，所以平时看不出来，第三方往接口 BE 上挂数据才暴露。

修法不是自己补 `putString("id", ...)`，直接走原版 `BlockEntity.saveToItem(drop, registries)`。反编译 1.21.1 mapped jar 的链路是：

- `saveToItem` → `saveCustomOnly`（就是 `saveAdditional`，所以 `fuzzy_mode`、`priority`、升级、NeoForgeData 附件都在）→ `removeComponentsFromTag` → `BlockItem.setBlockEntityData(stack, getType(), tag)` → `collectComponents()` / `applyComponents(...)`
- `BlockItem.setBlockEntityData` 先 `tag.remove("id")` 清旧值，空 tag 则移除 `BLOCK_ENTITY_DATA` 组件，非空则调 `BlockEntity.addEntityType(tag, type)` 写进正确的 `id`，再 `CustomData.of(tag)`

这样 id 和组件都由原版维护，不需要我们猜字段。`WrenchHook.isDisassembling()` 那条分支不变：扳手拆解仍走 AE2 原样掉落的路径。

守卫是 GameTest `plainMinedInterfaceDropCarriesBlockEntityId`（batch `interface_preserve_drop`）：搭真实 powered interface → `setPriority(7)` 制造非空 BE 状态 → 调 `attachState` → 断言 `BLOCK_ENTITY_DATA` 里的 `id` 等于 `BlockEntityType.getKey(iface.getType())`，并用 `CustomData.CODEC_WITH_ID.encodeStart(NbtOps.INSTANCE, data)` 跑存盘时那一步校验。把 `attachState` 改回 `saveAdditional` + `CustomData.of` 就会红在缺 id 上。
