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
