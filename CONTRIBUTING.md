# Contributing

Thank you for helping improve Neo ECO Prototype.

## Before opening an issue

- Confirm the issue is reproducible on Minecraft 1.21.1 and NeoForge 21.1.x.
- Record the Neo ECO AE Extension, Applied Energistics 2, Java, and Neo ECO Prototype versions.
- Include the relevant `latest.log` or crash-report excerpt.
- Remove usernames, access tokens, local paths, world data, and other private information from logs.
- Do not attach dependency JARs or private development artifacts.

## Pull requests

- Keep changes focused and explain the player-facing behavior.
- Do not modify the upstream/reference checkouts kept outside the addon source tree.
- Do not use Mixin `@Overwrite` when an injection or accessor is sufficient.
- Keep resources in the `neoecoprototype` namespace and do not add `neoecoae:*` resource references for addon-owned assets.
- Add or update focused tests when changing shared behavior.
- Run `.\gradlew.bat test --offline` and, when resources or packaging change, `.\gradlew.bat build --offline`.
- Do not commit `build/`, `run/`, `.gradle/`, local dependency JARs, or reference source trees.
- Those local JARs are the build: eco is read from `neoecobeta/` and everything else from `libs/`, both gitignored, and `build.gradle` names each file literally. A fresh clone therefore does not compile until the JARs are placed under exactly those names (today `neoecobeta/neoecoae-21.3.1-beta2.jar`), and CI cannot tell you - `repository-checks.yml` runs `git diff --check` and greps only, never a build. When the upstream baseline changes, the filename in `build.gradle` changes with it.

## Commit messages

提交信息用「英文 type: 中文 subject」：冒号是英文冒号加一个空格，subject 不超过 50 字、末尾不加句号。type 只取这十个全小写单词：

- `feat` 新功能
- `fix` 修 Bug
- `refactor` 重构，不增功能也不修 Bug
- `perf` 性能优化
- `docs` 文档
- `style` 格式调整，不改逻辑
- `test` 测试
- `build` 构建或依赖变更
- `chore` 其他不改逻辑的杂活

例如 `feat: 添加奇点矩阵自产逻辑`、`fix: 修复在无网络时仍扣除待机电量的问题`、`build: 升级 eco 基线至 21.3.0`。

造成旧存档不兼容、API 废弃或配置不兼容的改动，type 后加 `!`，正文写清破坏了什么：

```
feat!: 移除 1.20.1 的旧矩阵注册 API
```

一句话说不清时，标题下空一行写正文：

```
feat: 支持 L1 机器原位升格

- 实现 40 tick 内的逐格替换逻辑
- 替换期间冻结 cluster 重算以保留外观
- 补充 L4/L6/L9 的档位目标映射
```

这个格式用于自动生成 CHANGELOG，别写 `update`、纯英文描述或缺 type 的标题。

## Release checklist

- Bump `version` in `build.gradle` and `neoforge.mods.toml`, and the development-line note in `README.md`.
- Write the `CHANGELOG.md` entry and proof-read every mentioned block and item against its **in-game display name** (the lang entries), never internal class or registry names.
- Add `neoforge:conditions` to any recipe that references items registered only when an optional mod is present.
- When the optional-dependency surface changed, run the no-MEGA startup smoke: `tools/smoke_no_mega.ps1` (compiles with MegaCells first, then moves the jar aside and boots the client with `-x compileJava`; restore happens automatically on exit. The small bulk family must simply be absent, and the compile must NOT reference `gripe.*` outside the guarded auto-mark path).
- Run `.\gradlew.bat runGameTestServer` for the gametest suite.
- Run `.\gradlew.bat build --offline`, tag `v<version>`, push `main` and the tag, then publish the GitHub release with the JAR attached.

By submitting a contribution, you agree that it may be distributed under the repository's GPLv3-only license.
