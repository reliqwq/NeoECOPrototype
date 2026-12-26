# L1 处理器装配器：自定义配方指南

L1 处理器装配器本质上是 AE2 分子装配室的绿色变体。它的界面、九宫格、升级卡槽和进度动画全部沿用 AE2 原生逻辑。

它唯一的特殊之处在于：允许通过处理样板（Processing Pattern）执行自定义的装配配方。原版 AE2 装配室会拒收处理样板，而 L1 装配器只要能在配方表里匹配到对应组合，就会照常执行合成。

这里要先分清两台机器，下面很多行为只属于其中一台：

- **L1 处理器装配器**（`neoecoprototype:simplify_stonecutting_assembler`）：基础并行每周期最多做 4 份。认 JSON / 数据包配方（压印器推导仍归 L1-EC9）；一次要 N 份（N > 4）的样板整张拒收。代价是周期拉长 200%（5 个升级槽：不装卡 30 刻，满 5 张速度卡 6 刻），每刻抽电不变，做一份的总耗电也是原来的 3 倍。
- **L1-EC9 处理器装配室**（`neoecoprototype:ec9_processor_assembler`）：进阶型号，按批量执行（默认每周期最多 64 份，配置上限 192），进度曲线沿用 AE2（6 个升级槽：不装卡 10 刻，满 6 张速度卡 1 刻；第 6 档为本项目扩展）。`ECOP - 结构扩容卡`也由它制作，另有一条空迁移驱动的无序合成。

两台机器都只会处理能匹配到装配器配方的样板。对不上的样板（无论是处理样板还是原版合成样板）都会被直接拒收。

## 1. 玩家怎么用？

装配室有两条上料方式，可以一起用：

1. **AE2 自动上料**：在装配器旁边放一个样板供应器（AE2 原版或本模组的 L1 供应器都行），在编码终端里编一张处理样板，包含 3~4 样原料和 1 个输出（JEI 的 `+` 号可一键编码）。网络请求该物品时，供应器推料，机器合成，产物回传网络。
2. **手动装料**：直接对着装配室打开界面，把 3~4 样原料放进九宫格。材料一旦能匹配某条配方，机器就自动开始合成，不用 AE2 下单；产物进右下角输出槽，取走即可。L1 一批消耗 min(各非空原料槽数量, 4) 份；L1-EC9 一批消耗 min(各非空原料槽数量) 份（封顶 processor_assembler_max_runs_per_cycle，默认 64），单批仍只花一个周期。凑不齐一整份的零头留在原槽里，不从网络补料也不吞料，取回随时可以。机器需要通电才会开工，断电时材料留在格子里。

配方是无序匹配的：原料在哪个槽位都可以；手动装料时写同种材料多份不会当作多份原料（一格算一份）。

L1 基础并行每周期最多 4 份（手动装料同样每批最多 4 份，超过 4 份的样板整张拒收）。要更大批量换 L1-EC9——手动装一组材料进去，能凑出多少整份就一批做完多少份（封顶配置值）。

## 2. 配方来源与推导规则

机器的配方有两个来源：本模组内置 / 数据包提供的 JSON，以及从 AE2 压印器自动推导。

**从压印器推导（自动，两台机器都跑）**：

装配器会自动扫描 `ae2:inscriber` 的压印配方：

- 只取 `mode == press` 且输入槽有物品的配方；
- 把"印刷件"（如 `printed_silicon`）自动替换成生产它所用的材料（如硅）；
- 一次压出多个的批量压印配方会被忽略，防止材料成本算不平；
- 同一个印刷件有多条 1:1 来源时不猜，保留印刷件本身；
- JSON 优先：JSON 里已有同产物配方时，不再用推导的。

两台机器都能匹配推导出的配方，区别只在批量和速度（见上文）。

**内置配方（14 条）**：包含 AE2 处理器、本模组的高级组件、以及三个 Fumo 玩偶（彩蛋）等；其中过载处理器一条要装 AE2 闪电科技才加载，结构扩容卡一条只有 L1-EC9 能做。具体组合去游戏内 JEI / EMI 查看。

五种处理器（`#` 开头的是标签，其余是物品 ID）：

```text
#c:silicon + minecraft:redstone + #c:ingots/gold
    -> ae2:logic_processor

#c:silicon + minecraft:redstone + ae2:certus_quartz_crystal
    -> ae2:calculation_processor

#c:silicon + minecraft:redstone + #c:gems/diamond
    -> ae2:engineering_processor

neoecoae:energized_superconductive_ingot + #c:silicon + neoecoae:crystal_matrix
    -> neoecoae:superconducting_processor

#c:silicon + minecraft:redstone + ae2lt:overload_crystal
    -> ae2lt:overload_processor        （装了 AE2 闪电科技才有这一条）
```

过载处理器另有一条压印器推导路径（`ae2lt:overload_circuit_board + 红石 + 硅`），两条各自匹配自己的原料，不冲突。

## 3. JSON 配方格式

自定义配方（推荐整合包使用）放在 `data/<命名空间>/recipe/processor_assembler/`。只给 L1-EC9 的配方放 `data/<命名空间>/recipe/ec9_processor_assembler/`，L1 装配室、L1 集成工作站升级卡和 L1 的 JEI / EMI 页面都不会列出它。

| 字段 | 必填 | 说明 |
| --- | --- | --- |
| `type` | 是 | 固定为 `neoecoprototype:processor_assembler` |
| `ingredients` | 是 | 3 或 4 个原料数组（支持 `item`、`tag` 或数组） |
| `result` | 是 | 输出物品，格式 `{ "id": "...", "count": N }` |

加工时长由机器本身的时序和速度卡决定，JSON 里不需要写时间。进度条满值是 100，每刻按 `速度档位 ÷ 机器因子` 累计，到 100 即完成。EC9（无因子）：不装卡每刻 +10 → 10 刻，6 张速度卡每刻 +100 → 1 刻。L1（因子 1/3）：不装卡 30 刻，5 张速度卡每刻 +50/3 → 6 刻。

最小示例：

```json
{
  "type": "neoecoprototype:processor_assembler",
  "ingredients": [
    { "tag": "c:silicon" },
    { "item": "minecraft:redstone" },
    { "item": "minecraft:gold_ingot" }
  ],
  "result": { "id": "ae2:logic_processor", "count": 1 }
}
```

## 4. KubeJS 支持

可以动态增删配方。目前不支持快捷 builder 语法（如 `event.recipes.neoecoprototype...`），必须用原生的 `event.custom`。

新增：

```js
ServerEvents.recipes(event => {
  event.custom({
    type: 'neoecoprototype:processor_assembler',
    ingredients: [
      { item: 'ae2:silicon' },
      { item: 'minecraft:redstone' },
      { item: 'minecraft:emerald' }
    ],
    result: { id: 'ae2:engineering_processor', count: 1 }
  })
})
```

删除，支持按 ID、产物或输入：

```js
ServerEvents.recipes(event => {
  event.remove({ id: 'neoecoprototype:processor_assembler/calculation_processor' })
  event.remove({ type: 'neoecoprototype:processor_assembler', output: 'ae2:logic_processor' })
  event.remove({ type: 'neoecoprototype:processor_assembler', input: 'minecraft:diamond' })
})
```

`event.remove` 只作用于数据包来源的配方。

⚠️ KubeJS 管不到压印器推导：推导是运行时扫描 `ae2:inscriber` 得到的，`event.remove` 删不掉它。要彻底禁用某个处理器，用服务端配置的 `disabled_processor_recipes` 黑名单。

## 5. 服务端配置与限制

| 配置项 | 默认 | 作用 |
| --- | --- | --- |
| `derive_processor_recipes_from_inscriber` | `true` | 设为 `false` 关闭压印器自动推导（只影响 L1-EC9） |
| `disabled_processor_recipes` | `[]` | 按输出物品 ID 禁用，对 JSON 和推导同时生效 |
| `processor_assembler_max_runs_per_cycle` | `64`（上限 `192`） | L1-EC9 一个周期最多处理的份数；L1 固定上限 4 份，不看这项 |

⚠️ `disabled_processor_recipes` 只比对**物品**产物，判定前先看 `hasItemOutput()`。只产流体的配方（如三雪球 → 细雪流体 `neoecoprototype:powder_snow`）没有 `result` 物品，会被整段跳过，写进黑名单也不生效；这类只能按 ID 用 KubeJS `event.remove({ id: 'neoecoprototype:processor_assembler/snowballs_to_powder_snow' })` 删。细雪桶是物品（`minecraft:powder_snow_bucket`），可以直接填进黑名单。

`processor_assembler_max_runs_per_cycle` 限的是份数（样板输出量 ÷ 配方 `result.count`），不是原料个数。L1-EC9 请求份数超过此值会整张拒收，原料退回网络（静默，不留日志）。默认 64 是因为一次弹出最多 1 组（64 个）；调大后超出组数的部分会自动塞进 ME 网络。上限 192 来自配方形状：三原料配方每份吃 3 个，九格摆得下 9 × 64 = 576 个，正好 192 份。

⚠️ 老存档注意：NeoForge 不会覆盖已存在的配置文件。老整合包里 `derive_processor_recipes_from_inscriber` 若是 `false`，请手动改回 `true`；若 `processor_assembler_max_runs_per_cycle` 被改成过 128，也建议退回 64。

## 6. 机器行为

- **样板匹配**：机器按输出物品查找配方。同一种输出只会用第一条匹配的配方（别写多条冲突的）。样板输出量必须是 `result.count` 的整数倍，且所有输入槽的数量必须能被执行次数整除。
- **拒收是静默的**：样板对不上配方、超过上限或原料不精确匹配时整批退回网络，不留日志。
- **产物溢出**：一次循环交出的产物最多一组（受该物品最大堆叠数限制）。L1-EC9 批量时装不下的部分直接进 ME 网络，网络不收就掉在机器旁边；输入里的容器物品（如桶）不返还。
- **升级卡**：兼容 AE2 的速度卡和能耗卡。
- **大型集成工作站**：在 eco 的大型集成工作站里装上 `L1装配室集成工作站升级卡`，这批配方会作为一个模块族在工站里运行（按 64 次执行一批结算，每批共 64 AE 耗电，受工作站自身超频影响）；压印器推导配方不属于这个模块族。
