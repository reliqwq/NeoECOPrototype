package cn.dancingsnow.neoecoprototype.integration.jei;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.core.localization.Tooltips;
import cn.dancingsnow.neoecoprototype.items.SimplifySingularityCellItem;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.List;

/**
 * Draws a self-growing matrix's outputs and their yields per batch. Every key that has a JEI ingredient
 * type gets an output slot — items, fluids, Ars Énergistique source, AE2LT lightning and Mekanism
 * chemicals — with the batch interval under the arrow and the amount in each slot's corner.
 *
 * <p>Products fill a 3×3 grid by column: the first three go down the first column, the next three down
 * the second, and so on, matching the nine-key ceiling of {@link SimplifySingularityCellItem}. Every
 * product slot carries the batch amount in its bottom-right corner in the same white-with-shadow style
 * vanilla uses for item stack counts, drawn by {@link SelfGrowYieldCountDrawable} so fluids, source,
 * lightning and chemicals get it too. When every product shares one interval, the arrow carries that
 * single compact duration ("30s") in JEI's furnace position; the full rate stays in the slot tooltip.
 * A centred footer below the grid names the matrix itself ("闪电自产矩阵产出"), derived from its display name.
 *
 * <p>An {@link RecipeIngredientRole#INPUT} slot holds the matrix rather than a catalyst slot: JEI's
 * recipe lookup indexes INPUT and OUTPUT, so searching either the cell or the item it grows finds this
 * row without registering a long column of matrix catalysts. The slot tooltip makes clear that nothing
 * is consumed.
 */
public final class SelfGrowYieldCategory implements IRecipeCategory<SelfGrowYield> {
    public static final mezz.jei.api.recipe.RecipeType<SelfGrowYield> TYPE = SelfGrowYield.TYPE;

    private static final ResourceLocation SOURCE_TYPE =
            ResourceLocation.fromNamespaceAndPath("arseng", "source");
    private static final ResourceLocation CHEMICAL_TYPE =
            ResourceLocation.fromNamespaceAndPath("appmek", "chemical");
    private static final ResourceLocation LIGHTNING_TYPE =
            ResourceLocation.fromNamespaceAndPath("ae2lt", "lightning");

    /** Three rows per column, at most three columns — the same ceiling as the cell itself. */
    static final int COLUMNS = 3;
    static final int ROWS_PER_COLUMN = 3;
    static final int MAX_PRODUCTS = COLUMNS * ROWS_PER_COLUMN;

    private static final int SLOT_SIZE = 16;
    private static final int ARROW_WIDTH = 20;
    private static final int GAP = 4;
    private static final int MATRIX_X = 4;
    private static final int ARROW_X = MATRIX_X + SLOT_SIZE + GAP;
    private static final int GRID_X = ARROW_X + ARROW_WIDTH + GAP;
    private static final int COLUMN_WIDTH = SLOT_SIZE + 2;
    private static final int COLUMN_GAP = 0;
    private static final int ROW_HEIGHT = SLOT_SIZE + 2;
    private static final int ROW_GAP = 0;
    private static final int LINE_HEIGHT = 11;
    private static final int GRID_TOP = 4;

    static final int CARD_WIDTH = GRID_X + COLUMNS * COLUMN_WIDTH
            + (COLUMNS - 1) * COLUMN_GAP + 4;
    static final int CARD_HEIGHT = ROWS_PER_COLUMN * ROW_HEIGHT
            + (ROWS_PER_COLUMN - 1) * ROW_GAP + 2 * GRID_TOP + LINE_HEIGHT + 2;

    private final IDrawable icon;

    public SelfGrowYieldCategory(IGuiHelper guiHelper) {
        icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK,
                new ItemStack(ModRegistration.SIMPLIFY_SINGULARITY_CELL.get()));
    }

    @Override
    public mezz.jei.api.recipe.RecipeType<SelfGrowYield> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.neoecoprototype.self_grow_yield");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return CARD_WIDTH;
    }

    @Override
    public int getHeight() {
        return CARD_HEIGHT;
    }

    /** The left edge of product {@code index}, filled down the first column before moving right. */
    static int columnX(int index) {
        return GRID_X + (index / ROWS_PER_COLUMN) * (COLUMN_WIDTH + COLUMN_GAP);
    }

    /** The top edge of product {@code index} inside its column. */
    static int rowY(int index) {
        return rowY(index, GRID_TOP);
    }

    static int rowY(int index, int top) {
        return top + (index % ROWS_PER_COLUMN) * (ROW_HEIGHT + ROW_GAP);
    }

    /** The matrix slot and arrow line up with the first product row, as in a furnace recipe. */
    static int arrowY() {
        return arrowY(GRID_TOP);
    }

    static int arrowY(int top) {
        return top + (ROW_HEIGHT - SLOT_SIZE) / 2;
    }

    /** Centre the slot grid vertically inside the area above the footer for however many rows this row uses. */
    static int contentTop(SelfGrowYield recipe) {
        int usedRows = Math.min(ROWS_PER_COLUMN, Math.min(MAX_PRODUCTS, recipe.products().size()));
        int usedHeight = usedRows * ROW_HEIGHT + (usedRows - 1) * ROW_GAP;
        int fullHeight = ROWS_PER_COLUMN * ROW_HEIGHT + (ROWS_PER_COLUMN - 1) * ROW_GAP;
        return GRID_TOP + (fullHeight - usedHeight) / 2;
    }

    /** The centred matrix caption sits below the slot grid, clear of the slots and the arrow duration. */
    static int matrixCaptionY() {
        return GRID_TOP + ROWS_PER_COLUMN * ROW_HEIGHT + (ROWS_PER_COLUMN - 1) * ROW_GAP + 2;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SelfGrowYield recipe, IFocusGroup focuses) {
        int top = contentTop(recipe);
        builder.addSlot(RecipeIngredientRole.INPUT, MATRIX_X, arrowY(top))
                .addItemStack(new ItemStack(recipe.matrix()))
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("jei.neoecoprototype.self_grow_yield.matrix")
                                .withStyle(ChatFormatting.GRAY)));

        int index = 0;
        for (SelfGrowYield.Product product : recipe.products()) {
            if (index >= MAX_PRODUCTS) {
                break;
            }
            if (isRenderable(product.key())) {
                IRecipeSlotBuilder slot = builder.addSlot(RecipeIngredientRole.OUTPUT,
                        columnX(index), rowY(index, top) + (ROW_HEIGHT - SLOT_SIZE) / 2);
                AEKey key = product.key();
                if (key instanceof AEItemKey itemKey) {
                    slot.addItemStack(displayStack(itemKey));
                } else if (key instanceof AEFluidKey fluidKey) {
                    var sample = fluidKey.toStack(1);
                    slot.setFluidRenderer(product.perBatch(), false, SLOT_SIZE, SLOT_SIZE)
                            .addFluidStack(sample.getFluid(), product.perBatch(), sample.getComponentsPatch());
                } else if (sourceType(key)) {
                    ArsSourceIngredient.addToSlot(slot, key);
                } else if (lightningType(key)) {
                    LightningYieldSupport.addToSlot(slot, key);
                } else if (chemicalType(key)) {
                    ChemicalYieldSupport.addToSlot(slot, key, product.perBatch());
                }
                slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(
                        Component.translatable("tooltip.neoecoprototype.singularity_rate",
                                Tooltips.ofNumber(product.perBatch()),
                                SimplifySingularityCellItem.formatTicks(product.ticksPerBatch()))
                                .withStyle(ChatFormatting.GRAY)));
            }
            index++;
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder extras, SelfGrowYield recipe, IFocusGroup focuses) {
        int top = contentTop(recipe);
        if (recipe.products().stream().anyMatch(p -> isRenderable(p.key()))) {
            extras.addRecipeArrowWidget().setPosition(ARROW_X, arrowY(top));
        }
        int index = 0;
        for (SelfGrowYield.Product product : recipe.products()) {
            if (index >= MAX_PRODUCTS) {
                break;
            }
            if (isRenderable(product.key())) {
                // Drawables render after the slots, so the badge sits on top of every ingredient type.
                extras.addDrawable(new SelfGrowYieldCountDrawable(SelfGrowYield.amountText(product.perBatch())))
                        .setPosition(columnX(index), rowY(index, top) + (ROW_HEIGHT - SLOT_SIZE) / 2);
            }
            index++;
        }
        if (recipe.hasUniformInterval()) {
            // One compact duration under the arrow, as on a furnace page; the product name and exact
            // per-batch rate stay in the slot tooltip, leaving the row clear of the corner badges.
            extras.addText(List.of(SelfGrowYield.duration(recipe.products().getFirst())),
                    ARROW_WIDTH + 8, LINE_HEIGHT)
                    .setPosition(ARROW_X - 4, arrowY(top) + SLOT_SIZE + 2)
                    .setTextAlignment(HorizontalAlignment.CENTER);
        }
        extras.addText(List.of(recipe.matrixCaption()), CARD_WIDTH - 2 * MATRIX_X, LINE_HEIGHT)
                .setPosition(MATRIX_X, matrixCaptionY())
                .setTextAlignment(HorizontalAlignment.CENTER);
    }

    /** Whether this key has a JEI ingredient type we can put in an output slot. */
    public static boolean isRenderable(AEKey key) {
        return key instanceof AEItemKey || key instanceof AEFluidKey
                || sourceType(key) || lightningType(key) || chemicalType(key);
    }

    private static boolean sourceType(AEKey key) {
        return ModList.get().isLoaded("arseng") && SOURCE_TYPE.equals(key.getType().getId());
    }

    private static boolean lightningType(AEKey key) {
        return ModList.get().isLoaded("ae2lt") && LIGHTNING_TYPE.equals(key.getType().getId());
    }

    private static boolean chemicalType(AEKey key) {
        return ModList.get().isLoaded("mekanism") && ModList.get().isLoaded("appmek")
                && CHEMICAL_TYPE.equals(key.getType().getId());
    }

    /**
     * One stack in the slot carries the ingredient without triggering JEI's own item-count decoration;
     * the batch amount is drawn by {@link SelfGrowYieldCountDrawable} on every product type alike, so
     * long batches never hit an {@link ItemStack} int ceiling and item slots never show two numbers.
     */
    public static ItemStack displayStack(AEItemKey key) {
        return key.toStack(1);
    }
}
