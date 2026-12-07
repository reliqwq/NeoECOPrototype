package cn.dancingsnow.neoecoprototype.block.crafting;

import appeng.block.crafting.AbstractCraftingUnitBlock;
import appeng.block.crafting.ICraftingUnitType;
import appeng.blockentity.crafting.CraftingBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

/**
 * An AE2 crafting unit whose type comes from a KubeJS script. Same AE2 base class as our hand-registered
 * L1 units, so the CPU calculator accepts it as a member; the type is the only variable part.
 */
public final class ScriptedCraftingUnitBlock extends AbstractCraftingUnitBlock<CraftingBlockEntity> {
    public ScriptedCraftingUnitBlock(Properties properties, ICraftingUnitType type) {
        super(properties, type);
    }
}
