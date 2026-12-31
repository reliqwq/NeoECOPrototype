package cn.dancingsnow.neoecoprototype.items;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The pig's cry when a pigmee storage matrix is taken apart, using the same sound and levels as
 * {@code pigmee-craft}'s {@code SoundEvents.PIG_DEATH} at 0.5 volume and 1.2 pitch.
 *
 * <p>Only the logical server plays it: eco's {@code disassembleDrive} returns early on the client,
 * and a second client-side play would double the sound for the player who right-clicked.</p>
 */
public final class PigmeeDisassemblySound {
    private PigmeeDisassemblySound() {
    }

    public static void play(Level level, Player player) {
        if (level.isClientSide()) {
            return;
        }
        level.playSound(player, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PIG_DEATH, SoundSource.BLOCKS, 0.5F, 1.2F);
    }
}
