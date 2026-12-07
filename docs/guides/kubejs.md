# KubeJS 支持

KubeJS 可选。装上之后能用脚本造矩阵、改配方，脚本注册的物品 id 都是 `kubejs:<你写的名字>`。

脚本放 `kubejs/startup_scripts/` 的话改完必须重启，物品注册只在这一阶段跑；放 `kubejs/server_scripts/` 的配方改动 `/reload` 就生效。示例：[`docs/guides/kubejs-example.js`](kubejs-example.js)。

## 造矩阵

### 无限存储矩阵

`neoecoprototype:infinite_storage_matrix` 绑一种物品或流体：存进去直接融合，取出来无限，L1 级、待机 8 AE/t，装进驱动器就拆不下来。

```js
StartupEvents.registry('item', event => {
  event.create('infinite_dirt', 'neoecoprototype:infinite_storage_matrix')
       .itemType('minecraft:dirt')
       .displayName('无限泥土矩阵')

  event.create('infinite_water', 'neoecoprototype:infinite_storage_matrix')
       .fluidType('minecraft:water')
       .displayName('无限水矩阵')
})
```

外观默认跟着绑定类型走，`.material(...)` 可以强制换壳，`.cellModel(...)` 换驱动器里的芯片——后者传 6x12x2 的芯片模型，整方块模型会穿模。这个 builder 只认 `size('infinite')` 和 `tier('l1')`，写别的当场报错。

### 有限矩阵

`neoecoprototype:storage_matrix` 造普通的物品、流体、化学品盘：

```js
StartupEvents.registry('item', event => {
  event.create('hydrogen_matrix_4k', 'neoecoprototype:storage_matrix')
       .chemicalType('mekanism:hydrogen')
       .size('4k')
       .displayName('4K 氢气矩阵')

  event.create('stone_matrix_1k', 'neoecoprototype:storage_matrix')
       .itemType('minecraft:stone')
       .size('1k')
})
```

只有无限档（`size('infinite')`）绑定具体物品或流体；有限档写 `itemType(...)` 只决定外壳，不限定存什么——做出来是通用盘，默认能装 256 种类型，绑定会被忽略。容量用 `.size('1k')`，成品盘那种多 25% 的容量写 `.bytes(1280)`。类型上限用 `.totalTypes(n)` 改，填满类型只占 20% 容量。

化学品要 Mekanism 和 Applied Mekanistics；`.type('universal')` 和 `.type('quantum')` 要 AE2 Omni Cells。带分区表的矩阵都认模糊卡和反转卡；溢流销毁卡小宗矩阵（3/10 类型上限）不收，其他族包括全能和量子都收。

### 自产矩阵

`.grows(单批产量, 间隔刻)` 造出来的是只出不进的矩阵，插进驱动器、被网络问过库存之后按世界刻自己长货。本模组的奇点矩阵也是这么注册出来的。

```js
StartupEvents.registry('item', event => {
  event.create('lava_grower', 'neoecoprototype:storage_matrix')
       .fluidType('minecraft:lava')
       .grows(128, 600) // 每 600 刻 128 mB 岩浆
       .displayName('熔岩自产矩阵')
})
```

两个参数必须为正，这是脚本自己的数字，不读服务端配置。产量按绑定 key 的计量单位算：物品按个，流体按 mB；128 桶岩浆对应 128000。往里推东西一律拒收；放背包里不算进度。库存没有上限，长到 `long` 顶就饱和、不回绕。它没有字节预算，`bytes(...)` / `size(...)` / `totalTypes(...)` 都会被拒绝；不写 `material` 时默认穿无限家族的银灰外壳。

### 无限供给矩阵

`neoecoprototype:eco_supply_cell` 用的是 eco 的 `ECOInfiniteResourceCell` 引擎，跟上面的无限盘不是一回事：它不存东西，网络需要时直接刷出来，推进来的同类资源直接销毁，别的键不收。

```js
const MekanismAPI = Java.loadClass('mekanism.api.MekanismAPI')
const ChemicalStack = Java.loadClass('mekanism.api.chemical.ChemicalStack')
const MekanismKey = Java.loadClass('me.ramidzkh.mekae2.ae2.MekanismKey')
const ResourceLocation = Java.loadClass('net.minecraft.resources.ResourceLocation')

StartupEvents.registry('item', event => {
  event.create('base_resources', 'neoecoprototype:eco_supply_cell')
    .supplies('minecraft:redstone')
    .suppliesFluid('minecraft:milk')
    .suppliesKey(() => MekanismKey.of(new ChemicalStack(
      MekanismAPI.CHEMICAL_REGISTRY.get(ResourceLocation.parse('mekanism:antimatter')), 1)))
    .displayName('基础资源无限供给矩阵')
})
```

`.supplies()` / `.suppliesFluid()` 可以绑多个，顺序就是 tooltip 里的顺序。id 是延迟解析的，可以绑比脚本更晚注册的物品；写错了只是 tooltip 变红、日志里报错，不会崩游戏。魔源、能量这类既不是物品也不是流体的键用 `.suppliesKey(() => key)`，键对象得从对应模组的 API 拿，裸 id 造不出来。三种绑法可以混用，引擎不看键的类型。

`.tier('l4'/'l6'/'l9')` 选的是 eco 自己的档位（默认 l9），只影响每类型成本和待机耗电：

| 档位 | 每类型成本 | 待机耗电 |
|---|---|---|
| `l4` | 8192 字节 | 16 AE/t |
| `l6` | 16384 字节 | 64 AE/t |
| `l9` | 32768 字节 | 256 AE/t |

这张表是 eco 引擎的数字（21.2.16 读数），换版本会跟着变。eco 自己没注册 builder 类型，脚本在它那边只能写配方，这个入口由本模组提供。Java 侧加有限矩阵用 `StorageMatrixDefinition` 和 `StorageMatrixRegistration`；builder 方法都带 `@Info` 注释，装了 ProbeJS 会在 VSCode 里直接补全。

## 闪存晶阵

`neoecoprototype:computation_cell` 造 eco 计算主机用的存储晶阵，`.tier(...)` 传 **1 / 4 / 6 / 9**，容量直接取该档位的 `getCPUTotalBytes()`——1 档走服务端配置（`l1_computation.cpu_total_bytes`），4/6/9 取 eco 自己的档位数字。

```js
event.create('flash_cell_9', 'neoecoprototype:computation_cell')
  .tier(9)
  .displayName('闪存晶阵 L9')
```

模型按档位自动选：1 档用 **CE1R**（`energized_computation_cell_4m`）那套——背包图标和驱动器里的 `cell_l4` 都跟它一致；4/6/9 用 eco 已经注册的 `neoecoae:block/compute/cell_l4|l6|l9`。注意 1 档和 4 档的驱动内模型同名不同源：前者是 `neoecoprototype:block/computation_cell/cell_l4`（我们的 CE1R），后者是 `neoecoae:block/compute/cell_l4`（eco 的 L4）。想自己换，`.inventoryModel(id)` 改背包图标，`.cellModel(normal, formed)` 改驱动器里的两张（-formed 是工作中那张）。传别的档位当场报错，不会悄悄落到默认档。

## 自定义数值核心

三个 builder 造计算核心方块，脚本能自己定数值，不是只能选档位：

- `neoecoprototype:computation_threading_core` — 线程核心，占面板中排
- `neoecoprototype:computation_parallel_core` — 并行核心，占面板上下两排
- `neoecoprototype:computation_cooling_controller` — 冷却控制器，占主机外那一格

脚本写在 `StartupEvents.registry('block', ...)`，不是 `item`——这三个造的是方块，BlockItem 自动生成。

```js
StartupEvents.registry('block', event => {
  event.create('fast_threading_core', 'neoecoprototype:computation_threading_core')
    .tier(1)
    .threads(64)
    .idlePower(7.5)
    .displayName('超速线程核心')

  event.create('big_parallel_core', 'neoecoprototype:computation_parallel_core')
    .tier(1)
    .accelerators(512)
    .bytes(1073741824)
    .displayName('大并行核心')
})
```

`.tier(1/4/6/9)` 是**档位锚点**，决定哪档主机肯收这个核心——eco 的 `supportsComponentTier` 只比这个数字。锚点不能写别的数。四个数值各自可覆盖，不写就取锚点档位的默认：

| 方法 | 改什么 | 默认取自 |
|---|---|---|
| `.threads(n)` | 线程数，至少 1 | 锚点的 `getCPUThreads()` |
| `.accelerators(n)` | 并行数，不能为负 | 锚点的 `getCPUAccelerators()` |
| `.bytes(n)` | 晶阵字节，必须为正 | 锚点的 `getCPUTotalBytes()` |
| `.idlePower(n)` | 待机 AE/t，有限非负数 | 锚点的 `getComponentIdlePower()` |

其余字段（存储字节、耗电上限、面板角标、主机标记贴图、覆盖贴图）都跟着锚点走，脚本改不了——它们决定机器长什么样、摆在哪个档位，不该被单个核心带偏。数值是造方块时定死的，换档位得建新条目。

造出来的核心跟内置核心是同一族方块类，能直接装进 L1 面板成型；升级卡也认它是自己人，不会当成外来块拒绝。外观自动指向对应档位的真实核心模型——L1 用我们的 L1 那套，4/6/9 用 eco 的；背包图标同理。想换成自己的贴图，用资源包覆盖 `neoecoprototype:block/computation_core/...` 或 `neoecoae:...` 那条模型路径，不用动脚本。

## 自定义合成核心

两个 builder 造合成子系统的核心方块，脚本能定数值：

- `neoecoprototype:crafting_worker` — 工作核心，占机器里的工作位，决定同时跑几个工作线程
- `neoecoprototype:crafting_parallel_core` — 并行核心，占上下两排，往 CPU 的并行池里加数

```js
StartupEvents.registry('block', event => {
  event.create('fast_worker', 'neoecoprototype:crafting_worker')
    .tier(1)
    .idlePower(2.5)
    .displayName('低功耗工作核心')

  event.create('big_parallel', 'neoecoprototype:crafting_parallel_core')
    .tier(1)
    .parallel(64)
    .overclocked(128)
    .idlePower(6)
    .displayName('大并行核心')
})
```

| 方法 | 改什么 | 适用 |
|---|---|---|
| `.tier(1/4/6/9)` | 档位锚点，决定哪档主机肯收 | 两者 |
| `.idlePower(n)` | 待机 AE/t，有限非负数 | 两者 |
| `.parallel(n)` | 每块加多少基础并行 | 仅并行核心 |
| `.overclocked(n)` | 超频开关打开时额外叠加的并行 | 仅并行核心 |

eco 读并行的方式是**相加**：`crafterParallel` 常驻，网络超频开关打开时再把 `overclockedCrafterParallel` 叠上去，不是替换。锚点决定身份与面板外观，其余字段（CPU 线程、存储字节、贴图）都跟着锚点走。数值是造方块时定死的。

造出来的方块是 eco 核心的同类，算进 CPU 的并行池和耗电——我们的 L1 calculator 判据已扩展成认脚本核心，不用改判定表。外观自动指向现成的 L1 模型，想换贴图用资源包覆盖对应模型路径。

注意 `.parallel()` 跟你熟悉的 AE2 crafting unit 协处理器不是一回事：那套每块硬上限 16，走的是 AE2 原生 CPU；这里走 eco 的合成子系统，并行数不受 16 限制，档位决定量级。

## 冷却液注册

`Coolants` 是 startup 脚本里的全局对象，薄封装 eco 的 `ECOVirtualCraftingCoolantRegistry`：

```js
Coolants.register('minecraft:water')
Coolants.unregister('minecraft:water')
Coolants.contains('minecraft:water')  // true
```

只收**流体** id——eco 的 `isAllowed(FluidStack)` 拿 `BuiltInRegistries.FLUID` 的键比对，化学品罐里的 infuse 注册不进去。凛冰溶液（`neoecoae:cryotheum_solution`）本来就允许，`contains` 也答 true。要不要把某种流体当冷却液，由上面的白名单决定；「冷却后产出什么、耗多少冷却值」是 eco 自己的 `neoecoae:cooling` 配方 schema，两边互不干涉。

## 改配方与工作站

改配方先删旧的再注册，避免 id 撞车：

```js
ServerEvents.recipes(event => {
  event.remove({ id: 'neoecoprototype:simplify_storage_component_4m' })

  event.shaped('neoecoprototype:simplify_storage_component_4m', [
    'ADA', 'BCB', 'AEA'
  ], {
    A: 'minecraft:iron_ingot',
    B: 'neoecoprototype:simplify_storage_component_1m',
    C: 'ae2:quartz_glass',
    D: 'ae2:printed_engineering_processor',
    E: 'minecraft:gold_ingot'
  })
})
```

eco 的一体化工作站配方走原生 JSON，用 `event.custom`：

```js
ServerEvents.recipes(event => {
  event.custom({
    type: 'neoecoae:integrated_working_station',
    energy: 10000,
    inputItems: [
      { item: 'neoecoprototype:simplify_storage_component_4m', count: 3 },
      { item: 'neoecoae:energized_superconductive_ingot', count: 26 },
      { item: 'neoecoae:superconducting_processor', count: 1 },
      { item: 'neoecoae:crystal_ingot', count: 1 }
    ],
    itemOutput: { id: 'neoecoae:eco_cell_component_16m', count: 1 }
  })
})
```

删工作站配方也是 `event.remove({ id: '...' })`。具体物品 id 去 `src/main/resources/data/neoecoprototype/recipe` 翻。

## 贴图

矩阵贴图不在游戏里换，用仓库里的离线工具：装好 Pillow（`python -m pip install pillow`）后运行

```powershell
python tools/generate_matrix_textures.py tools/matrix_textures.json
```

源颜色和目标色容差在 `tools/matrix_textures.json` 里改。它只替换指定颜色，保留黑边和透明像素；也只生成贴图，加新矩阵还是得去 Java 里注册。

## 档位

内置配方档位物品、流体、化学品统一，都是 1k / 16k / 64k / 1m / 4m 五档，没有 4k。化学品以前有个 4k 半成品，只能 `/give`，没配方、贴图里也没留颜色，已经删了。脚本注册矩阵不受这套档位限制，`.size('4k')` 照样能用——上面示例里的 `hydrogen_matrix_4k` 就是这么来的。

## 脚本的边界

脚本能改的是内容：绑什么、多大容量、什么材质、怎么合成、材料平衡。AE2 菜单语义、L1 接口排版坐标、机器被动发电、升级卡关联、多方块结构判定都在 Java 里，脚本改不了这些。
