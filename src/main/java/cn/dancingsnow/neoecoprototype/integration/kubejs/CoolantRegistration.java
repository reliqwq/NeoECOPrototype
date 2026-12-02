package cn.dancingsnow.neoecoprototype.integration.kubejs;

import cn.dancingsnow.neoecoae.api.me.cooling.ECOVirtualCraftingCoolantRegistry;
import net.minecraft.resources.ResourceLocation;

/**
 * Script-facing wrapper over {@link ECOVirtualCraftingCoolantRegistry}, which is public Java but has no
 * KubeJS binding of its own. Only fluid ids belong here: eco's {@code isAllowed(FluidStack)} looks the fluid
 * up in {@code BuiltInRegistries.FLUID} and compares that key, so an infuse chemical id cannot be made legal
 * this way. The cooling recipe schema ({@code neoecoae:cooling}) is eco's own and stays untouched.
 */
public final class CoolantRegistration {
    private CoolantRegistration() {
    }

    /** Add a fluid by full id, e.g. {@code Coolants.register('minecraft:water')}. */
    public static void register(ResourceLocation id) {
        ECOVirtualCraftingCoolantRegistry.register(id);
    }

    /** Remove a fluid previously added by a script. eco's built-in cryotheum solution cannot be removed. */
    public static void unregister(ResourceLocation id) {
        ECOVirtualCraftingCoolantRegistry.unregister(id);
    }

    /** Whether this id is currently registered (the built-in cryotheum solution answers true as well). */
    public static boolean contains(ResourceLocation id) {
        return ECOVirtualCraftingCoolantRegistry.registeredFluidIds().contains(id);
    }
}
