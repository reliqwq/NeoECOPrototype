package cn.dancingsnow.neoecoprototype.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Our screens are parsed with {@code ScreenStyle.GSON.fromJson} + {@code validate()} directly, not
 * through AE2's {@code StyleManager}, so {@code includes} is never expanded and every style document
 * must carry its own palette. {@code PagedCellConfigScreen} shipped without one and the client
 * disconnected with "Palette is missing color DEFAULT_TEXT_COLOR" on first open.
 */
final class ScreenStyleContractTest {
    private static final Path SCREENS = Path.of("src/main/resources/assets/neoecoprototype/screens");

    static Stream<Path> styleDocuments() throws Exception {
        try (Stream<Path> files = Files.list(SCREENS)) {
            var jsons = files.filter(p -> p.getFileName().toString().endsWith(".json")).toList();
            assertFalse(jsons.isEmpty(), "no screen style documents under " + SCREENS);
            return jsons.stream();
        }
    }

    @ParameterizedTest
    @MethodSource("styleDocuments")
    void everyStyleCarriesItsOwnPalette(Path file) throws Exception {
        JsonObject doc = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                .getAsJsonObject();
        JsonObject palette = doc.getAsJsonObject("palette");
        assertNotNull(palette, file + " must declare a palette; our loader ignores includes");
        assertTrue(palette.has("DEFAULT_TEXT_COLOR"),
                file + " palette is missing DEFAULT_TEXT_COLOR, validate() rejects the style");
    }

    @ParameterizedTest
    @MethodSource("styleDocuments")
    void noStyleReliesOnIncludes(Path file) throws Exception {
        JsonObject doc = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertFalse(doc.has("includes"),
                file + " declares includes, but our loader never expands them - dead key, move the "
                        + "content into the document");
    }

    @Test
    void pagedCellConfigDeclaresPlayerInventorySlots() throws Exception {
        JsonObject doc = JsonParser.parseString(
                Files.readString(SCREENS.resolve("paged_cell_config.json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
        JsonObject slots = doc.getAsJsonObject("slots");
        assertNotNull(slots.getAsJsonObject("PLAYER_INVENTORY"), "player inventory slots must be "
                + "declared locally; AE2's common/player_inventory.json include is not expanded");
        assertNotNull(slots.getAsJsonObject("PLAYER_HOTBAR"));
        assertNotNull(slots.getAsJsonObject("CONFIG"));
        assertNotNull(slots.getAsJsonObject("STORAGE_CELL"));
    }
}
