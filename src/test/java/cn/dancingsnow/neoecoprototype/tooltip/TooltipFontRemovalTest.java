package cn.dancingsnow.neoecoprototype.tooltip;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Unicode-font unification experiment is gone: it began as a global pass that flipped every
 * tooltip in the game to {@code minecraft:uniform} (issue #24), was narrowed twice, and was removed
 * outright on 2026-12-31 when the user rejected the thin font on the remaining lines too. These
 * guards keep every form of it from coming back quietly - a new helper class, a rewritten handler,
 * or a font switch hidden in the tooltip path.
 */
final class TooltipFontRemovalTest {

    private static final Path HANDLER = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/tooltip/SimplifyTooltipHandler.java");
    private static final Path TOOLTIP_PACKAGE = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/tooltip");

    @Test
    void noTooltipClassRewritesFonts() throws IOException {
        try (Stream<Path> files = Files.list(TOOLTIP_PACKAGE)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file);
                assertFalse(source.contains("withFont(") || source.contains("minecraft:uniform")
                                || source.contains("UNIFORM_FONT"),
                        file + " must not switch tooltip fonts");
                assertFalse(source.contains("TooltipFontStyle") || source.contains("normalize("),
                        file + " must not reintroduce the font unification helper");
            }
        }
    }

    @Test
    void theFontPassStaysRemoved() throws IOException {
        String source = Files.readString(HANDLER);
        assertTrue(source.contains("onItemTooltipFont(ItemTooltipEvent event)"),
                "the (empty) font-pass registration site must stay so the guard has an anchor");
        String body = source.substring(source.indexOf("onItemTooltipFont"));
        assertFalse(body.contains("tooltip.set(") || body.contains("withFont(")
                        || body.contains("normalize("),
                "the font pass must stay empty - no tooltip line may be rewritten");
    }

    @Test
    void theTypographyHelpersAreGone() {
        assertFalse(Files.exists(TOOLTIP_PACKAGE.resolve("TooltipFontStyle.java")),
                "TooltipFontStyle was removed with the unification experiment");
        assertFalse(Files.exists(TOOLTIP_PACKAGE.resolve("TooltipTypography.java")),
                "TooltipTypography was removed with the unification experiment");
    }
}
