package cn.dancingsnow.neoecoprototype.integration.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import cn.dancingsnow.neoecoprototype.integration.dataenergistics.MusicKey;
import cn.dancingsnow.neoecoprototype.integration.mekanism.MilkInfusionTestBootstrap;
import cn.dancingsnow.neoecoprototype.items.SimplifySingularityCellItem;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * The JEI yield row for self-growing matrices, checked without starting a client.
 *
 * <p>Everything that can drift here is data wiring: a scripted cell's own rates, an amount too large for
 * an {@link ItemStack} count, keys JEI has no ingredient type for, the nine-product ceiling, the 3×3
 * column layout, and the plugin registrations that make the row discoverable from either the cell or the
 * item it grows. The plugin reads the item registry live, so a missed registration would not fail
 * compilation or a GameTest that never opens JEI.</p>
 */
final class SelfGrowYieldJeiTest {

    private static final Path SOURCES = Path.of("src/main/java/cn/dancingsnow/neoecoprototype");
    private static final Path LANG = Path.of("src/main/resources/assets/neoecoprototype/lang");

    @BeforeAll
    static void bootstrap() {
        MilkInfusionTestBootstrap.initialize();
    }

    @Test
    void aScriptedCellCarriesItsOwnProductAndRateIntoTheYieldRow() {
        AEItemKey iron = AEItemKey.of(Items.IRON_INGOT);
        var cell = new SimplifySingularityCellItem(new Item.Properties().stacksTo(1), () -> iron, 7L, 100L);
        var yield = SelfGrowYield.of(cell);

        assertEquals(cell, yield.matrix());
        assertEquals(List.of(new SelfGrowYield.Product(iron, 7L, 100L)), yield.products());

        var product = yield.products().getFirst();
        assertEquals("7", SelfGrowYield.amountText(7L));
        var caption = ((TranslatableContents) yield.matrixCaption().getContents());
        assertEquals("jei.neoecoprototype.self_grow_yield.matrix_caption", caption.getKey());
        assertEquals(List.of(net.minecraft.network.chat.Component.literal(
                SelfGrowYield.withoutTierPrefix(cell.getDescription().getString()))),
                List.of(caption.getArgs()),
                "the centred footer must name the matrix without the shared ECO - L1 tier prefix");
        assertEquals("5s", SelfGrowYield.duration(product).getString(),
                "the arrow duration must be the compact 30s-style interval, not a product caption");
        assertTrue(yield.hasUniformInterval());

        var stack = SelfGrowYieldCategory.displayStack(iron);
        assertEquals(1, stack.getCount(),
                "the item slot must hold one stack so JEI's own count does not double-draw the badge");
        assertTrue(iron.matches(stack));
    }

    @Test
    void anAmountBeyondAnItemStackIntStillShowsTheExactNumberInTheBadge() {
        AEItemKey iron = AEItemKey.of(Items.IRON_INGOT);
        var product = new SelfGrowYield.Product(iron, Long.MAX_VALUE, 60L);
        assertEquals(1, SelfGrowYieldCategory.displayStack(iron).getCount());
        String badge = SelfGrowYield.amountText(product.perBatch());
        assertEquals(appeng.core.localization.Tooltips.ofNumber(Long.MAX_VALUE).getString(), badge,
                "the badge must carry the cell's long batch, formatted the same way AE2 terminals do");
        assertFalse(badge.contains("2,147,483,647"),
                "the badge must not advertise the capped int count: " + badge);
    }

    @Test
    void itemFluidSourceLightningAndChemicalKeysGetAnIconSlotWhenTheirModsArePresent() {
        var source = keyOf("arseng", "source");
        var lightning = keyOf("ae2lt", "lightning");
        var chemical = keyOf("appmek", "chemical");
        var mods = mock(ModList.class);
        try (var modList = Mockito.mockStatic(ModList.class)) {
            modList.when(ModList::get).thenReturn(mods);
            when(mods.isLoaded(anyString())).thenReturn(false);

            assertTrue(SelfGrowYieldCategory.isRenderable(AEItemKey.of(Items.IRON_INGOT)));
            assertTrue(SelfGrowYieldCategory.isRenderable(AEFluidKey.of(
                    net.minecraft.world.level.material.Fluids.WATER)));
            assertFalse(SelfGrowYieldCategory.isRenderable(source),
                    "without arseng the source key has no renderer");
            assertFalse(SelfGrowYieldCategory.isRenderable(lightning),
                    "without ae2lt the lightning key has no renderer");
            assertFalse(SelfGrowYieldCategory.isRenderable(chemical),
                    "without mekanism the chemical key has no renderer");
            assertFalse(SelfGrowYieldCategory.isRenderable(MusicKey.INSTANCE));

            when(mods.isLoaded("arseng")).thenReturn(true);
            when(mods.isLoaded("ae2lt")).thenReturn(true);
            when(mods.isLoaded("mekanism")).thenReturn(true);
            when(mods.isLoaded("appmek")).thenReturn(true);
            assertTrue(SelfGrowYieldCategory.isRenderable(source));
            assertTrue(SelfGrowYieldCategory.isRenderable(lightning));
            assertTrue(SelfGrowYieldCategory.isRenderable(chemical));
            assertFalse(SelfGrowYieldCategory.isRenderable(MusicKey.INSTANCE));
        }
    }

    private static AEKey keyOf(String namespace, String path) {
        var type = mock(AEKeyType.class);
        when(type.getId()).thenReturn(ResourceLocation.fromNamespaceAndPath(namespace, path));
        var key = mock(AEKey.class);
        when(key.getType()).thenReturn(type);
        return key;
    }

    @Test
    void theCardFillsThreeRowsPerColumnAcrossThreeColumns() {
        assertEquals(3, SelfGrowYieldCategory.COLUMNS);
        assertEquals(3, SelfGrowYieldCategory.ROWS_PER_COLUMN);
        assertEquals(9, SelfGrowYieldCategory.MAX_PRODUCTS);
        assertEquals(9, SimplifySingularityCellItem.MAX_TYPES);

        // Column-major fill: 0,1,2 down the first column; 3,4,5 the second; 6,7,8 the third.
        for (int i = 0; i < 9; i++) {
            assertEquals(48 + (i / 3) * 18, SelfGrowYieldCategory.columnX(i),
                    "product " + i + " is in the wrong column");
            assertEquals(4 + (i % 3) * 18, SelfGrowYieldCategory.rowY(i),
                    "product " + i + " is in the wrong row");
        }
        int lastBottom = SelfGrowYieldCategory.rowY(8) + 18;
        assertTrue(lastBottom <= SelfGrowYieldCategory.CARD_HEIGHT,
                "the last product's slot must stay inside the card");
        assertEquals(SelfGrowYieldCategory.rowY(0) + 1, SelfGrowYieldCategory.arrowY(),
                "the matrix slot and arrow must line up with the first product row");
        assertTrue(SelfGrowYieldCategory.CARD_WIDTH <= 106
                        && SelfGrowYieldCategory.CARD_HEIGHT <= 75,
                "the card must stay no wider than the compact slot grid plus one centred footer line");
        var iron = AEItemKey.of(Items.IRON_INGOT);
        var one = new SelfGrowYield(new Item(new Item.Properties()),
                List.of(new SelfGrowYield.Product(iron, 1L, 60L)));
        var two = new SelfGrowYield(new Item(new Item.Properties()),
                List.of(new SelfGrowYield.Product(iron, 1L, 60L),
                        new SelfGrowYield.Product(iron, 2L, 60L)));
        var three = new SelfGrowYield(new Item(new Item.Properties()), List.of(
                new SelfGrowYield.Product(iron, 1L, 60L), new SelfGrowYield.Product(iron, 2L, 60L),
                new SelfGrowYield.Product(iron, 3L, 60L)));
        assertEquals(4 + 18, SelfGrowYieldCategory.contentTop(one),
                "a one-row card must centre its single row vertically above the footer");
        assertEquals(4 + 9, SelfGrowYieldCategory.contentTop(two),
                "a two-row card must centre its two rows vertically above the footer");
        assertEquals(4, SelfGrowYieldCategory.contentTop(three),
                "a full three-row card fills the grid area");
        assertTrue(SelfGrowYieldCategory.matrixCaptionY() > SelfGrowYieldCategory.rowY(8) + 18,
                "the centred matrix caption must sit below every product slot");
    }

    @Test
    void aYieldRowRejectsEmptyOrNonPositiveFigures() {
        var matrix = new Item(new Item.Properties());
        var product = new SelfGrowYield.Product(AEItemKey.of(Items.IRON_INGOT), 1L, 60L);
        assertThrows(IllegalArgumentException.class, () -> new SelfGrowYield(matrix, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new SelfGrowYield.Product(product.key(), 0L, 60L));
        assertThrows(IllegalArgumentException.class,
                () -> new SelfGrowYield.Product(product.key(), 1L, 0L));
    }

    @Test
    void theNineProductCeilingIsEnforcedByTheRecordAndTheGrowth() {
        var matrix = new Item(new Item.Properties());
        var items = List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT,
                Items.DIAMOND, Items.EMERALD, Items.QUARTZ,
                Items.AMETHYST_SHARD, Items.REDSTONE, Items.COAL);
        List<SelfGrowYield.Product> nine = new ArrayList<>();
        List<SimplifySingularityCellItem.Entry> entries = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            AEItemKey key = AEItemKey.of(items.get(i));
            nine.add(new SelfGrowYield.Product(key, i + 1L, 60L + i));
            entries.add(new SimplifySingularityCellItem.Entry(() -> key, i + 1L, 60L + i));
        }
        assertEquals(9, new SelfGrowYield(matrix, nine).products().size());
        assertEquals(9, new SimplifySingularityCellItem(new Item.Properties(), entries)
                .growth().entries().size());
        assertThrows(IllegalArgumentException.class,
                () -> new SimplifySingularityCellItem.Growth(
                        java.util.stream.Stream.concat(entries.stream(), entries.stream().limit(1))
                                .toList()));
        assertThrows(IllegalArgumentException.class,
                () -> new SelfGrowYield(matrix,
                        java.util.stream.Stream.concat(nine.stream(), nine.stream().limit(1)).toList()));
    }

    @Test
    void thePluginRegistersTheCategoryAndRowsWithoutRedundantInfoPages() throws Exception {
        String plugin = Files.readString(SOURCES.resolve("integration/jei/NeoECOPrototypeJeiPlugin.java"));
        assertTrue(plugin.contains("new SelfGrowYieldCategory(guiHelper)"),
                "the yield page is not registered as a JEI category");
        assertTrue(plugin.contains("registration.addRecipes(SelfGrowYieldCategory.TYPE, selfGrowYields())"),
                "no self-growing yield recipes are added to JEI");
        assertFalse(plugin.contains("registration.addIngredientInfo(new ItemStack(yield.matrix())"),
                "the matrix info page repeats the yield page and the item's own hover text");
        assertFalse(plugin.contains("registration.addRecipeCatalyst(matrix, SelfGrowYieldCategory.TYPE)"),
                "matrix catalysts would stack a column of identical icons on the category's left rail");
        assertTrue(plugin.contains("BuiltInRegistries.ITEM"),
                "the plugin no longer walks the item registry, so scripted cells would be left out");
        assertTrue(plugin.contains("if (ModList.get().isLoaded(\"ae2lt\")"),
                "the AE2LT lightning half is not behind its mod gate");
        assertTrue(plugin.contains("if (ModList.get().isLoaded(\"arseng\"))")
                        && plugin.contains("ArsSourceIngredient.register(registration)")
                        && plugin.contains("new ArsSourceIngredientConverter()"),
                "the source ingredient and its ae2jeiintegration converter are not registered behind their mod gates");
        assertFalse(plugin.contains("LightningKeyIngredient.register(registration)")
                        || plugin.contains("new LightningKeyIngredientConverter()"),
                "ae2lt already registers its lightning ingredient type and converter; registering a second "
                        + "type for LightningKey crashes JEI's RegisteredIngredients with a duplicate key");
        String source = Files.readString(SOURCES.resolve("integration/jei/ArsSourceIngredient.java"));
        assertTrue(source.contains("SourceRenderer.INSTANCE.drawInGui"),
                "the source slot must reuse arseng's own terminal sprite");
        String converter = Files.readString(SOURCES.resolve("integration/jei/ArsSourceIngredientConverter.java"));
        assertTrue(converter.contains("implements IngredientConverter<SourceKey>")
                        && converter.contains("new GenericStack(SourceKey.KEY, 1)"),
                "the source key must be bridged into ae2jeiintegration's generic-stack converter");
        String lightningSupport = Files.readString(SOURCES.resolve("integration/jei/LightningYieldSupport.java"));
        assertTrue(lightningSupport.contains("LightningJeiIngredients.TYPE"),
                "the lightning slot must borrow ae2lt's own JEI ingredient type instead of registering one");
        String chemical = Files.readString(SOURCES.resolve("integration/jei/ChemicalYieldSupport.java"));
        assertTrue(chemical.contains("IMekanismAccess.INSTANCE.jeiHelper().getChemicalStackHelper().getIngredientType()")
                        && chemical.contains("copyWithAmount(amount)")
                        && chemical.contains("setCustomRenderer(type, new ChemicalStackRenderer(Math.max(1L, amount), 16, 16))"),
                "the chemical slot must scale its renderer to the batch so 1 mB fills the icon");
        String category = Files.readString(SOURCES.resolve("integration/jei/SelfGrowYieldCategory.java"));
        assertTrue(category.contains("int top = contentTop(recipe)")
                        && category.contains("builder.addSlot(RecipeIngredientRole.INPUT, MATRIX_X, arrowY(top))")
                        && category.contains("columnX(index), rowY(index, top) + (ROW_HEIGHT - SLOT_SIZE) / 2")
                        && category.contains("extras.addRecipeArrowWidget().setPosition(ARROW_X, arrowY(top))"),
                "the slot-and-arrow layout must use the 3x3 grid coordinates centred on the recipe's rows");
        assertTrue(category.contains("if (recipe.hasUniformInterval())")
                        && category.contains("SelfGrowYield.duration(recipe.products().getFirst())")
                        && category.contains(".setPosition(ARROW_X - 4, arrowY(top) + SLOT_SIZE + 2)")
                        && category.contains(".setTextAlignment(HorizontalAlignment.CENTER)"),
                "one compact duration must sit below the arrow for single and multi-product cards alike");
        assertFalse(category.contains("captionY") || category.contains("recipe.lines("),
                "the old product-name caption line overlapping the corner badge must be gone");
        assertTrue(category.contains("extras.addText(List.of(recipe.matrixCaption()), CARD_WIDTH - 2 * MATRIX_X, LINE_HEIGHT)")
                        && category.contains(".setPosition(MATRIX_X, matrixCaptionY())")
                        && category.contains(".setTextAlignment(HorizontalAlignment.CENTER)"),
                "the matrix name footer must be centred below the slot grid");
        assertTrue(category.contains("slot.addItemStack(displayStack(itemKey))")
                        && category.contains("extras.addDrawable(new SelfGrowYieldCountDrawable("
                                + "SelfGrowYield.amountText(product.perBatch())))")
                        && category.contains(".setPosition(columnX(index), rowY(index, top) + (ROW_HEIGHT - SLOT_SIZE) / 2)"),
                "every product slot must draw the batch number in its bottom-right corner");
        String badge = Files.readString(SOURCES.resolve("integration/jei/SelfGrowYieldCountDrawable.java"));
        assertTrue(badge.contains("x + 17 - font.width(text), y + 9, 0xFFFFFF, true"),
                "the badge must match vanilla's bottom-right white-with-shadow item count");
        String lightning = Files.readString(SOURCES.resolve("integration/lightning/LightningSelfSupplyJei.java"));
        assertTrue(lightning.contains("LightningKeys.highVoltage()")
                        && lightning.contains("LightningKeys.extremeHighVoltage()"),
                "the lightning matrix's two batch figures are no longer published to JEI");

        for (String lang : List.of("en_us", "zh_cn")) {
            JsonObject json = JsonParser.parseString(
                    Files.readString(LANG.resolve(lang + ".json"))).getAsJsonObject();
            for (String key : List.of("jei.neoecoprototype.self_grow_yield",
                    "jei.neoecoprototype.self_grow_yield.matrix",
                    "jei.neoecoprototype.self_grow_yield.matrix_caption")) {
                assertTrue(json.has(key) && !json.get(key).getAsString().isBlank(),
                        lang + " is missing the yield page line " + key);
            }
            assertFalse(json.has("jei.neoecoprototype.self_grow_yield.output")
                            || json.has("jei.neoecoprototype.self_grow_yield.interval"),
                    lang + " still carries a removed yield caption key");
        }
    }

    @Test
    void theMatrixFooterDropsOnlyTheSharedEcoL1TierPrefix() throws Exception {
        var shortNames = java.util.Map.of("zh_cn", "奇点矩阵", "en_us", "Singularity Matrix");
        for (String lang : List.of("en_us", "zh_cn")) {
            JsonObject json = JsonParser.parseString(
                    Files.readString(LANG.resolve(lang + ".json"))).getAsJsonObject();
            String captionFormat = json.get("jei.neoecoprototype.self_grow_yield.matrix_caption").getAsString();
            String singularity = json.get("item.neoecoprototype.simplify_singularity_cell").getAsString();
            String lightning = json.get("item.neoecoprototype.lightning_self_supply_matrix").getAsString();
            assertTrue(singularity.startsWith("ECO - L1 "), lang + " singularity matrix must still carry L1");
            assertEquals(shortNames.get(lang), SelfGrowYield.withoutTierPrefix(singularity),
                    lang + " footer must fit the compact card without the ECO - L1 prefix");
            assertEquals(captionFormat.formatted(shortNames.get(lang)),
                    captionFormat.formatted(SelfGrowYield.withoutTierPrefix(singularity)),
                    lang + " footer must keep its translated caption wording");
            assertEquals(captionFormat.formatted(lightning),
                    captionFormat.formatted(SelfGrowYield.withoutTierPrefix(lightning)),
                    lang + " standalone matrix names must stay untouched");
        }
        assertEquals("奇点矩阵", SelfGrowYield.withoutTierPrefix("ECO-L1 奇点矩阵"));
    }
}
