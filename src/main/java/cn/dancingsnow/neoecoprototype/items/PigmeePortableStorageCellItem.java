package cn.dancingsnow.neoecoprototype.items;

import appeng.api.stacks.AEKeyType;
import appeng.items.storage.StorageTier;
import appeng.items.tools.powered.PortableCellItem;
import appeng.menu.me.common.MEStorageMenu;
import appeng.util.InteractionUtil;
import cn.dancingsnow.neoecoae.api.storage.IBasicECOCellItem;
import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.api.SimplifyTier;
import cn.dancingsnow.neoecoprototype.tooltip.PigmeePink;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * The pigmee portable storage matrix: the pigmee matrix shaped like AE2's portable item cell, opened
 * by shift-right-clicking it in hand instead of mounted in a drive.
 *
 * <p>AE2's own {@code PortableCellItem} carries the whole host: battery, menu and per-item cell
 * contents. The figures stay AE2's standard 1K ladder - 1024 bytes, 63 types at 8 bytes per type -
 * so the portable matrix reads as a plain 1K portable cell wearing the pigmee pink, and the battery
 * tops out at 2.5k AE. A golden carrot fed with a plain right-click fills that battery, and the
 * pigmee never refuses another one - every carrot is another full charge. The same stack also
 * mounts in eco drives: {@code PigmeePortableEcoCellHandler} registers it with
 * {@code ECOStorageCells}, the eco-side interface is applied to AE2's portable-cell class by
 * {@code PigmeePortableCellEcoInterfaceMixin} (its {@code getTier} return type clashes in Java, so
 * the interface rides in through Mixin), and the drive model is the pigmee matrix's own, registered
 * client-side through {@code ECOCellModels}. The whole crossover family registers only when
 * pigmeecraft is loaded; see {@code ModRegistration#pigmeeCompatLoaded}.</p>
 *
 * <p>The gesture split: the sneaking right-click opens the GUI, the plain right-click feeds the
 * golden carrot and otherwise passes through, keeping the plain gesture free for drive and network
 * interactions. There is deliberately no disassembly recipe, and the pig's cry mixin only answers
 * {@code PigmeeStorageCellItem}, never this class.</p>
 */
public class PigmeePortableStorageCellItem extends PortableCellItem {

    /** The pigmee pink, taken from {@code ChatFormatting.LIGHT_PURPLE} so GUI and label agree. */
    public static final int PIGMEE_COLOR = 0xFF55FF;
    /** The carrot-filled battery: 2.5k AE per golden carrot, no charge limit. */
    public static final double BATTERY_AE = 2500.0;

    public PigmeePortableStorageCellItem(Item.Properties properties) {
        super(AEKeyType.items(), 63, MEStorageMenu.PORTABLE_ITEM_CELL_TYPE, StorageTier.SIZE_1K,
                properties.stacksTo(1), PIGMEE_COLOR);
    }

    @Override
    public int getBytes(ItemStack stack) {
        return StorageTier.SIZE_1K.bytes();
    }

    @Override
    public int getBytesPerType(ItemStack stack) {
        return StorageTier.SIZE_1K.bytes() / 128;
    }

    @Override
    public int getTotalTypes(ItemStack stack) {
        return 63;
    }

    @Override
    public double getAEMaxPower(ItemStack stack) {
        return BATTERY_AE;
    }

    @Override
    public ResourceLocation getRecipeId() {
        return NeoECOPrototype.id("pigmee_portable_storage_cell");
    }

    /**
     * Gesture split: the sneaking right-click (also aimed at a block) opens AE2's portable GUI,
     * the plain right-click is the pigmee's meal - one golden carrot from the off hand fills the
     * battery, and the pigmee keeps eating: every carrot is another full charge, no limit. No
     * carrot and the plain right-click passes through untouched.
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (InteractionUtil.isInAlternateUseMode(player)) {
            return super.use(level, player, hand);
        }
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResultHolder.pass(stack);
        }
        if (eatCarrotFromOffHand(player)) {
            setAECurrentPower(stack, getAEMaxPower(stack));
            // The pigmee oinks over its meal (the plain ambient cry, not the disassembly's death one);
            // this code only runs on the logical server, so no second client-side play stacks on top.
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PIG_AMBIENT, SoundSource.PLAYERS, 0.8F, 1.2F);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (!InteractionUtil.isInAlternateUseMode(context.getPlayer())) {
            return InteractionResult.PASS;
        }
        return super.onItemUseFirst(stack, context);
    }

    private static boolean eatCarrotFromOffHand(Player player) {
        ItemStack offHand = player.getOffhandItem();
        if (!offHand.is(Items.GOLDEN_CARROT)) {
            return false;
        }
        if (!player.getAbilities().instabuild) {
            offHand.shrink(1);
        }
        return true;
    }

    /** The pigmee matrix stands out in an inventory by painting its whole label pink. */
    @Override
    public Component getName(ItemStack stack) {
        return Component.literal(super.getName(stack).getString()).withStyle(PigmeePink.COLOR);
    }
}
