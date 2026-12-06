package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * The charged lattice's warning about lightning lives on the item itself, not in the central tooltip
 * handler, so the language scan alone would not notice if the second line were dropped from the source.
 * Pin both the call site and the two values: the discharge config defaults to an 80% direct-hurt branch,
 * and the line is what tells a player why the bolt they expected did not arrive.
 */
final class ChargedLatticeTooltipTest {

    private static final String BASE = "tooltip.neoecoprototype.charged_green_crystal_matrix";
    private static final String CHANCE = BASE + ".chance";

    @Test
    void theItemRendersTheChanceLineAfterTheInstructionLine() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/items/ChargedGreenCrystalMatrixItem.java"));
        int instruction = source.indexOf("translatable(\"" + BASE + "\")");
        int chance = source.indexOf("translatable(\"" + CHANCE + "\")");
        assertTrue(instruction >= 0, "the charged lattice lost its charging instruction tooltip");
        assertTrue(chance > instruction, "the lightning-chance line must be present and follow the instructions");
    }

    @Test
    void bothLanguagesExplainTheLowBoltChance() throws IOException {
        for (String lang : new String[]{"zh_cn", "en_us"}) {
            var json = JsonParser.parseString(Files.readString(Path.of(
                    "src/main/resources/assets/neoecoprototype/lang/" + lang + ".json")))
                    .getAsJsonObject();
            assertTrue(json.has(CHANCE) && !json.get(CHANCE).getAsString().isBlank(),
                    lang + " has no value for " + CHANCE);
        }
        var zh = JsonParser.parseString(Files.readString(Path.of(
                "src/main/resources/assets/neoecoprototype/lang/zh_cn.json")))
                .getAsJsonObject().get(CHANCE).getAsString();
        assertTrue(zh.contains("引雷概率较低"), "the Chinese tooltip lost the exact warning: " + zh);
    }
}
