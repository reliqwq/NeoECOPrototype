package cn.dancingsnow.neoecoprototype.items;

import cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import java.util.List;

/**
 * The charged half of the green crystal matrix. Crafted by an AE2 inscriber recipe from a plain green
 * crystal matrix (inscriber-derived by the assembler too) - this item's own
 * gesture is the discharge: sneak-right-click consumes the lattice with a glass-break sound and costs five
 * points of health either way. What the server config decides is how that happens: the "injured" branch
 * hurts directly with no bolt at all, while the other branch calls down a bolt and hurts through it. Half
 * of those bolts carry ae2lt's natural-weather tag so Lightning Tech's collectors can see them.
 */
public final class ChargedGreenCrystalMatrixItem extends Item {

    /** Fixed in both branches; the config only chooses which way the damage is delivered. */
    private static final float DISCHARGE_DAMAGE = 5.0F;
    /** ae2lt's own key (NaturalLightningTransformationHandler), read as a plain NBT boolean. */
    private static final String NATURAL_WEATHER_TAG = "ae2lt.natural_weather_lightning";

    public ChargedGreenCrystalMatrixItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines,
                                TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.neoecoprototype.charged_green_crystal_matrix"));
        lines.add(Component.translatable("tooltip.neoecoprototype.charged_green_crystal_matrix.chance"));
    }

    public static boolean awardEnergizedPlayerAdvancement(
            net.minecraft.server.level.ServerLevel level, net.minecraft.server.level.ServerPlayer player) {
        var holder = level.getServer().getAdvancements().get(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        cn.dancingsnow.neoecoprototype.NeoECOPrototype.MOD_ID, "energized_player"));
        if (holder == null || player.getAdvancements().getOrStartProgress(holder).isDone()) {
            return false;
        }
        return player.getAdvancements().award(holder, "struck");
    }

    public static boolean grantNaturalOverloadDust(Player player) {
        if (!net.neoforged.fml.ModList.get().isLoaded("ae2lt")) {
            return false;
        }
        Item dust = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ae2lt", "overload_crystal_dust"))
                .orElse(null);
        return dust != null && player.addItem(new ItemStack(dust));
    }

    /** The tenths slider, clamped by the config helper so a hand-edited file cannot exceed 0..10. */
    public static boolean injuredBranch(ServerLevel level) {
        return level.getRandom().nextInt(10) < NeoECOPrototypeServerConfig.dischargeInjuryChance();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!player.isShiftKeyDown() || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.pass(held);
        }

        if (injuredBranch(serverLevel)) {
            // Direct hurt, no bolt. The lightning damage source keeps the death message and resistance
            // behaviour identical to the bolt branch - only the visual differs.
            player.hurt(new DamageSources(serverLevel.registryAccess()).lightningBolt(), DISCHARGE_DAMAGE);
        } else {
            boolean natural = serverLevel.getRandom().nextBoolean();
            summonBolt(serverLevel, player, natural);
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                awardEnergizedPlayerAdvancement(serverLevel, serverPlayer);
            }
            if (natural) {
                grantNaturalOverloadDust(player);
            }
        }

        // The discharge consumes the charged lattice outright - nothing is returned to the hand.
        // ServerPlayerGameMode writes the returned stack back (21.1.251, line 321), so shrinking our
        // own stack and returning it is enough; the framework clears the hand when it comes back empty.
        held.shrink(1);
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.GLASS_BREAK, player.getSoundSource(), 1.0F, 1.0F);
        return InteractionResultHolder.consume(held);
    }

    /**
     * Bolt damage is zero because the caller already hurt the player: a real bolt would apply its own
     * damage on top. The natural flag is written into the entity's persistent data so ae2lt's handler,
     * which reads exactly that key on the next tick, treats this as weather lightning.
     */
    private static void summonBolt(ServerLevel level, Player player, boolean natural) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) {
            return;
        }
        bolt.setPos(player.getX(), player.getY(), player.getZ());
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            bolt.setCause(serverPlayer);
        }
        bolt.setDamage(0.0F);
        if (natural) {
            bolt.getPersistentData().putBoolean(NATURAL_WEATHER_TAG, true);
        }
        level.addFreshEntity(bolt);
    }
}
