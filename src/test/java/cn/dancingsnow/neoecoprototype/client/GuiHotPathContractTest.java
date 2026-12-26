package cn.dancingsnow.neoecoprototype.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

final class GuiHotPathContractTest {
    private static final String ASSEMBLER_SCREEN =
            "cn/dancingsnow/neoecoprototype/client/ProcessorAssemblerScreen";
    private static final String ASSEMBLER_MENU =
            "cn/dancingsnow/neoecoprototype/menu/ProcessorAssemblerMenu";
    private static final String DISSOCIATOR_UI =
            "cn/dancingsnow/neoecoprototype/blockentity/dissociation/MeteoriteDissociatorUI";
    private static final String FACE_PREVIEW =
            "cn/dancingsnow/neoecoprototype/client/MeteoriteDissociatorFacePreview";
    private static final String ASSEMBLER_BE =
            "cn/dancingsnow/neoecoprototype/blockentity/crafting/SimplifyStonecuttingAssemblerBlockEntity";

    @Test
    void assemblerProgressCreatesItsComponentOnlyWhenThePercentageChanges() throws Exception {
        ClassNode screen = ourClass(ASSEMBLER_SCREEN);
        assertTrue(screen.fields.stream().anyMatch(field -> field.name.equals("lastProgressPercent")),
                "the screen must remember the last rendered percentage");
        MethodNode update = method(screen, "updateBeforeRender");
        assertEquals(1, countCalls(update, "net/minecraft/network/chat/Component", "literal"),
                "there must be one progress-label construction site");
        int guard = indexOfField(update, "lastProgressPercent", Opcodes.GETFIELD);
        int literal = indexOfCall(update, "net/minecraft/network/chat/Component", "literal");
        int store = indexOfField(update, "lastProgressPercent", Opcodes.PUTFIELD);
        assertTrue(guard >= 0 && guard < literal && store > guard && store < literal,
                "the cached percentage must gate construction of the new component");
        assertTrue(containsJump(update, guard + 1, literal),
                "an unchanged percentage must skip setFullMsg");
        assertTrue(indexOfCall(update, "appeng/client/gui/widgets/ProgressBar", "setFullMsg") > literal,
                "the progress bar must receive the cached-label update");
    }

    @Test
    void assemblerProgressIsSynchronizedToClients() throws Exception {
        ClassNode menu = ourClass(ASSEMBLER_MENU);
        var progress = menu.fields.stream().filter(field -> field.name.equals("craftProgress")).findFirst()
                .orElseThrow(() -> new AssertionError("the assembler menu must store crafting progress"));
        assertTrue(progress.visibleAnnotations != null && progress.visibleAnnotations.stream().anyMatch(
                        annotation -> annotation.desc.equals("Lappeng/menu/guisync/GuiSync;")),
                "AE2 only sends menu fields annotated with @GuiSync");
    }

    @Test
    void assemblerDialogUsesTheHostBlocksTitle() throws Exception {
        MethodNode update = method(ourClass(ASSEMBLER_SCREEN), "updateBeforeRender");
        int title = indexOfField(update, "title", Opcodes.GETFIELD);
        int override = indexOfNamedCall(update, "setTextContent");
        assertTrue(title >= 0 && override > title,
                "the style's fixed L1 title must be replaced by the menu title each render");
        MethodNode menuType = method(ourClass(ASSEMBLER_MENU), "buildType");
        assertTrue(indexOfCall(menuType, "appeng/menu/implementations/MenuTypeBuilder", "withMenuTitle") >= 0,
                "the menu title must come from the actual L1 or EC9 host block");
        assertTrue(ourClass(ASSEMBLER_MENU).methods.stream().anyMatch(candidate ->
                        candidate.name.startsWith("lambda$buildType$")
                                && indexOfCall(candidate, "net/minecraft/world/level/block/Block", "getName") >= 0),
                "the host block supplies the family-specific display name");
    }

    @Test
    void assemblerUsesTheResultPreviewSlot() throws Exception {
        MethodNode setup = method(ourClass(ASSEMBLER_MENU), "setupConfig");
        assertTrue(indexOfCall(setup,
                        "cn/dancingsnow/neoecoprototype/menu/AssemblerOutputSlot", "<init>") >= 0,
                "the output slot must show the synced in-flight result when no remainder is stored");
    }

    @Test
    void assemblerPreviewSlotGuardsExtractionAndRejectsSlotWrites() throws Exception {
        ClassNode slot = ourClass("cn/dancingsnow/neoecoprototype/menu/AssemblerOutputSlot");
        MethodNode pickup = method(slot, "mayPickup");
        assertTrue(indexOfNamedCall(pickup, "getItem") >= 0
                        && indexOfNamedCall(pickup, "mayPickup") >= 0,
                "pickup must be allowed only when the real backing inventory is non-empty");
        MethodNode remove = method(slot, "remove");
        assertTrue(indexOfNamedCall(remove, "getItem") >= 0 && indexOfNamedCall(remove, "remove") >= 0,
                "direct removal must have the same real-inventory guard");
        assertEquals(0, countCalls(method(slot, "set"), "appeng/api/inventories/InternalInventory", "setItemDirect"),
                "set must not write into the assembler inventory");
        assertEquals(0, countCalls(method(slot, "initialize"), "appeng/api/inventories/InternalInventory", "setItemDirect"),
                "menu initialization must not write into the assembler inventory");
    }

    @Test
    void fullSpeedAssemblerFinishesInOneTick() throws Exception {
        // AE2's own assembler completes at progress >= 100. Six speed cards earn 100 in a single tick, so
        // a > 100 test would silently cost the top speed tier and make a fully upgraded EC9 take two ticks.
        MethodNode tick = method(ourClass(ASSEMBLER_BE), "tickingRequest");
        var instructions = instructions(tick).toList();
        int completion = indexOfCall(tick, ASSEMBLER_BE, "completeJob");
        assertTrue(completion >= 0, "the assembler must complete its active job");
        int branch = -1;
        for (int i = completion - 1; i >= 0; i--) {
            if (instructions.get(i) instanceof JumpInsnNode) {
                branch = i;
                break;
            }
        }
        int comparison = branch - 1;
        assertTrue(branch >= 0 && instructions.get(branch).getOpcode() == Opcodes.IFLT
                        && comparison >= 0 && instructions.get(comparison).getOpcode() == Opcodes.DCMPL,
                "completion must run at progress >= 100, so a maxed EC9 finishes in its first tick");
    }

    @Test
    void workstationCardNameMatchesItsSupportedUpgradeLabel() throws Exception {
        String title = "gui.neoecoprototype.workstation.module.processor_assembly";
        String item = "item.neoecoprototype.processor_assembly_workstation_card";
        assertEquals(langValue("zh_cn", item), langValue("zh_cn", title));
        assertEquals(langValue("en_us", item), langValue("en_us", title));
        String shortTitle = "gui.neoecoprototype.workstation.module_short.processor_assembly";
        assertEquals("L1 装配室", langValue("zh_cn", shortTitle));
        assertEquals("L1 Assembly Room", langValue("en_us", shortTitle));
    }

    @Test
    void unfinishedGuidePagesStayHidden() throws Exception {
        for (String language : new String[]{"", "_zh_cn/"}) {
            String root = "assets/neoecoprototype/ae2guide/" + language + "neoecoprototype_intro/";
            for (String page : new String[]{"meteorite_dissociator.md", "communication_core.md"}) {
                assertNull(GuiHotPathContractTest.class.getClassLoader().getResource(root + page),
                        "the unfinished " + page + " guide must not ship");
            }
            try (InputStream input = GuiHotPathContractTest.class.getClassLoader().getResourceAsStream(root + "index.md")) {
                assertNotNull(input, language + " guide index is missing");
                String index = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                assertFalse(index.contains("meteorite_dissociator"),
                        language + " guide index must not link to the unfinished dissociator");
                assertFalse(index.contains("communication_core"),
                        language + " guide index must not link to the unfinished communication core");
            }
        }
        ClassNode ui = ourClass(DISSOCIATOR_UI);
        assertTrue(ui.methods.stream().flatMap(method -> instructions(method)).noneMatch(instruction ->
                        instruction instanceof MethodInsnNode call && call.owner.equals("guideme/GuidesCommon")),
                "the dissociator panel must not open a hidden guide");
        assertTrue(ui.methods.stream().flatMap(GuiHotPathContractTest::instructions).noneMatch(instruction ->
                        instruction instanceof org.objectweb.asm.tree.LdcInsnNode literal
                                && "gui.neoecoprototype.dissociator_guide".equals(literal.cst)),
                "the hidden guide buttons must not remain in the dissociator panel");
    }

    @Test
    void storageGuideUsesAnAlwaysRegisteredNavigationIcon() throws Exception {
        for (String language : new String[]{"", "_zh_cn/"}) {
            String root = "assets/neoecoprototype/ae2guide/" + language + "neoecoprototype_intro/";
            assertNull(GuiHotPathContractTest.class.getClassLoader().getResource(root + "flux_storage.md"),
                    language + " standalone FE storage page was merged into storage_system.md");
            try (InputStream input = GuiHotPathContractTest.class.getClassLoader()
                    .getResourceAsStream(root + "storage_system.md")) {
                assertNotNull(input, language + " storage guide is missing");
                String frontmatter = new String(input.readAllBytes(), StandardCharsets.UTF_8).split("---", 3)[1];
                assertTrue(frontmatter.contains("icon: neoecoprototype:simplify_storage_controller"),
                        language + " storage guide must use an always-registered navigation icon");
            }
        }
        try (InputStream input = GuiHotPathContractTest.class.getClassLoader().getResourceAsStream(
                "assets/neoecoprototype/models/item/simplify_storage_controller.json")) {
            assertNotNull(input, "the always-registered navigation icon has no item model");
            JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static String langValue(String language, String key) throws Exception {
        try (InputStream input = GuiHotPathContractTest.class.getClassLoader().getResourceAsStream(
                "assets/neoecoprototype/lang/" + language + ".json")) {
            assertNotNull(input, language + " language file is missing");
            return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8))
                    .getAsJsonObject().get(key).getAsString();
        }
    }

    @Test
    void dissociatorPreviewFlushesOnlyBeforeTheSelfFlushingItemRender() throws Exception {
        MethodNode draw = method(ourClass(FACE_PREVIEW), "draw");
        assertEquals(1, countCalls(draw, "net/minecraft/client/gui/GuiGraphics", "flush"),
                "GuiGraphics.renderItem already flushes after drawing the item");
        int flush = indexOfCall(draw, "net/minecraft/client/gui/GuiGraphics", "flush");
        int renderItem = indexOfCall(draw, "net/minecraft/client/gui/GuiGraphics", "renderItem");
        assertTrue(flush >= 0 && flush < renderItem,
                "queued GUI geometry must flush before the preview changes the pose");
        assertEquals(0, countCalls(draw, "net/minecraft/core/BlockPos", "relative"),
                "the preview must not allocate a neighbor position every frame");
        assertTrue(indexOfCall(draw, DISSOCIATOR_UI + "$FacePreviewState", "positionFor") >= 0,
                "the preview must obtain its cached neighbor position from the state");
    }

    @Test
    void dissociatorPreviewPositionIsRecomputedOnlyWhenTheHostMoves() throws Exception {
        MethodNode positionFor = method(ourClass(DISSOCIATOR_UI + "$FacePreviewState"), "positionFor");
        assertTrue(indexOfField(positionFor, "hostPos", Opcodes.GETFIELD) >= 0,
                "the state must compare the current UI host before reusing its neighbor");
        assertEquals(1, countCalls(positionFor, "net/minecraft/core/BlockPos", "relative"),
                "host movement must invalidate the cached neighbor position");
        assertTrue(indexOfField(positionFor, "neighborState", Opcodes.PUTFIELD) >= 0,
                "host movement must invalidate the cached block state");
    }

    private static ClassNode ourClass(String name) throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream input = GuiHotPathContractTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            assertNotNull(input, name + " is missing from the test classpath");
            new ClassReader(input).accept(node, Opcodes.ASM9);
        }
        return node;
    }

    private static MethodNode method(ClassNode owner, String name) {
        MethodNode method = owner.methods.stream().filter(candidate -> candidate.name.equals(name)).findFirst()
                .orElseThrow(() -> new AssertionError(owner.name + " is missing " + name));
        return method;
    }

    private static int countCalls(MethodNode method, String owner, String name) {
        return (int) instructions(method).filter(instruction -> instruction instanceof MethodInsnNode call
                && call.owner.equals(owner) && call.name.equals(name)).count();
    }

    private static int indexOfCall(MethodNode method, String owner, String name) {
        var instructions = instructions(method).toList();
        for (int i = 0; i < instructions.size(); i++) {
            if (instructions.get(i) instanceof MethodInsnNode call
                    && call.owner.equals(owner) && call.name.equals(name)) {
                return i;
            }
        }
        return -1;
    }

    private static int indexOfNamedCall(MethodNode method, String name) {
        var instructions = instructions(method).toList();
        for (int i = 0; i < instructions.size(); i++) {
            if (instructions.get(i) instanceof MethodInsnNode call && call.name.equals(name)) {
                return i;
            }
        }
        return -1;
    }

    private static int indexOfField(MethodNode method, String name, int opcode) {
        var instructions = instructions(method).toList();
        for (int i = 0; i < instructions.size(); i++) {
            if (instructions.get(i) instanceof FieldInsnNode field
                    && field.name.equals(name) && field.getOpcode() == opcode) {
                return i;
            }
        }
        return -1;
    }

    private static boolean containsJump(MethodNode method, int start, int end) {
        var instructions = instructions(method).toList();
        for (int i = start; i < end; i++) {
            if (instructions.get(i) instanceof JumpInsnNode) {
                return true;
            }
        }
        return false;
    }

    private static java.util.stream.Stream<AbstractInsnNode> instructions(MethodNode method) {
        return java.util.stream.StreamSupport.stream(method.instructions.spliterator(), false);
    }
}
