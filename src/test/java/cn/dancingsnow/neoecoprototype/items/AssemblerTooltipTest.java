package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

final class AssemblerTooltipTest {

    private static final String KEY = "item.neoecoprototype.simplify_stonecutting_assembler.desc";
    private static final String EC9_KEY = "item.neoecoprototype.ec9_processor_assembler.desc";
    private static final Path GUIDE = Path.of(
            "src/main/resources/assets/neoecoprototype/ae2guide");
    private static final Path HANDLER = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/tooltip/SimplifyTooltipHandler.java");

    @Test
    void l1AssemblerTooltipStatesFourTimesBaseParallelismInBothLanguages() throws IOException {
        var zh = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/neoecoprototype/lang/zh_cn.json"))).getAsJsonObject();
        var en = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/neoecoprototype/lang/en_us.json"))).getAsJsonObject();
        String zhText = zh.get(KEY).getAsString();
        String enText = en.get(KEY).getAsString();
        assertEquals("基础拥有4倍并行（每周期最多执行4份）", zhText);
        assertTrue(enText.contains("4") && enText.toLowerCase(java.util.Locale.ROOT).contains("parallel"),
                "en_us tooltip must state 4x parallelism: " + enText);
        assertFalse(zhText.contains("§") || enText.contains("§"), "section signs render as glyphs in 1.21");
    }

    @Test
    void handlerMapsOnlyTheL1AssemblerItemToThatTooltip() throws IOException {
        String source = Files.readString(HANDLER);
        assertTrue(source.contains(
                "\"item.neoecoprototype.simplify_stonecutting_assembler.desc\""),
                "handler must define the L1 assembler tooltip key");
        assertTrue(source.contains(
                "if (stack.is(ModRegistration.SIMPLIFY_STONECUTTING_ASSEMBLER_ITEM.get())) {\n"
                        + "            return L1_ASSEMBLER_KEY;\n"
                        + "        }")
                || source.contains(
                        "if (stack.is(ModRegistration.SIMPLIFY_STONECUTTING_ASSEMBLER_ITEM.get())) {\r\n"
                                + "            return L1_ASSEMBLER_KEY;\r\n"
                                + "        }"),
                "descriptionKey must return L1_ASSEMBLER_KEY for SIMPLIFY_STONECUTTING_ASSEMBLER_ITEM");
        assertFalse(source.contains("EC9_ASSEMBLER_ITEM.get())) {\n            return L1_ASSEMBLER_KEY")
                || source.contains("EC9_ASSEMBLER_ITEM.get())) {\r\n            return L1_ASSEMBLER_KEY"),
                "EC9 assembler must not claim L1's fixed 4x tooltip");
    }

    @Test
    void ec9AssemblerTooltipStates64ParallelismInBothLanguages() throws IOException {
        var zh = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/neoecoprototype/lang/zh_cn.json"))).getAsJsonObject();
        var en = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/neoecoprototype/lang/en_us.json"))).getAsJsonObject();
        String zhText = zh.get(EC9_KEY).getAsString();
        String enText = en.get(EC9_KEY).getAsString();
        assertEquals("拥有64并行（默认每周期最多执行64份）", zhText);
        assertTrue(enText.contains("64") && enText.toLowerCase(java.util.Locale.ROOT).contains("parallel"),
                "en_us EC9 tooltip must state 64 parallelism: " + enText);
        assertFalse(zhText.contains("§") || enText.contains("§"), "section signs render as glyphs in 1.21");

        String source = Files.readString(HANDLER);
        assertTrue(source.contains("if (stack.is(ModRegistration.EC9_ASSEMBLER_ITEM.get())) {")
                && source.contains("return EC9_ASSEMBLER_KEY;"),
                "descriptionKey must map EC9_ASSEMBLER_ITEM to EC9_ASSEMBLER_KEY");
    }

    @Test
    void guideIndexAndItemIdsClaimBothAssemblers() throws IOException {
        java.util.Set<String> expected = java.util.Set.of(
                "neoecoprototype:simplify_stonecutting_assembler",
                "neoecoprototype:ec9_processor_assembler",
                "neoecoprototype:simplify_pattern_provider");
        java.util.regex.Pattern recipeTag = java.util.regex.Pattern.compile(
                "<RecipeFor\\s+id=\"([^\"]+)\"\\s*/>");
        for (String langDir : new String[]{"", "_zh_cn/"}) {
            Path page = GUIDE.resolve(langDir).resolve("neoecoprototype_intro/processor_assembler.md");
            String text = Files.readString(page);
            String frontmatter = text.split("---", 3)[1];
            for (String id : expected) {
                assertTrue(frontmatter.contains("- " + id), page + " item_ids missing " + id);
            }
            var m = recipeTag.matcher(text);
            int shown = 0;
            while (m.find()) {
                shown++;
                assertTrue(frontmatter.contains("- " + m.group(1)),
                        page + " draws recipe outside item_ids: " + m.group(1));
            }
            assertTrue(shown >= 3, page + " must draw L1, EC9 and provider recipes");

            String index = Files.readString(GUIDE.resolve(langDir)
                    .resolve("neoecoprototype_intro/index.md"));
            assertTrue(index.contains("L1-EC9") && index.contains("](processor_assembler.md)"),
                    "index must link to the assembler page and mention L1-EC9");
        }
    }
}
