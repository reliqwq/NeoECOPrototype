package cn.dancingsnow.neoecoprototype.block.crafting;

import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.hooks.WrenchHook;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

/**
 * Misclick protection for the two powered interfaces: a normal break keeps everything the
 * interface held inside the dropped block item, while an AE2 wrench disassembly pops the contents
 * as AE2 always has.
 *
 * <p>AE2 already copies the block entity's custom name onto the drop ({@code exportSettings} at
 * {@code SettingsFrom.DISMANTLE_ITEM}); what it does not copy is the interface inventory - the
 * config and storage marker slots, the upgrades and the priority. Those leave through
 * {@code InterfaceBlockEntity.addAdditionalDrops} in the block's {@code onRemove}, which is why a
 * stray pickaxe hit scatters a configured interface across the floor. The whole state is already
 * in {@code saveAdditional}, and vanilla {@code BlockItem} restores {@code BLOCK_ENTITY_DATA}
 * into a fresh block entity on placement.
 *
 * <p>Write it with {@link BlockEntity#saveToItem}, not by hand with {@code saveAdditional} +
 * {@code CustomData.of}: the latter omits the {@code id} that {@code BlockItem.setBlockEntityData}
 * puts in via {@code BlockEntity.addEntityType}, and {@code CustomData.CODEC_WITH_ID} demands that
 * id when the stack is written to NBT. Any third-party data on the block entity (measured 2026-12-23:
 * Molecular Manipulator's {@code NeoForgeData.molecularmanipulator_recipe_team} on a plain-mined
 * powered interface) then made the drop crash world save with
 * {@code IllegalStateException: Missing id for entity in: ...}.
 *
 * <p>{@code WrenchHook.isDisassembling()} is AE2's own thread-local, set for the whole
 * {@code disassembleWithWrench} call (which covers both getDrops and onRemove) and cleared after.
 * Reading it here means the two paths need no new state of our own and follow whatever AE2 decides
 * counts as a wrench disassembly.
 */
public final class InterfacePreserveDrop {
    private InterfacePreserveDrop() {
    }

    /** True while AE2 is disassembling with a wrench; false for a plain break, explosion or piston. */
    public static boolean disassembling() {
        return WrenchHook.isDisassembling();
    }

    /**
     * Attach the block entity's full state to the block item in {@code drops} when this is a plain
     * break. Called from {@code getDrops}, where the block entity is still intact; the matching
     * {@code addAdditionalDrops} override then skips the scattered contents on the same branch.
     *
     * <p>Leaves a wrench disassembly untouched so AE2's original drop set stands.
     */
    public static List<ItemStack> attachState(BlockState state, LootParams.Builder builder,
                                               List<ItemStack> drops, Block block) {
        if (disassembling() || drops.isEmpty()) {
            return drops;
        }
        LootParams params = builder.create(LootContextParamSets.BLOCK);
        BlockEntity found = params.getParamOrNull(LootContextParams.BLOCK_ENTITY);
        if (!(found instanceof InterfaceBlockEntity iface)) {
            return drops;
        }
        for (ItemStack drop : drops) {
            if (drop.getItem() instanceof BlockItem item && item.getBlock() == block) {
                iface.saveToItem(drop, params.getLevel().registryAccess());
                break;
            }
        }
        return drops;
    }
}
