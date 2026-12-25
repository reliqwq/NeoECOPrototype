package cn.dancingsnow.neoecoprototype.items;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.event.WirelessLinks;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;
import javax.annotation.Nullable;

/**
 * Joins two network devices that are nowhere near each other, without a cable between them.
 *
 * <p>Shift+right-click on a device performs the card's current mode: connecting (mark, join, raise a
 * controller's channel mode) or disconnecting (take every wireless link off that device). Shift+scroll
 * switches the mode; plain right-click in the air reads the remaining channels. That is also why the
 * dedicated disconnect card no longer exists - the mode is one more state on the same stack.</p>
 *
 * <p>The card is only the carrier. Once an edge exists the pair lives on the level ({@link WirelessLinks}),
 * so losing the card costs a finished link nothing.</p>
 */
public class WirelessLinkCardItem extends Item {

    private static final String TAG_ENDPOINT = "linkCardEndpoint";
    private static final String TAG_GROUP = "linkCardGroup";
    private static final String TAG_MODE = "linkCardMode";
    private static final String MODE_CONNECT = "connect";
    private static final String MODE_DISCONNECT = "disconnect";
    private static final String TAG_DIM = "dim";
    private static final String TAG_POS = "pos";

    public WirelessLinkCardItem(Properties properties) {
        super(properties);
    }

    private static boolean wirelessLinksEnabled() {
        return cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig.current(
                cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig.WIRELESS_LINKS);
    }

    /** The one line that explains a dead card when the server config switch is off. */
    public static Component disabledComponent() {
        return Component.translatable("item.neoecoprototype.wireless_link_card.disabled");
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (!wirelessLinksEnabled()) {
            // Switched off for this release: answer PASS rather than consume, so the device under the cursor
            // behaves exactly as it would with any other item in hand and no half-gesture is left recorded.
            // A deliberate shift-gesture still gets the reason printed, otherwise a dead card looks broken.
            if (player != null && player.isShiftKeyDown()) {
                player.sendSystemMessage(disabledComponent());
            }
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        if (!(level instanceof ServerLevel serverLevel) || player == null) {
            // The client has nothing to predict: the card's contents change on the server and sync back.
            return InteractionResult.PASS;
        }
        ItemStack card = context.getItemInHand();
        GlobalPos clicked = GlobalPos.of(level.dimension(), context.getClickedPos());
        if (!player.isShiftKeyDown()) {
            // A plain right-click belongs to the block under the cursor; only the sneak gesture reaches
            // the card's own mode without opening a machine's GUI.
            return InteractionResult.PASS;
        }
        if (!isConnectMode(card)) {
            WirelessLinks.Reply unlink = disconnectReply(serverLevel, clicked);
            // Disconnect speaks only for the links it actually touched; clicking a controller or a wall
            // has nothing to say.
            if (unlink.langKey().endsWith(".dropped") || unlink.langKey().endsWith(".carries_none")) {
                player.sendSystemMessage(unlink.asComponent());
            }
            return InteractionResult.CONSUME;
        }
        GlobalPos held = readEndpoint(card);
        WirelessLinks.Reply report;
        if (held != null && held.equals(clicked)) {
            report = tapOnMarkedDevice(serverLevel, clicked);
        } else if (WirelessLinks.isController(serverLevel, clicked)) {
            // A controller is the network's knob, never one end of a link: its own node answers
            // getMaxChannels() == 0 (measured in the client as a(max=0,used=0)), so a wireless edge ending
            // on a controller would carry nothing - and while we were trying to bind to one, the raise
            // gesture below could never be reached at all, which is exactly what it looked like in the
            // client on 2026-10-29 (34 taps, zero "raised to" lines, because the card held a mark).
            // Every tap moves AE2's channel mode one step up, and that is all this block does: the raise buys
            // nothing, so there is no purchase to report - what a link costs is the AE it draws every tick,
            // billed by WirelessLinks#billNow and not by this tap.
            var moved = WirelessLinks.raiseModeReply(serverLevel, clicked);
            String verdict = WirelessLinks.controllerState(serverLevel, clicked);
            report = "CONTROLLER_ONLINE".equals(verdict) || "NO_CONTROLLER".equals(verdict)
                    ? moved
                    : WirelessLinks.Reply.diagnostic(
                            moved.english() + " | AE2 reads this controller group as " + verdict
                                    + ", which means the network is getting no channels at all"
                                    + " until the shape is fixed", true);
        } else if (held == null) {
            if (!WirelessLinks.isDevice(serverLevel, clicked)) {
                report = WirelessLinks.Reply.diagnostic(
                        "no network device at " + WirelessLinks.labelText(serverLevel, clicked), true);
            } else {
                writeEndpoint(card, clicked);
                report = WirelessLinks.Reply.diagnostic("marked "
                        + WirelessLinks.status(serverLevel, ModRegistration.WIRELESS_LINKS, clicked), false);
            }
        } else if (WirelessLinks.endpointIsGone(serverLevel, held)) {
            // The square this card marked no longer holds a device, so the mark is void and this tap is
            // taken for the re-mark it is asking to be. Only a confirmed-empty square does this; an asleep
            // one keeps its mark (see endpointIsGone).
            if (!WirelessLinks.isDevice(serverLevel, clicked)) {
                report = WirelessLinks.Reply.diagnostic(
                        "the device this card marked at " + WirelessLinks.labelText(serverLevel, held)
                                + " is gone, and there is no network device at "
                                + WirelessLinks.labelText(serverLevel, clicked) + " to mark instead", true);
            } else {
                writeEndpoint(card, clicked);
                report = WirelessLinks.Reply.diagnostic(
                        "the device this card marked at " + WirelessLinks.labelText(serverLevel, held)
                                + " is gone, so it marks this one instead - "
                                + WirelessLinks.status(serverLevel, ModRegistration.WIRELESS_LINKS, clicked),
                        true);
            }
        } else {
            report = WirelessLinks.bindReply(serverLevel, ModRegistration.WIRELESS_LINKS, held, clicked,
                    readGroup(card));
            // The mark deliberately survives a successful join: one tap on the hub and then one tap per
            // device is how a player wires a hub to several spokes. What brakes that are all in the world's
            // config - links per device, distance, dimensions, and the AE each live link draws per tick -
            // and the reply line reads off AE2's own numbers.
        }
        // A joined link shows up in Jade on the device. Only a failed link speaks, and the log gets one
        // short line too - the exact gate stays in Reply.diagnostic for tests, not in the server log.
        if (report.isRefusal()) {
            NeoECOPrototype.LOGGER.info("wireless link card: link failed");
            player.sendSystemMessage(WirelessLinks.Reply.linkFailed().asComponent());
        }
        return InteractionResult.CONSUME;
    }

    /**
     * What tapping the device this card already holds answers.
     *
     * <p>Taking links off moved onto its own card on 2026-11-04: this tap used to be the only way out of a
     * link, and it was also the tap a player reached for when they meant to re-mark - so the one gesture that
     * looked like re-marking was the one that dismantled everything on that device. The card refuses and keeps
     * its mark either way. What it says depends on whether there is anything left to refuse about.
     *
     * <p>The second half is the client reading of 2026-11-14: a player unbound all six links off one module
     * with the unlink card, tapped the module again, and got four copies of "taking links off is the unlink
     * card's job" about a device that had no links to take off. The advice was not wrong when it was written -
     * it is wrong once the unlinking has happened, and it never mentioned the gesture that was actually needed
     * (right-clicking the air drops the mark, see {@link #use}).
     */
    public static WirelessLinks.Reply tapOnMarkedDevice(ServerLevel level, GlobalPos clicked) {
        int carried = WirelessLinks.linksAtEverywhere(level, ModRegistration.WIRELESS_LINKS, clicked);
        // Capitalised and punctuated exactly as the shipped en_us line, because the fixture that reads this
        // branch compares the two byte for byte. teardown_moved had been drifting there for ten days: it was
        // in the key-presence list but never in the byte comparison, so the log said "the unlink card" while
        // the player read "the Link Disconnect Card".
        String holds = "This card still holds " + WirelessLinks.labelText(level, clicked);
        return carried > 0
                ? WirelessLinks.Reply.diagnostic(holds
                        + ". Shift+scroll to disconnect mode, then Shift+right-click the device to take its"
                        + " wireless links off.", true)
                : WirelessLinks.Reply.diagnostic(holds
                        + ", and that device carries no wireless link right now - Shift+right-click a second"
                        + " device to link the two, or Shift+scroll to disconnect mode.", true);
    }

    /**
     * The disconnect half of the card, formerly the standalone disconnect card. A controller never carries
     * an edge so saying so beats a silent PASS that reads as a broken card; everything else that is a device
     * gets every wireless link taken off it in one tap.
     */
    private static WirelessLinks.Reply disconnectReply(ServerLevel level, GlobalPos clicked) {
        if (WirelessLinks.isController(level, clicked)) {
            return WirelessLinks.Reply.diagnostic(
                    WirelessLinks.labelText(level, clicked)
                            + " is a controller, and a controller never carries a wireless edge - use the link"
                            + " card on it to raise that network's channel step", true);
        }
        if (!WirelessLinks.isDevice(level, clicked)) {
            return WirelessLinks.Reply.diagnostic(
                    "that is not a network device: " + WirelessLinks.labelText(level, clicked), true);
        }
        return WirelessLinks.unlinkReply(level, ModRegistration.WIRELESS_LINKS, clicked);
    }

    /** Whether a marked card is allowed to auto-connect placed devices. Absent means connect, so old cards work. */
    public static boolean isConnectMode(ItemStack card) {
        String mode = customData(card).getString(TAG_MODE);
        return mode.isEmpty() || MODE_CONNECT.equals(mode);
    }

    /**
     * Shift+scroll on the server: flip the mode on the stack the player is holding, swap its artwork and
     * flash the new mode in the action bar. Keeping the flip here rather than trusting a mode sent by the
     * client means a stale client packet can never silently set an unintended mode. The full description of
     * what each mode does lives in the tooltip, so switching never prints a paragraph into the chat.
     */
    public static boolean toggleMode(Player player, InteractionHand hand) {
        ItemStack card = player.getItemInHand(hand);
        if (!(card.getItem() instanceof WirelessLinkCardItem)) {
            return isConnectMode(card);
        }
        if (!wirelessLinksEnabled()) {
            player.sendSystemMessage(disabledComponent());
            return isConnectMode(card);
        }
        boolean connect = !isConnectMode(card);
        CompoundTag data = customData(card);
        data.putString(TAG_MODE, connect ? MODE_CONNECT : MODE_DISCONNECT);
        card.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        // The item model overrides minecraft:custom_model_data = 1 with the red artwork; absent or 0 stays
        // the green connect card. Works in hand, in the hotbar, in a chest and in Curios with no client code.
        card.set(DataComponents.CUSTOM_MODEL_DATA,
                connect ? CustomModelData.DEFAULT : new CustomModelData(1));
        WirelessLinks.Reply reply = connect
                ? WirelessLinks.Reply.of("mode_connect", "connection mode")
                : WirelessLinks.Reply.of("mode_disconnect", "disconnect mode");
        player.displayClientMessage(reply.asComponent().withStyle(
                connect ? ChatFormatting.GREEN : ChatFormatting.RED), true);
        return connect;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack card = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.pass(card);
        }
        if (!wirelessLinksEnabled()) {
            // No channel report while the switch is off - say why the card is dead instead.
            player.sendSystemMessage(disabledComponent());
            return InteractionResultHolder.pass(card);
        }
        // Plain right-click in the air reads the remaining channels of the network behind the mark.
        player.sendSystemMessage(balanceReport(serverLevel, card));
        return InteractionResultHolder.consume(card);
    }

    /**
     * What a right-click in mid-air prints: the channels AE2 hands the marked device, what is already
     * allocated, and what is left. AE2 offers no world-wide channel pool to read (measured on 19.2.17:
     * 0 classes name {@code setMaxChannels} or {@code setChannelCapacity}, against 13 that name
     * {@code getUsedChannels}), so the card can only report the network its marked device sits on.
     */
    public static Component balanceReport(ServerLevel level, ItemStack card) {
        var held = readEndpoint(card);
        return held == null
                ? Component.translatable("item.neoecoprototype.wireless_link_card.balance_none")
                : WirelessLinks.channelsText(level, held);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
                               TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        var held = readEndpoint(stack);
        tooltip.add(held == null
                ? Component.translatable("item.neoecoprototype.wireless_link_card.tooltip")
                : Component.translatable("item.neoecoprototype.wireless_link_card.holds",
                        heldLabel(context.level(), held)));
        boolean connect = isConnectMode(stack);
        tooltip.add(Component.translatable("item.neoecoprototype.wireless_link_card.mode",
                Component.translatable(connect
                        ? "item.neoecoprototype.wireless_link_card.mode_connect_label"
                        : "item.neoecoprototype.wireless_link_card.mode_disconnect_label"))
                .withStyle(connect ? ChatFormatting.GREEN : ChatFormatting.RED));
        tooltip.add(Component.translatable(connect
                ? "item.neoecoprototype.wireless_link_card.mode_connect_desc"
                : "item.neoecoprototype.wireless_link_card.mode_disconnect_desc"));
        tooltip.add(Component.translatable("item.neoecoprototype.wireless_link_card.check"));
        if (!wirelessLinksEnabled()) {
            // The switch answers PASS on the block under the cursor, so the tooltip and the explicit
            // gesture replies are the only places where the card can say why it is doing nothing.
            tooltip.add(disabledComponent());
        }
    }

    // ==================== what the card is carrying ====================

    static String readGroup(ItemStack card) {
        return WirelessLinks.normalizeGroup(customData(card).getString(TAG_GROUP));
    }

    static void writeGroup(ItemStack card, String value) {
        CompoundTag data = customData(card);
        String group = WirelessLinks.normalizeGroup(value);
        if (group.isEmpty()) {
            data.remove(TAG_GROUP);
        } else {
            data.putString(TAG_GROUP, group);
        }
        card.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    }

    /** The endpoint a placed device could auto-link to while this card sits in the hotbar. */
    @Nullable
    public static GlobalPos markedEndpoint(ItemStack card) {
        return readEndpoint(card);
    }

    /** A marked link card the player is carrying, for placement auto-connect. */
    public record Mark(int slot, GlobalPos endpoint, String group) {

        /** {@link #slot()} for a card worn in our Curios slot rather than lying in the hotbar. */
        public static final int WORN = -1;
    }

    /**
     * Returns the one mark the player is carrying, or empty if there is none or several disagreeing marks.
     * Main-hand priority matches AE2LT; ambiguity must not silently connect a newly placed block to the wrong
     * network. The sources are the hotbar (slots 0-8) and, with Curios installed, the cards worn in our own
     * slot - a card that lives in an accessory slot is exactly the "carry it and forget it" case, and leaving
     * it out made the player have to move it back into the bar to get auto-connect at all. Cards switched to
     * disconnect mode keep their mark but never take part in auto-connect.
     */
    public static java.util.Optional<Mark> uniqueMarkedCard(Player player) {
        var inventory = player.getInventory();
        int selected = inventory.selected;
        if (selected >= 0 && selected < 9) {
            ItemStack held = inventory.getItem(selected);
            if (held.getItem() instanceof WirelessLinkCardItem && isConnectMode(held)) {
                GlobalPos endpoint = readEndpoint(held);
                if (endpoint != null) {
                    return java.util.Optional.of(new Mark(selected, endpoint, readGroup(held)));
                }
            }
        }
        var candidates = new java.util.ArrayList<Mark>();
        for (int slot = 0; slot < 9; slot++) {
            if (slot == selected) {
                continue;
            }
            ItemStack stack = inventory.getItem(slot);
            if (!(stack.getItem() instanceof WirelessLinkCardItem) || !isConnectMode(stack)) {
                continue;
            }
            GlobalPos endpoint = readEndpoint(stack);
            if (endpoint != null) {
                candidates.add(new Mark(slot, endpoint, readGroup(stack)));
            }
        }
        // The optional mod's class is named only inside this branch, so a pack without Curios never resolves
        // it (AGENTS §4.2), and the worn stacks come back as plain ItemStacks for the same reason.
        if (net.neoforged.fml.ModList.get().isLoaded("curios")) {
            for (ItemStack worn : cn.dancingsnow.neoecoprototype.integration.curios.CuriosDollSupport
                    .wornLinkCards(player)) {
                if (!isConnectMode(worn)) {
                    continue;
                }
                GlobalPos endpoint = readEndpoint(worn);
                if (endpoint != null) {
                    candidates.add(new Mark(Mark.WORN, endpoint, readGroup(worn)));
                }
            }
        }
        if (candidates.isEmpty()) {
            return java.util.Optional.empty();
        }
        var first = candidates.get(0);
        for (Mark other : candidates) {
            if (!other.endpoint().equals(first.endpoint()) || !other.group().equals(first.group())) {
                return java.util.Optional.empty();
            }
        }
        return java.util.Optional.of(first);
    }

    /** Revalidates the exact copy - hotbar slot or worn stack - after the placed node has had a tick to form. */
    public static boolean stillMarkedOnPlayer(Player player, Mark mark) {
        if (mark.slot() == Mark.WORN) {
            if (!net.neoforged.fml.ModList.get().isLoaded("curios")) {
                return false;
            }
            for (ItemStack worn : cn.dancingsnow.neoecoprototype.integration.curios.CuriosDollSupport
                    .wornLinkCards(player)) {
                if (isConnectMode(worn) && mark.endpoint().equals(readEndpoint(worn))
                        && mark.group().equals(readGroup(worn))) {
                    return true;
                }
            }
            return false;
        }
        if (mark.slot() < 0 || mark.slot() >= 9) {
            return false;
        }
        ItemStack stack = player.getInventory().getItem(mark.slot());
        return stack.getItem() instanceof WirelessLinkCardItem
                && isConnectMode(stack)
                && mark.endpoint().equals(readEndpoint(stack))
                && mark.group().equals(readGroup(stack));
    }

    /** The endpoint the player marked, or null when the card is empty. */
    @Nullable
    static GlobalPos readEndpoint(ItemStack card) {
        CompoundTag endpoint = customData(card).getCompound(TAG_ENDPOINT);
        String dimension = endpoint.getString(TAG_DIM);
        if (dimension.isEmpty()) {
            return null;
        }
        // The tooltip reads this on hover, so a corrupted mark has to answer "nothing" instead of throwing.
        var location = ResourceLocation.tryParse(dimension);
        if (location == null) {
            return null;
        }
        return GlobalPos.of(ResourceKey.create(Registries.DIMENSION, location),
                BlockPos.of(endpoint.getLong(TAG_POS)));
    }

    private static void writeEndpoint(ItemStack card, GlobalPos at) {
        CompoundTag data = customData(card);
        CompoundTag endpoint = new CompoundTag();
        endpoint.putString(TAG_DIM, at.dimension().location().toString());
        endpoint.putLong(TAG_POS, at.pos().asLong());
        data.put(TAG_ENDPOINT, endpoint);
        card.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    }

    /** A copy, always: the component itself stays immutable and {@code CustomData#copyTag} says so. */
    private static CompoundTag customData(ItemStack card) {
        return card.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    /**
     * The tooltip's label for the marked square. A tooltip is built on the client, so the name resolves in the
     * player's language; when there is no client level to ask (a tooltip built off the item's own context, or a
     * mark in a dimension nobody has opened) it prints the plain dimension-and-coordinate form rather than
     * guessing at a name.
     */
    private static Object heldLabel(@Nullable Level looking, GlobalPos held) {
        return looking == null
                ? Component.literal(WirelessLinks.describe(held))
                : WirelessLinks.label(looking, held);
    }
}
