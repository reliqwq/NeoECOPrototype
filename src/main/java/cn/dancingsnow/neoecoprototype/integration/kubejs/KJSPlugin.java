package cn.dancingsnow.neoecoprototype.integration.kubejs;

import cn.dancingsnow.neoecoprototype.api.ScriptedComputationCores;
import cn.dancingsnow.neoecoprototype.api.ScriptedCraftingCores;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;
import dev.latvian.mods.kubejs.registry.BuilderTypeRegistry;
import net.minecraft.core.registries.Registries;

/**
 * KubeJS 插件入口。仅在 KubeJS 在场时由 KubeJS 自身通过
 * {@code kubejs.plugins.txt} 加载；本插件本体不引用任何其他模组类。
 *
 * <p>注册 {@code neoecoprototype:infinite_storage_matrix} 物品 builder 类型，
 * 脚本即可创建自定义无限存储矩阵：
 *
 * <pre>{@code
 * StartupEvents.registry('item', event => {
 *   event.create('infinite_dirt', 'neoecoprototype:infinite_storage_matrix')
 *        .itemType('minecraft:dirt')
 * })
 * }</pre>
 */
public class KJSPlugin implements KubeJSPlugin {

    @Override
    public void registerRecipeSchemas(RecipeSchemaRegistry registry) {
        ProcessorAssemblerRecipeSchema.register(registry);
    }

    @Override
    public void registerBindings(dev.latvian.mods.kubejs.script.BindingRegistry registry) {
        // The coolants list is a server-side set of fluid ids and is safe to touch from a startup script.
        // Bind only there: client / server scripts have no business changing what a machine may hold.
        if (registry.type() == dev.latvian.mods.kubejs.script.ScriptType.STARTUP) {
            registry.add("Coolants", CoolantRegistration.class);
        }
    }

    @Override
    public void registerBuilderTypes(BuilderTypeRegistry registry) {
        registry.of(
                Registries.ITEM,
                r -> {
                    r.add("infinite_storage_matrix", InfiniteMatrixBuilder.class, InfiniteMatrixBuilder::new);
                    // Registered unconditionally: the two optional backends this builder can reach for live
                    // behind their own classes (ChemicalMatrixSupport, OmniMatrixSupport), so naming the
                    // builder no longer pulls Mekanism or Omni Cells into a pack that lacks them.
                    r.add("storage_matrix", StorageMatrixBuilder.class, StorageMatrixBuilder::new);
                    r.add("eco_supply_cell", EcoSupplyCellBuilder.class, EcoSupplyCellBuilder::new);
                    r.add("computation_cell", ComputationCellBuilder.class, ComputationCellBuilder::new);
                }
        );
        registry.of(Registries.BLOCK, r -> {
            r.add("computation_threading_core", ComputationCoreBuilder.class,
                    id -> new ComputationCoreBuilder(id, ScriptedComputationCores.Kind.THREADING));
            r.add("computation_parallel_core", ComputationCoreBuilder.class,
                    id -> new ComputationCoreBuilder(id, ScriptedComputationCores.Kind.PARALLEL));
            r.add("computation_cooling_controller", ComputationCoreBuilder.class,
                    id -> new ComputationCoreBuilder(id, ScriptedComputationCores.Kind.COOLING));
            r.add("crafting_unit", CraftingUnitBuilder.class, CraftingUnitBuilder::new);
            r.add("crafting_worker", CraftingCoreBuilder.class,
                    id -> new CraftingCoreBuilder(id, ScriptedCraftingCores.Kind.WORKER));
            r.add("crafting_parallel_core", CraftingCoreBuilder.class,
                    id -> new CraftingCoreBuilder(id, ScriptedCraftingCores.Kind.PARALLEL));
        });
    }
}
