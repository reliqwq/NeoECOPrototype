# 发布与平台设置 (Publishing & Platform Settings)

📌 适用对象：本模组的维护者与发版人员。
发版前请严格对照本清单执行，确保发布产物的完整性与平台元数据的正确性。

## 1. 发布物料清单 (Release Checklist)

每次发布，必须包含以下四项：

□ 模组 JAR 文件（严禁将任何依赖 JAR 打包进本模组）。
□ 源码版本（对应的 Git Tag 或 Commit Hash）。
□ 依赖版本声明：在发布页附上与 README.md 环境表一致的硬依赖版本（eco、AE2、GuideME、LDLib2）及可选依赖版本。请直接给出版本号，不要只扔一个 JAR。
□ 开源合规文件：确保 LICENSE 和 THIRD_PARTY_NOTICES.md 已包含在源码仓库中。

## 2. 平台元数据设置 (Platform Metadata)

本模组属于双端必装（客户端与服务端都必须安装）。

⚠️ CurseForge 发版必看：
在 CurseForge 上传文件时，必须手动将 Project 页面和每一个上传文件的 Environment 标签设置为：

Client: Required
Server: Required

(注意：这组标签是发布平台的元数据，与 neoforge.mods.toml 里写的 side = "BOTH" 是两套独立系统，修改代码不会自动同步标签，每次发版必须人工核对！)

## 3. 发版前最终核对 (Pre-release Verification)

在点击“发布”按钮前，请确认以下状态：

□ 版本号：build.gradle 里的版本号已正确递增。
□ 依赖下限：neoforge.mods.toml 里的 versionRange 是否因为本次更新发生了变化（如抬高了 eco 的下限）。
□ 本地台账：核对 进度/STATUS_MATRIX.md 中的发版记录（该文件为本地 gitignore 台账，不随源码发布）。
