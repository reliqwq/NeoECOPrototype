# 升格驱动的粒子：自己的 dust 贴图

升格迁移（`MigrationManager.MigrationTask.particles()`）发射的是**我们自己的粒子类型** `neoecoprototype:migration_spark`，不再用原版 `minecraft:dust`。行为和 dust 一样（颜色、scale、淡出），但贴图独立——改它不影响红石比较器、信标等任何原版尘粒子。

## 为什么不能改原版贴图

`minecraft:dust` 的贴图定义在 `assets/minecraft/particles/dust.json`，列的是 `minecraft:generic_0..7` 八张 sprite。在本模组里放同名文件覆盖会改变**所有** dust 粒子的外观，不是只改升格驱动。要只影响自己，就得注册自己的 `ParticleType`、自己的 JSON、自己的贴图。

## 三段接线

- **注册**：`NeoECOPrototype` 构造里监听 `RegisterEvent`，在 `Registries.PARTICLE_TYPE` 注册 `MigrationParticleType.INSTANCE`，id 是 `migration_spark`。`MigrationParticleOptions` 继承 `ScalableParticleOptionsBase`，带 `color`（Vector3f）和 `scale`，codec 和 streamCodec 都基于这两个字段。
- **客户端**：`NeoECOPrototypeClient.registerParticleProviders()` 用 `RegisterParticleProvidersEvent.registerSpriteSet()` 把 `MigrationParticle.Provider` 挂上。`Provider` 的构造收 `SpriteSet`（这正是 `registerSpriteSet` 注入的东西），`MigrationParticle` 继承 `DustParticleBase<MigrationParticleOptions>`，所以 `setSpriteFromAge()`、摩擦、速度、渲染类型全是原版 dust 的——我们只换了 sprite 来源。
- **发送**：`MigrationManager.particles()` 构造 `MigrationParticleOptions` 交给 `level.sendParticles()`，服务端广播，客户端无额外网络代码。颜色仍按目标档位取 `SimplifyMigrationDriveItem.targetTierColor()`：L4 蓝 `0x80AEFF`、L6 橙 `0xE57E39`、L9 紫 `0xB379E0`，未知档兜底浅蓝 `0x79D9FF`。

## 资源

`assets/neoecoprototype/particles/migration_spark.json` 列八帧 `neoecoprototype:migration_spark_0..7`，对应 `textures/particle/migration_spark_0.png` 到 `_7.png`（16×16 RGBA，白色菱形光点，帧号越大越小越淡）。粒子引擎按类型 registry id 找 `particles/<path>.json`，所以类型 id 和 JSON 文件名必须同名。

## 为什么守卫分两处

GameTest 跑在专用服务端，`RegisterParticleProvidersEvent` 永不触发，粒子贴图错了也照过。所以守卫拆开：

- `migrationSparkParticleIsRegistered`（GameTest）：确认类型注册进 registry、options 的 `getType()` 指向它、codec 往返不丢字段。
- `MigrationParticleResourcesTest`（JUnit）：读资源文件确认八帧都有对应 PNG、尺寸正确、没有借原版 sprite；读客户端字节码确认 `registerSpriteSet` 真的注册了 provider、类型 id 和资源文件名一致。

改粒子外观时先看这两处再动代码，别等到客户端看到紫黑方块才查。
