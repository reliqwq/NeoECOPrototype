package cn.dancingsnow.neoecoprototype.integration.kubejs;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import cn.dancingsnow.neoecoprototype.api.MatrixMaterials;
import cn.dancingsnow.neoecoprototype.api.StorageMatrixDefinition;
import cn.dancingsnow.neoecoprototype.api.StorageMatrixRegistry;
import cn.dancingsnow.neoecoprototype.items.LongStorageCellItem;
import dev.latvian.mods.kubejs.client.ModelGenerator;
import dev.latvian.mods.kubejs.generator.KubeAssetGenerator;
import dev.latvian.mods.kubejs.item.ItemBuilder;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** KubeJS builder for a matrix that really banks what is stored, up to long per key. */
public class LongStorageMatrixBuilder extends ItemBuilder {

    private Supplier<AEKey> record;
    private StorageMatrixDefinition.MatrixType matrixType = StorageMatrixDefinition.MatrixType.ITEM;
    @Nullable
    private ResourceLocation driveModel;
    @Nullable
    private MatrixMaterials.Kind material;

    private static final ResourceLocation DEFAULT_ITEM_MODEL =
            MatrixMaterials.Kind.INFINITE.inventoryModel();
    private Consumer<ModelGenerator> defaultModelGenerator;

    public LongStorageMatrixBuilder(ResourceLocation id) {
        super(id);
        this.defaultModelGenerator = mg -> mg.parent(DEFAULT_ITEM_MODEL);
        this.modelGenerator = this.defaultModelGenerator;
    }

    @Info("绑定到任意 AEKey（高级用法，需要脚本自己提供键对象）")
    public LongStorageMatrixBuilder type(Supplier<AEKey> key) {
        this.record = key;
        return this;
    }

    @Info("绑定到指定物品")
    public LongStorageMatrixBuilder itemType(ResourceLocation id) {
        this.matrixType = StorageMatrixDefinition.MatrixType.ITEM;
        this.record = new InfiniteMatrixBuilder.TraceableSupplier(this.id.toString(), id.toString(),
                () -> AEItemKey.of(BuiltInRegistries.ITEM.get(id)));
        return this;
    }

    @Info("绑定到指定流体")
    public LongStorageMatrixBuilder fluidType(ResourceLocation id) {
        this.matrixType = StorageMatrixDefinition.MatrixType.FLUID;
        this.record = new InfiniteMatrixBuilder.TraceableSupplier(this.id.toString(), id.toString(),
                () -> AEFluidKey.of(BuiltInRegistries.FLUID.get(id)));
        return this;
    }

    @Info("设置驱动器里的芯片模型；传 6x12x2 的芯片模型")
    public LongStorageMatrixBuilder cellModel(ResourceLocation model) {
        this.driveModel = model;
        return this;
    }

    @Info("设置矩阵材质：infinite、item、fluid、chemical 或 other")
    public LongStorageMatrixBuilder material(String value) {
        this.material = MatrixMaterials.parse(value);
        return this;
    }

    private MatrixMaterials.Kind resolvedMaterial() {
        return material == null ? MatrixMaterials.Kind.INFINITE : material;
    }

    @Override
    protected void generateItemModels(KubeAssetGenerator generator) {
        boolean userCustomized = !this.textures.isEmpty() || this.baseTexture != null
                || (this.modelGenerator != null && this.modelGenerator != this.defaultModelGenerator);
        if (userCustomized) {
            super.generateItemModels(generator);
            return;
        }
        generator.itemModel(this.id, mg -> mg.parent(DEFAULT_ITEM_MODEL));
    }

    @Override
    public Item createObject() {
        if (this.record == null) {
            throw new IllegalStateException(("Long storage matrix '%s' has no bound type: call"
                    + " itemType(...), fluidType(...) or type(AEKey).").formatted(this.id));
        }
        LongStorageCellItem item = new LongStorageCellItem(
                this.createItemProperties(), this.record, this.driveModel);
        ResourceLocation itemModel = DEFAULT_ITEM_MODEL;
        StorageMatrixRegistry.register(StorageMatrixDefinition.infinite(
                this.id, this.matrixType, cn.dancingsnow.neoecoprototype.api.SimplifyTier.L1,
                LongStorageCellItem.IDLE_DRAIN, itemModel,
                this.driveModel == null ? resolvedMaterial().driveModel() : this.driveModel), item);
        return item;
    }
}
