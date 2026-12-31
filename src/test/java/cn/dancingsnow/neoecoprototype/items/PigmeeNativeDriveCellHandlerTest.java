package cn.dancingsnow.neoecoprototype.items;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the pigmee matrix's native ME-drive bridge. Two independent gates kept eco cells out of AE2's
 * drive: eco's {@code NativeMEStorageCellFilterMixin} rejects anything implementing
 * {@code INativeMEStorageRestrictedItem}, and AE2's drive filter requires {@code StorageCells.isCellHandled}.
 * If either gate changes shape in an upstream update, or the pigmee item stops opting out, the cell
 * quietly becomes uninsertable again.
 */
final class PigmeeNativeDriveCellHandlerTest {

    private static final String PIGMEE_ITEM =
            "cn/dancingsnow/neoecoprototype/items/PigmeeStorageCellItem";
    private static final String BRIDGE =
            "cn/dancingsnow/neoecoprototype/items/PigmeeNativeDriveCellHandler";
    private static final String ECO_FILTER =
            "cn/dancingsnow/neoecoae/mixins/ae2/storage/NativeMEStorageCellFilterMixin";

    @Test
    void pigmeeItemOptsOutOfEcoNativeStorageRestriction() throws Exception {
        var node = read(PIGMEE_ITEM);
        assertTrue(node.interfaces.contains("cn/dancingsnow/neoecoae/api/storage/INativeMEStorageRestrictedItem"),
                "the pigmee cell must inherit eco's native-ME restriction interface");
        MethodNode override = node.methods.stream()
                .filter(m -> "isNativeMEStorageRestricted".equals(m.name))
                .findFirst().orElse(null);
        assertNotNull(override, "the pigmee cell must override isNativeMEStorageRestricted");
        List<String> insns = new ArrayList<>();
        override.instructions.forEach(insn -> insns.add(insn.getOpcode() + ":" + insn));
        assertTrue(insns.stream().anyMatch(s -> s.startsWith("3:")) && insns.stream().anyMatch(s -> s.startsWith("172:")),
                "the override must return false (ICONST_0 + IRETURN), got " + insns);
    }

    @Test
    void bridgeRegistersAnAe2CellHandlerForThePigmeeItemOnly() throws Exception {
        var node = read(BRIDGE);
        assertTrue(node.interfaces.contains("appeng/api/storage/cells/ICellHandler"),
                "the bridge must implement AE2's ICellHandler");
        MethodNode register = node.methods.stream()
                .filter(m -> "register".equals(m.name))
                .findFirst().orElse(null);
        assertNotNull(register, "the bridge needs a register() entry point");
        assertTrue(hasCall(register, "appeng/api/storage/StorageCells", "addCellHandler"),
                "register() must call StorageCells.addCellHandler");
        MethodNode isCell = node.methods.stream()
                .filter(m -> "isCell".equals(m.name))
                .findFirst().orElse(null);
        assertNotNull(isCell, "the bridge needs isCell()");
        assertTrue(hasType(isCell, PIGMEE_ITEM),
                "isCell() must check for the pigmee item class specifically");
        MethodNode inventory = node.methods.stream()
                .filter(m -> "getCellInventory".equals(m.name))
                .findFirst().orElse(null);
        assertNotNull(inventory, "the bridge needs getCellInventory()");
        assertTrue(hasCall(inventory, "cn/dancingsnow/neoecoae/api/storage/ECOStorageCells", "getCellInventory"),
                "getCellInventory() must delegate to eco's cell engine");
    }

    @Test
    void startupRegistersTheBridgeAndEcoFilterStillTargetsAe2DriveAndChest() throws Exception {
        var main = read("cn/dancingsnow/neoecoprototype/NeoECOPrototype");
        assertTrue(hasType(main, "cn/dancingsnow/neoecoprototype/items/PigmeeNativeDriveCellHandler"),
                "commonSetup must register the pigmee AE2 bridge");

        var filter = read(ECO_FILTER);
        var annotation = filter.invisibleAnnotations == null ? null : filter.invisibleAnnotations.stream()
                .filter(a -> "Lorg/spongepowered/asm/mixin/Mixin;".equals(a.desc))
                .findFirst().orElse(null);
        assertNotNull(annotation, "eco's native-ME filter mixin is missing");
        List<Object> targets = new ArrayList<>();
        for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
            if ("targets".equals(annotation.values.get(i)) && annotation.values.get(i + 1) instanceof List<?> list) {
                targets.addAll(list);
            }
        }
        assertTrue(targets.contains("appeng.blockentity.storage.DriveBlockEntity$CellValidInventoryFilter")
                        && targets.contains("appeng.blockentity.storage.MEChestBlockEntity$CellInventoryFilter"),
                "eco 21.3.3 must still reject other ECO cells from AE2's drive and chest, got " + targets);
    }

    private static ClassNode read(String internalName) throws Exception {
        var node = new ClassNode();
        try (InputStream input = PigmeeNativeDriveCellHandlerTest.class.getClassLoader()
                .getResourceAsStream(internalName + ".class")) {
            assertNotNull(input, internalName + " is missing from the test classpath");
            new ClassReader(input).accept(node, Opcodes.ASM9);
        }
        return node;
    }

    private static boolean hasCall(MethodNode method, String owner, String name) {
        for (var insn : method.instructions) {
            if (insn instanceof MethodInsnNode call && owner.equals(call.owner) && name.equals(call.name)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasType(ClassNode node, String internalName) {
        for (MethodNode method : node.methods) {
            if (hasType(method, internalName)) return true;
        }
        return false;
    }

    private static boolean hasType(MethodNode method, String internalName) {
        for (var insn : method.instructions) {
            if (insn instanceof org.objectweb.asm.tree.TypeInsnNode typeInsn
                    && internalName.equals(typeInsn.desc)) {
                return true;
            }
            if (insn instanceof LdcInsnNode ldc && ldc.cst instanceof org.objectweb.asm.Type type
                    && internalName.equals(type.getInternalName())) {
                return true;
            }
            if (insn instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode dyn) {
                for (Object arg : dyn.bsmArgs) {
                    if (arg instanceof org.objectweb.asm.Handle handle
                            && internalName.equals(handle.getOwner())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
