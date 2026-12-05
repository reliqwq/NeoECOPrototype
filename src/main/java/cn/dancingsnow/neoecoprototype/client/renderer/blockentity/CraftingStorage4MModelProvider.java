package cn.dancingsnow.neoecoprototype.client.renderer.blockentity;

import appeng.client.render.crafting.AbstractCraftingUnitModelProvider;
import appeng.client.render.crafting.LightBakedModel;
import appeng.client.render.crafting.UnitBakedModel;
import cn.dancingsnow.neoecoprototype.block.crafting.CraftingStorage4MType;
import cn.dancingsnow.neoecoprototype.block.crafting.CraftingUnitType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.function.Function;

/**
 * The lit cubes for our crafting units, built on AE2's own public baked models.
 *
 * <p>AE2's {@code CraftingUnitModelProvider} casts the unit type to its own {@code CraftingUnitType} enum
 * and switches on the ordinal, so a custom type would throw there. This provider implements the same
 * shape from {@link AbstractCraftingUnitModelProvider} and hands AE2's public cubes our own sprites. The
 * ring is ours for both blocks - that is the "own shell" the other addons keep for themselves - while the
 * inner face is the animated 4M gradient for the storage and the plain unit face for the base unit.</p>
 */
public final class CraftingStorage4MModelProvider
        extends AbstractCraftingUnitModelProvider<appeng.block.crafting.ICraftingUnitType> {
    private static final String PREFIX = "neoecoprototype:block/crafting/";

    private static final Material RING_CORNER = material(PREFIX + "simplify_crafting_storage_4m_ring_corner");
    private static final Material RING_SIDE_HOR = material(PREFIX + "simplify_crafting_storage_4m_ring_side_hor");
    private static final Material RING_SIDE_VER = material(PREFIX + "simplify_crafting_storage_4m_ring_side_ver");
    // The formed cube's base is the grey-white core shell, not the animated hand-drawn face used for the
    // unformed block and the item icon. Only the light layer carries colour once the CPU has formed.
    private static final Material STORAGE_BASE = material(PREFIX + "simplify_crafting_storage_4m_base");
    private static final Material STORAGE_LIGHT = material(PREFIX + "simplify_crafting_storage_4m_light");
    private static final Material UNIT_BASE = material(PREFIX + "simplify_crafting_unit_base");

    private static final List<Material> MATERIALS = List.of(
            RING_CORNER, RING_SIDE_HOR, RING_SIDE_VER, STORAGE_BASE, STORAGE_LIGHT, UNIT_BASE);

    public CraftingStorage4MModelProvider(appeng.block.crafting.ICraftingUnitType type) {
        super(type);
    }

    private static Material material(String path) {
        var id = ResourceLocation.tryParse(path);
        if (id == null) {
            throw new IllegalArgumentException("bad crafting-unit material path: " + path);
        }
        return new Material(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS, id);
    }

    @Override
    public List<Material> getMaterials() {
        return MATERIALS;
    }

    @Override
    public BakedModel getBakedModel(Function<Material, TextureAtlasSprite> sprites) {
        var ring = new TextureAtlasSprite[]{
                sprites.apply(RING_CORNER), sprites.apply(RING_SIDE_HOR), sprites.apply(RING_SIDE_VER)};
        if (this.type instanceof CraftingStorage4MType) {
            return new LightBakedModel(ring[0], ring[1], ring[2],
                    sprites.apply(STORAGE_BASE), sprites.apply(STORAGE_LIGHT));
        }
        if (this.type instanceof CraftingUnitType) {
            return new UnitBakedModel(ring[0], ring[1], ring[2], sprites.apply(UNIT_BASE));
        }
        throw new IllegalStateException("unsupported crafting unit type: " + this.type);
    }
}
