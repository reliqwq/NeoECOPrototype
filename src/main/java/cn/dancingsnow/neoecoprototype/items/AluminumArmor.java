package cn.dancingsnow.neoecoprototype.items;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * The aluminum and aluminum-alloy armour sets made from eco's ingots. Eco ships matching tool tiers
 * ({@code NEToolTier.ALUMINUM}: 250 uses; {@code NEToolTier.ALUMINUM_ALLOY}: 500 uses, both iron mining
 * tier, speed 6, enchantment value 14) but no armour, so the eight wearable pieces live here and share
 * the ingots' cold blue-grey palettes.
 *
 * <p>Both sets keep enchantment value 14, iron equip sound and their respective {@code c:ingots/...}
 * tags as both the crafting ingredient and the repair material. Plain aluminum takes iron's defence
 * distribution (2/6/5/2) and durability multiplier 15; the alloy is eco's durability upgrade of
 * aluminum - same mining tier, twice the tool uses - so its armour adds one defence per piece
 * (3/7/6/3) and doubles the durability multiplier (30). Layer textures resolve through
 * {@link ArmorMaterial.Layer} to {@code textures/models/armor/<prefix>_layer_{1,2}.png}.
 */
public final class AluminumArmor {

    public static final TagKey<Item> ALUMINUM_INGOTS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "ingots/aluminum"));
    public static final TagKey<Item> ALUMINUM_ALLOY_INGOTS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "ingots/aluminum_alloy"));

    private static final Map<ArmorItem.Type, Integer> ALUMINUM_DEFENSE = Map.of(
            ArmorItem.Type.HELMET, 2,
            ArmorItem.Type.CHESTPLATE, 6,
            ArmorItem.Type.LEGGINGS, 5,
            ArmorItem.Type.BOOTS, 2,
            ArmorItem.Type.BODY, 0);

    public static final int ENCHANTMENT_VALUE = 14;
    public static final float TOUGHNESS = 0.0F;
    public static final float KNOCKBACK_RESISTANCE = 0.0F;

    /** One set's figures, shared by its four items and its registration. */
    public record SetSpec(String prefix, TagKey<Item> ingots, int durabilityMultiplier,
                          ArmorMaterial.Layer layer, Map<ArmorItem.Type, Integer> defense) {
    }

    public static final SetSpec ALUMINUM = new SetSpec("aluminum", ALUMINUM_INGOTS, 15,
            new ArmorMaterial.Layer(NeoECOPrototype.id("aluminum")), ALUMINUM_DEFENSE);

    private static final Map<ArmorItem.Type, Integer> ALUMINUM_ALLOY_DEFENSE = Map.of(
            ArmorItem.Type.HELMET, 3,
            ArmorItem.Type.CHESTPLATE, 7,
            ArmorItem.Type.LEGGINGS, 6,
            ArmorItem.Type.BOOTS, 3,
            ArmorItem.Type.BODY, 0);

    public static final SetSpec ALUMINUM_ALLOY = new SetSpec("aluminum_alloy", ALUMINUM_ALLOY_INGOTS, 30,
            new ArmorMaterial.Layer(NeoECOPrototype.id("aluminum_alloy")), ALUMINUM_ALLOY_DEFENSE);

    private AluminumArmor() {
    }

    /** The plain aluminum set, kept as the default for existing callers. */
    public static ArmorMaterial material() {
        return material(ALUMINUM);
    }

    public static ArmorMaterial material(SetSpec spec) {
        var defense = new EnumMap<ArmorItem.Type, Integer>(ArmorItem.Type.class);
        for (ArmorItem.Type type : ArmorItem.Type.values()) {
            defense.put(type, spec.defense().getOrDefault(type, 0));
        }
        return new ArmorMaterial(Map.copyOf(defense), ENCHANTMENT_VALUE, SoundEvents.ARMOR_EQUIP_IRON,
                () -> Ingredient.of(spec.ingots()), List.of(spec.layer()), TOUGHNESS, KNOCKBACK_RESISTANCE);
    }

    /** A plain aluminum piece, kept as the default for existing callers. */
    public static ArmorItem piece(Holder<ArmorMaterial> material, ArmorItem.Type type) {
        return piece(ALUMINUM, material, type);
    }

    public static ArmorItem piece(SetSpec spec, Holder<ArmorMaterial> material, ArmorItem.Type type) {
        // 1.21.1 moved durability into the item's MAX_DAMAGE component: ArmorItem's constructor does not
        // fill it from the material, so vanilla passes type.getDurability(multiplier) explicitly too.
        return new ArmorItem(material, type,
                new Item.Properties().durability(type.getDurability(spec.durabilityMultiplier())));
    }
}
