package cn.dancingsnow.neoecoprototype.tooltip;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TooltipTypography {
    private static final Pattern KEYBIND_PATTERN = Pattern.compile(
            "(?i:(?:shift|ctrl|alt|control)(?:\\s*\\+\\s*(?:shift|ctrl|alt|control))*\\s*\\+\\s*"
                    + "(?:右键单击|左键单击|右键|左键|滚轮|中键"
                    + "|right[- ]?click|left[- ]?click|scroll(?:\\s*wheel)?|mouse\\s*wheel))"
                    + "|\\[[A-Z]{1,3}\\]"
                    + "|右键|左键");

    public record Segment(String text, boolean keybind) {
    }

    private TooltipTypography() {
    }

    public static List<Segment> splitKeybinds(String text) {
        List<Segment> out = new ArrayList<>();
        if (text.isEmpty()) {
            return out;
        }
        Matcher matcher = KEYBIND_PATTERN.matcher(text);
        int last = 0;
        while (matcher.find()) {
            if (matcher.start() > last) {
                out.add(new Segment(text.substring(last, matcher.start()), false));
            }
            out.add(new Segment(matcher.group(), true));
            last = matcher.end();
        }
        if (last < text.length()) {
            out.add(new Segment(text.substring(last), false));
        }
        return out;
    }
}
