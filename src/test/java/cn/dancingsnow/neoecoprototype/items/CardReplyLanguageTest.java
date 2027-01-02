package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Every sentence the wireless link card hands a player must go out as a translation key.
 *
 * <p>Why this is a rule and not a preference: until 2026-11-04 the cards built their refusals as plain English
 * strings and only their successes had keys, so a Chinese player who did something wrong - tapped a controller
 * with the unlink card, tapped a wall, tapped a device that carries nothing - read an English sentence, while
 * the one line they wanted less (the device's whole status instrument) was in Chinese. He saw it himself and
 * named it: "有中文有英文". The mixed case is exactly the failure this scan forbids, and it is a scan rather
 * than a behaviour test because a refusal branch needs a world, a config value and a second grid to reach,
 * whereas the shape "this reply has a key" is visible in the source.
 *
 * <p>{@link #eachReplyUsesTheSameSlotsInBothLanguages} also checks the holes: a key shipped in one language
 * with {@code %s} and in the other with {@code %1$s} throws at the player's chat instead of failing here, and
 * two languages that fill different slots still render - with the wrong fact in the wrong place.
 *
 * <p>Deliberately not covered here: whether the {@code en_us} value still renders byte-for-byte the sentence
 * the code builds for the log. That comparison needs the real arguments, so it lives in the gameTest
 * {@code wireless_reply_keys} batch.
 */
final class CardReplyLanguageTest {

    private static final Path MAIN = Path.of("src/main/java/cn/dancingsnow/neoecoprototype");
    private static final List<Path> CARD_SOURCES = List.of(
            MAIN.resolve("event/WirelessLinks.java"),
            MAIN.resolve("items/WirelessLinkCardItem.java"));

    private static final Path LANG_DIR
            = Path.of("src/main/resources/assets/neoecoprototype/lang");
    private static final Path WIRELESS_MODULE_UI = MAIN.resolve("items/WirelessChannelModuleUI.java");
    private static final String KEY_PREFIX = "gui.neoecoprototype.wireless_link.";
    private static final Pattern REPLY_NAME = Pattern.compile("Reply\\.of\\(\\s*\"([a-z0-9_]+)\"");
    private static final Pattern SLOT = Pattern.compile("%(\\d*)\\$?[sd]");

    @Test
    void noCardReplyCanSpeakWithoutALangKey() throws Exception {
        for (Path source : CARD_SOURCES) {
            String text = Files.readString(source);
            assertFalse(text.contains("untranslated"),
                    source + " builds a reply with no lang key again, so its refusals stop being translated");
        }
    }

    @Test
    void everyReplyNameHasItsKeyInBothLanguages() throws Exception {
        var names = replyNames();
        // The expected count makes adding or folding a player-facing outcome explicit.
        assertEquals(5, names.size(), "keyed card replies found: " + names);
        var zh = language("zh_cn");
        var en = language("en_us");
        for (String name : names) {
            String key = KEY_PREFIX + name;
            assertTrue(en.has(key), "en_us.json has no " + key
                    + ", so this reply renders as a bare key for English players");
            assertTrue(zh.has(key), "zh_cn.json has no " + key
                    + ", so this reply renders as a bare key for Chinese players");
        }
    }

    /** Only the short player-facing set ships; every fine-grained gate stays a diagnostic in the source. */
    @Test
    void onlyThePlayerFacingKeysRemainInBothLanguages() throws Exception {
        var expected = new java.util.TreeSet<>(List.of("mode_connect", "mode_disconnect", "link_failed",
                "channels", "channels_none", "dropped", "carries_none"));
        for (String lang : new String[]{"en_us", "zh_cn"}) {
            var root = language(lang).getAsJsonObject();
            var actual = new java.util.TreeSet<String>();
            for (String key : root.keySet()) {
                if (key.startsWith(KEY_PREFIX)) {
                    actual.add(key.substring(KEY_PREFIX.length()));
                }
            }
            assertEquals(expected, actual, lang + ".json still carries keys that no longer reach a player");
        }
    }

    /**
     * Switching modes only flashes "连接模式" / "断开模式" in the action bar; the sentence explaining what
     * each mode does belongs in the tooltip, like the reference frequency card's green status line. Both
     * halves have to stay in sync with the item source and both language files.
     */
    @Test
    void modeDescriptionsLiveInTheTooltipNotInTheSwitchMessage() throws Exception {
        String source = Files.readString(MAIN.resolve("items/WirelessLinkCardItem.java"));
        assertTrue(source.contains("item.neoecoprototype.wireless_link_card.mode_connect_desc"),
                "the tooltip stopped describing connect mode");
        assertTrue(source.contains("item.neoecoprototype.wireless_link_card.mode_disconnect_desc"),
                "the tooltip stopped describing disconnect mode");
        assertTrue(source.contains("displayClientMessage("),
                "the mode switch is back to printing a paragraph in the chat instead of the action bar");
        for (String lang : new String[]{"en_us", "zh_cn"}) {
            var root = language(lang);
            for (String name : new String[]{"mode_connect_desc", "mode_disconnect_desc"}) {
                String key = "item.neoecoprototype.wireless_link_card." + name;
                assertTrue(root.has(key), lang + ".json has no " + key);
            }
        }
    }

    @Test
    void eachReplyUsesTheSameSlotsInBothLanguages() throws Exception {
        var zh = language("zh_cn");
        var en = language("en_us");
        for (String name : replyNames()) {
            String key = KEY_PREFIX + name;
            if (!en.has(key) || !zh.has(key)) {
                continue; // the other test reports a missing key; comparing holes here would just double it
            }
            var enSlots = slots(en.get(key).getAsString());
            var zhSlots = slots(zh.get(key).getAsString());
            assertEquals(enSlots.toString(), zhSlots.toString(),
                    key + " fills different argument slots per language, so one of them shows the wrong fact");
            // String.format refuses a format string that uses %s and %1$s at once, so a value that mixes the
            // two throws at the player's chat instead of here. Several bare %s in a row is fine and is what
            // linked / dropped / raised use.
            assertFalse(mixesSlots(enSlots), key + "'s en_us mixes bare %s with indexed slots, which"
                    + " String.format rejects: " + enSlots);
            assertFalse(mixesSlots(zhSlots), key + "'s zh_cn mixes bare %s with indexed slots, which"
                    + " String.format rejects: " + zhSlots);
        }
    }

    /**
     * The Jade line names the state of the virtual node and nothing else, decided 2026-11-15: the far square's
     * label came out of the payload, so the tooltip spent its whole line on a position and repeated the same
     * coordinate twice for a hub. {@code ...wireless_link.peer} is therefore pinned gone - bringing it back
     * means re-adding the dimension and position to the server payload, which this test would not see.
     */
    @Test
    void wirelessJadeLinesExistInBothLanguagesWithMatchingSlots() throws Exception {
        var en = language("en_us");
        var zh = language("zh_cn");
        for (String name : List.of("live", "waiting", "more")) {
            String key = "jade.neoecoprototype.wireless_link." + name;
            assertTrue(en.has(key), "en_us.json has no " + key);
            assertTrue(zh.has(key), "zh_cn.json has no " + key);
            assertEquals(slots(en.get(key).getAsString()), slots(zh.get(key).getAsString()),
                    key + " fills different argument slots in Jade");
        }
        assertFalse(en.has("jade.neoecoprototype.wireless_link.peer")
                || zh.has("jade.neoecoprototype.wireless_link.peer"),
                "the Jade link line went back to carrying a device label, so the tooltip repeats coordinates"
                        + " instead of naming the state of the virtual node");
    }

    /**
     * A reply line may not reference {@code %2$s} without {@code %1$s}. The card renders these through
     * {@code String.format}, which answers a skipped index with {@code MissingFormatArgumentException} - the
     * refusal never reaches the player, and nothing else in the suite looks at the numbering. Shortening the
     * sentences on 2026-11-15 produced exactly this shape twice in one pass ({@code at_limit} and
     * {@code endpoint_full} kept the second and third number after the device name was dropped from the first),
     * so the rule is checked rather than remembered.
     */
    @Test
    void noReplyLineSkipsASlotIndex() throws Exception {
        var zh = language("zh_cn");
        var en = language("en_us");
        List<String> skipped = new ArrayList<>();
        for (String name : replyNames()) {
            String key = KEY_PREFIX + name;
            for (String lang : List.of("en_us", "zh_cn")) {
                var value = language(lang).has(key) ? language(lang).get(key).getAsString() : "";
                List<String> indices = new ArrayList<>();
                Matcher found = SLOT.matcher(value);
                while (found.find()) {
                    if (!found.group(1).isEmpty()) {
                        indices.add(found.group(1));
                    }
                }
                if (indices.isEmpty()) {
                    continue;
                }
                int highest = indices.stream().mapToInt(Integer::parseInt).max().orElse(0);
                for (int index = 1; index <= highest; index++) {
                    if (!indices.contains(String.valueOf(index))) {
                        skipped.add(key + " (" + lang + ") uses %" + index + "$s nowhere but goes up to %"
                                + highest + "$s");
                    }
                }
            }
        }
        assertTrue(skipped.isEmpty(), "a reply line numbers its slots past an argument the card never passes,"
                + " and String.format throws instead of showing the refusal: " + skipped);
    }

    private static boolean mixesSlots(List<String> found) {
        boolean bare = found.stream().anyMatch(slot -> slot.equals("%s"));
        boolean indexed = found.stream().anyMatch(slot -> !slot.equals("%s"));
        return bare && indexed;
    }

    @Test
    void everyWirelessModulePanelLabelHasMatchingSlotsInBothLanguages() throws Exception {
        String source = Files.readString(WIRELESS_MODULE_UI);
        var keys = new LinkedHashSet<String>();
        Matcher matcher = Pattern.compile("\"(gui\\.neoecoprototype\\.wireless_module\\.[a-z0-9_]+)\"")
                .matcher(source);
        while (matcher.find()) {
            keys.add(matcher.group(1));
        }
        // The guide chip's two-line tooltip borrows AE2's OpenGuide keys instead of a module label.
        // The drain bar's on-plate percentage was dropped 2027-01-03, so its label key went with it.
        assertEquals(25, keys.size(), "wireless module panel labels found: " + keys);

        var en = language("en_us");
        var zh = language("zh_cn");
        for (String key : keys) {
            assertTrue(en.has(key), "en_us.json has no " + key + ", so the module panel draws its key");
            assertTrue(zh.has(key), "zh_cn.json has no " + key + ", so the module panel draws its key");
            var enSlots = slots(en.get(key).getAsString());
            var zhSlots = slots(zh.get(key).getAsString());
            assertEquals(enSlots.toString(), zhSlots.toString(),
                    key + " fills different slots per language");
            assertFalse(mixesSlots(enSlots), key + " mixes bare and indexed en_us slots");
            assertFalse(mixesSlots(zhSlots), key + " mixes bare and indexed zh_cn slots");
        }
    }

    /**
     * The reply names the cards actually build. Read from source rather than from a table on
     * {@code WirelessLinks}, because a reply is a call site, not a field.
     */
    private static Set<String> replyNames() throws Exception {
        var names = new LinkedHashSet<String>();
        for (Path source : CARD_SOURCES) {
            Matcher matcher = REPLY_NAME.matcher(Files.readString(source));
            while (matcher.find()) {
                names.add(matcher.group(1));
            }
        }
        return names;
    }

    private static List<String> slots(String value) {
        var found = new ArrayList<String>();
        Matcher matcher = SLOT.matcher(value);
        while (matcher.find()) {
            found.add(matcher.group());
        }
        return found;
    }

    private static JsonObject language(String name) throws Exception {
        return JsonParser.parseString(Files.readString(LANG_DIR.resolve(name + ".json"))).getAsJsonObject();
    }
}
