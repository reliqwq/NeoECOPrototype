package cn.dancingsnow.neoecoprototype.integration.jei;

import appeng.api.stacks.AEKey;
import appeng.core.localization.Tooltips;
import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.items.SimplifySingularityCellItem;
import net.minecraft.ChatFormatting;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.Objects;

/**
 * What one self-growing matrix pays out, in one world-time batch. JEI has no machine GUI for these cells:
 * they sit in a drive and grow on the world clock with no inputs at all, so the yield is the only recipe
 * worth showing. The matrix itself is the input slot so looking up either the matrix or its product lands
 * on this row, and a tooltip on that slot says the matrix is not consumed.
 *
 * <p>Every figure is read from the item or the config when JEI builds the page, not cached: a pack's
 * scripted cell carries its own rates, and the registered family reads {@code *_per_batch} live. A cell
 * can bind up to {@link SimplifySingularityCellItem#MAX_TYPES} keys, each with its own amount and interval;
 * the recipe is a plain record so two scripted cells with different rates stay separate rows even when they
 * grow the same keys.
 */
public record SelfGrowYield(Item matrix, List<Product> products) {
    public static final RecipeType<SelfGrowYield> TYPE =
            RecipeType.create(NeoECOPrototype.MOD_ID, "self_grow_yield", SelfGrowYield.class);

    public SelfGrowYield {
        Objects.requireNonNull(matrix, "matrix");
        products = List.copyOf(products);
        if (products.isEmpty() || products.size() > SimplifySingularityCellItem.MAX_TYPES) {
            throw new IllegalArgumentException("A yield row needs 1 to "
                    + SimplifySingularityCellItem.MAX_TYPES + " products, got " + products.size());
        }
    }

    /** One key, how much of it one batch adds, and how many world ticks between batches. */
    public record Product(AEKey key, long perBatch, long ticksPerBatch) {
        public Product {
            Objects.requireNonNull(key, "key");
            if (perBatch < 1L || ticksPerBatch < 1L) {
                throw new IllegalArgumentException("A product's batch and interval must be positive: "
                        + perBatch + "/" + ticksPerBatch);
            }
        }
    }

    /** The registered and scripted members of {@link SimplifySingularityCellItem} all publish their own entries. */
    public static SelfGrowYield of(SimplifySingularityCellItem cell) {
        return new SelfGrowYield(cell, cell.growth().entries().stream()
                .map(entry -> new Product(entry.content(), entry.perBatch(), entry.ticksPerBatch()))
                .toList());
    }

    /** The centred yield figure beside a product slot; the interval sits under the arrow like a furnace. */
    public List<Component> lines(Product product) {
        return List.of(Component.translatable("jei.neoecoprototype.self_grow_yield.output",
                Tooltips.ofNumber(product.perBatch())));
    }

    /** Furnace-style cook time under the arrow, using JEI's own translated duration key. */
    public static Component duration(Product product) {
        return Component.translatable("gui.jei.category.smelting.time.seconds",
                product.ticksPerBatch() / 20L).withStyle(ChatFormatting.GRAY);
    }

    /** When every product shares one interval, a single arrow duration describes the whole card. */
    public boolean hasUniformInterval() {
        long first = products.getFirst().ticksPerBatch();
        return products.stream().allMatch(product -> product.ticksPerBatch() == first);
    }
}
