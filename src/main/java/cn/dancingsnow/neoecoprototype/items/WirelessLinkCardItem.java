package cn.dancingsnow.neoecoprototype.items;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.event.WirelessLinks;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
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
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;
import javax.annotation.Nullable;

/**
 * Joins two network devices that are nowhere near each other, without a cable between them.
 *
 * <p>Every gesture is a sneak-right-click, because that is the one that reaches a device without opening
 * it: with a card in hand and the sneak key held, the block is never asked for its own interaction - which
 * is also how AE2's memory card gets to a machine.</p>
 *
 * <p>The card is only the carrier. Once an edge exists the pair lives on the level ({@link WirelessLinks}),
 * so losing the card costs a finished link nothing.</p>
 */
public class WirelessLinkCardItem extends Item {

    private static final String TAG_ENDPOINT = "linkCardEndpoint";
    private static final String TAG_GROUP = "linkCardGroup";
    private static final String TAG_DIM = "dim";
    private static final String TAG_POS = "pos";

    public WirelessLinkCardItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig.current(cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig.WIRELESS_LINKS)) {
            // Switched off for this release: answer PASS rather than consume, so the device under the cursor
            // behaves exactly as it would with any other item in hand and no half-gesture is left recorded.
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (!(level instanceof ServerLevel serverLevel) || player == null) {
            // The client has nothing to predict: the card's contents change on the server and sync back.
            return InteractionResult.PASS;
        }
        ItemStack card = context.getItemInHand();
        GlobalPos clicked = GlobalPos.of(level.dimension(), context.getClickedPos());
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
                    : WirelessLinks.Reply.of("controller_verdict",
                            moved.english() + " | AE2 reads this controller group as " + verdict
                                    + ", which means the network is getting no channels at all"
                                    + " until the shape is fixed",
                            moved.asComponent(), verdict);
        } else if (held == null) {
            if (!WirelessLinks.isDevice(serverLevel, clicked)) {
                report = WirelessLinks.Reply.of("no_device_at",
                        "no network device at " + WirelessLinks.labelText(serverLevel, clicked),
                        WirelessLinks.label(serverLevel, clicked));
            } else {
                writeEndpoint(card, clicked);
                // The log keeps the full instrument (block id, per-face ledger, ad-hoc arithmetic, AE2's own
                // machine table); the player gets which device the card now holds, named.
                report = WirelessLinks.Reply.of("marked", "marked "
                        + WirelessLinks.status(serverLevel, ModRegistration.WIRELESS_LINKS, clicked),
                        WirelessLinks.label(serverLevel, clicked));
            }
        } else if (WirelessLinks.endpointIsGone(serverLevel, held)) {
            // The square this card marked no longer holds a device, so the mark is void and this tap is
            // taken for the re-mark it is asking to be. Measured in the client on 2026-10-29: a player who
            // breaks the marked device is left holding a card that answers "that is not a network device:
            // <that square>" to every further tap and cannot be re-marked at all - re-marking only happens
            // while the card holds nothing, and useOn never fires on the air where the device used to be.
            // Only a confirmed-empty square does this; an asleep one keeps its mark (see endpointIsGone).
            if (!WirelessLinks.isDevice(serverLevel, clicked)) {
                report = WirelessLinks.Reply.of("marked_gone_no_device",
                        "the device this card marked at " + WirelessLinks.labelText(serverLevel, held)
                                + " is gone, and there is no network device at "
                                + WirelessLinks.labelText(serverLevel, clicked) + " to mark instead",
                        WirelessLinks.label(serverLevel, held), WirelessLinks.label(serverLevel, clicked));
            } else {
                writeEndpoint(card, clicked);
                report = WirelessLinks.Reply.of("marked_gone_remarked",
                        "the device this card marked at " + WirelessLinks.labelText(serverLevel, held)
                                + " is gone, so it marks this one instead - "
                                + WirelessLinks.status(serverLevel, ModRegistration.WIRELESS_LINKS, clicked),
                        WirelessLinks.label(serverLevel, held),
                        WirelessLinks.channelsText(serverLevel, clicked));
            }
        } else {
            report = WirelessLinks.bindReply(serverLevel, ModRegistration.WIRELESS_LINKS, held, clicked,
                    readGroup(card));
            // The mark deliberately survives a successful join: one tap on the hub and then one tap per
            // device is how a player wires a hub to several spokes. What brakes that are all in the world's
            // config - links per device, distance, dimensions, and the AE each live link draws per tick -
            // and the reply line reads off AE2's own numbers.
        }
        NeoECOPrototype.LOGGER.info("wireless link card: {}", report.english());
        // The key goes out unrendered, so the client writes the line in the player's own language; the English
        // sentence stays in the log because that is what the guards and the diagnostics read. Restored after
        // cedddbd05 dropped it: every refusal then went to the log only, so a player whose fifth link was
        // refused saw no message at all and could only guess at a limit from how many devices had joined.
        player.sendSystemMessage(report.asComponent());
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
                ? WirelessLinks.Reply.of("teardown_moved", holds
                        + ". Taking links off is another card's job now - sneak-right-click the device with"
                        + " the Link Disconnect Card.",
                        WirelessLinks.label(level, clicked))
                : WirelessLinks.Reply.of("mark_idle", holds
                        + ", and that device carries no wireless link right now - tap a second device to link"
                        + " the two, or right-click the air to drop the mark.",
                        WirelessLinks.label(level, clicked));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack card = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel)
                || !cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig.current(
                cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig.WIRELESS_LINKS)) {
            // Only on the server, and not one word while the switch is off: the tooltip already says the
            // feature is off, and a reply line here would take back the PASS that the off path promises to
            // the block under the cursor.
            return InteractionResultHolder.pass(card);
        }
        if (player.isShiftKeyDown()) {
            // The channel pair is the only honest reading of a link: a powered device looks alive after
            // its link is gone. This was asked for on 2026-11-04 and shipped as a helper that only the
            // GameTests called - wire it to the gesture its own javadoc promises.
            player.sendSystemMessage(balanceReport(serverLevel, card));
            return InteractionResultHolder.consume(card);
        }
        // Plain right-click in mid-air drops the mark and nothing else. This release used to be bundled into
        // "click the marked device again", which also deleted its links - now that the unlink card owns that,
        // a card that can be marked has to be able to be un-marked, or a hub in hand is a hub for good.
        var held = readEndpoint(card);
        if (held == null) {
            return InteractionResultHolder.pass(card);
        }
        clearEndpoint(card);
        NeoECOPrototype.LOGGER.info("wireless link card: dropped its mark, it held {}",
                WirelessLinks.describe(held));
        return InteractionResultHolder.consume(card);
    }

    /**
     * What a sneak-right-click in mid-air prints: the two channel numbers of the network the card is bound
     * to - what AE2 hands that device and what is already allocated. Only those two numbers.
     *
     * <p>A card holding nothing gets no number, and that is the honest half. AE2 derives channel capacity
     * from one network-wide {@code ChannelMode} and offers no setter anywhere in its jar (measured on
     * 19.2.17: 0 classes name {@code setMaxChannels} or {@code setChannelCapacity}, against 13 that name
     * {@code getUsedChannels}), so there is no world-wide pool to read - only the network a marked device
     * sits on, which is what {@link WirelessLinks#status} reports.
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
        // Points at the gesture that reads the channel pair (balanceReport on sneak-air-click).
        tooltip.add(Component.translatable("item.neoecoprototype.wireless_link_card.check"));
        if (!cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig.current(cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig.WIRELESS_LINKS)) {
            // The switch answers PASS with no reply line, so a player holding this card and tapping a
            // controller gets the same nothing they would get from a broken item - the tooltip is the only
            // place left where the card can say the feature exists but is off in this world.
            tooltip.add(Component.translatable("item.neoecoprototype.wireless_link_card.disabled"));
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
     * it out made the player have to move it back into the bar to get auto-connect at all.
     */
    public static java.util.Optional<Mark> uniqueMarkedCard(Player player) {
        var inventory = player.getInventory();
        int selected = inventory.selected;
        if (selected >= 0 && selected < 9) {
            ItemStack held = inventory.getItem(selected);
            if (held.getItem() instanceof WirelessLinkCardItem) {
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
            if (!(stack.getItem() instanceof WirelessLinkCardItem)) {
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
                if (mark.endpoint().equals(readEndpoint(worn)) && mark.group().equals(readGroup(worn))) {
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

    private static void clearEndpoint(ItemStack card) {
        CompoundTag data = customData(card);
        if (!data.contains(TAG_ENDPOINT)) {
            return;
        }
        data.remove(TAG_ENDPOINT);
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
