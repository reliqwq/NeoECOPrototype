package cn.dancingsnow.neoecoprototype.blockentity.crafting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;

/**
 * FE payout shared by the L1 powered interface and the energized superconductive interface. Both are free
 * sources on top of their AE generation: neither touches the ME grid, so they pay out with no channel or
 * power. The payout is a sweep every {@link #FE_SWEEP_TICKS} ticks, carrying that many ticks' worth, so the
 * per-second rate is unchanged while six capability lookups are skipped on most ticks.
 *
 * <p>Neither interface exposes {@link Capabilities#EnergyStorage BLOCK} as a receive face, and the sweep
 * skips both interface types as neighbours, so a row of them cannot feed each other even when appflux's
 * induction card posts a receive face on an AE2 interface. Full receivers are filtered before
 * {@code receiveEnergy} - pushing against a full buffer is the failure mode that made another energy mod lag.
 */
public final class InterfaceFeOutput {
    /** One sweep every this many ticks instead of six capability lookups on every single tick. */
    public static final int FE_SWEEP_TICKS = 5;

    private InterfaceFeOutput() {
    }

    /** True on the ticks a sweep pays out; read off the world clock so every interface sweeps together. */
    public static boolean feSweepDue(long gameTime) {
        return gameTime % FE_SWEEP_TICKS == 0;
    }

    /** Runs a sweep when the world clock says so, carrying that many ticks' worth of the given rate. */
    public static void serverTick(Level level, BlockPos pos, int fePerTick) {
        if (level.isClientSide || !feSweepDue(level.getGameTime())) {
            return;
        }
        pushFe(level, pos, Math.max(0, fePerTick) * FE_SWEEP_TICKS);
    }

    /**
     * The payout itself, split from the tick so tests can drive a known budget without depending on where
     * the world clock happens to sit. Returns the FE actually accepted by adjacent receivers.
     */
    public static int pushFe(Level level, BlockPos pos, int budget) {
        if (level.isClientSide || budget <= 0) {
            return 0;
        }
        List<IEnergyStorage> receivers = new ArrayList<>();
        for (Direction side : Direction.values()) {
            BlockPos neighbor = pos.relative(side);
            // appflux's induction card can post an FE receive face on AE2 interface block entities; skipping
            // both of ours keeps a row of them from feeding each other forever.
            var neighborEntity = level.getBlockEntity(neighbor);
            if (neighborEntity instanceof SimplifyPoweredMEInterfaceBlockEntity
                    || neighborEntity instanceof SimplifySuperconductiveInterfaceBlockEntity) {
                continue;
            }
            IEnergyStorage storage = level.getCapability(
                    Capabilities.EnergyStorage.BLOCK, neighbor, side.getOpposite());
            // A full receiver canReceive() but takes nothing. Filtering it here keeps it out of the split
            // and skips receiveEnergy entirely - the failure mode that made a certain other energy mod lag.
            if (storage != null && storage.canReceive()
                    && storage.getEnergyStored() < storage.getMaxEnergyStored()) {
                receivers.add(storage);
            }
        }
        int remaining = budget;
        for (int i = 0; i < receivers.size() && remaining > 0; i++) {
            IEnergyStorage receiver = receivers.get(i);
            int offer = i == receivers.size() - 1 ? remaining : remaining / (receivers.size() - i);
            // A receiver may cap a single transfer (the dissociator takes 8000 at a time). Feed it again
            // within this one sweep until its share lands or it stops accepting, otherwise the higher
            // tier's 4800 FE/t would silently cap at one transfer's worth. This is bounded: the budget
            // is finite, a zero accept breaks immediately, and full receivers never entered the list -
            // unlike the endless per-tick retries that made another energy mod lag.
            while (offer > 0) {
                int accepted = receiver.receiveEnergy(offer, false);
                if (accepted <= 0) {
                    break;
                }
                remaining -= accepted;
                offer -= accepted;
                if (receiver.getEnergyStored() >= receiver.getMaxEnergyStored()) {
                    break;
                }
            }
        }
        return budget - remaining;
    }
}
