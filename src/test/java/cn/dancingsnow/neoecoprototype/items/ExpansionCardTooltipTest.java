package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * The expansion card has no screen, so its tooltip is the whole manual. It used to be one long paragraph
 * that hid the three rules at the end; now it is short rows with a [Group] header. Two things can silently
 * put that back: a language file with a stray section sign (1.21 draws it as a glyph, not a colour), and
 * the tooltip handler losing the branch that colours headers by line shape. This pins both.
 */
final class ExpansionCardTooltipTest {

    private static final String KEY = "item.neoecoprototype.simplify_structure_expansion_card.desc";
    private static final Path HANDLER = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/tooltip/SimplifyTooltipHandler.java");

    @Test
    void expansionCardLinesCarryNoSectionSigns() throws IOException {
        for (String lang : new String[]{"zh_cn", "en_us"}) {
            var json = JsonParser.parseString(Files.readString(Path.of(
                    "src/main/resources/assets/neoecoprototype/lang/" + lang + ".json")))
                    .getAsJsonObject();
            String value = json.get(KEY).getAsString();
            assertFalse(value.indexOf('\u00a7') >= 0, lang + " still uses section signs: 1.21 renders them as glyphs");
            String[] lines = value.split("\n", -1);
            assertTrue(lines.length >= 12, lang + " collapsed the card back into " + lines.length + " lines");
            assertTrue(Arrays.stream(lines).anyMatch(l -> l.startsWith("[")),
                    lang + " lost the [Group] headers that the handler colours yellow");
        }
    }

    @Test
    void handlerColoursCardHeadersByLineShape() throws IOException {
        String source = Files.readString(HANDLER);
        assertTrue(source.contains("EXPANSION_CARD_KEY.equals(key)"),
                "the tooltip handler lost the expansion card's dedicated branch");
        assertTrue(source.contains("line.startsWith(\"[\")"),
                "the card's [Group] headers are no longer coloured by line shape");
    }
}
