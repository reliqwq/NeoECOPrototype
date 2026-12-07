package cn.dancingsnow.neoecoprototype.api;

import cn.dancingsnow.neoecoae.api.IECOTier;
import net.minecraft.resources.ResourceLocation;

/**
 * A tier whose numbers a KubeJS startup script chose, anchored to one of eco's tier numbers.
 *
 * <p>The anchor is not decoration: {@link IECOTier#supportsComponentTier} compares only {@code getTier()},
 * so a core with an anchor of 1 fits an L1 frame, and an anchor of 4/6/9 fits the matching eco frame.
 * The four numbers the script may override are the ones a computation core actually contributes - threads,
 * accelerators, cell bytes and idle draw. Everything else comes from the anchor tier, including the
 * overlay texture, host marker and panel name, so a scripted core still reads as the tier it claims to be.</p>
 *
 * <p>Values are copied from the anchor at build time, not read live, because a tier object is held by a
 * block entity for the lifetime of a world and the numbers must follow the item that was placed.</p>
 */
public record ScriptedTier(
        ResourceLocation id,
        IECOTier anchor,
        int cpuThreads,
        int cpuAccelerators,
        long cpuTotalBytes,
        double componentIdlePower) implements IECOTier {

    public ScriptedTier {
        if (cpuThreads < 1 || cpuAccelerators < 0 || cpuTotalBytes < 1) {
            throw new IllegalArgumentException("Script tier " + id + " needs positive threads and bytes,"
                    + " and non-negative accelerators");
        }
        if (!Double.isFinite(componentIdlePower) || componentIdlePower < 0) {
            throw new IllegalArgumentException("Script tier " + id + " needs a finite non-negative idle draw");
        }
    }

    @Override
    public int getTier() {
        return anchor.getTier();
    }

    @Override
    public int getCPUThreads() {
        return cpuThreads;
    }

    @Override
    public int getCPUAccelerators() {
        return cpuAccelerators;
    }

    @Override
    public long getCPUTotalBytes() {
        return cpuTotalBytes;
    }

    @Override
    public double getComponentIdlePower() {
        return componentIdlePower;
    }

    @Override
    public int getCrafterParallel() {
        return anchor.getCrafterParallel();
    }

    @Override
    public int getOverclockedCrafterParallel() {
        return anchor.getOverclockedCrafterParallel();
    }

    @Override
    public long getStorageTotalBytes() {
        return anchor.getStorageTotalBytes();
    }

    @Override
    public long getPowerStorageSize() {
        return anchor.getPowerStorageSize();
    }

    @Override
    public ResourceLocation getCPUOverlayTexture() {
        return anchor.getCPUOverlayTexture();
    }

    @Override
    public net.minecraft.network.chat.Component getPanelTierName() {
        return anchor.getPanelTierName();
    }

    @Override
    public ResourceLocation getHostMarkerTexture() {
        return anchor.getHostMarkerTexture();
    }

    @Override
    public cn.dancingsnow.neoecoae.api.ECOCpuTierGlyph getCraftConfirmCpuTierGlyph() {
        return anchor.getCraftConfirmCpuTierGlyph();
    }

    @Override
    public cn.dancingsnow.neoecoae.api.ECOCpuTierGlyph getCraftingStatusCpuTierGlyph() {
        return anchor.getCraftingStatusCpuTierGlyph();
    }
}
