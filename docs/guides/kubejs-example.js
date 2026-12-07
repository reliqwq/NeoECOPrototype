// Neo ECO Prototype / KubeJS 示例
// neoecoprototype 1.2.0，KubeJS 2101.7.2（1.21.1 NeoForge）
//
// startup_scripts 里的部分改完必须重启游戏，server_scripts 里的 /reload 就生效。
// 脚本注册的物品 id 都是 kubejs:<这里写的名字>。
// 化学品要 Mekanism + Applied Mekanistics，全能/量子要 AE2 Omni Cells；没装就把那几段删掉，不然启动会直接报错。

// startup_scripts
StartupEvents.registry('item', event => {

  // 有限矩阵：外壳和驱动器里的芯片按绑定类型自动选
  event.create('stone_matrix_1k', 'neoecoprototype:storage_matrix')
    .itemType('minecraft:stone')
    .size('1k')
    .displayName('1K 石头存储矩阵')

  event.create('water_matrix_4k', 'neoecoprototype:storage_matrix')
    .fluidType('minecraft:water')
    .size('4k')
    .displayName('4K 水存储矩阵')

  event.create('hydrogen_matrix_4k', 'neoecoprototype:storage_matrix')
    .chemicalType('mekanism:hydrogen')
    .size('4k')
    .displayName('4K 氢气存储矩阵')

  // 无限盘：绑一种类型，存进去融合，取出来无限
  event.create('infinite_glass', 'neoecoprototype:infinite_storage_matrix')
    .itemType('minecraft:glass')
    .displayName('无限玻璃存储矩阵')

  event.create('infinite_water', 'neoecoprototype:infinite_storage_matrix')
    .fluidType('minecraft:water')
    .displayName('无限水存储矩阵')

  // cellModel 要传 6x12x2 的芯片模型，塞整方块模型会在驱动器里穿模
  event.create('infinite_wool', 'neoecoprototype:infinite_storage_matrix')
    .itemType('minecraft:white_wool')
    .cellModel('neoecoprototype:block/cell/storage_cell_l1_pigmee')
    .displayName('无限羊毛存储矩阵')

  // 不走固定档位时，容量和类型数自己填
  event.create('pigmee_400_matrix', 'neoecoprototype:storage_matrix')
    .itemType('minecraft:gold_ingot')
    .material('pigmee')
    .bytes(256)
    .totalTypes(400)
    .displayName('猪咪定制矩阵 | 256B / 400类型')

  // type() 同时切后端和外观，universal 256 类，quantum 无限类
  event.create('universal_matrix_1k', 'neoecoprototype:storage_matrix')
    .itemType('minecraft:gold_ingot')
    .type('universal')
    .size('1k')
    .displayName('1K 全能矩阵 | 256类型')

  event.create('quantum_matrix_1k', 'neoecoprototype:storage_matrix')
    .itemType('minecraft:gold_ingot')
    .type('quantum')
    .size('1k')
    .displayName('1K 量子矩阵 | 无限类型')

  // parentModel + textures 会完全接管物品栏模型
  const custom = event.create('custom_look_matrix_1k', 'neoecoprototype:storage_matrix')
  custom.itemType('minecraft:diamond')
  custom.size('1k')
  custom.parentModel('minecraft:item/generated')
  custom.textures({
    layer0: 'neoecoprototype:item/storage_recolor/eco_item_cell_housing',
    layer1: 'neoecoprototype:item/storage_recolor/eco_cell_light_16m',
    layer2: 'neoecoprototype:item/storage_recolor/eco_cell_status_light'
  })
  custom.displayName('自定义外观 1K 钻石矩阵')

  // grows：只出不进，按世界刻长货。流体按 mB 算，要 128 桶得写 128000
  event.create('lava_grower', 'neoecoprototype:storage_matrix')
    .fluidType('minecraft:lava')
    .grows(128, 600)
    .displayName('熔岩自产矩阵 | 每 600 刻 128 mB')

  // 自产矩阵没有字节预算，bytes / size / totalTypes 都不能写
  event.create('hydrogen_grower', 'neoecoprototype:storage_matrix')
    .chemicalType('mekanism:hydrogen')
    .grows(1, 1200)
    .displayName('氢气自产矩阵 | 每 1200 刻 1')

  // eco 引擎的供给矩阵：不存东西，网络要就刷，推入的同类直接销毁。可绑多个，顺序就是 tooltip 里的顺序
  event.create('infinite_base_resources', 'neoecoprototype:eco_supply_cell')
    .suppliesFluid('minecraft:water')
    .supplies('minecraft:cobblestone')
    .suppliesFluid('minecraft:lava')
    .displayName('无限基础资源矩阵')

  // tier 是 eco 自己的档位，l4 / l6 / l9，默认 l9
  event.create('infinite_certus', 'neoecoprototype:eco_supply_cell')
    .supplies('ae2:certus_quartz_crystal')
    .tier('l4')
    .displayName('无限赛特斯石英矩阵')

  // 魔源、能量这类键用 suppliesKey，键对象从对应模组的 API 拿：
  // .suppliesKey(() => someModKey)

  // 闪存晶阵：1/4/6/9 四档，容量跟档位走。1 用 CE1R 的模型，4/6/9 用 eco 对应档位的模型
  event.create('flash_cell_1', 'neoecoprototype:computation_cell')
    .tier(1)
    .displayName('闪存晶阵 L1')
  event.create('flash_cell_9', 'neoecoprototype:computation_cell')
    .tier(9)
    .displayName('闪存晶阵 L9')
})

// 自定义数值核心：写在 registry('block')，不是 item。tier 是档位锚点（1/4/6/9），
// 决定哪档主机肯收；threads / accelerators / bytes / idlePower 各自可覆盖，不写取档位默认。
StartupEvents.registry('block', event => {
  event.create('fast_threading_core', 'neoecoprototype:computation_threading_core')
    .tier(1)
    .threads(64)
    .idlePower(7.5)
    .displayName('超速线程核心')

  event.create('big_parallel_core', 'neoecoprototype:computation_parallel_core')
    .tier(1)
    .accelerators(512)
    .displayName('大并行核心')

  event.create('cool_l6', 'neoecoprototype:computation_cooling_controller')
    .tier(6)
    .idlePower(4)
    .displayName('低功耗冷却控制器')
})

// 自定义合成核心：worker 占工作位，parallel_core 往并行池加数。
// tier 是档位锚点（1/4/6/9）；parallel 常驻，overclocked 在超频开关打开时叠加。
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

// 冷却液白名单：eco 的主机只认这里注册过的流体（凛冰溶液本来就在里面）。
// 只收流体 id，Mekanism 那种化学罐里的 infuse 不行；产物配方走 eco 自己的 neoecoae:cooling。
Coolants.register('minecraft:water')


// server_scripts
ServerEvents.recipes(event => {
  // 换配方先删旧的，避免 id 撞车
  event.remove({ id: 'neoecoprototype:simplify_storage_component_4m' })

  event.shaped('neoecoprototype:simplify_storage_component_4m', [
    'ADA',
    'BCB',
    'AEA'
  ], {
    A: 'minecraft:iron_ingot',
    B: 'neoecoprototype:simplify_storage_component_1m',
    C: 'ae2:quartz_glass',
    D: 'ae2:printed_engineering_processor',
    E: 'minecraft:gold_ingot'
  }).id('neoecoprototype:simplify_storage_component_4m')

  // 给上面脚本生成的矩阵补一条合成
  event.shaped('kubejs:stone_matrix_1k', ['AB', 'CD'], {
    A: 'ae2:quartz_glass',
    B: 'minecraft:stone',
    C: 'neoecoprototype:simplify_item_storage_matrix_housing',
    D: 'ae2:printed_logic_processor'
  }).id('kubejs:stone_matrix_1k_craft')

  // eco 的一体化工作站走原生 JSON，本模组没有自己的 recipe schema
  event.custom({
    type: 'neoecoae:integrated_working_station',
    energy: 10000,
    inputItems: [
      { item: 'neoecoprototype:simplify_storage_component_4m', count: 3 },
      { item: 'neoecoae:energized_superconductive_ingot', count: 26 },
      { item: 'neoecoae:superconducting_processor', count: 1 },
      { item: 'neoecoae:crystal_ingot', count: 1 }
    ],
    itemOutput: {
      id: 'neoecoae:eco_cell_component_16m',
      count: 1
    }
  })

  // 删工作站配方也是同一个写法
  event.remove({ id: 'neoecoprototype:integrated_working_station/simplify_storage_component_4m' })
})


// 调试命令：发全套测试矩阵（仅 OP）
ServerEvents.commandRegistry(event => {
  const TEST_MATRICES = [
    'kubejs:stone_matrix_1k',
    'kubejs:water_matrix_4k',
    'kubejs:hydrogen_matrix_4k',
    'kubejs:infinite_glass',
    'kubejs:infinite_water',
    'kubejs:infinite_wool',
    'kubejs:pigmee_400_matrix',
    'kubejs:universal_matrix_1k',
    'kubejs:quantum_matrix_1k',
    'kubejs:custom_look_matrix_1k',
    'kubejs:flash_cell_1',
    'kubejs:flash_cell_9'
  ]

  event.register(event.commands.literal('neoeco_matrix_example')
    .requires(source => source.hasPermission(2))
    .executes(ctx => {
      const player = ctx.source.player
      if (!player) return 0

      TEST_MATRICES.forEach(id => {
        const stack = Item.of(id)
        if (!stack.isEmpty()) {
          player.give(stack)
        }
      })
      return 1
    }))
})

// 几个常见坑：
// size() 只认 infinite/1k/4k/16k/64k/1m/4m；无限盘要 size('infinite') + tier('l1')，写别的当场报错。
// 用了 universal / quantum 但没装 Omni Cells 会报缺前置。
// 同一个名字写两次会 duplicate id。
// 绑定的物品 id 是延迟解析的，进世界第一次用到才查；报错里带脚本 id，照那个查就行。
