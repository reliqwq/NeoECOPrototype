package cn.dancingsnow.neoecoprototype.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * The plain AE2 CPU blocks get a guide page; the CPU plushie deliberately does not, and says its numbers
 * on the item instead. Both halves are easy to lose silently: a page that drops an item id leaves the
 * block with no guide link, and a tooltip that falls back to the grey description branch loses the blue
 * that ties the numbers to the plushie's own name.
 */
class CraftingCpuGuideContractTest {
    private static final Path GUIDE = Path.of("src/main/resources/assets/neoecoprototype/ae2guide");
    private static final String PAGE = "neoecoprototype_intro/computation_system.md";
    private static final List<String> CPU_ITEMS = List.of(
            "neoecoprototype:simplify_crafting_unit",
            "neoecoprototype:simplify_crafting_storage_4m",
            "neoecoprototype:simplify_computation_system");

    @Test
    void theCpuPageIsLinkedFromBothIndexesAndClaimsOnlyPlainCpuBlocks() throws Exception {
        for (String language : List.of("", "_zh_cn/")) {
            Path page = GUIDE.resolve(language).resolve(PAGE);
            assertTrue(Files.isRegularFile(page), page + " is missing");
            String text = Files.readString(page);
            String frontmatter = text.split("---", 3)[1];
            for (String id : CPU_ITEMS) {
                assertTrue(frontmatter.contains("- " + id), page + " has no guide claim for " + id);
            }
            assertFalse(text.contains("fumo_doll_yang120_cpu"),
                    page + " must leave the CPU plushie to its tooltip");
            assertTrue(text.contains("<Row>") && text.contains("<BlockImage id=\"" + CPU_ITEMS.get(0) + "\""),
                    page + " lost the MEGA-style row of block pictures");
            assertTrue(text.contains("ae2:items-blocks-machines/crafting_cpu_multiblock.md"),
                    page + " lost the link to AE2's own crafting CPU page");
            assertFalse(text.contains("&#8203;"),
                    page + " renders the zero-width-space entity as literal text; use ItemLink instead");
            String index = Files.readString(GUIDE.resolve(language)
                    .resolve("neoecoprototype_intro/index.md"));
            assertTrue(index.contains("](computation_system.md)"),
                    language + " index does not link to the page hosting the CPU section");
        }
    }

    @Test
    void eachRecipeThePageDrawsProducesTheItemItShows() throws Exception {
        var tag = Pattern.compile("<RecipeFor\\s+id=\"([^\"]+)\"\\s*/>");
        for (String language : List.of("", "_zh_cn/")) {
            String text = Files.readString(GUIDE.resolve(language).resolve(PAGE));
            var matcher = tag.matcher(text);
            int shown = 0;
            while (matcher.find()) {
                shown++;
                String id = matcher.group(1);
                assertTrue(CPU_ITEMS.contains(id),
                        language + " page draws a recipe outside its item_ids: " + id);
                String path = id.substring(id.indexOf(':') + 1);
                Path recipe = Path.of("src/main/resources/data/neoecoprototype/recipe/" + path + ".json");
                assertTrue(Files.isRegularFile(recipe), recipe + " is missing");
                var json = JsonParser.parseString(Files.readString(recipe)).getAsJsonObject();
                assertEquals(id, json.getAsJsonObject("result").get("id").getAsString(),
                        recipe + " produces something other than " + id);
            }
            assertTrue(shown >= 2, language + " page draws only " + shown + " recipe(s)");
        }
    }

    @Test
    void thePlushieTooltipCarriesBothNumbersInBlue() throws Exception {
        String handler = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/tooltip/SimplifyTooltipHandler.java"));
        assertTrue(handler.contains("item.neoecoprototype.fumo_doll_yang120_cpu.desc"),
                "the tooltip handler lost the CPU plushie's language key");
        assertTrue(Pattern.compile("YANG120_CPU_KEY\\.equals\\(key\\)\\).*?"
                + "Component\\.translatable\\(key\\)\\.withStyle\\(ChatFormatting\\.BLUE\\)",
                Pattern.DOTALL).matcher(handler).find(),
                "the CPU plushie must take the blue branch, not the grey description branch");

        for (String language : List.of("zh_cn", "en_us")) {
            var lang = JsonParser.parseString(Files.readString(Path.of(
                    "src/main/resources/assets/neoecoprototype/lang/" + language + ".json")))
                    .getAsJsonObject();
            var value = lang.get("item.neoecoprototype.fumo_doll_yang120_cpu.desc");
            assertNotNull(value, language + " has no CPU plushie tooltip text");
            assertTrue(value.getAsString().contains("120"),
                    language + " tooltip does not say 120: " + value.getAsString());
        }
    }

    @Test
    void theUnitTooltipStatesItsThreadsInBlue() throws Exception {
        String handler = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/tooltip/SimplifyTooltipHandler.java"));
        assertTrue(handler.contains("item.neoecoprototype.simplify_crafting_unit.desc"),
                "the tooltip handler lost the crafting unit's language key");
        assertTrue(handler.contains("if (stack.is(ModRegistration.CRAFTING_UNIT_ITEM.get()))"),
                "the tooltip handler no longer recognises the crafting unit item");
        assertTrue(Pattern.compile("CRAFTING_UNIT_KEY\\.equals\\(key\\)\\).*?"
                + "Component\\.translatable\\(key\\)\\.withStyle\\(ChatFormatting\\.BLUE\\)",
                Pattern.DOTALL).matcher(handler).find(),
                "the crafting unit must take the blue branch, not the grey description branch");

        for (String language : List.of("zh_cn", "en_us")) {
            var lang = JsonParser.parseString(Files.readString(Path.of(
                    "src/main/resources/assets/neoecoprototype/lang/" + language + ".json")))
                    .getAsJsonObject();
            var value = lang.get("item.neoecoprototype.simplify_crafting_unit.desc");
            assertNotNull(value, language + " has no crafting unit tooltip text");
            assertTrue(value.getAsString().contains("16"),
                    language + " tooltip does not say 16: " + value.getAsString());
        }
    }

    @Test
    void theChinesePageLinksTheStorageNameAsAnItem() throws Exception {
        String text = Files.readString(GUIDE.resolve("_zh_cn/").resolve(PAGE));
        assertTrue(text.contains("<ItemLink id=\"neoecoprototype:simplify_crafting_storage_4m\" />"),
                "the 4M storage name must be a clickable ItemLink, not plain text");
        assertTrue(text.contains("ECOP并行合成单元"),
                "the Chinese page still uses the old crafting-unit name");
    }
}
