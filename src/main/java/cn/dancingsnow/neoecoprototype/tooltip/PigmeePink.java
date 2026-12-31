package cn.dancingsnow.neoecoprototype.tooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

/**
 * Paints the pigmee's name pink in its description and supplies the colour for the inventory label.
 *
 * <p>Minecraft 1.21 resolves language entries through {@code FormattedText.of(String)}, so a {@code §}
 * code written in a JSON language file shows up as a glyph instead of a colour. Splitting the resolved
 * string here keeps the pink on just the name while the rest of the tooltip line stays grey;
 * {@link #COLOR} is applied directly to the whole item label by {@code PigmeeStorageCellItem.getName}.</p>
 */
public final class PigmeePink {
    public static final ChatFormatting COLOR = ChatFormatting.LIGHT_PURPLE;
    private static final List<String> NAMES = List.of("\u732a\u54aa", "Pigmee");

    /** @param base colour for the surrounding text, or null to leave it unstyled as in an item label */
    public static Component tint(String text, ChatFormatting base) {
        MutableComponent out = Component.empty();
        int cursor = 0;
        while (cursor < text.length()) {
            int at = -1;
            int length = 0;
            for (String candidate : NAMES) {
                int found = findIgnoreCase(text, candidate, cursor);
                if (found >= 0 && (at < 0 || found < at)) {
                    at = found;
                    length = candidate.length();
                }
            }
            if (at < 0) {
                out.append(styled(text.substring(cursor), base));
                break;
            }
            if (at > cursor) {
                out.append(styled(text.substring(cursor, at), base));
            }
            out.append(Component.literal(text.substring(at, at + length)).withStyle(COLOR));
            cursor = at + length;
        }
        return out;
    }

    private static int findIgnoreCase(String text, String needle, int from) {
        for (int i = from; i + needle.length() <= text.length(); i++) {
            if (text.regionMatches(true, i, needle, 0, needle.length())) {
                return i;
            }
        }
        return -1;
    }

    private static Component styled(String text, ChatFormatting base) {
        return base == null ? Component.literal(text) : Component.literal(text).withStyle(base);
    }

    private PigmeePink() {
    }
}
