package cn.dancingsnow.neoecoprototype.block.grette;

import net.minecraft.world.level.block.WallBlock;

/**
 * Shared wall class for the Grette-palette building family. Vanilla {@link WallBlock} defaults
 * {@code up=true}; ours must default {@code up=false} so placing a wall does not flash a post that
 * the neighbouring blocks never asked for (and to satisfy the mod-wide no-true-boolean-default
 * guard). Placement still recalculates {@code up} from adjacent blocks as usual.
 */
public class GretteWallBlock extends WallBlock {
    public GretteWallBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(UP, false)
                .setValue(WATERLOGGED, false));
    }
}
