package cn.dancingsnow.neoecoprototype.integration.kubejs;

import appeng.block.AEBaseEntityBlock;
import cn.dancingsnow.neoecoae.blocks.crafting.ECOCraftingParallelCore;
import cn.dancingsnow.neoecoae.blocks.crafting.ECOCraftingWorker;
import cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingParallelCoreBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingWorkerBlockEntity;
import cn.dancingsnow.neoecoprototype.api.ScriptedCraftingCores;
import cn.dancingsnow.neoecoprototype.api.ScriptedCraftingTier;
import cn.dancingsnow.neoecoprototype.api.SimplifyCraftingTier;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.ScriptedCraftingWorkerBlockEntity;
import dev.latvian.mods.kubejs.block.BlockBuilder;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import dev.latvian.mods.kubejs.registry.AdditionalObjectRegistry;
import dev.latvian.mods.kubejs.registry.BuilderBase;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * KubeJS builder for the two crafting-subsystem cores: the worker (one craft slot) and the parallel core
 * (the throughput pool). Both are eco block classes so the cluster's geometry and job dispatch stay intact;
 * only the tier and the idle draw are script-defined. Our L1 calculator names the built-in block instances,
 * so the builder also registers each new block in {@link ScriptedCraftingCores} - two predicate sites there
 * ask that table whether a standing block is a script-made member.
 */
public final class CraftingCoreBuilder extends BlockBuilder {
    private final ScriptedCraftingCores.Kind kind;
    private int tier = 1;
    private Integer parallel;
    private Integer overclocked;
    private Double idlePower;

    public CraftingCoreBuilder(ResourceLocation id, ScriptedCraftingCores.Kind kind) {
        super(id);
        this.kind = kind;
    }

    @Info("档位锚点：1 / 4 / 6 / 9，决定哪档主机接受这个核心。默认 1")
    public CraftingCoreBuilder tier(int value) {
        if (value != 1 && value != 4 && value != 6 && value != 9) {
            throw new IllegalStateException("Crafting core '" + id + "' asked for tier " + value
                    + "; only 1, 4, 6 and 9 are crafting tiers");
        }
        this.tier = value;
        return this;
    }

    @Info("并行数：每块并行核心给 CPU 的基础并行。仅并行核心有效，不填取档位默认")
    public CraftingCoreBuilder parallel(int value) {
        if (value < 0) {
            throw new IllegalStateException("Crafting core '" + id + "' asked for " + value
                    + " parallel; the count cannot be negative");
        }
        this.parallel = value;
        return this;
    }

    @Info("超频并行：网络超频开关打开时额外叠加的并行。仅并行核心有效，不填取档位默认")
    public CraftingCoreBuilder overclocked(int value) {
        if (value < 0) {
            throw new IllegalStateException("Crafting core '" + id + "' asked for " + value
                    + " overclocked parallel; the count cannot be negative");
        }
        this.overclocked = value;
        return this;
    }

    @Info("待机耗电，单位 AE/t。不填取档位默认")
    public CraftingCoreBuilder idlePower(double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalStateException("Crafting core '" + id + "' asked for " + value
                    + " AE/t idle draw; it must be finite and non-negative");
        }
        this.idlePower = value;
        return this;
    }

    private cn.dancingsnow.neoecoae.api.IECOTier anchor() {
        return switch (tier) {
            case 1 -> SimplifyCraftingTier.L1;
            case 4 -> cn.dancingsnow.neoecoae.api.ECOTier.L4;
            case 6 -> cn.dancingsnow.neoecoae.api.ECOTier.L6;
            case 9 -> cn.dancingsnow.neoecoae.api.ECOTier.L9;
            default -> throw new IllegalStateException("unreachable crafting tier " + tier);
        };
    }

    private ScriptedCraftingTier resolvedTier() {
        cn.dancingsnow.neoecoae.api.IECOTier base = anchor();
        return new ScriptedCraftingTier(id, base,
                parallel == null ? base.getCrafterParallel() : parallel,
                overclocked == null ? base.getOverclockedCrafterParallel() : overclocked,
                idlePower == null ? base.getComponentIdlePower() : idlePower);
    }

    @Override
    public Block createObject() {
        Block block = kind == ScriptedCraftingCores.Kind.PARALLEL
                ? new ECOCraftingParallelCore(createProperties(), resolvedTier())
                : new ECOCraftingWorker(createProperties());
        ScriptedCraftingCores.register(id, kind, block);
        return block;
    }

    @Override
    public void generateAssets(KubeAssetGenerator generator) {
        // Both families are NEBlock with facing, so a plain generated cube would be a purple box. Point at
        // the L1 art we already ship; the higher-tier engines reuse the same block models.
        String item = kind == ScriptedCraftingCores.Kind.PARALLEL
                ? "simplify_crafting_parallel_core" : "simplify_crafting_worker";
        generator.blockState(id, state -> {
            for (String facing : new String[]{"north", "east", "south", "west"}) {
                int y = switch (facing) {
                    case "east" -> 90;
                    case "south" -> 180;
                    case "west" -> 270;
                    default -> 0;
                };
                if (kind == ScriptedCraftingCores.Kind.PARALLEL) {
                    for (boolean formed : new boolean[]{false, true}) {
                        state.variant("facing=" + facing + ",formed=" + formed,
                                v -> v.model(ResourceLocation.parse("neoecoprototype:block/crafting_core/"
                                        + "parallel_core_l1" + (formed ? "_formed" : ""))).y(y));
                    }
                } else {
                    for (boolean formed : new boolean[]{false, true}) {
                        for (boolean working : new boolean[]{false, true}) {
                            String model = !formed ? "crafting_worker"
                                    : (working ? "crafting_worker_working" : "crafting_worker_formed");
                            state.variant("facing=" + facing + ",formed=" + formed + ",working=" + working,
                                    v -> v.model(ResourceLocation.parse(
                                            "neoecoprototype:block/" + model)).y(y));
                        }
                    }
                }
            }
        });
        generator.itemModel(id, model -> model.parent(ResourceLocation.parse(
                "neoecoprototype:item/" + item)));
    }

    @Override
    public void createAdditionalObjects(AdditionalObjectRegistry registry) {
        super.createAdditionalObjects(registry);
        registry.add(Registries.BLOCK_ENTITY_TYPE, new BuilderBase<BlockEntityType<?>>(id) {
            @Override
            @SuppressWarnings("unchecked")
            public BlockEntityType<?> createObject() {
                Block block = CraftingCoreBuilder.this.get();
                var holder = new BlockEntityType<?>[1];
                double draw = resolvedTier().getComponentIdlePower();
                BlockEntityType<?> type = kind == ScriptedCraftingCores.Kind.PARALLEL
                        ? BlockEntityType.Builder.of(
                                (pos, state) -> new ECOCraftingParallelCoreBlockEntity(
                                        (BlockEntityType<ECOCraftingParallelCoreBlockEntity>) holder[0],
                                        pos, state, resolvedTier()), block).build(null)
                        : BlockEntityType.Builder.of(
                                (pos, state) -> new ScriptedCraftingWorkerBlockEntity(
                                        (BlockEntityType<ECOCraftingWorkerBlockEntity>) holder[0],
                                        pos, state, draw), block).build(null);
                holder[0] = type;
                if (block instanceof AEBaseEntityBlock) {
                    @SuppressWarnings("rawtypes")
                    AEBaseEntityBlock entityBlock = (AEBaseEntityBlock) block;
                    if (kind == ScriptedCraftingCores.Kind.PARALLEL) {
                        entityBlock.setBlockEntity(ECOCraftingParallelCoreBlockEntity.class,
                                (BlockEntityType<ECOCraftingParallelCoreBlockEntity>) type, null, null);
                    } else {
                        entityBlock.setBlockEntity(ECOCraftingWorkerBlockEntity.class,
                                (BlockEntityType<ECOCraftingWorkerBlockEntity>) type, null, null);
                    }
                }
                return type;
            }
        });
    }
}
