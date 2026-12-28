# 开发操作

`AGENTS.md` 只留规则；具体命令、环境摆法、可选依赖接回方式与验收读数放这里。

## 跑测试与出包

```bash
./gradlew test --offline
./gradlew runGameTestServer
./gradlew build -x test
```

`test` 是纯 JUnit，不是游戏 JVM，两者分开报。跑 GameTest 前删 `run-gametest/world`；跑前跑后按命令行数 GAMETEST JVM，Gradle 退出不等于游戏 JVM 退出，残留进程会锁住世界并导致 `AccessDeniedException`。改完文件第一次跑冻结：先确认是否自己的 JVM 残留、杀干净、删世界、重跑；连续两轮仍冻结再查代码。authlib / Mojang 会话网络也会冻，看 `run-gametest/logs/latest.log` 最后一条真实事件。

`grep -c "@GameTest"` 会多 1，因为 `@GameTestHolder` 也算。往 `run-gametest/mods` 放第三方 jar 前先读它自己的 required 依赖；缺一条 `ae2wtlib` 能打死整台服务器。加载期钩子（`ChunkEvent.Load`、`BE.onReady`、维度进入）的线程行为只能起客户端验，GameTest 全绿不算。EMI 是 `compileOnly`，页面没有套件面，只能客户端逐条点开。

当前套件读数（JUnit、GameTest 最近一次通过数、ABI 与构造子）见根目录 [STATUS.md](../STATUS.md)，由 `python tools/gen_status.py` 生成。

## 客户端复现 Mixin

```bash
JAVA_HOME=F:/java JAVA_TOOL_OPTIONS=-Dmixin.debug.verbose=true ./gradlew runClient --offline
```

verbose 通过环境变量注入游戏 JVM，不改仓库文件；日志出现 `Picked up JAVA_TOOL_OPTIONS` 才证明生效。客户端 11 个 Mixin 类预期全部命中、0 apply failed；`MigrationHostTickMixin` 对 4 类宿主各应用一次，因此目标全部加载后是 14 行 `Mixing`：`SlotYAccessor`、`EnergyServiceRequesterReAddMixin`、`InterfaceLogicAccess`、`CraftingBlockEntityDollSidesMixin`、`AdvancedAEPatternUpgradeMixin`、`ExtendedAEPatternUpgradeMixin`、`MigrationHostStateMixin`、`MigrationHostTickMixin`、`FixedBlockEntityRenderersMixin`、`RenderChunkRegionAccess`、`CraftingCPUCalculatorFamilyMixin`。

客户端必须确认 `FixedBlockEntityRenderersMixin`、`RenderChunkRegionAccess`、`SlotYAccessor` 各应用一次，并实际打开超尺寸接口和固定渲染器机器。普通 `simplify_crafting_interface` 是死端点，别拿它当 UI 读数。其他 mod 的可选依赖 `Error loading class` 不记在本模组账上。

## 可选依赖接回与调整

- **数据能源 3.4.0** 自己要求 AE2 `[19.2.18,)`、LDLib2 `[2.2.44,)` 和 `ae2wtlib`。接回 dev 必须同时：恢复 `runtimeOnly`、把这两条运行时版本抬到 19.2.18 / 2.2.44、去掉 `run/mods/` 中 jar 的 `.disabled` 后缀（改名，不删除）。发布地板仍保持 19.2.17 / 2.2.40。
- **EAEP 取 1.6.3 而不是 1.6.4.2**：后者把 `jei` 的 optional 版本闸抬到 `[19.64.0.455,)`，而我们 dev 的 JEI 是 19.57.0.445（那颗是同时满足 LDLib2 与 ae2_pattern_disk 的唯一 build）——optional 依赖「装了但版本不够」同样会被 FML 在依赖校验期拒绝。1.6.3 的闸是 `[19.56.0,)`，硬依赖只有 `extendedae` + neoforge `[21.1.1,)` + minecraft `[1.21.1]`，所以 GameTest 侧要同时放 ExtendedAE 那颗。两个方向都实测过：**装**——GameTest 模组列表出现 `ExtendedAE 1.21-2.2.38` 与 `ExtendedAE-Plus 1.6.3`，EAEP 自己打 `Bound AE2 CraftingBlockEntity to ExtendedAE Plus accelerators.`，eco 原先点名 `com/extendedae_plus/...` 的 `Error loading class` 警告归零，JUnit 299/299、GameTest 405/405；**摘**（改名 `.disabled`，不删）——模组列表无 `extendedae*`、服务端照常启动、同样 299/299 与 405/405。进服后的画面仍需客户端眼验。
- **闪电科技**只有 `runtimeOnly`，用于过载处理器配方；现量 ae2lt 2.2.0-alpha 要求 AE2 `[19.2.17,19.3)`、`ae2wtlib_api`、thunderbolt `[2.1.0-alpha,3.0.0)`，不要求抬 LDLib2。旧版 ae2lt 2.1.4-beta3 / thunderbolt 2.0.3 让 FML 加载期直接拒绝（GameTest 服务端起不来），两颗必须一起升——新版 ae2lt 要 thunderbolt ≥ 2.1.0-alpha。
- 未装时模组必须能启动、能进服的可选族：MEGA Cells、AE2 OmniCells、AppliedFlux、Mekanism + Applied Mekanistics、Ars Nouveau + arseng、Curios、KubeJS、JEI/EMI/Jade、Beyond Dimensions、数据能源、闪电科技、ExtendedAE + EAEP。
- 新增 Mixin 的类头版本锁写实际编译基线，例如 `/* Version lock: NeoForge 21.1.251, eco 21.3.0. */`；历史 Mixin 的旧号只在动那条注入时改。
- 面板换图只走 eco 公开口子：五个方块 implements `IHostPanelTextureProvider`，两个档位 implements `IECOTier.getPanelAtlas(String)`；上游两张换图查表类是包私有 final，addon 注册不了。

## 本机 Java 环境

javap / jar 工具在 `F:/java/bin`，PATH 里没有。源码编码跟 Gradle daemon 的 JVM，不是 `java.toolchain`：本仓 toolchain 21，但未设 `compileJava.options.encoding`。用 `JAVA_HOME=F:/jdk17` 起 daemon 会在中文 Windows 上报一批 GBK 不可映射字符；换 `JAVA_HOME=F:/java`（JDK 21，默认 UTF-8）再跑。先确认 daemon 是哪颗 JDK，再动源码。daemon 按 JVM 参数复用，别用 `--stop` 清环境；不同 `-Dorg.gradle.jvmargs` 会另起 daemon。
