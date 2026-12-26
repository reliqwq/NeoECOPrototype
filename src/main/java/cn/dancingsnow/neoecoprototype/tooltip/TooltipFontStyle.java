package cn.dancingsnow.neoecoprototype.tooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class TooltipFontStyle {
    public static final ResourceLocation UNIFORM_FONT = ResourceLocation.parse("minecraft:uniform");

    private TooltipFontStyle() {
    }

    public static Component normalize(Component line) {
        List<Component> parts = new ArrayList<>();
        line.visit((style, text) -> {
            ResourceLocation font = style.getFont();
            if (font != null && !Style.DEFAULT_FONT.equals(font) && !UNIFORM_FONT.equals(font)) {
                parts.add(Component.literal(text).withStyle(style));
                return Optional.empty();
            }
            Style uniform = style.withFont(UNIFORM_FONT);
            for (TooltipTypography.Segment segment : TooltipTypography.splitKeybinds(text)) {
                Style segStyle = segment.keybind()
                        ? uniform.withColor(ChatFormatting.YELLOW)
                        : uniform;
                parts.add(Component.literal(segment.text()).withStyle(segStyle));
            }
            return Optional.empty();
        }, Style.EMPTY);

        if (parts.isEmpty()) {
            return Component.literal("").withStyle(line.getStyle().withFont(UNIFORM_FONT));
        }
        MutableComponent merged = parts.get(0).copy();
        for (int i = 1; i < parts.size(); i++) {
            merged.append(parts.get(i));
        }
        return merged;
    }
}
