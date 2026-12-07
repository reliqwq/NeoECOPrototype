# 升格驱动的粒子：原版 dust 的可编辑副本

升格迁移（`MigrationManager.MigrationTask.particles()`）发射的是 `neoecoprototype:migration_spark`，注册的是**我们自己的粒子类型**，但贴图是原版 `minecraft:dust` 八帧 `generic_0..7` 的**逐字节原样副本**。所以现在看到的视觉效果和原版红石尘完全一样；区别是资源握在我们手里，以后想给升格做专属光效，改这份副本就行，不会波及其它 dust 粒子。

## 为什么要有自己的类型

`minecraft:dust` 的贴图定义在 `assets/minecraft/particles/dust.json`，列的是 `minecraft:generic_0..7`。直接在本模组放同名文件覆盖会改变**所有** dust 粒子——红石比较器、信标、各种原版尘都会跟着变。注册 `neoecoprototype:migration_spark` 之后，我们自己的 `particles/migration_spark.json` 只对这一个类型生效，后期改图不牵连别人。

## 三段接线

- **注册**：`NeoECOPrototype` 构造里监听 `RegisterEvent`，在 `Registries.PARTICLE_TYPE` 注册 `MigrationParticleType.INSTANCE`，id 是 `migration_spark`。`MigrationParticleOptions` 继承 `ScalableParticleOptionsBase`，带 `color`（Vector3f）和 `scale`，codec 和 streamCodec 都基于这两个字段。
- **客户端**：`NeoECOPrototypeClient.registerParticleProviders()` 用 `RegisterParticleProvidersEvent.registerSpriteSet()` 把 `MigrationParticle.Provider` 挂上。`Provider` 的构造收 `SpriteSet`（这正是 `registerSpriteSet` 注入的东西），`MigrationParticle` 继承 `DustParticleBase<MigrationParticleOptions>`，所以 `setSpriteFromAge()`、摩擦、速度、渲染类型全是原版 dust 的——只换了 sprite 来源。

**颜色是继承不来的**：`DustParticleBase` 的构造只读 options 的 `getScale()`，一行颜色都不碰。原版是 `DustParticle` 子类自己用 `randomizeColor()` 把 `DustParticleOptions.getColor()` 写进 `rCol/gCol/bCol`。我们最初只继承基类没抄这段，结果 L4/L6/L9 全渲染成默认白色——opts 里的颜色一路传到了客户端，但渲染器根本没读。修法照抄原版：`float shade = random.nextFloat() * 0.4F + 0.6F`，再对 `color.x/y/z()` 各调一次 `randomizeColor(分量, shade)` 赋给三个 colour 字段。`MigrationParticleResourcesTest.rendererSeedsRgbFromTheOptions` 用字节码数 `randomizeColor` 三次调用和三次 `PUTFIELD rCol/gCol/bCol`，专门钉这个坑。
- **发送**：`MigrationManager.particles()` 构造 `MigrationParticleOptions` 交给 `level.sendParticles()`，服务端广播，客户端无额外网络代码。颜色仍按目标档位取 `SimplifyMigrationDriveItem.targetTierColor()`：L4 蓝 `0x80AEFF`、L6 橙 `0xE57E39`、L9 紫 `0xB379E0`，未知档兜底浅蓝 `0x79D9FF`。

## 资源与帧序

`assets/neoecoprototype/particles/migration_spark.json` 列八帧 `neoecoprototype:migration_spark_7` 到 `_0`，对应 `textures/particle/migration_spark_0.png` 到 `_7.png`。

- **8×8**，原版 `generic_0..7` 的逐字节副本。`generic_7` 是 1-bit 调色板 PNG、`generic_0` 是 8-bit RGBA，格式不一，复制时原样保留，别重存成统一格式。
- **JSON 里是倒序 7→0**，和原版 `dust.json` 完全一致。`DustParticleBase.tick()` 的 `setSpriteFromAge()` 从索引 0 往后走，原版第一帧就是 `generic_7`（大），最后一帧 `generic_0`（小）。我第一版自制贴图时列成正序 0→7 是配合自制的帧内容；现在换成原版副本，必须跟着原版倒序，否则动画会反过来。
- 贴图本身**不带档位色**，颜色由 `MigrationParticleOptions.color` 运行时给，不烘进 PNG。

## 为什么守卫分两处

GameTest 跑在专用服务端，`RegisterParticleProvidersEvent` 永不触发，粒子贴图错了也照过。所以守卫拆开：

- `migrationSparkParticleIsRegistered`（GameTest）：确认类型注册进 registry、options 的 `getType()` 指向它、codec 往返不丢字段。
- `MigrationParticleResourcesTest`（JUnit）：读资源文件确认八帧都在、尺寸 8×8、没有借原版 sprite、注册 id 与资源文件名一致、客户端字节码确实注册了 `registerSpriteSet`、渲染器确实把 options 的 RGB 写进三个 colour 字段；另外钉住八帧的 md5，明确"现在是原版拷贝，改图是有意为之，改了就更新指纹"。

改粒子外观时先看这两处再动代码，别等到客户端看到紫黑方块才查。

## 变更历史

- 2026-12-07 先做过一版自制的 16×16 菱形光点粒子（`35e8251`），实机观感差，用 `5ea8f7b` 回退，改为原版 dust 的原样副本 + 自己的粒子类型。工作区副本在 `贴图工作区/升格粒子贴图_2026-12-07/`（gitignore），含尺寸/帧序/色板清单。
- 同日发现所有档位都显示同一个颜色：漏抄了原版 `DustParticle` 的 `rCol/gCol/bCol` 初始化，`DustParticleBase` 不会替子类做这件事。补上颜色播种并加字节码守卫。
