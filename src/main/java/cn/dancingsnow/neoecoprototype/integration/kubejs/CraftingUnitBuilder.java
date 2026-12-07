package cn.dancingsnow.neoecoprototype.integration.kubejs;

import appeng.block.AEBaseEntityBlock;
import appeng.block.crafting.AbstractCraftingUnitBlock;
import appeng.blockentity.crafting.CraftingBlockEntity;
import cn.dancingsnow.neoecoprototype.api.ScriptedCraftingUnitType;
import cn.dancingsnow.neoecoprototype.block.crafting.ScriptedCraftingUnitBlock;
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
 * KubeJS builder for an AE2-native crafting CPU unit with script-chosen numbers.
 *
 * <p>AE2's calculator reads storage bytes and accelerator threads straight off {@link CraftingBlockEntity},
 * which asks the block's {@code ICraftingUnitType}. A script block with our type therefore joins a CPU with
 * no calculator change. Threads are capped at sixteen per block by AE2 itself - it throws above that - so
 * the builder rejects bigger values at registration time. Bytes are free.</p>
 *
 * <p>The block class follows the byte count: zero bytes uses the plain unit art, anything larger uses the
 * storage art. The custom type is not one of the two hand-registered record types, so the model provider
 * picks its art by {@code getStorageBytes()} rather than by class.</p>
 */
public final class CraftingUnitBuilder extends BlockBuilder {
    private long bytes;
    private int threads;

    public CraftingUnitBuilder(ResourceLocation id) {
        super(id);
    }

    @Info("存储字节数：CPU 的计算存储上限，0 表示纯协处理器。默认 0")
    public CraftingUnitBuilder bytes(long value) {
        if (value < 0) {
            throw new IllegalStateException("Crafting unit '" + id + "' asked for " + value
                    + " bytes; the count cannot be negative");
        }
        this.bytes = value;
        return this;
    }

    @Info("协处理器线程数：1-16。AE2 每块硬上限 16，超了会在成型时抛异常。默认 16")
    public CraftingUnitBuilder threads(int value) {
        if (value < 0 || value > 16) {
            throw new IllegalStateException("Crafting unit '" + id + "' asked for " + value
                    + " threads; AE2 allows 0-16 per block");
        }
        this.threads = value;
        return this;
    }

    private ScriptedCraftingUnitType resolvedType() {
        // The item is KubeJS's BlockItem for this block, registered from createAdditionalObjects; the
        // supplier breaks the block-before-item cycle the same way ModRegistration's L1 units do.
        return new ScriptedCraftingUnitType(bytes, threads, () -> (net.minecraft.world.item.Item) this.get().asItem());
    }

    @Override
    public Block createObject() {
        return new ScriptedCraftingUnitBlock(createProperties(), resolvedType());
    }

    /** Point the script block at our real crafting-unit art; KubeJS's default cube would be a purple box. */
    @Override
    public void generateAssets(KubeAssetGenerator generator) {
        String base = bytes == 0 ? "simplify_crafting_unit_block" : "simplify_crafting_storage_4m";
        String item = bytes == 0 ? "simplify_crafting_unit" : "simplify_crafting_storage_4m";
        generator.blockState(id, state -> {
            state.variant("formed=false", v -> v.model(ResourceLocation.parse(
                    "neoecoprototype:block/crafting/" + base)));
            state.variant("formed=true", v -> v.model(ResourceLocation.parse(
                    "neoecoprototype:block/crafting/" + base + "_formed")));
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
                Block block = CraftingUnitBuilder.this.get();
                var holder = new BlockEntityType<?>[1];
                BlockEntityType<?> type = BlockEntityType.Builder.of(
                        (pos, state) -> new CraftingBlockEntity(
                                (BlockEntityType<CraftingBlockEntity>) holder[0], pos, state),
                        block).build(null);
                holder[0] = type;
                if (block instanceof AEBaseEntityBlock) {
                    // Raw call: the wildcard capture on AEBaseEntityBlock<?> refuses a concrete Class<T>.
                    @SuppressWarnings("rawtypes")
                    AEBaseEntityBlock entityBlock = (AEBaseEntityBlock) block;
                    entityBlock.setBlockEntity(CraftingBlockEntity.class,
                            (BlockEntityType<CraftingBlockEntity>) type, null, null);
                }
                return type;
            }
        });
    }
}
