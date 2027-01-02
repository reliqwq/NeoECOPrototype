package cn.dancingsnow.neoecoprototype.gui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The header's framed slot is a search box, not a title plate: it fills the white 107x12 recess at (51, 21)
 * with a plain text field whose C2S text filters the device tree by type name, coordinates and full block
 * name, auto-expanding the matching groups and restoring the player's folded state when cleared. The title
 * moved to the plate's empty top band so neither the title nor the search text overflows the frame.
 */
class WirelessModuleSearchTest {
    private static final Path UI = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/items/WirelessChannelModuleUI.java");
    private static final Path PLATE = Path.of(
            "src/main/resources/assets/neoecoprototype/textures/guis/wireless_channel_module.png");
    private static final Path ZH = Path.of("src/main/resources/assets/neoecoprototype/lang/zh_cn.json");
    private static final Path EN = Path.of("src/main/resources/assets/neoecoprototype/lang/en_us.json");

    @Test
    void theSearchFieldFillsThePlatesFramedSlot() throws Exception {
        BufferedImage plate = ImageIO.read(PLATE.toFile());
        String source = Files.readString(UI);
        int x = Integer.parseInt(group(source, "SEARCH_X\\s*=\\s*(\\d+)"));
        int y = Integer.parseInt(group(source, "SEARCH_Y\\s*=\\s*(\\d+)"));
        int w = Integer.parseInt(group(source, "SEARCH_WIDTH\\s*=\\s*(\\d+)"));
        int h = Integer.parseInt(group(source, "SEARCH_HEIGHT\\s*=\\s*(\\d+)"));
        int textX = Integer.parseInt(group(source, "SEARCH_TEXT_X\\s*=\\s*(\\d+)"));
        int textY = Integer.parseInt(group(source, "SEARCH_TEXT_Y\\s*=\\s*(\\d+)"));
        int textW = Integer.parseInt(group(source, "SEARCH_TEXT_WIDTH\\s*=\\s*(\\d+)"));
        int textH = Integer.parseInt(group(source, "SEARCH_TEXT_HEIGHT\\s*=\\s*(\\d+)"));
        assertEquals(51, x, "the field's hit box must cover the white frame's left rim");
        assertEquals(21, y, "the field's hit box must cover the white frame's top rim");
        assertEquals(107, w, "the field's hit box must span the whole white frame");
        assertEquals(12, h, "the field's hit box must cover the white frame's bottom rim");
        assertEquals(52, textX, "the text must start inside the frame's white left border");
        assertEquals(24, textY, "the text must start below the frame's two-pixel dark header");
        assertEquals(105, textW, "the text must span the frame's grey-blue interior");
        assertEquals(8, textH, "the text must stay above the frame's white bottom edge");
        for (int dx = 0; dx < textW; dx++) {
            assertEquals(0x9A9FB4, plate.getRGB(textX + dx, textY) & 0xFFFFFF,
                    "the search text must land on the plate's grey-blue interior at x=" + (textX + dx));
            assertEquals(0x9A9FB4, plate.getRGB(textX + dx, textY + textH - 1) & 0xFFFFFF,
                    "the search text must stay on the grey-blue interior at the bottom row");
        }
        assertEquals(0xF2F2F2, plate.getRGB(x, y) & 0xFFFFFF,
                "the frame must keep its white top rim outside the text");
        assertEquals(0xF2F2F2, plate.getRGB(x, y + h - 1) & 0xFFFFFF,
                "the frame must keep its white bottom rim outside the text");
        assertEquals(0xF2F2F2, plate.getRGB(x, y + 1) & 0xFFFFFF,
                "the frame must keep its white left rim outside the text");
        assertEquals(0xF2F2F2, plate.getRGB(x + w - 1, y + 1) & 0xFFFFFF,
                "the frame must keep its white right rim outside the text");
        assertEquals(0x696D88, plate.getRGB(textX, textY - 1) & 0xFFFFFF,
                "the frame must keep its dark header above the text");

        int fieldStart = source.indexOf("private UIElement searchField()");
        assertTrue(fieldStart > 0, "the panel no longer builds a search field");
        int fieldEnd = source.indexOf("\n        }\n", fieldStart);
        assertTrue(fieldEnd > fieldStart, "the search field builder has no closing brace");
        String field = source.substring(fieldStart, fieldEnd);
        assertTrue(field.contains("new TextField()"), "the search slot must be a real text field");
        assertTrue(field.contains("setAnyString()"), "device names and coordinates are free text");
        // TextField's constructor sets paddingAll(2): a 8px field leaves only 4px of content, clipping
        // the 7px font into an unreadable smudge. Explicit padding keeps the whole 8px interior for text.
        assertEquals(8, Integer.parseInt(group(field, "fontSize\\((\\d+)\\)")),
                "the search text must be readable at the full 8-pixel interior height");
        assertTrue(field.contains("textShadow(false)"),
                "a shadow inside the 8-pixel recess would blur the glyphs together");
        assertTrue(field.contains("paddingTop(SEARCH_TEXT_Y - SEARCH_Y)")
                        && field.contains("paddingBottom(SEARCH_Y + SEARCH_HEIGHT - SEARCH_TEXT_Y - SEARCH_TEXT_HEIGHT)")
                        && field.contains("paddingHorizontal(SEARCH_TEXT_X - SEARCH_X)"),
                "the field's padding must place its content on the grey-blue interior, overriding the 2px default");
        assertTrue(field.contains("DataBindingBuilder.stringC2S(this::setSearch).build()"),
                "typing must reach the server so the shared tree can be filtered");
        assertTrue(field.contains("backgroundTexture(IGuiTexture.EMPTY)")
                        && field.contains("focusOverlay(IGuiTexture.EMPTY)"),
                "the field must not paint its own box over the plate's framed recess");
        assertTrue(field.contains("Component.translatable(\"gui.neoecoprototype.wireless_module.search_hint\")"),
                "the empty field must show a translated search hint");
        assertTrue(source.contains("root.addChild(panel.searchField())"),
                "the search field must be mounted on the panel");
    }

    @Test
    void theTitleMovedOutOfTheSearchSlotOntoTheTopBand() throws Exception {
        String source = Files.readString(UI);
        assertEquals(10, Integer.parseInt(group(source, "TITLE_X\\s*=\\s*(\\d+)")),
                "the title must start on the top band, not in the search slot");
        assertEquals(4, Integer.parseInt(group(source, "TITLE_Y\\s*=\\s*(\\d+)")),
                "the title must ride the plate's empty top band above the search slot");
        assertEquals(165, Integer.parseInt(group(source, "TITLE_WIDTH\\s*=\\s*(\\d+)")),
                "the top band gives the title room for one line");
        assertEquals(7, Integer.parseInt(group(source, "TITLE_FONT\\s*=\\s*(\\d+)")),
                "the title must stay inside the band on one line");
        assertTrue(source.contains("Horizontal.LEFT, TITLE_X, TITLE_Y, TITLE_WIDTH, TITLE_HEIGHT"),
                "the title must be left-aligned on the top band, like the other machine screens");
    }

    @Test
    void theSearchTextFiltersTheTreeAndRestoresFoldedGroups() throws Exception {
        String source = Files.readString(UI);
        assertTrue(source.contains("private void setSearch(String value)"),
                "the server must hold the search text");
        assertTrue(source.contains("searchText = next;") && source.contains("treeScroll = 0;"),
                "a new search must restart from the top of the filtered tree");
        assertTrue(source.contains("expandedGroups.putAll(expandedBeforeSearch)"),
                "clearing the search must restore the player's folded groups");
        assertTrue(source.contains("expandedBeforeSearch.putAll(expandedGroups)"),
                "starting a search must save the player's folded groups");
        assertTrue(source.contains("expandAllOnSearch = true"),
                "a search must open the matching groups so the hits are visible");
        assertTrue(source.contains("if (!matchesSearch(row, needle))"),
                "rebuildTree must drop devices that do not match the search");
        assertTrue(source.contains("containsIgnoreCase(row.name().getString(), needle)")
                        && source.contains("containsIgnoreCase(row.coords().getString(), needle)")
                        && source.contains("containsIgnoreCase(WirelessLinks.describe(row.pos()), needle)"),
                "a search must match the type name, coordinates and full block name");
        assertTrue(source.contains("toLowerCase(java.util.Locale.ROOT)"),
                "matching must be case-insensitive");
        assertTrue(source.contains("expandedGroups.getOrDefault(typeGroups.get(group).key(), false)"),
                "expansion must be keyed by the type key so filtering never shifts a group's state");
    }

    @Test
    void theSearchHintIsHandWrittenInBothLanguages() throws Exception {
        String key = "gui.neoecoprototype.wireless_module.search_hint";
        JsonObject zh = JsonParser.parseString(Files.readString(ZH)).getAsJsonObject();
        JsonObject en = JsonParser.parseString(Files.readString(EN)).getAsJsonObject();
        assertTrue(zh.has(key) && !zh.get(key).getAsString().isBlank(),
                "zh_cn.json needs the search hint");
        assertTrue(en.has(key) && !en.get(key).getAsString().isBlank(),
                "en_us.json needs the search hint");
        assertTrue(zh.get(key).getAsString().contains("搜索"),
                "the Chinese hint must say it searches");
        assertTrue(en.get(key).getAsString().toLowerCase().contains("search"),
                "the English hint must say it searches");
    }

    private static String group(String source, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(source);
        assertTrue(matcher.find(), "the UI source no longer contains " + regex);
        return matcher.group(1);
    }
}
