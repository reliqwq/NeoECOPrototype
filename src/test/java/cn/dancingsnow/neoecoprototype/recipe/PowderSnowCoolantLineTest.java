package cn.dancingsnow.neoecoprototype.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;

/**
 * Powder snow's coolant rung, read off the data files rather than off a remembered number.
 *
 * <p>The rung is a pair of jsons - our recipe and the {@code c:} fluid tag it points at - and neither one is
 * checked by the game: eco loads them and the bath matches through {@code SizedFluidIngredient}. So this
 * reads both, and reads the rungs upstream ships straight out of the eco jar to keep the ladder claim honest
 * instead of quoting the numbers I typed when I wrote the file.
 *
 * <p>Only the powder snow rung is tag-open. The ice cream rung stays a hard fluid id by reliqwq's ruling of
 * 2026-11-18 - "我们这个是特殊的冰淇淋" - so do not "unify" the two files: the dessert is one of ours and no
 * other pack's equivalent is meant to be able to drive a bath.</p>
 *
 * <p>max_overclock has to be a positive integer that eco's
 * {@code LargeWorkstationOverclock.forCoolingTier} resolves. Eco 21.3.1 only mapped 2/6/9 (to
 * 8x/32x/64x) and returned null for anything else, so the ice cream's original 8 and powder snow's 4
 * silently did nothing; we moved them to 9/6 on 2026-12-09. Eco 21.3.3 kept 2/6/9 as anchors and
 * interpolates between them for any other positive tier, so 8/4 were restored on 2026-12-30. The last
 * test resolves our rungs through the real upstream method rather than quoting a list of magic numbers.</p>
 */
class PowderSnowCoolantLineTest {
    private static final Path OUR_COOLING = Path.of("src/main/resources/data/neoecoprototype/recipe/cooling");
    private static final Path COMMON_TAG = Path.of("src/main/resources/data/c/tags/fluid/powder_snow.json");
    private static final String RUNG = "powder_snow.json";

    /**
     * The rung has to be written as a tag, or another pack's powder snow fluid cannot use it - and it has to
     * sit between the rungs upstream already owns, or a player walks past a rung the game never offered.
     */
    @Test
    void theCoolingRungIsWrittenAsACommonTag() throws IOException {
        var rung = read(OUR_COOLING.resolve(RUNG));
        assertEquals("neoecoae:cooling", rung.get("type").getAsString(), RUNG + " is not an eco cooling recipe");
        var input = rung.getAsJsonObject("input");
        assertTrue(input.has("tag") && !input.has("fluid"),
                RUNG + " must name a fluid tag, not a fluid id - a hard id locks the rung to our own fluid and"
                        + " the whole point of the tag is that any pack's powder snow counts");
        assertEquals("c:powder_snow", input.get("tag").getAsString(),
                RUNG + " points at the wrong common tag");
        assertEquals(100, input.get("amount").getAsInt(), RUNG + " draws a different amount than the other rungs");

        // reliqwq's shape of 2026-11-19: a high coolant with a low ceiling, and the snow melts into water.
        // The output is not decoration - eco's getMaxDrainByOutput (ECOCraftingCoolingController, 21.2.17
        // L212-227) caps the drain by the controller's output hatch, refuses a hatch holding another fluid,
        // and stalls when that hatch is full.
        // The rung moved 4 -> 6 on 2026-12-09 because eco 21.3.1's forCoolingTier only mapped 2/6/9 and
        // paused the large workstation with COOLANT_TIER_LOW on 4. Eco 21.3.3 interpolates between those
        // anchors, so 4 is back: 6000 coolant buys endurance, not sodium's parallelism.
        assertEquals(4, rung.get("max_overclock").getAsInt(),
                RUNG + " is the interpolated rung between water (2) and sodium (6): 6000 coolant buys"
                        + " endurance, not an anchor tier");
        var output = rung.getAsJsonObject("output");
        assertTrue(output.has("id"), RUNG + " has no fluid output at all, so the snow is destroyed rather"
                + " than melted - and the controller would need no output hatch, which is the other half of"
                + " what reliqwq asked for");
        assertEquals("minecraft:water", output.get("id").getAsString(),
                RUNG + " no longer spends the snow into water");
        assertEquals(100, output.get("amount").getAsInt(),
                RUNG + " spends 100 mB of coolant and should hand back 100 mB of water");

        List<String> table = new ArrayList<>();
        int ourCoolant = rung.get("coolant").getAsInt();
        int ourOverclock = rung.get("max_overclock").getAsInt();
        JsonObject above = null;
        for (var foreign : listForeignCoolingRungs()) {
            table.add("upstream: coolant " + foreign.get("coolant").getAsInt() + ", overclock "
                    + foreign.get("max_overclock").getAsInt());
            if (foreign.get("coolant").getAsInt() <= ourCoolant) {
                continue;
            }
            if (above == null || foreign.get("coolant").getAsInt() < above.get("coolant").getAsInt()) {
                above = foreign;
            }
        }
        table.add(0, RUNG + " (ours): coolant " + ourCoolant + ", overclock " + ourOverclock);
        for (Path path : listOurs()) {
            if (path.getFileName().toString().equals(RUNG)) {
                continue;
            }
            var other = read(path);
            table.add(path.getFileName() + " (ours): coolant " + other.get("coolant").getAsInt()
                    + ", overclock " + other.get("max_overclock").getAsInt());
            assertTrue(other.get("coolant").getAsInt() != ourCoolant,
                    "two of our cooling rungs share coolant " + ourCoolant + " - one of them is not a rung");
        }

        assertNotNull(above,
                "our rung pays " + ourCoolant + " but no upstream rung pays more, so powder snow is the top"
                        + " coolant in the game and was not meant as a third rung. Ladder: "
                        + String.join(" | ", table));
        assertTrue(ourOverclock <= above.get("max_overclock").getAsInt(),
                "our rung overclocks " + ourOverclock + " while the rung above it only reaches "
                        + above.get("max_overclock").getAsInt() + ". Ladder: " + String.join(" | ", table));
        assertEquals(6000, ourCoolant, RUNG + " moved off the tuned 6000-coolant, rung-4 endurance"
                + " position - if the ladder was retuned, fix this line and the release notes");
    }

    /**
     * The other half of the same claim: the tag holds our two fluid forms and the one foreign fluid we know
     * is actually registered - AnvilCraft 1.6.0-rc.1 puts {@code minecraft:powder_snow} in the vanilla
     * namespace through {@code ResourceLocation.withDefaultNamespace}. Its entry is optional so a pack
     * without AnvilCraft does not load a dangling tag entry. Any other pack's powder snow still belongs in
     * its own datapack, not in our jar.
     */
    @Test
    void theCommonTagHoldsOurFluidAndAnvilcraftsOptionalOne() throws IOException {
        assertTrue(Files.isRegularFile(COMMON_TAG), COMMON_TAG + " is missing, so the rung matches nothing");
        var values = read(COMMON_TAG).getAsJsonArray("values");
        var seen = new TreeSet<String>();
        boolean anvilcraftOptional = false;
        for (var value : values) {
            if (value.isJsonPrimitive()) {
                seen.add(value.getAsString());
                continue;
            }
            var entry = value.getAsJsonObject();
            String id = entry.get("id").getAsString();
            seen.add(id);
            if (id.equals("minecraft:powder_snow")) {
                assertTrue(entry.has("required") && !entry.get("required").getAsBoolean(),
                        COMMON_TAG + " makes AnvilCraft's fluid mandatory - a pack without AnvilCraft would"
                                + " then fail to build the tag");
                anvilcraftOptional = true;
            }
        }
        assertTrue(seen.contains("neoecoprototype:powder_snow"),
                COMMON_TAG + " does not list our fluid: " + seen);
        assertTrue(seen.contains("neoecoprototype:flowing_powder_snow"),
                COMMON_TAG + " does not list our flowing form: " + seen);
        assertTrue(anvilcraftOptional, COMMON_TAG + " lost the optional minecraft:powder_snow entry -"
                + " the coolant bath would then refuse AnvilCraft's fluid in a pack that has it");
        assertEquals(3, seen.size(), COMMON_TAG + " gained an unexpected member: " + seen
                + " - another pack's fluid belongs in that pack's datapack, not here");
        for (String id : seen) {
            assertTrue(id.startsWith("neoecoprototype:") || id.equals("minecraft:powder_snow"),
                    COMMON_TAG + " ships a foreign member: " + id
                            + " - a pack should add its own through its own datapack, not through our jar");
        }
    }

    /**
     * A tag the viewers cannot name is a tag that shows up as {@code #c:powder_snow} in JEI and one ERROR
     * line in EMI's log - which is exactly what the client run of 2026-11-19 caught. Fluid tags are the one
     * family nobody else names for us: upstream's lang covers the item and block tags we share with it
     * ({@code tag.item.c.budding_blocks} is eco's line, not ours), so this rule watches the fluid dir and
     * leaves the rest alone.
     */
    @Test
    void everyFluidTagWeShipIsNamedInBothLanguages() throws IOException {
        var en = read(Path.of("src/main/resources/assets/neoecoprototype/lang/en_us.json"));
        var zh = read(Path.of("src/main/resources/assets/neoecoprototype/lang/zh_cn.json"));
        var named = new java.util.ArrayList<String>();
        try (var paths = java.nio.file.Files.walk(Path.of("src/main/resources/data"))) {
            for (Path tag : paths.filter(java.nio.file.Files::isRegularFile).toList()) {
                String id = tag.toString().replace('\\', '/');
                int at = id.indexOf("/tags/fluid/");
                if (at < 0) {
                    continue;
                }
                String namespace = id.substring("src/main/resources/data/".length(), id.indexOf('/', at));
                String path = id.substring(at + "/tags/fluid/".length(), id.length() - ".json".length())
                        .replace('/', '.');
                String key = "tag.fluid." + namespace + "." + path;
                named.add(key);
                assertTrue(en.has(key), key + " has no en_us line, so the viewers print the raw tag id");
                assertTrue(zh.has(key), key + " has no zh_cn line, so the Chinese client prints the raw tag id");
            }
        }
        assertTrue(!named.isEmpty(), "no fluid tag json under src/main/resources/data at all - this rule"
                + " matched nothing, so re-check where 1.21 puts fluid tags before trusting a green here");
    }

    /**
     * A coolant rung that upstream's forCoolingTier rejects is worse than no rung: the large workstation
     * marks it, then pauses on COOLANT_TIER_LOW and never drains a drop. Eco 21.3.3 resolves any positive
     * tier by interpolating between its 2/6/9 anchors instead of restricting us to the tiers its own
     * recipes use, so call the real method on each of our rungs and check the resolved profile kept both
     * the tier and a positive parallelism. If a future eco clamps or rejects intermediate tiers again,
     * this goes red instead of shipping a silent no-op.
     */
    @Test
    void everyCoolingRungIsOneUpstreamActuallyAccepts() throws Exception {
        var profile = Class.forName("cn.dancingsnow.neoecoae.blocks.entity.LargeWorkstationOverclock");
        var forCoolingTier = profile.getMethod("forCoolingTier", int.class);
        var coolingTier = profile.getMethod("coolingTier");
        var maxParallelism = profile.getMethod("maxParallelism");
        for (Path path : listOurs()) {
            int rung = read(path).get("max_overclock").getAsInt();
            Object resolved = forCoolingTier.invoke(null, rung);
            assertNotNull(resolved, path.getFileName() + " uses rung " + rung
                    + ", which eco's LargeWorkstationOverclock.forCoolingTier rejects - the large"
                    + " workstation will pause with COOLANT_TIER_LOW and never consume this coolant");
            assertEquals(rung, coolingTier.invoke(resolved), path.getFileName()
                    + " resolved to a different tier than it declared - upstream clamps intermediate"
                    + " tiers instead of interpolating them");
            assertTrue((Integer) maxParallelism.invoke(resolved) > 0, path.getFileName()
                    + " resolved to zero parallelism - the coolant cannot run any batch");
        }
        int lower = (Integer) maxParallelism.invoke(forCoolingTier.invoke(null, 6));
        int upper = (Integer) maxParallelism.invoke(forCoolingTier.invoke(null, 9));
        int middle = (Integer) maxParallelism.invoke(forCoolingTier.invoke(null, 8));
        assertTrue(lower < middle && middle < upper, "intermediate rung 8 no longer interpolates"
                + " between eco's 6 and 9 anchors: " + lower + " / " + middle + " / " + upper);
    }

    private static List<Path> listOurs() throws IOException {
        try (var paths = Files.list(OUR_COOLING)) {
            var found = paths.filter(path -> path.getFileName().toString().endsWith(".json")).sorted().toList();
            assertTrue(!found.isEmpty(), "no cooling recipes under " + OUR_COOLING
                    + ", so this rule read nothing");
            return found;
        }
    }

    /** eco's rungs, out of the jar we build against - the same two the ladder claim compares itself with. */
    private static List<JsonObject> listForeignCoolingRungs() throws IOException {
        var rungs = new ArrayList<JsonObject>();
        Path jar = null;
        for (String entry : System.getProperty("java.class.path").split(java.io.File.pathSeparator)) {
            if (entry.replace('\\', '/').contains("/neoecoae-21.")) {
                jar = Path.of(entry);
            }
        }
        assertNotNull(jar, "no eco jar on the test classpath, so the ladder was compared against nothing");
        try (var zip = new ZipFile(jar.toFile())) {
            var names = zip.stream().filter(entry -> !entry.isDirectory()
                    && entry.getName().startsWith("data/neoecoae/recipe/cooling/")).toList();
            assertTrue(!names.isEmpty(), jar + " carries no cooling recipes - re-read where upstream puts them");
            for (var entry : names) {
                try (Reader reader = new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8)) {
                    var parsed = JsonParser.parseReader(reader);
                    if (!parsed.isJsonObject()) {
                        continue;
                    }
                    var json = parsed.getAsJsonObject();
                    if (json.has("coolant") && json.has("max_overclock")) {
                        rungs.add(json);
                    }
                }
            }
        }
        return rungs;
    }

    private static JsonObject read(Path path) throws IOException {
        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
