package cn.dancingsnow.neoecoprototype.api;

import cn.dancingsnow.neoecoae.api.IECOTier;
import net.minecraft.resources.ResourceLocation;

/**
 * A tier whose crafting numbers a KubeJS startup script chose, anchored to one of eco's tier numbers.
 *
 * <p>The anchor decides which frame accepts the core: {@link IECOTier#supportsComponentTier} compares only
 * {@code getTier()}. What the crafting cluster actually sums off a parallel core is
 * {@code getCrafterParallel()} plus, while overclock is on, {@code getOverclockedCrafterParallel()} - those
 * two are the numbers a script may override here. Idle draw is read from this tier by the core's block
 * entity. Everything else delegates to the anchor so the core still reads as its claimed tier in the panel.</p>
 */
public record ScriptedCraftingTier(
        ResourceLocation id,
        IECOTier anchor,
        int crafterParallel,
        int overclockedCrafterParallel,
        double componentIdlePower) implements IECOTier {

    public ScriptedCraftingTier {
        if (crafterParallel < 0 || overclockedCrafterParallel < 0) {
            throw new IllegalArgumentException("Script crafting tier " + id
                    + " needs non-negative parallel numbers");
        }
        if (!Double.isFinite(componentIdlePower) || componentIdlePower < 0) {
            throw new IllegalArgumentException("Script crafting tier " + id
                    + " needs a finite non-negative idle draw");
        }
    }

    @Override
    public int getTier() {
        return anchor.getTier();
    }

    @Override
    public int getCrafterParallel() {
        return crafterParallel;
    }

    @Override
    public int getOverclockedCrafterParallel() {
        return overclockedCrafterParallel;
    }

    @Override
    public double getComponentIdlePower() {
        return componentIdlePower;
    }

    @Override
    public int getCPUThreads() { return anchor.getCPUThreads(); }

    @Override
    public int getCPUAccelerators() { return anchor.getCPUAccelerators(); }

    @Override
    public long getCPUTotalBytes() { return anchor.getCPUTotalBytes(); }

    @Override
    public long getStorageTotalBytes() { return anchor.getStorageTotalBytes(); }

    @Override
    public long getPowerStorageSize() { return anchor.getPowerStorageSize(); }

    @Override
    public net.minecraft.resources.ResourceLocation getCPUOverlayTexture() {
        return anchor.getCPUOverlayTexture();
    }

    @Override
    public net.minecraft.network.chat.Component getPanelTierName() {
        return anchor.getPanelTierName();
    }

    @Override
    public net.minecraft.resources.ResourceLocation getHostMarkerTexture() {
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

    @Override
    public net.minecraft.resources.ResourceLocation getPanelAtlas(String atlas) {
        return anchor.getPanelAtlas(atlas);
    }
}
