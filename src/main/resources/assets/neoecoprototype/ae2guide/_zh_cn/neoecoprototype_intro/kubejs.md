---
navigation:
  title: KubeJS 支持
  icon: neoecoprototype:simplify_small_bulk_expansion_card
  position: 40
  parent: neoecoprototype_intro/index.md
---

# KubeJS 支持

KubeJS 是可选模组，装了才有下面这些。

| 能做什么 | 入口 |
|----------|------|
| 注册自定义存储矩阵 | 启动脚本，四种 builder 类型：`neoecoprototype:storage_matrix`、`neoecoprototype:infinite_storage_matrix`、`neoecoprototype:eco_supply_cell`、`neoecoprototype:computation_cell`；可设容量、类型数、材质、绑定资源 |
| 自产矩阵注册支持 | 同一个 builder 加 `.grows(单批产量, 间隔刻)`：支持化学品、流体、闪电等 ae2 的 key 类型 |
| 增删改本模组配方 | 服务端脚本；处理器装配室的配方可按字段删除，也可用原始 JSON 新增 |

需要注意，两类脚本的时机不一样：**启动脚本**在游戏启动时跑，注册矩阵必须走它；**服务端脚本**在每个服务端加载时重跑，改配方用它。完整示例在本模组仓库的 `docs/guides/kubejs.md` 与 `docs/guides/kubejs-example.js`。
