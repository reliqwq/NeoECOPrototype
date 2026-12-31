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
import java.util.regex.Pattern;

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

    /** Shared tier prefix on our L1 matrix display names; the compact footer drops it so the name fits. */
    private static final Pattern TIER_PREFIX = Pattern.compile("^ECO\\s*-\\s*L1\\s+", Pattern.CASE_INSENSITIVE);

    /** The centred footer naming the matrix whose yield this row shows, derived from its display name. */
    public Component matrixCaption() {
        return Component.translatable("jei.neoecoprototype.self_grow_yield.matrix_caption",
                Component.literal(withoutTierPrefix(matrix.getDescription().getString())));
    }

    /** Drop the shared "ECO - L1" tier prefix, leaving standalone names such as the lightning matrix intact. */
    static String withoutTierPrefix(String name) {
        return TIER_PREFIX.matcher(name).replaceFirst("");
    }

    /** Plain text for the slot's bottom-right badge, using AE2's own compact number formatting. */
    public static String amountText(long amount) {
        return Tooltips.ofNumber(amount).getString();
    }

    /** Compact interval under the arrow ("30s"), in the same format as the item tooltip's clock. */
    public static Component duration(Product product) {
        return Component.literal(SimplifySingularityCellItem.formatTicks(product.ticksPerBatch()))
                .withStyle(ChatFormatting.GRAY);
    }

    /** When every product shares one interval, a single arrow duration describes the whole card. */
    public boolean hasUniformInterval() {
        long first = products.getFirst().ticksPerBatch();
        return products.stream().allMatch(product -> product.ticksPerBatch() == first);
    }
}
