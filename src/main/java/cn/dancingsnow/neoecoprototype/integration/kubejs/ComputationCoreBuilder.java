package cn.dancingsnow.neoecoprototype.integration.kubejs;

import appeng.block.AEBaseEntityBlock;
import cn.dancingsnow.neoecoae.api.ECOTier;
import cn.dancingsnow.neoecoae.api.IECOTier;
import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationCoolingControllerBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationParallelCoreBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationThreadingCoreBlockEntity;
import cn.dancingsnow.neoecoprototype.api.ScriptedComputationCores;
import cn.dancingsnow.neoecoprototype.api.ScriptedTier;
import cn.dancingsnow.neoecoprototype.api.SimplifyTier;
import cn.dancingsnow.neoecoprototype.block.computation.SimplifyComputationCoolingControllerBlock;
import cn.dancingsnow.neoecoprototype.block.computation.SimplifyComputationParallelCoreBlock;
import cn.dancingsnow.neoecoprototype.block.computation.SimplifyComputationThreadingCoreBlock;
import dev.latvian.mods.kubejs.block.BlockBuilder;
import dev.latvian.mods.kubejs.client.VariantBlockStateGenerator;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import dev.latvian.mods.kubejs.registry.AdditionalObjectRegistry;
import dev.latvian.mods.kubejs.registry.BuilderBase;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * KubeJS builder for the three computation core kinds, with script-chosen numbers.
 *
 * <p>The tier number is an anchor, not a free integer: it is the only thing {@code supportsComponentTier}
 * compares, so 1/4/6/9 decide which frame will accept the core. Threads, accelerators, cell bytes and idle
 * draw default to the anchor's values and can each be overridden. The block classes are the same ones the
 * L1 calculator accepts, so a script core stands in the panel without a new calculator rule.</p>
 *
 * <p>KubeJS calls {@link #createObject()} before {@link #createAdditionalObjects}, so the block is already
 * registered when the BE supplier names it.</p>
 */
public final class ComputationCoreBuilder extends BlockBuilder {
    private final ScriptedComputationCores.Kind kind;
    private int anchor = 1;
    private Integer threads;
    private Integer accelerators;
    private Long bytes;
    private Double idlePower;

    public ComputationCoreBuilder(ResourceLocation id, ScriptedComputationCores.Kind kind) {
        super(id);
        this.kind = kind;
    }

    @Info("档位锚点：1 / 4 / 6 / 9，决定哪档主机接受这个核心。其余数值默认取该档位，可单独覆盖。默认 1")
    public ComputationCoreBuilder tier(int value) {
        if (value != 1 && value != 4 && value != 6 && value != 9) {
            throw new IllegalStateException("Computation core '" + id + "' asked for tier " + value
                    + "; only 1, 4, 6 and 9 are computation tiers");
        }
        this.anchor = value;
        return this;
    }

    @Info("线程数：eco 按这个数给线程核心分配 CPU。不填取档位默认")
    public ComputationCoreBuilder threads(int value) {
        if (value < 1) {
            throw new IllegalStateException("Computation core '" + id + "' asked for " + value
                    + " threads; a core needs at least one");
        }
        this.threads = value;
        return this;
    }

    @Info("并行数：并进计算 CPU 的加速数。不填取档位默认")
    public ComputationCoreBuilder accelerators(int value) {
        if (value < 0) {
            throw new IllegalStateException("Computation core '" + id + "' asked for " + value
                    + " accelerators; the count cannot be negative");
        }
        this.accelerators = value;
        return this;
    }

    @Info("晶阵字节：核心所在机器的计算存储上限。不填取档位默认")
    public ComputationCoreBuilder bytes(long value) {
        if (value < 1) {
            throw new IllegalStateException("Computation core '" + id + "' asked for " + value
                    + " bytes; the capacity must be positive");
        }
        this.bytes = value;
        return this;
    }

    @Info("待机耗电，单位 AE/t。不填取档位默认")
    public ComputationCoreBuilder idlePower(double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalStateException("Computation core '" + id + "' asked for " + value
                    + " AE/t idle draw; it must be finite and non-negative");
        }
        this.idlePower = value;
        return this;
    }

    private IECOTier defaultTier() {
        return switch (anchor) {
            case 1 -> SimplifyTier.L1;
            case 4 -> ECOTier.L4;
            case 6 -> ECOTier.L6;
            case 9 -> ECOTier.L9;
            default -> throw new IllegalStateException("unreachable computation tier " + anchor);
        };
    }

    private ScriptedTier resolvedTier() {
        IECOTier base = defaultTier();
        return new ScriptedTier(id, base,
                threads == null ? base.getCPUThreads() : threads,
                accelerators == null ? base.getCPUAccelerators() : accelerators,
                bytes == null ? base.getCPUTotalBytes() : bytes,
                idlePower == null ? base.getComponentIdlePower() : idlePower);
    }

    @Override
    public Block createObject() {
        ScriptedTier resolved = resolvedTier();
        Block block = switch (kind) {
            case THREADING -> new SimplifyComputationThreadingCoreBlock(createProperties(), resolved);
            case PARALLEL -> new SimplifyComputationParallelCoreBlock(createProperties(), resolved);
            case COOLING -> new SimplifyComputationCoolingControllerBlock(createProperties());
        };
        ScriptedComputationCores.register(id, kind, block);
        return block;
    }

    /**
     * The block classes carry facing/formed/working properties and their art lives in eco (or in our L1
     * models). KubeJS's default asset generation would point the script block at a generated cube with no
     * texture - the purple-black box. Generate a blockstate that reuses the real core models instead, and
     * an item model that reuses the matching item art. Nothing is written to disk: KubeJS serves these
     * through its in-memory asset pack.
     */
    @Override
    public void generateAssets(KubeAssetGenerator generator) {
        String prefix = modelPrefix(kind, anchor);
        String tier = tierName(anchor);
        String itemModel = itemModel(kind, anchor);

        generator.blockState(id, state -> {
            for (String facing : new String[]{"north", "east", "south", "west"}) {
                int y = switch (facing) {
                    case "east" -> 90;
                    case "south" -> 180;
                    case "west" -> 270;
                    default -> 0;
                };
                switch (kind) {
                    case THREADING -> {
                        variant(state, "facing=" + facing + ",formed=false,working=false",
                                prefix + "threading_core_" + tier, y);
                        variant(state, "facing=" + facing + ",formed=false,working=true",
                                prefix + "threading_core_" + tier + "_working", y);
                        variant(state, "facing=" + facing + ",formed=true,working=false",
                                prefix + "threading_core_" + tier + "_formed", y);
                        variant(state, "facing=" + facing + ",formed=true,working=true",
                                prefix + "threading_core_" + tier + "_working", y);
                    }
                    case PARALLEL -> {
                        variant(state, "facing=" + facing + ",formed=false",
                                prefix + "parallel_core_" + tier, y);
                        variant(state, "facing=" + facing + ",formed=true",
                                prefix + "parallel_core_" + tier + "_formed", y);
                    }
                    case COOLING -> {
                        for (boolean mirrored : new boolean[]{false, true}) {
                            String suffix = ",mirrored=" + mirrored;
                            variant(state, "facing=" + facing + ",formed=false" + suffix,
                                    prefix + "controller_" + tier + "_off", y);
                            // Both our L1 and eco rotate the formed controller one step further than
                            // the facing would suggest; copy that quirk so the panel art lines up.
                            int formedY = (y + 90) % 360;
                            variant(state, "facing=" + facing + ",formed=true" + suffix,
                                    prefix + "controller_" + tier + "_formed"
                                            + (mirrored ? "_mirrored" : ""), formedY);
                        }
                    }
                }
            }
        });

        // KubeJS names a block's item after the block itself (same id), so write the model there.
        generator.itemModel(id, model -> model.parent(ResourceLocation.parse(itemModel)));
    }

    private static void variant(VariantBlockStateGenerator state, String key, String model, int y) {
        state.variant(key, v -> v.model(ResourceLocation.parse(model)).y(y));
    }

    /** Static so a guard can check the path against real jar entries without booting KubeJS. */
    static String modelPrefix(ScriptedComputationCores.Kind kind, int anchor) {
        String namespace = anchor == 1 ? "neoecoprototype:" : "neoecoae:";
        String folder = kind == ScriptedComputationCores.Kind.COOLING
                ? "block/computation_cooling_controller/" : "block/computation_core/";
        return namespace + folder;
    }

    /** Static so a guard can check every tier maps to art that actually ships. */
    static String tierName(int anchor) {
        return switch (anchor) {
            case 1 -> "l1";
            case 4 -> "l4";
            case 6 -> "l6";
            case 9 -> "l9";
            default -> throw new IllegalArgumentException("no computation tier " + anchor);
        };
    }

    /** Static so a guard can check the item model exists in the right namespace. */
    static String itemModel(ScriptedComputationCores.Kind kind, int anchor) {
        String tier = tierName(anchor);
        return switch (kind) {
            case THREADING -> anchor == 1 ? "neoecoprototype:item/simplify_computation_threading_core"
                    : "neoecoae:item/computation_threading_core_" + tier;
            case PARALLEL -> anchor == 1 ? "neoecoprototype:item/simplify_computation_parallel_core"
                    : "neoecoae:item/computation_parallel_core_" + tier;
            case COOLING -> anchor == 1 ? "neoecoprototype:item/simplify_computation_cooling_controller"
                    : "neoecoae:item/computation_cooling_controller_" + tier;
        };
    }

    @Override
    public void createAdditionalObjects(AdditionalObjectRegistry registry) {
        super.createAdditionalObjects(registry);
        registry.add(Registries.BLOCK_ENTITY_TYPE, new BuilderBase<BlockEntityType<?>>(id) {
            @Override
            @SuppressWarnings("unchecked")
            public BlockEntityType<?> createObject() {
                Block block = ComputationCoreBuilder.this.get();
                ScriptedTier resolved = resolvedTier();
                var holder = new BlockEntityType<?>[1];
                BlockEntityType<?> type = switch (kind) {
                    case THREADING -> BlockEntityType.Builder.of(
                            (pos, state) -> new ECOComputationThreadingCoreBlockEntity(
                                    holder[0], pos, state, resolved), block).build(null);
                    case PARALLEL -> BlockEntityType.Builder.of(
                            (pos, state) -> new ECOComputationParallelCoreBlockEntity(
                                    holder[0], pos, state, resolved), block).build(null);
                    case COOLING -> BlockEntityType.Builder.of(
                            (pos, state) -> new ECOComputationCoolingControllerBlockEntity(
                                    holder[0], pos, state, resolved), block).build(null);
                };
                holder[0] = type;
                if (block instanceof AEBaseEntityBlock entityBlock) {
                    switch (kind) {
                        case THREADING -> entityBlock.setBlockEntity(
                                ECOComputationThreadingCoreBlockEntity.class,
                                (BlockEntityType<ECOComputationThreadingCoreBlockEntity>) type, null, null);
                        case PARALLEL -> entityBlock.setBlockEntity(
                                ECOComputationParallelCoreBlockEntity.class,
                                (BlockEntityType<ECOComputationParallelCoreBlockEntity>) type, null, null);
                        case COOLING -> entityBlock.setBlockEntity(
                                ECOComputationCoolingControllerBlockEntity.class,
                                (BlockEntityType<ECOComputationCoolingControllerBlockEntity>) type, null, null);
                    }
                }
                return type;
            }
        });
    }
}
