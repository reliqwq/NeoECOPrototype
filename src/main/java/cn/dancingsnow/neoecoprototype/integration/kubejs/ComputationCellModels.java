package cn.dancingsnow.neoecoprototype.integration.kubejs;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Client-side model bookkeeping for KubeJS computation cells.
 *
 * <p>The in-drive pair is registered on the item itself in the builder; this class only makes sure the
 * resources are loaded. Going through {@link ECOComputationModels#getAdditionalModels()} would depend on
 * the deferred registration having resolved before the model event, so the script-made pairs are kept
 * here and registered directly instead - the set in eco de-duplicates anything it already knows.
 */
public final class ComputationCellModels {
    private static final Map<ResourceLocation, ResourceLocation[]> PAIRS = new LinkedHashMap<>();

    private ComputationCellModels() {
    }

    public static void remember(ResourceLocation itemId, ResourceLocation normal, ResourceLocation formed) {
        PAIRS.put(itemId, new ResourceLocation[]{normal, formed});
    }

    public static void registerAdditional(ModelEvent.RegisterAdditional event) {
        for (var entry : PAIRS.entrySet()) {
            for (ResourceLocation model : entry.getValue()) {
                event.register(ModelResourceLocation.standalone(model));
            }
        }
    }
}
