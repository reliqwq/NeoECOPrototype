package cn.dancingsnow.neoecoprototype.recipe;

import cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.List;

/**
 * Injects inscriber-derived processor recipes once tags are bound to the registry.
 *
 * <p>This must not run during {@code AddReloadListenerEvent} / {@code RecipeManager.apply}. In 1.21.1,
 * {@link net.minecraft.server.ReloadableServerResources#loadResources} runs every reload listener before
 * {@code MinecraftServer.reloadResources} calls {@code updateRegistryTags()}, so while recipes are being
 * parsed the registry's tags are still empty and {@code missingTagAccessPolicy} is {@code CREATE_NEW}.
 * {@link net.minecraft.world.item.crafting.Ingredient#getItems()} lazily caches its first result forever,
 * and {@link net.minecraft.world.item.crafting.Ingredient.TagValue} turns an empty tag into a
 * {@code minecraft:barrier} placeholder. Deriving recipes during {@code apply} walks every inscriber and
 * assembler ingredient to build signatures, so it freezes tag ingredients such as {@code c:silicon} and
 * {@code c:ingots/gold} as barriers for the whole server lifetime. KubeJS masked this by rebuilding
 * recipes again after tags were bound; without it, the bundled processor recipes lost their tag inputs.</p>
 *
 * <p>{@link TagsUpdatedEvent} with {@link TagsUpdatedEvent.UpdateCause#SERVER_DATA_LOAD} fires from
 * {@code updateRegistryTags()} right after {@code bindTags}, on the same server thread and after all
 * reload listeners (including KubeJS HEAD/TAIL recipe edits). Generated holders are synchronized by the
 * normal recipe packet; clients must not derive them again. Each reload replaces the manager wholesale,
 * and the derivation is idempotent on stable derived ids, so removing sources or switching off
 * derivation leaves no stale additions.</p>
 */
public final class ProcessorAssemblerRecipeReloadListener {
    public ProcessorAssemblerRecipeReloadListener() {
    }

    public static void onTagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) return;
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        applyTo(server.getRecipeManager());
    }

    /** Also used by reload tests to run the tag-bound stage directly on a fresh manager. */
    public static void applyTo(RecipeManager manager) {
        if (!NeoECOPrototypeServerConfig.current(
                NeoECOPrototypeServerConfig.DERIVE_PROCESSOR_RECIPES_FROM_INSCRIBER)) {
            return;
        }
        List<RecipeHolder<?>> recipes = new ArrayList<>(manager.getRecipes());
        List<RecipeHolder<?>> derived = ProcessorAssemblerRecipes.derivedHolders(manager);
        for (RecipeHolder<?> holder : derived) {
            if (!holder.value().getType().equals(ProcessorAssemblerRecipe.TYPE)) continue;
            if (holder.value() instanceof ProcessorAssemblerRecipe recipe && !recipe.hasItemOutput()
                    && !recipe.hasFluidOutput()) continue;
            recipes.removeIf(existing -> existing.id().equals(holder.id()));
            recipes.add(holder);
        }
        manager.replaceRecipes(recipes);
    }
}
