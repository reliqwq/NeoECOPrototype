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
        var lines = yield.lines(product);
        assertEquals(1, lines.size());
        var output = ((TranslatableContents) lines.getFirst().getContents());
        assertEquals("jei.neoecoprototype.self_grow_yield.output", output.getKey());
        assertEquals(List.of(appeng.core.localization.Tooltips.ofNumber(7L)), List.of(output.getArgs()));
        var duration = ((TranslatableContents) SelfGrowYield.duration(product).getContents());
        assertEquals("gui.jei.category.smelting.time.seconds", duration.getKey(),
                "the interval must use JEI's furnace time wording under the arrow");
        assertEquals(5L, duration.getArgs()[0]);
        assertTrue(yield.hasUniformInterval());

        var stack = SelfGrowYieldCategory.displayStack(iron, 7L);
        assertEquals(7, stack.getCount());
        assertTrue(iron.matches(stack));
    }

    @Test
    void anAmountBeyondAnItemStackIntStillShowsTheExactNumberInTheLine() {
        AEItemKey iron = AEItemKey.of(Items.IRON_INGOT);
        var product = new SelfGrowYield.Product(iron, Long.MAX_VALUE, 60L);
        assertEquals(Integer.MAX_VALUE,
                SelfGrowYieldCategory.displayStack(iron, product.perBatch()).getCount());
        var args = ((TranslatableContents) new SelfGrowYield(new Item(new Item.Properties()),
                List.of(product)).lines(product).getFirst().getContents()).getArgs();
        assertEquals(appeng.core.localization.Tooltips.ofNumber(Long.MAX_VALUE), args[0],
                "the line must carry the cell's long batch, formatted the same way AE2 terminals do");
        assertFalse(((net.minecraft.network.chat.Component) args[0]).getString().contains("2,147,483,647"),
                "the line must not advertise the capped int count: " + args[0]);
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
            assertEquals(68 + (i / 3) * 92, SelfGrowYieldCategory.columnX(i),
                    "product " + i + " is in the wrong column");
            assertEquals(10 + (i % 3) * 26, SelfGrowYieldCategory.rowY(i),
                    "product " + i + " is in the wrong row");
        }
        int lastRight = SelfGrowYieldCategory.columnX(8) + 16 + 4 + 64;
        assertTrue(lastRight <= SelfGrowYieldCategory.CARD_WIDTH,
                "the last product's text must stay inside the card");
        int lastBottom = SelfGrowYieldCategory.rowY(8) + 22;
        assertTrue(lastBottom <= SelfGrowYieldCategory.CARD_HEIGHT,
                "the last product's second line must stay inside the card");
        assertEquals(SelfGrowYieldCategory.rowY(0) + 3, SelfGrowYieldCategory.arrowY(),
                "the matrix slot and arrow must line up with the first product row");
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
        assertTrue(category.contains("builder.addSlot(RecipeIngredientRole.INPUT, MATRIX_X, rowY)")
                        && category.contains("columnX(index), rowY(index) + (ROW_HEIGHT - SLOT_SIZE) / 2")
                        && category.contains("extras.addRecipeArrowWidget().setPosition(ARROW_X, arrowY())"),
                "the slot-and-arrow layout must use the 3x3 grid coordinates");
        assertTrue(category.contains("SelfGrowYield.duration(recipe.products().getFirst())")
                        && category.contains(".setPosition(ARROW_X - 8, arrowY() + SLOT_SIZE + 2)"),
                "the interval must sit below the arrow like a furnace cook time");
        assertTrue(category.contains("extras.addText(List.of(line), TEXT_WIDTH, LINE_HEIGHT)")
                        && category.contains(".setPosition(x, y)")
                        && category.contains(".setTextAlignment(HorizontalAlignment.CENTER)"),
                "every figure line must be sized as maxWidth/maxHeight and centred in its product column");
        String lightning = Files.readString(SOURCES.resolve("integration/lightning/LightningSelfSupplyJei.java"));
        assertTrue(lightning.contains("LightningKeys.highVoltage()")
                        && lightning.contains("LightningKeys.extremeHighVoltage()"),
                "the lightning matrix's two batch figures are no longer published to JEI");

        for (String lang : List.of("en_us", "zh_cn")) {
            JsonObject json = JsonParser.parseString(
                    Files.readString(LANG.resolve(lang + ".json"))).getAsJsonObject();
            for (String key : List.of("jei.neoecoprototype.self_grow_yield",
                    "jei.neoecoprototype.self_grow_yield.output",
                    "jei.neoecoprototype.self_grow_yield.matrix")) {
                assertTrue(json.has(key) && !json.get(key).getAsString().isBlank(),
                        lang + " is missing the yield page line " + key);
            }
            assertFalse(json.has("jei.neoecoprototype.self_grow_yield.interval"),
                    lang + " still carries the removed 'Time interval:' prefix");
        }
    }
}
