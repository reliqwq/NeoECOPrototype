package cn.dancingsnow.neoecoprototype.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The migration spark's sprites live in a client-only path: RegisterParticleProvidersEvent is never posted
 * on the dedicated server that runs GameTest, so a missing texture or a mistyped sprite name only shows up
 * as a purple-black square in a real client. This guard reads the resource files and our own client bytecode
 * instead, where the wiring is actually written.
 */
final class MigrationParticleResourcesTest {

    private static final Path PARTICLES = Path.of(
            "src/main/resources/assets/neoecoprototype/particles/migration_spark.json");
    private static final Path TEXTURES = Path.of("src/main/resources/assets/neoecoprototype/textures/particle");
    private static final String CLIENT_CLASS = "cn/dancingsnow/neoecoprototype/client/NeoECOPrototypeClient";

    @Test
    void particleDefinitionMatchesTheRegisteredTypeId() throws Exception {
        // The particle engine looks up particles/<registry path>.json for each registered type; a renamed
        // type without a renamed resource silently shows nothing on the client.
        byte[] bytecode = Files.readAllBytes(Path.of("build/classes/java/main/"
                + "cn/dancingsnow/neoecoprototype/NeoECOPrototype.class"));
        var node = new ClassNode();
        new ClassReader(bytecode).accept(node, 0);
        boolean declaresId = false;
        for (MethodNode method : node.methods) {
            for (var insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof org.objectweb.asm.tree.LdcInsnNode constant
                        && "migration_spark".equals(constant.cst)) {
                    declaresId = true;
                }
            }
        }
        assertTrue(declaresId, "the particle type must be registered under the id migration_spark");
        assertTrue(Files.isRegularFile(PARTICLES), "particles/migration_spark.json is missing: " + PARTICLES);
    }

    @Test
    void everyDeclaredSpriteHasItsOwnPng() throws Exception {
        var json = JsonParser.parseString(Files.readString(PARTICLES)).getAsJsonObject();
        var textures = json.getAsJsonArray("textures");
        assertEquals(8, textures.size(),
                "the spark needs eight animation frames like vanilla's dust, otherwise it never fades out");
        for (int i = 0; i < textures.size(); i++) {
            var name = textures.get(i).getAsString();
            assertTrue(name.startsWith("neoecoprototype:"),
                    "the spark must not borrow a vanilla sprite: " + name);
            var path = TEXTURES.resolve(name.substring("neoecoprototype:".length()) + ".png");
            assertTrue(Files.isRegularFile(path), "declared sprite has no PNG: " + path);
            // PNG header, then IHDR width/height (big-endian at offsets 16..23).
            byte[] png = Files.readAllBytes(path);
            assertEquals(List.of((byte) 0x89, (byte) 'P', (byte) 'N', (byte) 'G'),
                    List.of(png[0], png[1], png[2], png[3]), "not a PNG: " + path);
            int width = ((png[16] & 255) << 24) | ((png[17] & 255) << 16)
                    | ((png[18] & 255) << 8) | (png[19] & 255);
            int height = ((png[20] & 255) << 24) | ((png[21] & 255) << 16)
                    | ((png[22] & 255) << 8) | (png[23] & 255);
            assertEquals(8, width, "wrong sprite width: " + path);
            assertEquals(8, height, "wrong sprite height: " + path);
        }
    }

    /** Byte-for-byte copies of vanilla's generic_0..7 (NeoForge 21.1.251). Pinning them makes the intent
     * explicit: the spark looks exactly like vanilla dust today, and any future art change is deliberate. */
    private static final String[] VANILLA_MD5 = {
            "cee3913ffa97bc3ecb471523619bfaf8", "30f42bb2b9b93ea55f962f4735326c82",
            "6809c834b91d3616c34044d8bfc2a8fe", "b86acc29ba8c769cf9dcb9b04fcf04c1",
            "503607376fc58bb5c41ebd1aace27759", "62ba3b5aad0e806b6be2cf4a5731b5e7",
            "518f27c5b858f6363f0f941ea5c3393d", "cb10c5e57554b1809c191b8075b6548c"
    };

    @Test
    void spritesAreUntouchedVanillaCopies() throws Exception {
        for (int i = 0; i < VANILLA_MD5.length; i++) {
            byte[] png = Files.readAllBytes(TEXTURES.resolve("migration_spark_" + i + ".png"));
            var digest = java.security.MessageDigest.getInstance("MD5").digest(png);
            var hex = java.util.HexFormat.of().formatHex(digest);
            assertEquals(VANILLA_MD5[i], hex,
                    "migration_spark_" + i + " diverged from vanilla generic_" + i
                            + " - intentional art changes are fine, but update this fingerprint then");
        }
    }

    /** DustParticleBase reads only getScale() from the options. Vanilla's DustParticle subclass is the one
     * that seeds rCol/gCol/bCol from the colour - forget that and every migration tier renders plain white. */
    @Test
    void rendererSeedsRgbFromTheOptions() throws Exception {
        byte[] bytecode = Files.readAllBytes(Path.of("build/classes/java/main/"
                + "cn/dancingsnow/neoecoprototype/particle/MigrationParticle.class"));
        var node = new ClassNode();
        new ClassReader(bytecode).accept(node, 0);
        boolean seedsRgb = false;
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name)) {
                continue;
            }
            int randomizeCalls = 0;
            int colourWrites = 0;
            for (var insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call && "randomizeColor".equals(call.name)) {
                    randomizeCalls++;
                }
                if (insn instanceof FieldInsnNode field
                        && org.objectweb.asm.Opcodes.PUTFIELD == field.getOpcode()
                        && List.of("rCol", "gCol", "bCol").contains(field.name)) {
                    colourWrites++;
                }
            }
            if (randomizeCalls == 3 && colourWrites == 3) {
                seedsRgb = true;
                break;
            }
        }
        assertTrue(seedsRgb, "the particle renderer must copy the options' RGB into rCol/gCol/bCol, "
                + "otherwise every tier is the same colour");
    }

    @Test
    void clientRegistersTheParticleProviders() throws Exception {
        byte[] bytecode = Files.readAllBytes(Path.of("build/classes/java/main/"
                + CLIENT_CLASS.replace('.', '/') + ".class"));
        var node = new ClassNode();
        new ClassReader(bytecode).accept(node, 0);
        boolean registeredSpriteSet = false;
        for (MethodNode method : node.methods) {
            for (var insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call
                        && "registerSpriteSet".equals(call.name)
                        && "net/neoforged/neoforge/client/event/RegisterParticleProvidersEvent".equals(call.owner)) {
                    registeredSpriteSet = true;
                }
            }
        }
        assertTrue(registeredSpriteSet,
                "the client must register the spark's SpriteSet provider, or it renders as a missing square");
    }
}
