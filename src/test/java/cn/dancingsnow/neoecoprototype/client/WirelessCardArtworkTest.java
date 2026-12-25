package cn.dancingsnow.neoecoprototype.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * The link card's two modes wear two different textures. 1.21.1 picks item models through
 * {@code minecraft:custom_model_data}, which {@code WirelessLinkCardItem.toggleMode} sets to 1 on the
 * server when it flips into disconnect mode; the override below is the other half of that contract.
 */
final class WirelessCardArtworkTest {

    private static final Path ASSETS = Path.of("src/main/resources/assets/neoecoprototype");

    @Test
    void disconnectModeOverridesToTheRedCardTexture() throws Exception {
        var model = JsonParser.parseString(Files.readString(ASSETS.resolve("models/item/wireless_link_card.json")))
                .getAsJsonObject();
        assertNotNull(model.getAsJsonObject("textures").get("layer0"),
                "the connect-mode artwork is missing its own texture");
        var overrides = model.getAsJsonArray("overrides");
        assertNotNull(overrides, "the card has no overrides, so both modes look identical");
        assertEquals(1, overrides.size(), "the card should switch artwork on exactly one mode value");
        var entry = overrides.get(0).getAsJsonObject();
        assertEquals(1, entry.getAsJsonObject("predicate").get("minecraft:custom_model_data").getAsInt(),
                "the override must trigger on custom_model_data = 1, what toggleMode writes");
        String target = entry.get("model").getAsString();
        assertEquals("neoecoprototype:item/wireless_link_card_disconnect", target,
                "the disconnect override points at the wrong model");
        var targetModel = JsonParser.parseString(Files.readString(
                ASSETS.resolve("models/" + target.substring("neoecoprototype:".length()) + ".json")))
                .getAsJsonObject();
        String texture = targetModel.getAsJsonObject("textures").get("layer0").getAsString();
        assertEquals("neoecoprototype:item/wireless_link_card_disconnect", texture,
                "the disconnect model does not use the red card artwork");
        assertTrue(Files.exists(ASSETS.resolve("textures/item/wireless_link_card_disconnect.png")),
                "the disconnect card texture is missing from the jar");
        assertTrue(Files.exists(ASSETS.resolve("textures/item/wireless_link_card.png")),
                "the connect card texture is missing from the jar");
    }
}
