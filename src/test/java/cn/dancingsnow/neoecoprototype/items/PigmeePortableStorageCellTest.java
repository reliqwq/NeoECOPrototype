package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.integration.mekanism.MilkInfusionTestBootstrap;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import cn.dancingsnow.neoecoprototype.tooltip.PigmeePink;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Pins the pigmee portable storage matrix: AE2's own portable-cell host re-tuned to the pigmee
 * ladder, the pink label, and the conditional recipe that builds it from the pigmee matrix housing
 * and pigmeecraft's own storage component.
 */
final class PigmeePortableStorageCellTest {

    private static final Path LANG = Path.of("src/main/resources/assets/neoecoprototype/lang");

    @BeforeAll
    static void bootstrap() {
        MilkInfusionTestBootstrap.initialize();
    }

    /** AE2's portable-cell constructor reads its battery size from AEConfig, which tests don't load. */
    private static PigmeePortableStorageCellItem newItem() {
        var config = mock(appeng.core.AEConfig.class);
        when(config.getPortableCellBattery()).thenReturn(() -> 200_000.0);
        try (var aeConfig = mockStatic(appeng.core.AEConfig.class)) {
            aeConfig.when(appeng.core.AEConfig::instance).thenReturn(config);
            return new PigmeePortableStorageCellItem(new net.minecraft.world.item.Item.Properties());
        }
    }

    @Test
    void thePortableCellCarriesAe2sStandard1kFigures() {
        var item = newItem();
        var stack = new ItemStack(item);
        assertEquals(1024, item.getBytes(stack),
                "the portable matrix must hold a plain 1k, not the pigmee matrix's 2560 bytes");
        assertEquals(63, item.getTotalTypes(stack),
                "the portable matrix must price 63 types like AE2's own 1k portable cell");
        assertEquals(8, item.getBytesPerType(stack),
                "the per-type price must be AE2 1k's 8 bytes");
        assertEquals(0.5, item.getIdleDrain(),
                "the idle drain must stay AE2's portable-cell default");
        assertEquals(1, stack.getMaxStackSize(), "a portable cell must not stack");

        // The one golden carrot meal fills a 2.5k AE battery, and only once.
        assertEquals(PigmeePortableStorageCellItem.BATTERY_AE, item.getAEMaxPower(stack),
                "the battery must top out at 2.5k AE");
    }

    @Test
    void theRecipeIdAndLabelFollowOurSideAndThePigmeePink() throws Exception {
        var item = newItem();
        Registry.register(BuiltInRegistries.ITEM,
                NeoECOPrototype.id("pigmee_portable_storage_cell"), item);
        assertEquals(NeoECOPrototype.id("pigmee_portable_storage_cell"), item.getRecipeId(),
                "the recipe link must point at our own recipe, not an ae2 portable cell recipe");

        var label = item.getName(new ItemStack(item));
        assertEquals(TextColor.fromLegacyFormat(PigmeePink.COLOR),
                label.getStyle().getColor(),
                "the whole inventory label must wear the pigmee pink");
        label.visit((style, text) -> {
            for (int i = 0; i < text.length(); i++) {
                assertEquals(TextColor.fromLegacyFormat(PigmeePink.COLOR), style.getColor(),
                        "no part of the label may stay unstyled");
            }
            return java.util.Optional.empty();
        }, Style.EMPTY);
    }

    @Test
    void theClassWiresAe2sPortableHostWithTheItemMenu() throws Exception {
        var node = new ClassNode();
        try (var input = getClass().getClassLoader().getResourceAsStream(
                "cn/dancingsnow/neoecoprototype/items/PigmeePortableStorageCellItem.class")) {
            assertNotNull(input, "the portable cell class is missing from the test classpath");
            new ClassReader(input).accept(node, Opcodes.ASM9);
        }
        MethodNode constructor = node.methods.stream()
                .filter(m -> "<init>".equals(m.name)).findFirst().orElse(null);
        assertNotNull(constructor);
        boolean opensItemMenu = false;
        boolean usesItemKeyType = false;
        boolean extendsPortableCellItem = false;
        for (var insn : constructor.instructions) {
            if (insn instanceof FieldInsnNode field) {
                opensItemMenu |= "PORTABLE_ITEM_CELL_TYPE".equals(field.name)
                        && "appeng/menu/me/common/MEStorageMenu".equals(field.owner);
            }
            if (insn instanceof org.objectweb.asm.tree.MethodInsnNode call) {
                extendsPortableCellItem |= "<init>".equals(call.name)
                        && "appeng/items/tools/powered/PortableCellItem".equals(call.owner);
                usesItemKeyType |= "items".equals(call.name)
                        && "appeng/api/stacks/AEKeyType".equals(call.owner);
            }
        }
        assertTrue(extendsPortableCellItem, "the class must extend AE2's PortableCellItem");
        assertTrue(opensItemMenu, "the host must open AE2's portable item cell menu");
        assertTrue(usesItemKeyType, "the portable matrix must hold items, not fluids");

        boolean usesPigmeePink = false;
        for (var insn : node.methods.stream()
                .filter(m -> "getName".equals(m.name)).findFirst().orElseThrow().instructions) {
            if (insn instanceof FieldInsnNode field) {
                usesPigmeePink |= "COLOR".equals(field.name)
                        && "cn/dancingsnow/neoecoprototype/tooltip/PigmeePink".equals(field.owner);
            }
        }
        assertTrue(usesPigmeePink, "the label must route through PigmeePink.COLOR");

        // Both open paths must gate on the sneaking right-click; a plain right-click passes through.
        for (String method : List.of("use", "onItemUseFirst")) {
            MethodNode opener = node.methods.stream()
                    .filter(m -> method.equals(m.name)).findFirst().orElse(null);
            assertNotNull(opener, "the " + method + " override is missing");
            boolean checksSneak = false;
            for (var insn : opener.instructions) {
                if (insn instanceof org.objectweb.asm.tree.MethodInsnNode call) {
                    checksSneak |= "isInAlternateUseMode".equals(call.name)
                            && "appeng/util/InteractionUtil".equals(call.owner);
                }
            }
            assertTrue(checksSneak,
                    "the " + method + " override must open the GUI only while sneaking");
        }
    }

    @Test
    void thePortableMatrixHasNoDisassemblyRoute() throws Exception {
        var disassembly = Path.of("src/main/resources/data/neoecoprototype/recipe/disassembly");
        try (var files = Files.walk(disassembly)) {
            assertTrue(files.map(Path::getFileName).map(Path::toString)
                            .noneMatch(name -> name.contains("pigmee_portable")),
                    "the portable matrix must not be taken apart");
        }
        // The pig's cry answers only the drive-mounted pigmee matrix class, never the portable one.
        var mixin = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/mixin/PigmeeDisassemblySoundMixin.java"));
        assertTrue(mixin.contains("instanceof PigmeeStorageCellItem")
                        && !mixin.contains("PigmeePortableStorageCellItem"),
                "the disassembly sound must stay off the portable matrix");
    }

    @Test
    void bothLanguagesNameItAndTheConditionalRecipeBuildsItFromPigmeecraft() throws Exception {
        var zh = JsonParser.parseString(Files.readString(LANG.resolve("zh_cn.json"))).getAsJsonObject();
        var en = JsonParser.parseString(Files.readString(LANG.resolve("en_us.json"))).getAsJsonObject();
        assertEquals("ECO - 猪咪便携式存储矩阵",
                zh.get("item.neoecoprototype.pigmee_portable_storage_cell").getAsString());
        assertEquals("ECO - Pigmee Portable Storage Matrix",
                en.get("item.neoecoprototype.pigmee_portable_storage_cell").getAsString());

        var recipe = JsonParser.parseString(Files.readString(Path.of(
                "src/main/resources/data/neoecoprototype/recipe/pigmee_portable_storage_cell.json")))
                .getAsJsonObject();
        assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
        var conditions = recipe.getAsJsonArray("neoforge:conditions");
        assertEquals(2, conditions.size());
        assertEquals("neoforge:mod_loaded", conditions.get(0).getAsJsonObject().get("type").getAsString());
        assertEquals("pigmeecraft", conditions.get(0).getAsJsonObject().get("modid").getAsString());
        assertEquals("neoforge:item_exists", conditions.get(1).getAsJsonObject().get("type").getAsString());
        assertEquals("pigmeecraft:pigmee_storage_component",
                conditions.get(1).getAsJsonObject().get("item").getAsString(),
                "the storage component is pigmeecraft's own item, not one we register");
        var ingredients = recipe.getAsJsonArray("ingredients");
        assertEquals("neoecoprototype:pigmee_storage_matrix_housing",
                ingredients.get(0).getAsJsonObject().get("item").getAsString());
        assertEquals("pigmeecraft:pigmee_storage_component",
                ingredients.get(1).getAsJsonObject().get("item").getAsString());
        assertEquals("neoecoprototype:pigmee_portable_storage_cell",
                recipe.getAsJsonObject("result").get("id").getAsString());

        var model = JsonParser.parseString(Files.readString(Path.of(
                "src/main/resources/assets/neoecoprototype/models/item/pigmee_portable_storage_cell.json")))
                .getAsJsonObject();
        var textures = model.getAsJsonObject("textures");
        assertEquals("neoecoprototype:item/storage_recolor/pigmee_portable",
                textures.get("layer0").getAsString(),
                "the portable matrix must use the hand-drawn piggy-bank sprite as a single layer");
        assertTrue(Files.exists(Path.of(
                "src/main/resources/assets/neoecoprototype/textures/item/storage_recolor/pigmee_portable.png")),
                "the piggy-bank sprite must ship with the model");
    }

    @Test
    void theCarrotMealEcoDriveFaceAndDriveModelAreAllWired() throws Exception {
        String sources = "src/main/java/cn/dancingsnow/neoecoprototype";

        var handler = Files.readString(Path.of(sources,
                "items/PigmeePortableEcoCellHandler.java"));
        assertTrue(handler.contains("implements IECOCellHandler")
                        && handler.contains("ECOStorageCells.register(INSTANCE)")
                        && handler.contains("new ECOStorageCell(stack, saveProvider)")
                        && handler.contains("instanceof PigmeePortableStorageCellItem"),
                "eco drives need the handler registered and building a real ECOStorageCell");

        var main = Files.readString(Path.of(sources, "NeoECOPrototype.java"));
        assertTrue(main.contains("items.PigmeePortableEcoCellHandler::register"),
                "the eco handler must join commonSetup's enqueueWork");

        var client = Files.readString(Path.of(sources, "client/NeoECOPrototypeClient.java"));
        assertTrue(client.contains(
                        "ECOCellModels.register(ModRegistration.PIGMEE_PORTABLE_STORAGE_CELL.get(), cellModel(\"l1_pigmee\"))"),
                "an eco drive must show the portable matrix with the pigmee matrix's own cell model");

        // The eco-side interface cannot be implemented in Java (PortableCellItem.getTier returns
        // StorageTier, eco's returns IECOTier), so it rides in through a Mixin on AE2's class.
        var mixinsJson = JsonParser.parseString(Files.readString(Path.of(
                "src/main/resources/neoecoprototype.mixins.json"))).getAsJsonObject();
        assertTrue(mixinsJson.getAsJsonArray("mixins").toString()
                        .contains("PigmeePortableCellEcoInterfaceMixin"),
                "the eco interface must be applied through the mixins.json list");
        var ecoMixin = Files.readString(Path.of(sources,
                "mixin/PigmeePortableCellEcoInterfaceMixin.java"));
        assertTrue(ecoMixin.contains("implements IBasicECOCellItem")
                        && ecoMixin.contains("PortableCellItem.class")
                        && ecoMixin.contains("SimplifyTier.L1")
                        && ecoMixin.contains("return 1024L"),
                "the mixin must carry the 1k ladder and the L1 tier onto AE2's portable cell class");

        // The gesture split: feeding rides the plain right-click, the GUI opens on the sneak one.
        // No charge limit: every carrot is another full charge.
        var item = Files.readString(Path.of(sources, "items/PigmeePortableStorageCellItem.java"));
        assertTrue(item.contains("Items.GOLDEN_CARROT")
                        && item.contains("setAECurrentPower(stack, getAEMaxPower(stack))")
                        && !item.contains("PIGMEE_PORTABLE_FED")
                        && !item.contains("hasEaten"),
                "the meal must consume a carrot and fill the 2.5k AE battery with no charge limit");

        var zh = JsonParser.parseString(Files.readString(LANG.resolve("zh_cn.json"))).getAsJsonObject();
        var en = JsonParser.parseString(Files.readString(LANG.resolve("en_us.json"))).getAsJsonObject();
        assertTrue(zh.get("item.neoecoprototype.pigmee_portable_storage_cell.desc").getAsString()
                        .contains("金胡萝卜"),
                "the tooltip must tell the player about the golden carrot meal");
        assertTrue(en.get("item.neoecoprototype.pigmee_portable_storage_cell.desc").getAsString()
                        .contains("golden carrot"),
                "the tooltip must tell the player about the golden carrot meal");
        var tooltip = Files.readString(Path.of(sources, "tooltip/SimplifyTooltipHandler.java"));
        assertTrue(tooltip.contains("PIGMEE_PORTABLE_STORAGE_CELL.get()"),
                "the tooltip handler must colour the portable matrix's description");
    }
}
