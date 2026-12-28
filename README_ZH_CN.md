<div align="center">

<img src="docs/images/readme-logo.png" alt="Neo ECO Prototype 标志" width="720" style="max-width: 100%;">

# Neo ECO Prototype

**面向 Applied Energistics 2 的 L1 存储、合成与计算附属模组。**

<a href="https://modrinth.com/mod/neo-eco-prototype"><img src="https://img.shields.io/modrinth/dt/3HO3APHb?style=for-the-badge&amp;logo=modrinth&amp;logoColor=white&amp;label=Modrinth&amp;color=1bd96a" alt="Modrinth 下载量"></a>
<a href="https://www.curseforge.com/minecraft/mc-mods/neoecoprototype"><img src="https://img.shields.io/curseforge/dt/1695260?style=for-the-badge&amp;logo=curseforge&amp;logoColor=white&amp;label=CurseForge&amp;color=f16436" alt="CurseForge 下载量"></a>
<a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-a31f34?style=for-the-badge" alt="GPL-3.0-only"></a>

[English](README.md) · [简体中文](README_ZH_CN.md)

</div>

---

Neo ECO Prototype 是 Applied Energistics 2 的非官方附属模组，以 Neo ECO AE Extension 为前置与接入基础，提供 **L1 档**的存储、合成与计算，另含无限存储矩阵、KubeJS 自定义、世界生成和装饰内容。

另提供 [1.20.1 + Forge 47.4.20 精简版](https://github.com/reliqwq/NeoECOPrototype1201)，独立发布与更新。

**[版本发布](https://github.com/reliqwq/NeoECOPrototype/releases)** · **[文档索引](docs/README.md)** · **[KubeJS 指南](docs/guides/kubejs.md)** · **[问题反馈](https://github.com/reliqwq/NeoECOPrototype/issues)** · **[参与开发](CONTRIBUTING.md)**

## 核心内容

| 存储 | 合成 | 计算 |
| --- | --- | --- |
| L1 存储子系统主机<br>盈能超导接口<br>盈能 ME 箱子 | F1 合成子系统主机<br>L1 样板供应器<br>L1 处理器装配室 | C1 计算子系统主机<br>盈能计算机核心<br>盈能线程核心<br>实验性的 Trinity 系统 |

> **实验内容：** Trinity 尚未完成，目前不进 JEI。

## 环境要求

| 必需依赖 | 版本 |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.x —— 编译基线为 21.1.251 |
| Applied Energistics 2 | 19.2.17 或更高 |
| Neo ECO AE Extension | **21.3.1 或更高** |
| LDLib2 | 2.2.40 或更高 |
| Java | 21 |

本模组在**客户端与服务端都必须安装**。发布 JAR 不打包任何依赖。

## 安装

1. 安装 Minecraft 1.21.1 与兼容的 NeoForge 21.1.x。
2. 按上表安装 AE2、LDLib2 和 Neo ECO AE Extension；游戏内指南建议安装 GuideME。
3. 按需要添加可选集成：
   - **MegaCells** —— 小宗存储矩阵。
   - **AE2 Omni Cells** —— 全能、复合全能与量子矩阵；配合 Mekanism + Applied Mekanistics 可存储乏核废料。
   - **Mekanism + Applied Mekanistics** —— 化学品元件与矩阵。
   - **新生魔艺 + Ars Énergistique** —— 魔源元件与矩阵。
   - **AppliedFlux** —— FE 存储矩阵。
   - **KubeJS** —— 自定义脚本与配方。
   - **高级 AE（Advanced AE）** —— 反应仓量产配方，以及图案提供器升级联动。
   - **水晶科技（AE2 Crystal Science）** —— 晶能粉碎厂与谐振聚合工厂的条件配方；格力特种子与高纯水晶的完整适配在 `compat/ae2cs-crystal-growth` 分支。
4. 将 Neo ECO Prototype 发布 JAR 放入 `mods`，启动游戏。

## 进阶说明

<details>
<summary>驱动器白名单、KubeJS 与源码构建</summary>

### L1 驱动器白名单

L1 驱动器默认挂载 L1 元件。其他元件可以插入，但在服务端管理员放行前不会挂载：

```toml
[l1_storage]
additional_storage_cells = ["neoecoae:eco_mega_long_bulk_cell"]
```

### KubeJS

脚本可以注册物品和配方，包括 eco 的集成工作站配方类型。物品 builder 有四种：`storage_matrix`（有限/无限存储矩阵）、`infinite_storage_matrix`（绑定单个键的无限矩阵）、`eco_supply_cell`（eco 引擎的供给矩阵）、`computation_cell`（1/4/6/9 档闪存晶阵）；另有装配室配方 schema。启动脚本里还有全局 `Coolants`，用 `Coolants.register('流体 id')` 把流体加进主机的冷却液白名单。脚本不能修改多方块定义或控制器行为。

完整参数与可复制示例见 [docs/guides/kubejs.md](docs/guides/kubejs.md) 和 [kubejs-example.js](docs/guides/kubejs-example.js)。

### 源码构建

把按 `build.gradle` 清单合规获取、版本完全对应的依赖放入 `libs/`，然后执行：

```bash
# Windows
gradlew.bat build --offline

# macOS / Linux
./gradlew build --offline
```

产物为 `build/libs/neoecoprototype-<version>.jar`。依赖下限的判定依据与发布流程见 [_internal/dev-process/ae2-extension-playbook.md](_internal/dev-process/ae2-extension-playbook.md) 和 [_internal/publishing/publishing.md](_internal/publishing/publishing.md)。

</details>

## 许可与鸣谢

代码采用 **GPL-3.0-only**。除 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 另注明者外，美术资源保留所有权利。

由 **reliqwq** 维护。美术由 **Neo-TiX** 与 **kyln默寒寒冰** 贡献，均已获许可保留署名。感谢 Neo ECO AE Extension 团队的 **DancingSnow** 与 **Yang120**。

Neo ECO Prototype 与 Mojang、Microsoft、Applied Energistics 2、Neo ECO AE Extension 均无隶属或背书关系。Minecraft 及相关名称为其各自所有者的商标。
