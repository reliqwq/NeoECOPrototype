package cn.dancingsnow.neoecoprototype.tooltip;

import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TooltipTypographyTest {

    private static List<String> keybindTexts(String text) {
        return TooltipTypography.splitKeybinds(text).stream()
                .filter(TooltipTypography.Segment::keybind)
                .map(TooltipTypography.Segment::text)
                .toList();
    }

    private static void assertReconstructed(String text) {
        String joined = TooltipTypography.splitKeybinds(text).stream()
                .map(TooltipTypography.Segment::text)
                .reduce("", String::concat);
        assertEquals(text, joined, "splitting must never drop or duplicate characters");
    }

    @Test
    void wirelessLinkCardStringsHighlightTheirKeybinds() throws IOException {
        var json = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/neoecoprototype/lang/zh_cn.json"))).getAsJsonObject();

        String tooltip = json.get("item.neoecoprototype.wireless_link_card.tooltip").getAsString();
        assertReconstructed(tooltip);
        assertEquals(List.of("Shift+右键", "Shift+右键"), keybindTexts(tooltip));

        String mode = json.get("item.neoecoprototype.wireless_link_card.mode").getAsString()
                .replace("%s", "连接");
        assertReconstructed(mode);
        assertEquals(List.of("Shift+滚轮"), keybindTexts(mode));

        String desc = json.get("item.neoecoprototype.wireless_link_card.mode_connect_desc").getAsString();
        assertEquals(List.of("Shift+右键"), keybindTexts(desc));
        String check = json.get("item.neoecoprototype.wireless_link_card.check").getAsString();
        assertEquals(List.of("右键"), keybindTexts(check));
    }

    @Test
    void neighbouringModsKeybindShapesAndNonKeybindBrackets() {
        assertEquals(List.of("Shift + 右键"),
                keybindTexts("Shift + 右键高级无线过载控制器绑定频率"));
        assertEquals(List.of("Ctrl + 右键"),
                keybindTexts("按住 Ctrl + 右键：批量切换六面相邻同类设备供电"));
        assertEquals(List.of("Shift + 滚轮"),
                keybindTexts("Shift + 滚轮或按键绑定切换频率自动连接"));
        assertEquals(List.of("[G]"), keybindTexts("Hold [G] to open guide"));

        assertEquals(List.of(), keybindTexts("[Group] 扩容卡说明：AE2 网络合并"));
    }

    @Test
    void normalizeMovesDefaultSpansToUniformFontAndKeepsOriginalColoursAndBold() {
        Component line = Component.literal("当前模式：").withStyle(ChatFormatting.GREEN)
                .append(Component.literal("连接").withStyle(ChatFormatting.GREEN).withStyle(s -> s.withBold(true)))
                .append(Component.literal("（Shift+滚轮切换）").withStyle(ChatFormatting.GREEN));

        Component out = TooltipFontStyle.normalize(line);
        assertEquals(line.getString(), out.getString());

        List<String> texts = new ArrayList<>();
        List<Style> styles = new ArrayList<>();
        out.visit((style, text) -> {
            texts.add(text);
            styles.add(style);
            return java.util.Optional.empty();
        }, Style.EMPTY);

        TextColor green = Component.literal("x").withStyle(ChatFormatting.GREEN).getStyle().getColor();
        TextColor yellow = Component.literal("x").withStyle(ChatFormatting.YELLOW).getStyle().getColor();
        for (int i = 0; i < texts.size(); i++) {
            assertEquals(TooltipFontStyle.UNIFORM_FONT, styles.get(i).getFont());
            if (texts.get(i).contains("Shift")) {
                assertEquals(yellow, styles.get(i).getColor());
            } else {
                assertEquals(green, styles.get(i).getColor());
            }
            if (texts.get(i).equals("连接")) {
                assertTrue(styles.get(i).isBold(), "bold inside a line must survive font normalization");
            }
        }
        assertTrue(texts.contains("Shift+滚轮"), "keybind segment must be isolated so yellow does not spill: " + texts);
    }

    @Test
    void explicitIconFontsAreNotOverwritten() {
        ResourceLocation iconFont = ResourceLocation.parse("ae2:icons");
        Component line = Component.literal("icon").withStyle(Style.EMPTY
                .withFont(iconFont).withColor(ChatFormatting.RED));

        Component out = TooltipFontStyle.normalize(line);
        List<Style> styles = new ArrayList<>();
        out.visit((style, text) -> {
            styles.add(style);
            return java.util.Optional.empty();
        }, Style.EMPTY);
        assertEquals(1, styles.size());
        assertEquals(iconFont, styles.get(0).getFont());
    }

    @Test
    void handlerRunsFontPassAtLowestPriority() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/tooltip/SimplifyTooltipHandler.java"));
        assertTrue(source.contains("@SubscribeEvent(priority = EventPriority.LOWEST)"),
                "font pass must run after mods that append tooltip lines");
        assertTrue(source.contains("TooltipFontStyle.normalize("),
                "tooltip lines must pass through TooltipFontStyle.normalize");
        assertFalse(source.contains("withFont(") && source.contains("forceUnicodeFont"),
                "font unification must stay on tooltip spans, not global options");
    }

    @Test
    void theFontPassOnlyTouchesOurOwnItems() throws IOException {
        // Issue #24: the pass ran on every tooltip in the game and flipped other mods' items to the
        // Unicode font. The handler must gate on the hovered stack's registry namespace before touching
        // any line - a rename of the mod id or a dropped gate silently brings the bug back.
        String source = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/tooltip/SimplifyTooltipHandler.java"));
        assertTrue(source.contains("onItemTooltipFont(ItemTooltipEvent event)"),
                "the font pass must stay on ItemTooltipEvent");
        String handlerBody = source.substring(source.indexOf("onItemTooltipFont"));
        assertTrue(handlerBody.contains("BuiltInRegistries.ITEM"),
                "the gate must read the hovered stack's registry key");
        assertTrue(handlerBody.contains(".getNamespace().equals(NeoECOPrototype.MOD_ID)"),
                "the gate must compare the namespace against our mod id");
        int gate = handlerBody.indexOf("getNamespace()");
        int loop = handlerBody.indexOf("tooltip.set(i");
        assertTrue(gate >= 0 && loop > gate,
                "the namespace gate must come before any tooltip line is rewritten");
    }

    @Test
    void theItemLabelKeepsTheDefaultFont() throws IOException {
        // 2026-12-31: the pass also unified the item's own name line and the user asked it back to the
        // default font - the unification exists for the description lines below the label.
        String source = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/tooltip/SimplifyTooltipHandler.java"));
        String handlerBody = source.substring(source.indexOf("onItemTooltipFont"));
        assertTrue(handlerBody.contains("for (int i = 1; i < tooltip.size(); i++)"),
                "the font pass must start at line 1, leaving the item label untouched");
        assertFalse(handlerBody.contains("for (int i = 0; i < tooltip.size(); i++)"),
                "the label line must not be rewritten");
    }
}
