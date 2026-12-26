package cn.dancingsnow.neoecoprototype.integration.kubejs;

import cn.dancingsnow.neoecoae.api.ECOComputationModels;
import cn.dancingsnow.neoecoae.api.ECOTier;
import cn.dancingsnow.neoecoae.api.IECOTier;
import cn.dancingsnow.neoecoprototype.api.SimplifyTier;
import cn.dancingsnow.neoecoprototype.items.SimplifyComputationCellItem;
import dev.latvian.mods.kubejs.client.ModelGenerator;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import dev.latvian.mods.kubejs.item.ItemBuilder;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.function.Consumer;

/**
 * KubeJS builder for a computation "flash" matrix at any ECO tier (1 / 4 / 6 / 9).
 *
 * <p>The tier decides capacity through {@link IECOTier#getCPUTotalBytes()} and the in-drive model. Tier 1
 * wears the CE1R art - {@code energized_computation_cell_4m}, whose in-drive pair is {@code cell_l4} - while
 * 4/6/9 borrow eco's own registered cell art, so a script-made array reads exactly like the tier it claims
 * to be. eco registers its models against its own item instances,
 * so each script-made item needs its own {@link ECOComputationModels#registerCellModel} call; that happens
 * in {@link #createItem()} while the item is being made.
 */
public final class ComputationCellBuilder extends ItemBuilder {

    private static ResourceLocation neoEco(String path) {
        return ResourceLocation.fromNamespaceAndPath("neoecoae", path);
    }

    private static ResourceLocation ours(String path) {
        return ResourceLocation.fromNamespaceAndPath("neoecoprototype", path);
    }

    /** Per tier: inventory model, in-drive normal model, in-drive formed model. */
    private record Art(ResourceLocation inventory, ResourceLocation normal, ResourceLocation formed) {
    }

    private static final Art TIER_1 = new Art(
            ours("item/energized_computation_cell_4m"),
            ours("block/computation_cell/cell_l4"),
            ours("block/computation_cell/cell_l4_formed"));
    private static final Art TIER_4 = new Art(
            neoEco("item/eco_computation_cell_l4"), neoEco("block/compute/cell_l4"),
            neoEco("block/compute/cell_l4_formed"));
    private static final Art TIER_6 = new Art(
            neoEco("item/eco_computation_cell_l6"), neoEco("block/compute/cell_l6"),
            neoEco("block/compute/cell_l6_formed"));
    private static final Art TIER_9 = new Art(
            neoEco("item/eco_computation_cell_l9"), neoEco("block/compute/cell_l9"),
            neoEco("block/compute/cell_l9_formed"));

    private int tier = 1;
    private ResourceLocation inventoryModel;
    private ResourceLocation normalModel;
    private ResourceLocation formedModel;
    private final Consumer<ModelGenerator> defaultModelGenerator;

    public ComputationCellBuilder(ResourceLocation id) {
        super(id);
        // Without this KubeJS appends layer0=kubejs:item/<id>, a texture that does not exist. The default
        // generator points at the tier's art below; an explicit .texture(...) keeps KubeJS's own path.
        this.defaultModelGenerator = mg -> mg.parent(art().inventory());
        this.modelGenerator = this.defaultModelGenerator;
    }

    @Info("档位：1 / 4 / 6 / 9；1 用 CE1R（energized_computation_cell_4m）的模型，4/6/9 用 eco 对应档位的模型。默认 1")
    public ComputationCellBuilder tier(int value) {
        if (value != 1 && value != 4 && value != 6 && value != 9) {
            throw new IllegalStateException("Computation cell '" + id + "' asked for tier " + value
                    + "; only 1, 4, 6 and 9 are ECO computation tiers");
        }
        this.tier = value;
        return this;
    }

    @Info("覆盖物品栏模型；不填就按档位自动选")
    public ComputationCellBuilder inventoryModel(ResourceLocation model) {
        this.inventoryModel = model;
        return this;
    }

    @Info("覆盖驱动器内模型；不填就按档位自动选")
    public ComputationCellBuilder cellModel(ResourceLocation normal, ResourceLocation formed) {
        this.normalModel = normal;
        this.formedModel = formed;
        return this;
    }

    private Art art() {
        return switch (tier) {
            case 1 -> TIER_1;
            case 4 -> TIER_4;
            case 6 -> TIER_6;
            case 9 -> TIER_9;
            default -> throw new IllegalStateException("unreachable computation tier " + tier);
        };
    }

    @Override
    protected void generateItemModels(KubeAssetGenerator generator) {
        boolean userCustomized = !this.textures.isEmpty() || this.baseTexture != null
                || (this.modelGenerator != null && this.modelGenerator != this.defaultModelGenerator);
        if (userCustomized) {
            super.generateItemModels(generator);
            return;
        }
        Art art = art();
        ResourceLocation model = inventoryModel == null ? art.inventory() : inventoryModel;
        this.modelGenerator = mg -> mg.parent(model);
        super.generateItemModels(generator);
    }

    @Override
    public Item createObject() {
        IECOTier resolved = switch (tier) {
            case 1 -> SimplifyTier.L1;
            case 4 -> ECOTier.L4;
            case 6 -> ECOTier.L6;
            case 9 -> ECOTier.L9;
            default -> throw new IllegalStateException("unreachable computation tier " + tier);
        };
        Art art = art();
        var item = new SimplifyComputationCellItem(
                this.createItemProperties().stacksTo(tier == 1 ? 64 : 8).rarity(Rarity.EPIC), resolved);
        ResourceLocation normal = normalModel == null ? art.normal() : normalModel;
        ResourceLocation formed = formedModel == null ? art.formed() : formedModel;
        ECOComputationModels.registerCellModel(
                BuiltInRegistries.ITEM.wrapAsHolder(item), normal, formed);
        ComputationCellModels.remember(this.id, normal, formed);
        return item;
    }
}
