package cn.dancingsnow.neoecoprototype.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/** Server-side compatibility choices for the L1 storage host. */
public final class NeoECOPrototypeServerConfig {
    public static final ModConfigSpec SPEC;
    /**
     * Additional eco-handled storage-cell item IDs that an L1 drive may mount despite their tier.
     * L1-native cells and this addon's small bulk cells never need to be listed here.
     */
    public static final ModConfigSpec.ConfigValue<List<? extends String>> L1_ADDITIONAL_STORAGE_CELLS;
    /** Whether the processor assembler also accepts recipes derived from AE2's inscriber. */
    public static final ModConfigSpec.BooleanValue DERIVE_PROCESSOR_RECIPES_FROM_INSCRIBER;
    /** Processor outputs the assembler must refuse, from either the JSON recipes or the derivation. */
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_PROCESSOR_RECIPES;
    /**
     * How many runs of one recipe a single assembly cycle may process. The shipped default is 64, which is
     * one full stack of a one-per-craft processor -- the most a cycle hands over in the single stack it
     * ejects, with nothing routed through the network. A pack that wants the wider batch raises it up to
     * {@link #PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE_LIMIT}, or turns it down to one. Raising it to match
     * eco's batched push does not help throughput: that path is throttled to a five-tick probe, so bigger
     * batches complete less often. See _internal/implementation/assembler-refusal-log.md.
     */
    public static final int PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE_DEFAULT = 64;
    /**
     * The most a cycle can ever run, which the recipe shape decides: the nine-slot grid holds 576 items
     * and a three-ingredient processor costs three per run, so 192 runs is the widest of the families the
     * machine runs (a four-ingredient recipe tops out at 144). A ceiling above that could never be reached.
     */
    public static final int PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE_LIMIT = 192;
    public static final ModConfigSpec.IntValue PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE;
    /** Kept as a plain constant so a test can pin the shipped default without loading a config file. */
    public static final boolean STRUCTURE_CARD_CONSUMES_ITEMS_DEFAULT = true;
    public static final ModConfigSpec.BooleanValue STRUCTURE_CARD_CONSUMES_ITEMS;
    /**
     * Computation threads per L1 threading core. Each core allocates one {@code ECOCraftingCPU} per
     * thread when it is created, so a core already standing keeps its old count until it is replaced.
     */
    public static final ModConfigSpec.IntValue L1_CPU_THREADS;
    /** Co-processors per L1 parallel core, summed by the cluster with no design cap. */
    public static final ModConfigSpec.IntValue L1_CPU_ACCELERATORS;
    /** Crafting storage bytes per L1 computation cell. Raising it leaves stored cells valid. */
    public static final ModConfigSpec.LongValue L1_CPU_TOTAL_BYTES;
    /** Same number for the energized cell (CE1R), which is otherwise fixed at the tier constant. */
    public static final ModConfigSpec.LongValue ENERGIZED_CELL_TOTAL_BYTES;
    /** Dimensions the cryotheum ore may generate in; an empty list generates nowhere. */
    public static final ModConfigSpec.ConfigValue<List<? extends String>> CRYOTHEUM_ORE_DIMENSIONS;
    /**
     * Out of the box the cryotheum ores generate in nothing. The crystal family they lead to has no recipe
     * yet, so an ore that cannot be earned or spent anywhere stays switched off until that lands. The GUI
     * guard asserts this is empty, so re-enabling a dimension is a deliberate edit.
     */
    public static final List<String> CRYOTHEUM_ORE_DIMENSIONS_DEFAULT = List.of();
    /**
     * Master switch for wireless ME links, on out of the box so a fresh world can actually try them. Every
     * path was read in a client: two devices join with no cable, channels and power cross the edge, the rebuild
     * pass re-establishes a link after its chunk wakes, and AE2's own Network Tool lists the joined machines
     * (read 2026-10-30: "3 channels", two groups of three).
     *
     * <p>A link crosses zero cable yet carries {@code 8 x the network's channel multiplier} per face, so four off
     * one hub are a dense trunk AE2 would charge cable for. The gates below are the answer: edges per device,
     * distance, dimensions, and an AE/t fee. All are tunable, and switching this off disables the cards while
     * leaving recorded links in the save, so a pack that wants cable-only can still say so in one line.
     * <p>Measured against the 19.2.17 jar, AE2 already bills a controllerless network for what a join creates:
     * {@code PathingService} sets the grid's channel drain to {@code channelsByBlocks / 128.0} AE per tick, and
     * on that branch {@code channelsByBlocks = grid.size() x calculateAdHocChannels()}, both of which a merge
     * raises. What AE2 does <em>not</em> charge for is a link that carries capacity but uses no channels, which
     * is the ordinary case on a controller network: with nothing routed over the edge, {@code channelsInUse} is
     * 0 and the edge is free. {@code wireless_ae_per_link_per_tick} is the price for the link itself.
     */
    public static final boolean WIRELESS_LINKS_DEFAULT = true;
    public static final ModConfigSpec.BooleanValue WIRELESS_LINKS;
    /**
     * An <em>extra</em> ceiling on how many wireless edges one device may carry. 0 - the default - adds no
     * bookkeeping limit at all and leaves the brake to AE2's own numbers, which is what the measurements say
     * the brake should be: the channel width of the square the edge lands on
     * ({@code WirelessLinks.fullLanding}), and for two controllerless networks the ad-hoc ceiling
     * ({@code WirelessLinks.starvationRisk}). Read live on every bind, never cached.
     * <p>It is kept rather than deleted because a pack author may still want a flat limit on how dense one hub
     * is allowed to get for reasons AE2 does not model - aesthetics, save size, or a world where they do not
     * want one block tying together forty others. A non-zero value here refuses earlier than AE2 would, and
     * the player is told the number came from this config, not from the grid.
     */
    public static final ModConfigSpec.IntValue WIRELESS_MAX_LINKS_PER_DEVICE;
    /**
     * How far apart two devices may be to join, in blocks, measured between the two squares. 0 means no
     * distance limit, which is what the feature shipped with. Applied when a link is made; a link already in
     * the world stays, because moving a machine to break a silent rule is worse than the rule.
     */
    public static final ModConfigSpec.IntValue WIRELESS_MAX_RANGE_BLOCKS;
    /**
     * Whether an edge may join devices in different dimensions. Off by default: crossing dimensions is the
     * one thing a cable can never do, so it is the clearest place where a link is not "free cable" but a
     * different machine. Links already recorded across dimensions stay until a player unbinds them.
     */
    public static final ModConfigSpec.BooleanValue WIRELESS_ALLOW_CROSS_DIMENSION;
    /**
     * The energy price of one live link, in AE per tick, billed to the network the link's own end sits on.
     * 0 switches the charge off without switching the feature off.
     * <p>Both ends of the range are set from numbers read off our own code, not from taste. Our smallest L1
     * component idles at 2.0 AE/t ({@code SimplifyPowerProfile}, {@code 16.0 x 1/8}); one energized
     * superconductive interface generates 6,000 AE/t
     * ({@link #SUPERCONDUCTIVE_GENERATION_RATE}). At 50 AE/t a full six-port channel
     * module costs 300 AE/t - 150 idle L1 components, 5% of one generator: a link has to be paid for on
     * purpose, and a hub of them is a machine of its own. The ceiling, 16,384 AE/t, sits deliberately above
     * what two of those generators produce (12,000), so a pack can use this one number to say "creative or
     * sacrificial".
     * <p>Read live, once per sweep, and the sweep asks {@code IEnergyService.extractAEPower} rather than
     * registering an idle draw: {@code IGridNode} has no setter for idle power (only the impl class
     * {@code appeng.me.GridNode} does), so billing the network is the one route that also works for endpoints
     * owned by other mods. A network that cannot pay keeps its links and says so once in the log - AE2 takes
     * the whole grid offline when its power runs out, so the bill binds without our help.
     */
    public static final ModConfigSpec.DoubleValue WIRELESS_AE_PER_LINK_PER_TICK;

    // ============================ communication core (P1) ============================
    /** Total column height a communication core accepts: the base plus at most this many sections. */
    public static final int COMM_CORE_MAX_HEIGHT_DEFAULT = 9;
    public static final ModConfigSpec.IntValue COMM_CORE_MAX_HEIGHT;
    /** Blocks a formed tower reaches without any range module; the global cap and boosters can only add. */
    public static final int COMM_CORE_RADIUS_BASE_DEFAULT = 16;
    public static final ModConfigSpec.IntValue COMM_CORE_RADIUS_BASE;
    public static final int COMM_CORE_RADIUS_PER_MODULE_DEFAULT = 8;
    public static final ModConfigSpec.IntValue COMM_CORE_RADIUS_PER_MODULE;
    /** Devices a formed tower carries before the per-section bonus. */
    public static final int COMM_CORE_CAPACITY_BASE_DEFAULT = 8;
    public static final ModConfigSpec.IntValue COMM_CORE_CAPACITY_BASE;
    public static final int COMM_CORE_CAPACITY_PER_SECTION_DEFAULT = 4;
    public static final ModConfigSpec.IntValue COMM_CORE_CAPACITY_PER_SECTION;
    /** AE/t each standing column block draws from its own grid while the tower is formed. */
    public static final double COMM_CORE_IDLE_PER_BLOCK_DEFAULT = 10.0D;
    public static final ModConfigSpec.DoubleValue COMM_CORE_IDLE_PER_BLOCK;
    /** Idle multiplier while an efficient module stands in the column. */
    public static final double COMM_CORE_EFFICIENT_MULTIPLIER_DEFAULT = 0.6D;
    public static final ModConfigSpec.DoubleValue COMM_CORE_EFFICIENT_MULTIPLIER;
    /** How much of the vanilla powder-snow chill one broken cryotheum ore is worth. */
    public static final ModConfigSpec.IntValue CRYOTHEUM_ORE_FREEZE_TICKS;
    /** Whether the floating End comet generates at all; it is the family's only remaining world entry. */
    public static final ModConfigSpec.BooleanValue CRYOTHEUM_METEORITE_ENABLED;
    /** Whether the meteorite core projects the local cold field (freeze damage and freezing water). */
    public static final ModConfigSpec.BooleanValue METEORITE_COLD_FIELD_ENABLED;
    /** Blocks from a meteorite core within which a player takes freeze damage outright. */
    public static final ModConfigSpec.IntValue METEORITE_FREEZE_RADIUS;
    /** Blocks from a meteorite core within which water freezes solid; at least the freeze radius by default. */
    public static final ModConfigSpec.IntValue METEORITE_ICE_RADIUS;
    public static final int METEORITE_FREEZE_RADIUS_DEFAULT = 3;
    public static final int METEORITE_ICE_RADIUS_DEFAULT = 6;
    /**
     * Out of the box the comet generates nowhere. {@link #CRYOTHEUM_ORE_DIMENSIONS_DEFAULT} already turns
     * the veins off, and the family it would seed is still unfinished: mother rock can be crushed into
     * {@code grette_crystal_dust} in the inscriber, but nothing consumes that dust yet, so a fresh End
     * would fill with a resource that leads nowhere. The structure, its loot and the guard on this
     * constant all stay in place so turning it on is one line.
     */
    public static final boolean CRYOTHEUM_METEORITE_ENABLED_DEFAULT = false;

    /** Tick interval of the singularity cell: one batch per this many ticks. */
    public static final ModConfigSpec.LongValue SINGULARITY_CELL_TICKS_PER_BATCH;
    /** Singularities the cell makes per batch, up to {@link #SINGULARITY_CELL_AMOUNT_PER_BATCH_MAX}. */
    public static final ModConfigSpec.LongValue SINGULARITY_CELL_AMOUNT_PER_BATCH;
    /** The same two figures for the meteorite-dust member, separately tunable. */
    public static final ModConfigSpec.LongValue SKY_STONE_DUST_CELL_TICKS_PER_BATCH;
    public static final ModConfigSpec.LongValue SKY_STONE_DUST_CELL_AMOUNT_PER_BATCH;
    /** And for the source member (Ars Energistique): its own pair, same defaults. */
    public static final ModConfigSpec.LongValue SOURCE_CELL_TICKS_PER_BATCH;
    public static final ModConfigSpec.LongValue SOURCE_CELL_AMOUNT_PER_BATCH;
    /** The lightning matrix refills its two tiers at different rates; each is live-read like the others. */
    public static final ModConfigSpec.LongValue LIGHTNING_HIGH_VOLTAGE_PER_BATCH;
    public static final ModConfigSpec.LongValue LIGHTNING_EXTREME_HIGH_VOLTAGE_PER_BATCH;
    /**
     * The ceiling on a single batch: the top of a long, so a pack may set any batch size it can write down
     * and the cell still cannot produce a number the arithmetic cannot hold. {@code bankOf} saturates at
     * this same value, which is where overflow is decided - not here.
     */
    public static final long SINGULARITY_CELL_AMOUNT_PER_BATCH_MAX = Long.MAX_VALUE;
    /** The shortest interval the cell accepts, in ticks. */
    public static final long SINGULARITY_CELL_TICKS_PER_BATCH_MIN = 60L;

    /**
     * How much of a formed host's idle draw a contented mind may take off, as a fraction: 0.10 means the
     * happiest machine costs 90% of what the same machine without a face would. Capped at one, so a mind
     * can only ever save power, never cost any.
     */
    public static final ModConfigSpec.DoubleValue MIND_IDLE_POWER_SAVING;

    /**
     * AE per tick the charging plushie pays out, out of the box. A plain constant because the doll's own
     * stat and this key's default have to be the same number, and a test has to pin the shipped value
     * without loading a config file.
     */
    public static final double FUMO_CHARGE_AE_PER_TICK_DEFAULT = 100.0D;
    /**
     * AE per tick the charging plushie feeds into what its wearer carries. Zero switches the charging off.
     * The tooltip cannot quote this number: it is a server key, and a dedicated client never loads one.
     */
    public static final ModConfigSpec.DoubleValue FUMO_CHARGE_AE_PER_TICK;

    /**
     * Whether a migration drive hands the blocks it replaced back as one backup drive. Off by default: the
     * drive is the whole price, and the L1 parts it converts are what that price buys, so returning them as
     * well would refund the machine and sell the next tier at the same time. What the machine holds is not
     * part of this - a mounted cell and stored patterns always move with it.
     */
    public static final boolean MIGRATION_DRIVE_REFUND_BLOCKS_DEFAULT = false;
    public static final ModConfigSpec.BooleanValue MIGRATION_DRIVE_REFUND_BLOCKS;

    /** Shipped passive generation of the energized superconductive interface, in AE/t. */
    public static final double SUPERCONDUCTIVE_GENERATION_RATE_DEFAULT = 6000.0D;
    /** Live passive rate; AE2 compares getRate() values to pick the one generator a grid keeps. */
    public static final ModConfigSpec.DoubleValue SUPERCONDUCTIVE_GENERATION_RATE;
    /** Shipped passive generation of the L1 powered interface, in AE/t. */
    public static final double POWERED_INTERFACE_GENERATION_RATE_DEFAULT = 200.0D;
    /** Live passive rate of the lower-tier interface, read the same way as the superconductive one. */
    public static final ModConfigSpec.DoubleValue POWERED_INTERFACE_GENERATION_RATE;
    /**
     * Shipped FE the L1 powered interface pushes into adjacent energy receivers each tick. Kept low on
     * purpose: this is a free source on top of the AE generation, so the default buys an early machine
     * without replacing real FE infrastructure. A pack can raise it without a ceiling.
     */
    public static final int POWERED_INTERFACE_FE_GENERATION_RATE_DEFAULT = 180;
    /** Live FE rate, floored at zero and read on every sweep so a pack edit takes effect at once. */
    public static final ModConfigSpec.IntValue POWERED_INTERFACE_FE_GENERATION_RATE;
    /**
     * Shipped FE the energized superconductive interface pushes into adjacent receivers each tick. This is
     * the higher tier, so it pays out roughly twenty-six times the L1 interface - the same spread as the two
     * AE rates. Still a free source on top of the AE generation; a pack can raise it without a ceiling.
     */
    public static final int SUPERCONDUCTIVE_FE_GENERATION_RATE_DEFAULT = 4800;
    /** Live FE rate of the higher tier, floored at zero and read on every sweep. */
    public static final ModConfigSpec.IntValue SUPERCONDUCTIVE_FE_GENERATION_RATE;

    /** Shipped direct-hurt chance of the charged lattice's discharge, in tenths (8 = 80%, 10 = always). */
    public static final int DISCHARGE_INJURY_CHANCE_DEFAULT = 8;
    /**
     * Direct-hurt chance in tenths; 0 always summons a bolt, 10 always hurts with no bolt. Both cost five
     * points. Only a server key - a client joining a world without this addon has no copy, so the item
     * reads it through {@link #current(ModConfigSpec.ConfigValue)} and clamps the range itself.
     */
    public static final ModConfigSpec.IntValue DISCHARGE_INJURY_CHANCE;

    /**
     * Reads a key the way a client that has no server-side copy of this addon must.
     *
     * <p>{@code get()} throws {@code IllegalStateException: Cannot get config value before config is loaded}
     * while the spec has no loaded handle, and NeoForge only fills that handle when the file is read on the
     * server side or, for a client, when the server's {@code ConfigSync} configuration task sends its copy
     * over. Joining a server without this addon sends nothing, so every client-side path that asks a key
     * here - item use, tooltip, block callbacks, the recipe viewers - would throw for a player who is only
     * holding an item or walking into a chunk. Answering the shipped default keeps the live-read rule
     * (AGENTS §7: never cache a config value in a field) intact and states the truth about a config nobody
     * handed us: we do not have it.</p>
     */
    public static <T> T current(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        SUPERCONDUCTIVE_GENERATION_RATE = builder
                .comment("Passive generation of the energized superconductive interface, in AE/t. No upper bound; negative values are floored to 0 (off).",
                        "AE2 keeps only the highest-rate passive generator per grid, so raising this does not",
                        "add a second generator - it outbids whatever else is on the network.",
                        "盈能超导接口的被动发电量（AE/t）。无上限，负数按 0 处理（不发电）。",
                        "AE2 每个网格只保留速率最高的一台被动发电机；调高只是压过别的，不会多出一台。")
                // DoubleValue needs a range; Double.MAX_VALUE is effectively no ceiling. The floor is
                // applied in generationRate(), not here, so a hand-edited negative file is readable.
                .defineInRange("superconductive_generation_rate", SUPERCONDUCTIVE_GENERATION_RATE_DEFAULT,
                        -Double.MAX_VALUE, Double.MAX_VALUE);
        POWERED_INTERFACE_GENERATION_RATE = builder
                .comment("Passive generation of the L1 powered interface, in AE/t. No upper bound; negative values are floored to 0 (off).",
                        "AE2 keeps only the highest-rate passive generator per grid. This is the weaker",
                        "sibling of the superconductive interface; raising it past that one's rate flips",
                        "which of the two AE2 leaves unsuppressed.",
                        "L1 供能接口的被动发电量（AE/t）。无上限，负数按 0 处理（不发电）。",
                        "AE2 每个网格只保留速率最高的一台被动发电机；调超过超导接口会颠倒两台的生效顺序。")
                .defineInRange("powered_interface_generation_rate", POWERED_INTERFACE_GENERATION_RATE_DEFAULT,
                        -Double.MAX_VALUE, Double.MAX_VALUE);
        POWERED_INTERFACE_FE_GENERATION_RATE = builder
                .comment("FE the L1 powered interface pushes into adjacent energy receivers each tick. This",
                        "is a free source on top of the AE generation; the shipped 180 FE/t is deliberately",
                        "modest. No upper bound; negative values are floored to 0 (off). The interface does",
                        "not expose a receive side, so two of them cannot feed each other.",
                        "L1 供能接口每 tick 推给相邻能量接收方的 FE。这是 AE 发电之外的免费输出，默认 180 FE/t 刻意压低。",
                        "无上限，负数按 0 处理（关闭）。接口不暴露接收面，两台相邻也不会互推放大。")
                .defineInRange("powered_interface_fe_generation_rate", POWERED_INTERFACE_FE_GENERATION_RATE_DEFAULT,
                        Integer.MIN_VALUE, Integer.MAX_VALUE);
        SUPERCONDUCTIVE_FE_GENERATION_RATE = builder
                .comment("FE the energized superconductive interface pushes into adjacent receivers each tick.",
                        "The higher tier pays out about 26x the L1 interface, matching the spread of the two",
                        "AE rates. Still a free source on top of the AE generation. No upper bound; negative",
                        "values are floored to 0 (off). Neither interface exposes a receive side.",
                        "盈能超导接口每 tick 推给相邻能量接收方的 FE。高档位约为 L1 的 26 倍，与两档 AE 发电量的差距一致。",
                        "同样是 AE 发电之外的免费输出。无上限，负数按 0 处理（关闭）。两种接口都不暴露接收面。")
                .defineInRange("superconductive_fe_generation_rate", SUPERCONDUCTIVE_FE_GENERATION_RATE_DEFAULT,
                        Integer.MIN_VALUE, Integer.MAX_VALUE);
        builder.push("l1_storage");
        L1_ADDITIONAL_STORAGE_CELLS = builder
                .comment("Additional eco storage-cell IDs an L1 drive may mount regardless of tier.",
                        "L1-native cells need no entry, e.g. [\"neoecoae:eco_mega_long_bulk_cell\"].",
                        "额外允许 L1 驱动器挂载的 eco 存储单元 ID（无视档位限制）。",
                        "L1 原生单元无需填写，示例：[\"neoecoae:eco_mega_long_bulk_cell\"]")
                .defineListAllowEmpty("additional_storage_cells", List::of, value -> value instanceof String id
                        && net.minecraft.resources.ResourceLocation.tryParse(id) != null);
        builder.pop();
        STRUCTURE_CARD_CONSUMES_ITEMS = builder
                .comment("Whether the structure card consumes 1 paper and 1 blank pattern per click.",
                        "Off, neither is consumed; a written exchange pattern stays a real recipe.",
                        "结构扩容卡点击时是否消耗 1 张纸与 1 张空白样板。",
                        "关掉后两者都不消耗，但已写出的交换样板仍是留在世界里的真实配方。")
                .define("structure_card_consumes_items", STRUCTURE_CARD_CONSUMES_ITEMS_DEFAULT);
        WIRELESS_LINKS = builder
                .comment("Master switch for wireless ME links (the two cards, rebuild and wake).",
                        "Off only disables the links; recorded links stay in the save.",
                        "无线 ME 链路系统总开关（含两张卡、重建与唤醒）。",
                        "关闭仅停用功能，已记录的链路数据仍保留在存档中。")
                .define("wireless_links", WIRELESS_LINKS_DEFAULT);
        WIRELESS_MAX_LINKS_PER_DEVICE = builder
                .comment("Extra ceiling on wireless edges per device. 0 = leave it to AE2.",
                        "A link is refused when the landing square has no channels left, or when joining"
                        + " two controllerless networks would take both to zero channels.",
                        "单台设备无线链路数的额外天花板。0 = 交回 AE2。",
                        "落点频道耗尽，或合并两张无控制器网会把两边都压成 0 频道时，链路被拒绝。")
                .defineInRange("wireless_max_links_per_device", 0, 0, 32);
        WIRELESS_MAX_RANGE_BLOCKS = builder
                .comment("Max distance between two devices, in blocks. 0 = default, 100000 = no limit.",
                        "Applied on bind; lowering it will not break existing links.",
                        "A subsystem channel module on either end doubles this per wireless booster; four lift the limit.",
                        "建立连接的最大距离（格）。0 = 默认，100000 = 不限。",
                        "仅对新建链路生效，调小不会断开已有链路。",
                        "任一侧的子系统频道通讯模块每插一张无线增强卡本值翻倍；插满 4 张不限距离。")
                .defineInRange("wireless_max_range_blocks", 50, 0, 100000);
        WIRELESS_ALLOW_CROSS_DIMENSION = builder
                .comment("Whether links may join devices in different dimensions.",
                        "Links already joined across dimensions stay until a player unbinds them.",
                        "是否允许跨维度建立无线链路。",
                        "已跨维度连上的链路不受开关影响，会保留到玩家主动解除。")
                .define("wireless_allow_cross_dimension", false);
        WIRELESS_AE_PER_LINK_PER_TICK = builder
                .comment("AE/t one live link draws from the network at its own end. 0 = free.",
                        "Charged live; a network that cannot pay keeps its links but stalls.",
                        "每条在线链路每刻消耗的网络 AE。0 = 免费。",
                        "每次扫描实时扣费；付不起的网络链路保留，但会停机。")
                .defineInRange("wireless_ae_per_link_per_tick", 50.0D, 0.0D, 16384.0D);
        builder.push("communication_core");
        COMM_CORE_MAX_HEIGHT = builder
                .comment("Total tower height a communication core accepts (base + sections).",
                        "A column taller than this stays unformed; the build UI clamps to the same ceiling.",
                        "通讯核心接受的最大塔高（基座 + 塔身）。",
                        "超过此高度的塔柱不会成型；建造界面的长度档位同受此限。")
                .defineInRange("max_height", COMM_CORE_MAX_HEIGHT_DEFAULT, 2, 16);
        COMM_CORE_RADIUS_BASE = builder
                .comment("Blocks a formed tower reaches without any range module.",
                        "The global wireless_max_range_blocks and booster cards can only add to this, never shrink it.",
                        "成型通讯塔在无范围模块时可达的距离。",
                        "全局 wireless_max_range_blocks 与增强卡只能在此基础上加成，不会削减它。")
                .defineInRange("radius_base", COMM_CORE_RADIUS_BASE_DEFAULT, 0, 100000);
        COMM_CORE_RADIUS_PER_MODULE = builder
                .comment("Extra radius per range module standing in the column (at most 2).",
                        "每根范围增幅模块（至多 2 根）为成型塔增加的距离。")
                .defineInRange("radius_per_module", COMM_CORE_RADIUS_PER_MODULE_DEFAULT, 0, 1000);
        COMM_CORE_CAPACITY_BASE = builder
                .comment("Devices a formed tower carries before the per-section bonus.",
                        "成型通讯塔在塔身加成前可承载的设备数。")
                .defineInRange("capacity_base", COMM_CORE_CAPACITY_BASE_DEFAULT, 0, 256);
        COMM_CORE_CAPACITY_PER_SECTION = builder
                .comment("Extra devices per tower section standing above the base.",
                        "塔身每多一节为成型塔增加的可承载设备数。")
                .defineInRange("capacity_per_section", COMM_CORE_CAPACITY_PER_SECTION_DEFAULT, 0, 64);
        COMM_CORE_IDLE_PER_BLOCK = builder
                .comment("AE/t each standing column block draws from its own grid while the tower is formed. 0 = free.",
                        "An unformed tower draws nothing; the per-link wireless fee bills on top of this.",
                        "成型通讯塔每格塔柱每刻向自身网络抽取的 AE。0 = 免费。",
                        "未成型的塔不抽电；每条链路的无线计费在此基础上另算。")
                .defineInRange("idle_per_block", COMM_CORE_IDLE_PER_BLOCK_DEFAULT, 0.0D, 4096.0D);
        COMM_CORE_EFFICIENT_MULTIPLIER = builder
                .comment("Idle multiplier while an efficient module stands in the column (at most 1).",
                        "柱内有高效通讯模块（至多 1 根）时的待机倍率。")
                .defineInRange("efficient_multiplier", COMM_CORE_EFFICIENT_MULTIPLIER_DEFAULT, 0.0D, 1.0D);
        builder.pop();
        DERIVE_PROCESSOR_RECIPES_FROM_INSCRIBER = builder
                .comment("Derive processor recipes from AE2 inscriber recipes.",
                        "Changes apply after /reload; deleting a data file alone does not disable a recipe, use the blacklist below.",
                        "是否接受从 AE2 压印器推导的处理器配方。",
                        "改动后执行 /reload 生效；仅删数据文件无法禁用配方，请用下方的黑名单。")
                .define("derive_processor_recipes_from_inscriber", true);
        builder.push("l1_computation");
        L1_CPU_THREADS = builder
                .comment("Crafting threads per L1 threading core.",
                        "A placed core must be replaced to pick up the new value.",
                        "每只 L1 线程核心提供的合成线程数。",
                        "已放置的核心需拆除重放才会应用新值。")
                .defineInRange("cpu_threads", 2, 1, 1_024);
        L1_CPU_ACCELERATORS = builder
                .comment("Co-processors per L1 parallel core (the panel shows it as 并行).",
                        "Summed across the cluster, with no design cap.",
                        "每只 L1 并行核心提供的协处理器数（面板显示的并行）。",
                        "集群按累加算，没有设计上限。")
                .defineInRange("cpu_accelerators", 24, 1, 65_536);
        L1_CPU_TOTAL_BYTES = builder
                .comment("Crafting storage bytes per L1 computation cell.",
                        "Raising it leaves stored cells valid.",
                        "每只 L1 计算单元提供的合成存储字节数。",
                        "调大不影响已经存了东西的单元。")
                .defineInRange("cpu_total_bytes", 1_572_864L, 1L, 1L << 40);
        ENERGIZED_CELL_TOTAL_BYTES = builder
                .comment("Crafting storage bytes per energized computation cell (CE1R). Same range as the L1 cell.",
                        "Raising it leaves stored cells valid.",
                        "每只盈能计算单元（CE1R）提供的合成存储字节数。范围同上。",
                        "调大不影响已经存了东西的单元。")
                .defineInRange("energized_cell_total_bytes", 12L << 20, 1L, 1L << 40);
        builder.pop();
        DISABLED_PROCESSOR_RECIPES = builder
                .comment("Processor outputs the assembler must refuse, e.g. [\"ae2:logic_processor\"].",
                        "Applies to the JSON recipes and the inscriber derivation alike.",
                        "必须禁用的处理器配方输出 ID，例如 [\"ae2:logic_processor\"]。",
                        "对 JSON 配方与压印器推导都生效。")
                .defineListAllowEmpty("disabled_processor_recipes",
                        List.of(), value -> value instanceof String id
                        && net.minecraft.resources.ResourceLocation.tryParse(id) != null);
        PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE = builder
                .comment("Most recipe runs one assembly cycle may process.",
                        "64 is one full stack of a one-per-craft processor; a bigger pattern's surplus goes to the network. 192 is the recipes' own ceiling: nine slots hold 576 items and a three-ingredient processor costs three per run. Raising this to eco's batched push lowers throughput: that path is throttled to a five-tick probe.",
                        "一个装配周期最多处理几份配方。",
                        "64 = 一次弹出的一整组；更大的样板多出的部分进网络。192 是配方上限：九格摆 576 个物品，三原料每份 3 个。调大到 eco 的批量推料反而降低吞吐——那条路径被五刻探测节流。超过本值的样板整张拒收，原料留在网络里。")
                .defineInRange("processor_assembler_max_runs_per_cycle",
                        PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE_DEFAULT, 1,
                        PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE_LIMIT);
        builder.push("cryotheum_ore");
        CRYOTHEUM_ORE_DIMENSIONS = builder
                .comment("Dimensions the cryotheum ores generate in, by full ID. Empty = all off.",
                        "Since 2026-12-27 only the End ore has worldgen to gate; naming minecraft:the_end switches it on.",
                        "极寒晶矿生成的维度完整 ID，空 = 关闭。2026-12-27 起只有末地矿有自然生成可闸。",
                        "把生成挪到其他维度需要数据包，此配置只能开关末地那一种。")
                .defineListAllowEmpty("dimensions",
                        () -> CRYOTHEUM_ORE_DIMENSIONS_DEFAULT,
                        value -> value instanceof String id
                        && net.minecraft.resources.ResourceLocation.tryParse(id) != null);
        CRYOTHEUM_ORE_FREEZE_TICKS = builder
                .comment("Freeze ticks per broken cryotheum ore. 0 = off.",
                        "Vanilla starts taking freeze damage at 140 ticks, so below that it only fills the meter.",
                        "每挖掉一块极寒晶矿获得的冰冻刻数。0 = 关闭。",
                        "原版需 140 刻才开始扣血，低于此值仅涨霜冻条。")
                .defineInRange("freeze_ticks", 60, 0, 600);
        builder.pop();
        builder.push("cryotheum_meteorite");
        CRYOTHEUM_METEORITE_ENABLED = builder
                .comment("Whether the floating End comet generates.",
                        "Read while chunks generate, so placed comets stay.",
                        "末地漂浮陨石是否生成。",
                        "在区块生成时决定，关闭不影响已生成的陨石。")
                .define("enabled", CRYOTHEUM_METEORITE_ENABLED_DEFAULT);
        METEORITE_COLD_FIELD_ENABLED = builder
                .comment("Whether the meteorite core chills players and freezes nearby water.",
                        "末地陨石核心是否向外散发极寒：靠近直接冻伤，附近的水结冰。")
                .define("cold_field_enabled", true);
        METEORITE_FREEZE_RADIUS = builder
                .comment("Radius in blocks around a meteorite core where a player freezes outright, 0 = off.",
                        "陨石核心周围直接冻伤的半径（格），0 = 关闭。")
                .defineInRange("freeze_radius", METEORITE_FREEZE_RADIUS_DEFAULT, 0, 8);
        METEORITE_ICE_RADIUS = builder
                .comment("Radius in blocks around a meteorite core where water freezes to blue or packed ice, 0 = off.",
                        "陨石核心周围水结冰的半径（格），0 = 关闭。")
                .defineInRange("ice_radius", METEORITE_ICE_RADIUS_DEFAULT, 0, 12);
        builder.pop();
        builder.push("singularity_cell");
        SINGULARITY_CELL_TICKS_PER_BATCH = builder
                .comment("Ticks per batch.",
                        "奇点单元产出间隔（刻）。")
                .defineInRange("ticks_per_batch", 300L, SINGULARITY_CELL_TICKS_PER_BATCH_MIN, 1L << 24);
        SINGULARITY_CELL_AMOUNT_PER_BATCH = builder
                .comment("Singularities per batch.",
                        "每批产出的奇点数量。")
                .defineInRange("amount_per_batch", 15L, 1L, SINGULARITY_CELL_AMOUNT_PER_BATCH_MAX);
        builder.pop();
        builder.push("sky_stone_dust_cell");
        SKY_STONE_DUST_CELL_TICKS_PER_BATCH = builder
                .comment("Ticks per batch for the meteorite-dust cell.",
                        "Independent from the singularity cell.",
                        "陨石粉单元产出间隔（刻）。",
                        "与奇点单元配置相互独立。")
                .defineInRange("ticks_per_batch", 300L, SINGULARITY_CELL_TICKS_PER_BATCH_MIN, 1L << 24);
        SKY_STONE_DUST_CELL_AMOUNT_PER_BATCH = builder
                .comment("Dust per batch.",
                        "每批产出的陨石粉数量。")
                .defineInRange("amount_per_batch", 15L, 1L, SINGULARITY_CELL_AMOUNT_PER_BATCH_MAX);
        builder.pop();
        builder.push("source_cell");
        SOURCE_CELL_TICKS_PER_BATCH = builder
                .comment("Ticks per batch for the source cell.",
                        "Independent from the singularity and meteorite-dust cells.",
                        "魔源单元产出间隔（刻）。",
                        "与奇点单元、陨石粉单元的配置相互独立。")
                .defineInRange("ticks_per_batch", 600L, SINGULARITY_CELL_TICKS_PER_BATCH_MIN, 1L << 24);
        SOURCE_CELL_AMOUNT_PER_BATCH = builder
                .comment("Source per batch.",
                        "每批产出的魔源数量。")
                .defineInRange("amount_per_batch", 120L, 1L, SINGULARITY_CELL_AMOUNT_PER_BATCH_MAX);
        builder.pop();
        builder.push("lightning_matrix");
        LIGHTNING_HIGH_VOLTAGE_PER_BATCH = builder
                .comment("High-voltage lightning added to the self-supply matrix per refill.",
                        "闪电自产矩阵每批补充的高压闪电数量。")
                .defineInRange("high_voltage_per_batch", 120L, 1L, SINGULARITY_CELL_AMOUNT_PER_BATCH_MAX);
        LIGHTNING_EXTREME_HIGH_VOLTAGE_PER_BATCH = builder
                .comment("Extreme-high-voltage lightning added per refill. Much rarer than high voltage.",
                        "闪电自产矩阵每批补充的超高压闪电数量，默认比高压少得多。")
                .defineInRange("extreme_high_voltage_per_batch", 4L, 1L,
                        SINGULARITY_CELL_AMOUNT_PER_BATCH_MAX);
        builder.pop();
        builder.push("machine_mind");
        MIND_IDLE_POWER_SAVING = builder
                .comment("Fraction of idle draw the machine mind saves. 0 = off.",
                        "It only ever saves power, never costs more.",
                        "“机魂”能够节省的待机功耗比例。0 = 关闭。",
                        "只会省电，不会费电。")
                .defineInRange("idle_power_saving", 0.10D, 0.0D, 0.25D);
        builder.pop();
        builder.push("fumo_dolls");
        FUMO_CHARGE_AE_PER_TICK = builder
                .comment("AE/t the worn plushie charges items in the inventory and armour slots. 0 = off.",
                        "The power is void-made, never drawn from the grid.",
                        "穿戴中的玩偶每刻为背包物品充能的 AE 速度。0 = 关闭。",
                        "电量凭空产生，不从电网抽取。")
                .defineInRange("charge_ae_per_tick", FUMO_CHARGE_AE_PER_TICK_DEFAULT, 0.0D, 1_000_000.0D);
        builder.pop();
        builder.push("migration_drive");
        MIGRATION_DRIVE_REFUND_BLOCKS = builder
                .comment("Whether a drive packs replaced blocks into one backup drive.",
                        "Mounted cells, stored patterns and the energized computation core always come back.",
                        "升格迁移驱动是否将换下的旧方块装进“备份驱动”返还。",
                        "机器内部的存储矩阵、样板和盈能强化计算机核心无论开关均会保留或返还。")
                .define("refund_replaced_blocks", MIGRATION_DRIVE_REFUND_BLOCKS_DEFAULT);
        builder.pop();
        builder.push("charged_crystal_lattice");
        DISCHARGE_INJURY_CHANCE = builder
                .comment("How a charged lattice's discharge hurts, in tenths: 0 always summons a bolt,",
                        "10 always hurts directly with no bolt. Ships at 8: 80% direct hurt, 20% bolt.",
                        "Both paths cost 5 points; only the",
                        "delivery changes. On the bolt path half are ordinary, half carry ae2lt's",
                        "natural weather lightning tag (ae2lt.natural_weather_lightning).",
                        "潜行右键充能绿晶晶格的放电方式，以十分之一计。",
                        "0 为必召唤闪电，10 为必直接扣血且不召唤闪电；两条路径都扣 5 点。",
                        "召唤闪电时普通与自然天气闪电各半（自然闪电带 ae2lt 标签）。")
                .defineInRange("discharge_injury_chance", DISCHARGE_INJURY_CHANCE_DEFAULT, 0, 10);
        builder.pop();
        SPEC = builder.build();
    }

    /** The plushie's rate, floored at zero and read on every sweep so a pack edit takes effect at once. */
    public static double fumoChargeAePerTick() {
        return Math.max(0.0D, current(FUMO_CHARGE_AE_PER_TICK));
    }

    /** The L1 interface's FE payout, floored at zero and read on every sweep so a pack edit takes effect at once. */
    public static int poweredInterfaceFePerTick() {
        return Math.max(0, current(POWERED_INTERFACE_FE_GENERATION_RATE));
    }

    /** The higher tier's FE payout, floored at zero and read on every sweep the same way. */
    public static int superconductiveInterfaceFePerTick() {
        return Math.max(0, current(SUPERCONDUCTIVE_FE_GENERATION_RATE));
    }

    /** Tower height cap, floored at the minimum formable tower (base + one section). */
    public static int commCoreMaxHeight() {
        return Math.max(2, current(COMM_CORE_MAX_HEIGHT));
    }

    /** The tower's own radius floor; a pack edit is live because every bind re-reads it. */
    public static int commCoreRadiusBase() {
        return Math.max(0, current(COMM_CORE_RADIUS_BASE));
    }

    public static int commCoreRadiusPerModule() {
        return Math.max(0, current(COMM_CORE_RADIUS_PER_MODULE));
    }

    public static int commCoreCapacityBase() {
        return Math.max(0, current(COMM_CORE_CAPACITY_BASE));
    }

    public static int commCoreCapacityPerSection() {
        return Math.max(0, current(COMM_CORE_CAPACITY_PER_SECTION));
    }

    /** Per-block idle draw, floored at zero; read every tick the tower extracts. */
    public static double commCoreIdlePerBlock() {
        return Math.max(0.0D, current(COMM_CORE_IDLE_PER_BLOCK));
    }

    /** Efficient-module multiplier, clamped to [0, 1] so weather can only ever cheapen the tower. */
    public static double commCoreEfficientMultiplier() {
        return Math.clamp(current(COMM_CORE_EFFICIENT_MULTIPLIER), 0.0D, 1.0D);
    }

    /** The cell's interval, floored: the config range is the guard, this is the read-side one. */
    public static long singularityCellTicksPerBatch() {
        return Math.max(SINGULARITY_CELL_TICKS_PER_BATCH_MIN,
                current(SINGULARITY_CELL_TICKS_PER_BATCH));
    }

    /** The cell's batch size, floored at one; the top of a long is both its ceiling and its saturation point. */
    public static long singularityCellAmountPerBatch() {
        return Math.min(SINGULARITY_CELL_AMOUNT_PER_BATCH_MAX,
                Math.max(1L, current(SINGULARITY_CELL_AMOUNT_PER_BATCH)));
    }

    /** The meteorite-dust member's interval, on the same floor as the singularity's. */
    public static long skyStoneDustCellTicksPerBatch() {
        return Math.max(SINGULARITY_CELL_TICKS_PER_BATCH_MIN,
                current(SKY_STONE_DUST_CELL_TICKS_PER_BATCH));
    }

    /** The meteorite-dust member's batch size, on the same ceiling as the singularity's. */
    public static long skyStoneDustCellAmountPerBatch() {
        return Math.min(SINGULARITY_CELL_AMOUNT_PER_BATCH_MAX,
                Math.max(1L, current(SKY_STONE_DUST_CELL_AMOUNT_PER_BATCH)));
    }

    /** The source member's interval, on the same floor as the other two. */
    public static long sourceCellTicksPerBatch() {
        return Math.max(SINGULARITY_CELL_TICKS_PER_BATCH_MIN, current(SOURCE_CELL_TICKS_PER_BATCH));
    }

    /** The source member's batch size, on the same ceiling as the other two. */
    public static long sourceCellAmountPerBatch() {
        return Math.min(SINGULARITY_CELL_AMOUNT_PER_BATCH_MAX,
                Math.max(1L, current(SOURCE_CELL_AMOUNT_PER_BATCH)));
    }

    /** High-voltage batch, floored at one and live-read like the other matrices. */
    public static long lightningHighVoltagePerBatch() {
        return Math.min(SINGULARITY_CELL_AMOUNT_PER_BATCH_MAX,
                Math.max(1L, current(LIGHTNING_HIGH_VOLTAGE_PER_BATCH)));
    }

    /** Extreme-high-voltage batch, independently tunable from the high-voltage one. */
    public static long lightningExtremeHighVoltagePerBatch() {
        return Math.min(SINGULARITY_CELL_AMOUNT_PER_BATCH_MAX,
                Math.max(1L, current(LIGHTNING_EXTREME_HIGH_VOLTAGE_PER_BATCH)));
    }

    /** Runs one assembly cycle may process, read live so an edited config applies without a restart. */
    public static int processorAssemblerMaxRunsPerCycle() {
        return current(PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE);
    }

    /** Injury chance in tenths, clamped so a hand-edited file cannot go outside 0..10. */
    public static int dischargeInjuryChance() {
        return Math.max(0, Math.min(10, current(DISCHARGE_INJURY_CHANCE)));
    }

    /** Shared by the assembler and its JEI page so both agree on what is refused. */
    public static boolean isProcessorRecipeDisabled(net.minecraft.world.item.Item output) {
        var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(output);
        return current(DISABLED_PROCESSOR_RECIPES).stream().anyMatch(entry -> entry.equals(id.toString()));
    }

    private NeoECOPrototypeServerConfig() {
    }
}
