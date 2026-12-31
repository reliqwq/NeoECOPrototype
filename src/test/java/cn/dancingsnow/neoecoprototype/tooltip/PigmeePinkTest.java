package cn.dancingsnow.neoecoprototype.tooltip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Pins the pigmee matrix's tooltip and item-label pink, plus the ME-drive note above its signature.
 * Language entries cannot carry 1.21 colour codes, so both colours come from {@link PigmeePink} and a
 * rename of the item or handler wiring would silently drop them.
 */
final class PigmeePinkTest {

    private static final Path LANG = Path.of("src/main/resources/assets/neoecoprototype/lang");
    private static final String PINK = "PigmeePink";

    @Test
    void onlyThePigmeeNameIsPinkInTheTooltip() {
        assertEquals(ChatFormatting.LIGHT_PURPLE, PigmeePink.COLOR,
                "the inventory label and tooltip share the same pink");
        assertEquals(List.of(
                new Part("\u732a\u54aa", TextColor.fromLegacyFormat(ChatFormatting.LIGHT_PURPLE)),
                new Part("\u7684\u809a\u5b50\u7a7a\u7a7a\u7684", TextColor.fromLegacyFormat(ChatFormatting.GRAY))),
                styled(PigmeePink.tint("\u732a\u54aa\u7684\u809a\u5b50\u7a7a\u7a7a\u7684", ChatFormatting.GRAY)),
                "the tooltip line must pink the name and keep the rest grey");
        assertEquals(List.of(
                new Part("The ", TextColor.fromLegacyFormat(ChatFormatting.GRAY)),
                new Part("pigmee", TextColor.fromLegacyFormat(ChatFormatting.LIGHT_PURPLE)),
                new Part("'s belly is empty -", TextColor.fromLegacyFormat(ChatFormatting.GRAY))),
                styled(PigmeePink.tint("The pigmee's belly is empty -", ChatFormatting.GRAY)),
                "the English name must take the same pink");
        assertEquals(List.of(new Part("Can be placed in an ME Drive", TextColor.fromLegacyFormat(ChatFormatting.GRAY))),
                styled(PigmeePink.tint("Can be placed in an ME Drive", ChatFormatting.GRAY)),
                "the ME-drive line must stay plain grey");
    }

    @Test
    void bothLanguageFilesLeadWithTheDriveNoteThenABlankLineThenTheOriginalVerse() throws Exception {
        assertEquals(List.of("\u53ef\u4ee5\u653e\u5165 ME \u9a71\u52a8\u5668", "",
                        "\u732a\u54aa\u7684\u809a\u5b50\u7a7a\u7a7a\u7684", "\u597d\u50cf\u80fd\u88c5\u5f88\u591a\u4e1c\u897f",
                        "\u201c\u4f60\u597d\uff0c\u6211\u5403\u4e00\u70b9\u201d"),
                lines("zh_cn"));
        assertEquals(List.of("Can be placed in an ME Drive", "",
                        "The pigmee's belly is empty -", "it looks like it could hold anything.",
                        "\"Hi, may I have a bite?\""),
                lines("en_us"));
    }

    @Test
    void theItemAndTooltipHandlerBothUsePigmeePink() throws Exception {
        var item = read("cn/dancingsnow/neoecoprototype/items/PigmeeStorageCellItem");
        MethodNode getName = item.methods.stream()
                .filter(m -> "getName".equals(m.name))
                .findFirst().orElse(null);
        assertNotNull(getName, "the pigmee item must override getName to tint its label");
        assertTrue(hasField(getName, "cn/dancingsnow/neoecoprototype/tooltip/" + PINK, "COLOR")
                        && hasCall(getName, "withStyle"),
                "getName must paint the whole inventory label with PigmeePink.COLOR");

        var handler = read("cn/dancingsnow/neoecoprototype/tooltip/SimplifyTooltipHandler");
        MethodNode onTooltip = handler.methods.stream()
                .filter(m -> "onItemTooltip".equals(m.name))
                .findFirst().orElse(null);
        assertNotNull(onTooltip, "the tooltip handler must exist");
        assertTrue(hasCall(onTooltip, "cn/dancingsnow/neoecoprototype/tooltip/" + PINK, "tint"),
                "the tooltip handler must route the pigmee description through PigmeePink.tint");
    }

    private static List<String> lines(String lang) throws Exception {
        var json = JsonParser.parseString(Files.readString(LANG.resolve(lang + ".json"))).getAsJsonObject();
        return TooltipLines.split(
                json.get("item.neoecoprototype.pigmee_storage_cell.desc").getAsString());
    }

    private record Part(String text, TextColor color) {}

    private static List<Part> styled(Component component) {
        List<Part> parts = new ArrayList<>();
        component.visit((style, text) -> {
            parts.add(new Part(text, style.getColor()));
            return Optional.empty();
        }, Style.EMPTY);
        return parts;
    }

    private static boolean hasCall(MethodNode method, String owner, String name) {
        for (var insn : method.instructions) {
            if (insn instanceof MethodInsnNode call && owner.equals(call.owner) && name.equals(call.name)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasCall(MethodNode method, String name) {
        for (var insn : method.instructions) {
            if (insn instanceof MethodInsnNode call && name.equals(call.name)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasField(MethodNode method, String owner, String name) {
        for (var insn : method.instructions) {
            if (insn instanceof FieldInsnNode field && owner.equals(field.owner) && name.equals(field.name)) {
                return true;
            }
        }
        return false;
    }

    private static ClassNode read(String internalName) throws Exception {
        try (InputStream input = PigmeePinkTest.class.getClassLoader()
                .getResourceAsStream(internalName + ".class")) {
            assertNotNull(input, "missing compiled class " + internalName);
            ClassNode node = new ClassNode();
            new ClassReader(input).accept(node, 0);
            return node;
        }
    }
}
