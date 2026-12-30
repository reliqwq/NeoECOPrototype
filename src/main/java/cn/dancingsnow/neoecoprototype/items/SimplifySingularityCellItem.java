package cn.dancingsnow.neoecoprototype.items;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.GenericStack;
import appeng.core.AEConfig;
import appeng.core.definitions.AEItems;
import appeng.items.storage.StorageCellTooltipComponent;
import appeng.util.ConfigInventory;
import cn.dancingsnow.neoecoae.api.IECOTier;
import cn.dancingsnow.neoecoae.api.storage.ECOCellType;
import cn.dancingsnow.neoecoae.api.storage.IBasicECOCellItem;
import cn.dancingsnow.neoecoprototype.api.SimplifyTier;
import cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A cell that grows something out of nothing and takes nothing in.
 *
 * <p>AE2's {@code StorageCell} has no tick method and the L1 drive has no ticker at all, so the bank is
 * never accumulated - it is <em>derived</em> from the world clock whenever somebody asks. Two numbers live
 * on the stack (the world tick it started from, and how much the network has drawn), everything else is
 * arithmetic, and a read never writes. That is what lets the same cell work mounted in our drive, in an
 * eco one, or lying in a chest.
 *
 * <p>The registered instance grows AE2's singularity at the speed the server config says. A scripted one -
 * see {@code StorageMatrixBuilder#grows} - carries its own keys and their own batch figures on the item,
 * which is why {@link #growth()} is an instance method rather than more statics: what a pack makes has to be
 * readable without a registry lookup, and the matrix registry freezes before any cell is ever asked a
 * question. One cell can bind up to {@link #MAX_TYPES} keys of one {@link AEKeyType}, each with its own
 * amount and interval; the single-key methods remain as the one-entry view for the registered members.
 */
public final class SimplifySingularityCellItem extends Item implements IBasicECOCellItem {

    /** The one thing the registered cell ever holds. */
    public static AEItemKey singularity() {
        return SingularityKey.SINGULARITY;
    }

    /** The one thing the meteorite-dust member of the family ever holds: AE2's own sky dust. */
    public static AEItemKey skyStoneDust() {
        return SkyStoneDustKey.SKY_STONE_DUST;
    }

    /**
     * Resolved on first use instead of in this class's initialiser. Our own item registration is what
     * loads this class, and AE2 binds its registry objects during its own RegisterEvent, so reading one
     * statically is a startup crash whenever the loader happens to run us first (issue #6).
     */
    private static final class SingularityKey {
        private static final AEItemKey SINGULARITY = AEItemKey.of(AEItems.SINGULARITY);
    }

    /**
     * The same lazy rule as {@link SingularityKey}, and the same reason: AE2 binds its registry objects
     * during its own RegisterEvent, and this class is loaded by our item registration.
     *
     * <p>What it points at changed on 2026-11-06. This used to be our own {@code
     * neoecoprototype:sky_stone_dust}, an item whose display name in both of our lang files was copied
     * straight from AE2 - "Sky Stone Dust" and 陨石粉 are exactly what {@code ae2:sky_dust} is called - so
     * one dissociation table could pay out two different items under one name, in the same screen as AE2's
     * own 陨石 block. The duplicate is gone and the cell grows AE2's material, which is also what makes it
     * the sibling of the singularity cell rather than a parallel invention.</p>
     */
    private static final class SkyStoneDustKey {
        private static final AEItemKey SKY_STONE_DUST = AEItemKey.of(AEItems.SKY_DUST);
    }

    /**
     * Family-wide cap: nine keys per matrix, three rows in each of three JEI columns. A cell's keys all
     * belong to one {@link AEKeyType}, because eco mounts the whole cell in a single medium's row.
     */
    public static final int MAX_TYPES = 9;

    /** The ceiling shown in the drive's type column; an individual cell reports its bound count. */
    public static final int TYPES = MAX_TYPES;

    /** Infinity in the byte column, like the other endless members of this family. */
    public static final long REPORTED_BYTES = Long.MAX_VALUE;

    public static final double IDLE_DRAIN = 1.0D;

    /**
     * Its own cell type rather than the shared item row: eco's storage host would otherwise read this as one
     * more ordinary matrix, and "1 / 1 types against an unbounded budget" says nothing a player can act on.
     * Scripted members of this family keep this type too, which puts them in the same "one row, no numbers"
     * place as the registered one regardless of whether they grow items, fluids or chemicals.
     */
    public static final ECOCellType CELL_TYPE = new ECOCellType(
            Component.translatable("eco_cell_type.neoecoprototype.singularity"), TYPES, false);

    /** The meteorite-dust member's own row, for the same reason as above. */
    public static final ECOCellType SKY_STONE_DUST_CELL_TYPE = new ECOCellType(
            Component.translatable("eco_cell_type.neoecoprototype.sky_stone_dust"), TYPES, false);

    /**
     * The source member's row. It is not eco's {@code neoecoae:source} type: that one belongs to the finite
     * matrices and reports a bounded byte budget, while this cell has none. Only registered while arseng is
     * present, like the item itself.
     */
    public static final ECOCellType SOURCE_CELL_TYPE = new ECOCellType(
            Component.translatable("eco_cell_type.neoecoprototype.source"), TYPES, false);

    /**
     * What a registered member of the family grows and which two config numbers it runs on.
     *
     * <p>Suppliers rather than values, because the config has to be read fresh every time (a cached
     * {@code static final int} would freeze the first value the server ever saw), and data carried by the
     * members rather than a {@code switch} over them, which is how this repository writes a family.</p>
     */
    public record SelfGrow(java.util.function.Supplier<AEKey> content,
                           java.util.function.LongSupplier ticksPerBatch,
                           java.util.function.LongSupplier amountPerBatch,
                           ECOCellType cellType) {
    }

    /** The cell that shipped first: AE2's singularity, on the {@code singularity_cell} config pair. */
    public static final SelfGrow SINGULARITY = new SelfGrow(
            SimplifySingularityCellItem::singularity,
            NeoECOPrototypeServerConfig::singularityCellTicksPerBatch,
            NeoECOPrototypeServerConfig::singularityCellAmountPerBatch,
            CELL_TYPE);

    /** 陨石粉, on its own {@code sky_stone_dust_cell} pair - same defaults, separately tunable. */
    public static final SelfGrow SKY_STONE_DUST = new SelfGrow(
            SimplifySingularityCellItem::skyStoneDust,
            NeoECOPrototypeServerConfig::skyStoneDustCellTicksPerBatch,
            NeoECOPrototypeServerConfig::skyStoneDustCellAmountPerBatch,
            SKY_STONE_DUST_CELL_TYPE);

    /** Whether a panel row lookup is looking at any member of this family. */
    public static boolean isSelfGrowType(ECOCellType cellType) {
        return CELL_TYPE.equals(cellType)
                || SKY_STONE_DUST_CELL_TYPE.equals(cellType)
                || SOURCE_CELL_TYPE.equals(cellType);
    }

    /**
     * All of the cell's state. {@code startGameTime} is the world tick it began counting from;
     * {@code drawnByKey} is how much of each bound key the network has already taken out of it.
     *
     * <p>The legacy two-field shape ({@code start_game_time} + one {@code drawn} long) still decodes: a
     * stack saved before multi-key cells existed keeps its withdrawals on the cell's first key, which is
     * the only key that old cell could ever grow. New writes clear the legacy field so the two never
     * double-count.
     */
    public record Bank(long startGameTime, long drawn, Map<String, Long> drawnByKey) {
        public Bank {
            drawnByKey = Map.copyOf(drawnByKey);
        }

        /** The one-key shape kept for old stacks and the existing callers. */
        public Bank(long startGameTime, long drawn) {
            this(startGameTime, drawn, Map.of());
        }

        public static Bank fresh(long startGameTime) {
            return new Bank(startGameTime, 0L, Map.of());
        }

        public static final Codec<Bank> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("start_game_time").forGetter(Bank::startGameTime),
                Codec.LONG.optionalFieldOf("drawn", 0L).forGetter(Bank::drawn),
                Codec.unboundedMap(Codec.STRING, Codec.LONG)
                        .optionalFieldOf("drawn_by_key", Map.of()).forGetter(Bank::drawnByKey))
                .apply(instance, Bank::new));
        public static final StreamCodec<io.netty.buffer.ByteBuf, Bank> STREAM_CODEC =
                ByteBufCodecs.fromCodec(CODEC);

        /** Stable identity for a key inside the saved data: its key type plus its id. */
        public static String keyId(AEKey key) {
            return key.getType().getId() + ":" + key.getId();
        }

        /** How much of {@code key} has been drawn, honouring the legacy single-key field. */
        public long drawnFor(AEKey key, @Nullable AEKey legacyKey) {
            Long value = drawnByKey.get(keyId(key));
            if (value != null) {
                return value;
            }
            return drawnByKey.isEmpty() && drawn > 0L && legacyKey != null && legacyKey.equals(key)
                    ? drawn : 0L;
        }

        /** A copy with {@code key}'s drawn counter set to {@code amount}, migrating the legacy field once. */
        public Bank withDrawn(AEKey key, long amount, @Nullable AEKey legacyKey) {
            var next = new java.util.HashMap<>(drawnByKey);
            if (next.isEmpty() && drawn > 0L && legacyKey != null) {
                next.put(keyId(legacyKey), drawn);
            }
            next.put(keyId(key), amount);
            return new Bank(startGameTime, 0L, next);
        }
    }

    /** One bound key and its own pace, with lazy resolution kept after the first read. */
    public static final class Entry {
        private final java.util.function.Supplier<AEKey> content;
        @Nullable
        private AEKey resolved;
        private final long perBatch;
        private final long ticksPerBatch;

        public Entry(java.util.function.Supplier<AEKey> content, long perBatch, long ticksPerBatch) {
            if (content == null) {
                throw new IllegalArgumentException("A growing cell has to say what it grows");
            }
            if (perBatch < 1L || ticksPerBatch < 1L) {
                throw new IllegalArgumentException("A growing cell's batch and interval must be positive: "
                        + perBatch + "/" + ticksPerBatch);
            }
            this.content = content;
            this.perBatch = perBatch;
            this.ticksPerBatch = ticksPerBatch;
        }

        /** The key this entry grows, read on first use and then kept. */
        public AEKey content() {
            AEKey own = resolved;
            if (own == null) {
                own = java.util.Objects.requireNonNull(content.get(),
                        "a growing cell's bound key resolved to nothing");
                resolved = own;
            }
            return own;
        }

        /** How much this key's stock jumps per batch. */
        public long perBatch() {
            return perBatch;
        }

        /** How long between this key's jumps, in world ticks. */
        public long ticksPerBatch() {
            return ticksPerBatch;
        }

        /** How much of this key is ready for a legacy single-drawn bank. */
        public long readyAt(long startGameTime, long drawn, long nowGameTime) {
            return bankOf(new Bank(startGameTime, drawn), nowGameTime, perBatch, ticksPerBatch);
        }

        /** How much of this key is ready for a stack's bank, honouring the per-key drawn counters. */
        public long readyAt(Bank bank, long nowGameTime, @Nullable AEKey legacyKey) {
            return readyAt(bank.startGameTime(), bank.drawnFor(content(), legacyKey), nowGameTime);
        }
    }

    /**
     * What this instance grows and how fast, or null on the registered one.
     *
     * <p>Its own object rather than fields on the item, because an {@code Item} cannot be built after the
     * registry freezes - which is exactly when a pack's cell would first be interesting to read. The
     * arithmetic and the "does this cell pay that key" rule live here so both are reachable without an
     * item at all. The single-key methods forward to the first entry so the registered members and the
     * existing tests still have their one-row view.
     */
    public static final class Growth {
        private final List<Entry> entries;

        public Growth(List<Entry> entries) {
            if (entries.isEmpty() || entries.size() > MAX_TYPES) {
                throw new IllegalArgumentException("A growing cell must bind 1 to " + MAX_TYPES
                        + " keys, got " + entries.size());
            }
            this.entries = List.copyOf(entries);
        }

        public Growth(java.util.function.Supplier<AEKey> content, long perBatch, long ticksPerBatch) {
            this(List.of(new Entry(content, perBatch, ticksPerBatch)));
        }

        /** Every bound key with its own pace. */
        public List<Entry> entries() {
            return entries;
        }

        /** The first bound key, the only one a legacy single-key caller knows about. */
        public AEKey content() {
            return entries.getFirst().content();
        }

        /** The medium all bound keys have to share, because the cell mounts in one row of a drive. */
        public AEKeyType keyType() {
            AEKeyType type = entries.getFirst().content().getType();
            var seen = new java.util.HashSet<String>();
            for (Entry entry : entries) {
                AEKey key = entry.content();
                if (key.getType() != type) {
                    throw new IllegalStateException("A growing cell mixes key types " + type.getId()
                            + " and " + key.getType().getId()
                            + "; bind keys of one medium (all items or all fluids, for example)");
                }
                if (!seen.add(Bank.keyId(key))) {
                    throw new IllegalStateException("A growing cell binds " + key.getId()
                            + " more than once");
                }
            }
            return type;
        }

        /** Whether this cell hands out {@code what} at all. */
        public boolean pays(AEKey what) {
            for (Entry entry : entries) {
                if (entry.content().equals(what)) {
                    return true;
                }
            }
            return false;
        }

        /** Ready stock for {@code what}, or 0 when the cell does not grow it. */
        public long readyAt(Bank bank, AEKey what, long nowGameTime) {
            AEKey legacyKey = entries.getFirst().content();
            for (Entry entry : entries) {
                if (entry.content().equals(what)) {
                    return entry.readyAt(bank, nowGameTime, legacyKey);
                }
            }
            return 0L;
        }

        /** Total ready stock across all bound keys, saturating rather than wrapping. */
        public long readyAt(Bank bank, long nowGameTime) {
            AEKey legacyKey = entries.getFirst().content();
            long total = 0L;
            for (Entry entry : entries) {
                long ready = entry.readyAt(bank, nowGameTime, legacyKey);
                total = total > Long.MAX_VALUE - ready ? Long.MAX_VALUE : total + ready;
            }
            return total;
        }

        /** Legacy single-key ready calculation, which reads the first entry. */
        public long readyAt(long startGameTime, long drawn, long nowGameTime) {
            return entries.getFirst().readyAt(startGameTime, drawn, nowGameTime);
        }

        /** The first entry's batch, kept for the registered one-key members. */
        public long perBatch() {
            return entries.getFirst().perBatch();
        }

        /** The first entry's interval, kept for the registered one-key members. */
        public long ticksPerBatch() {
            return entries.getFirst().ticksPerBatch();
        }
    }

    @Nullable
    private final Growth growth;
    private final SelfGrow profile;

    /** The registered cell: it grows AE2's singularity and takes its speed from the server config. */
    public SimplifySingularityCellItem(Item.Properties properties) {
        this(properties, SINGULARITY);
    }

    /** A registered member that grows something else, on its own two config numbers. */
    public SimplifySingularityCellItem(Item.Properties properties, SelfGrow profile) {
        super(properties);
        this.growth = null;
        this.profile = profile;
    }

    /**
     * A scripted sibling with one bound key: it grows {@code content} instead of a singularity, jumping
     * {@code perBatch} at a time every {@code ticksPerBatch} world ticks. Both figures are required, because
     * a half-set cell would slow down whenever somebody edits the server config.
     */
    public SimplifySingularityCellItem(Item.Properties properties,
                                       java.util.function.Supplier<AEKey> content,
                                       long perBatch, long ticksPerBatch) {
        this(properties, List.of(new Entry(content, perBatch, ticksPerBatch)));
    }

    /** A scripted sibling with one to {@link #MAX_TYPES} keys, all of one medium, each at its own pace. */
    public SimplifySingularityCellItem(Item.Properties properties, List<Entry> entries) {
        super(properties);
        this.growth = new Growth(entries);
        this.profile = SINGULARITY;
    }

    /** Its own figures if a pack wrote them, otherwise its member's - read from the config now. */
    public Growth growth() {
        return growth != null
                ? growth
                : new Growth(profile.content(), profile.amountPerBatch().getAsLong(),
                        profile.ticksPerBatch().getAsLong());
    }

    /** The panel row this cell's family owns; a pack's member shares the registered one's row. */
    public ECOCellType cellType() {
        return profile.cellType();
    }

    /** What this cell hands out, and the only thing it will ever hold. */
    public AEKey content() {
        return growth().content();
    }

    /** How much the bank jumps per batch. */
    public long perBatch() {
        return growth().perBatch();
    }

    /** How long between jumps, in world ticks. */
    public long ticksPerBatch() {
        return growth().ticksPerBatch();
    }

    /** Whether this cell was written by a pack rather than registered by us. */
    public boolean isScripted() {
        return growth != null;
    }

    static DataComponentType<Bank> bankComponent() {
        return cn.dancingsnow.neoecoprototype.registration.ModRegistration.SINGULARITY_CELL_BANK.get();
    }

    /**
     * How many are ready at {@code nowGameTime} on the registered cell.
     *
     * <p>There is no bank ceiling to stop at - the stock is a long and it is allowed to reach the top of one
     * - so the only limit left is arithmetic: the cumulative total saturates instead of wrapping. A batch is
     * what the bank jumps by; it does not drip.
     */
    public static long bankOf(Bank bank, long nowGameTime) {
        long interval = NeoECOPrototypeServerConfig.singularityCellTicksPerBatch();
        long batch = NeoECOPrototypeServerConfig.singularityCellAmountPerBatch();
        return bankOf(bank, nowGameTime, batch, interval);
    }

    /** The same arithmetic with a cell's own figures, which is what a scripted sibling runs on. */
    public static long bankOf(Bank bank, long nowGameTime, long batch, long interval) {
        long batches = Math.max(0L, (nowGameTime - bank.startGameTime()) / interval);
        long produced = batches > Long.MAX_VALUE / batch ? Long.MAX_VALUE : batches * batch;
        long stored = produced - bank.drawn;
        return stored <= 0L ? 0L : stored;
    }

    /** How many are ready across all bound keys of this cell, with each key's own batch and interval. */
    public long readyAt(Bank bank, long nowGameTime) {
        return growth().readyAt(bank, nowGameTime);
    }

    /**
     * How many of one key are ready on the stack in hand, or -1 while it has never been stamped.
     * Returns 0 for a key this cell does not grow.
     */
    public static long stockOf(ItemStack stack, AEKey key, long nowGameTime) {
        Bank bank = stack.get(bankComponent());
        if (bank == null) {
            return -1L;
        }
        return stack.getItem() instanceof SimplifySingularityCellItem cell
                ? cell.growth().readyAt(bank, key, nowGameTime)
                : 0L;
    }

    /**
     * How many are ready across the stack in hand, or -1 while it has never been stamped. One rule for both
     * places that display a single figure: the item's own hover text and Jade's drive panel.
     */
    public static long stockOf(ItemStack stack, long nowGameTime) {
        Bank bank = stack.get(bankComponent());
        if (bank == null) {
            return -1L;
        }
        return stack.getItem() instanceof SimplifySingularityCellItem cell
                ? cell.readyAt(bank, nowGameTime)
                : bankOf(bank, nowGameTime);
    }

    /**
     * The cell needs one world tick to count from, and there is exactly one moment that happens: the first
     * time a server-side reader asks the mounted cell what it holds ({@link SingularityCellHandler.Cell}).
     *
     * <p>Carrying it is deliberately not such a moment. {@code Item#inventoryTick} runs over all forty-one
     * carried slots on every holder, which is both the one place this cell would need a ticker and the reason
     * a cell merely sitting in an inventory was already producing - the rule a player can be told is the
     * simpler one: it counts once it is in a drive.
     *
     * <p>{@code mayWrite} is what enforces that, and it is decided by the caller from the *level*, not from
     * {@code FMLEnvironment.dist}: in single-player the integrated server runs inside the client's dist, so a
     * dist check there would switch off legitimate stamping along with the unwanted kind. The unwanted kind is
     * real - a tooltip or item-list read that walks the cell's statistics stamps *its own copy* of the stack,
     * and that write never reaches the server, but the copy then shows a stock the server never granted (a
     * fresh cell in a creative tab was counting from world tick 0 for exactly this reason).
     */
    public static Bank stampIfNeeded(ItemStack stack, long nowGameTime, boolean mayWrite) {
        Bank bank = stack.get(bankComponent());
        if (bank != null) {
            return bank;
        }
        if (nowGameTime < 0L || !mayWrite) {
            return null;
        }
        Bank fresh = Bank.fresh(nowGameTime);
        stack.set(bankComponent(), fresh);
        return fresh;
    }

    @Override
    public IECOTier getTier() {
        return SimplifyTier.L1;
    }

    @Override
    public AEKeyType getKeyType() {
        return growth().keyType();
    }

    @Override
    public long getBytes() {
        return REPORTED_BYTES;
    }

    @Override
    public int getBytesPerType() {
        return 1;
    }

    @Override
    public int getTotalTypes() {
        return growth().entries().size();
    }

    @Override
    public double getIdleDrain() {
        return IDLE_DRAIN;
    }

    @Override
    public ECOCellType getCellType() {
        return cellType();
    }

    // Nothing to partition and nothing to fuzz-match: it holds the one type it grew itself. AE2's default
    // isEditable dereferences getConfigInventory() without a null check, so the workbench stays off on purpose.
    @Override
    public boolean isEditable(ItemStack stack) {
        return false;
    }

    @Override
    public ConfigInventory getConfigInventory(ItemStack stack) {
        return null;
    }

    @Override
    public appeng.api.config.FuzzyMode getFuzzyMode(ItemStack stack) {
        return appeng.api.config.FuzzyMode.IGNORE_ALL;
    }

    @Override
    public void setFuzzyMode(ItemStack stack, appeng.api.config.FuzzyMode mode) {
        // unsupported: one fixed type
    }

    /**
     * Our own stock line. eco's byte line never runs for this cell: its tooltip starts with
     * {@code stack.getItem() instanceof ECOStorageCellItem}, and this item is deliberately not one - the
     * same reason the infinite concrete matrix shows no byte figure either. A byte line would say nothing
     * here anyway: the total is unbounded and the used figure is always zero.
     *
     * <p>No clock at all, or a cell that has never been stamped, means no number to claim - the line stays
     * off rather than guessing. The clock comes from the level this tooltip is being built for, which is the
     * one number a multiplayer client does have; see {@link SingularityCellHandler#clockFor}.
     */
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                 List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        // The context can be handed over as null by a caller outside the game's own tooltip path.
        long now = SingularityCellHandler.clockFor(context == null ? null : context.level());
        var bank = stack.get(bankComponent());

        // Rate is written into the item itself, so it is true before the cell has ever been mounted.
        // The stock/total/elapsed figures need a bank, which only a drive mounting the cell stamps.
        Growth own = growth();
        List<Entry> entries = own.entries();
        if (entries.size() == 1) {
            Entry single = entries.getFirst();
            tooltip.add(Component.translatable("tooltip.neoecoprototype.singularity_rate",
                    appeng.core.localization.Tooltips.ofNumber(single.perBatch()),
                    formatTicks(single.ticksPerBatch()))
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        } else {
            for (Entry entry : entries) {
                tooltip.add(Component.translatable("tooltip.neoecoprototype.singularity_rate_named",
                        appeng.core.localization.Tooltips.ofNumber(entry.perBatch()),
                        formatTicks(entry.ticksPerBatch()), entry.content().getDisplayName())
                        .withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        }

        if (bank == null || now < 0L) {
            tooltip.add(Component.translatable("tooltip.neoecoprototype.singularity_not_started")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            return;
        }

        long elapsed = Math.max(0L, now - bank.startGameTime());
        AEKey legacyKey = own.content();
        for (Entry entry : entries) {
            Component subject = entries.size() == 1
                    ? stockSubject() : entry.content().getDisplayName();
            long stock = entry.readyAt(bank, now, legacyKey);
            tooltip.add(Component.translatable("tooltip.neoecoprototype.singularity_stock",
                    appeng.core.localization.Tooltips.ofNumber(stock), subject)
                    .withStyle(net.minecraft.ChatFormatting.AQUA));
            tooltip.add(Component.translatable("tooltip.neoecoprototype.singularity_total",
                    appeng.core.localization.Tooltips.ofNumber(batchesProduced(
                            elapsed, entry.ticksPerBatch(), entry.perBatch())),
                    subject).withStyle(net.minecraft.ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("tooltip.neoecoprototype.singularity_elapsed",
                formatTicks(elapsed))
                .withStyle(net.minecraft.ChatFormatting.AQUA));

        // Shift reveals the raw world tick count behind the s/m/h/d figure. The hint has to be there when
        // Shift is NOT held - otherwise the instruction lives only on the line that replaces it. No state
        // is written: the bank is already persistent, and the exact number is a view of it, not a setting.
        // The client-only call is gated by dist so a dedicated server never resolves Screen.
        boolean shiftHeld = net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT
                && net.minecraft.client.gui.screens.Screen.hasShiftDown();
        tooltip.add(shiftHeld
                ? Component.translatable("tooltip.neoecoprototype.singularity_elapsed_ticks",
                        appeng.core.localization.Tooltips.ofNumber(elapsed))
                        .withStyle(net.minecraft.ChatFormatting.DARK_AQUA)
                : Component.translatable("tooltip.neoecoprototype.singularity_shift_hint")
                        .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }

    /** MC runs at 20 ticks per second; step up through s/m/h/d so long-running cells stay readable. */
    public static String formatTicks(long ticks) {
        long seconds = ticks / 20L;
        if (seconds < 60L) {
            return seconds + "s";
        }
        long minutes = seconds / 60L;
        if (minutes < 60L) {
            return minutes + "m " + (seconds % 60L) + "s";
        }
        long hours = minutes / 60L;
        if (hours < 24L) {
            return hours + "h " + (minutes % 60L) + "m";
        }
        return (hours / 24L) + "d " + (hours % 24L) + "h";
    }

    /** Produced since stamping, before withdrawals; the bank can saturate but never wrap. */
    private static long batchesProduced(long elapsed, long interval, long batch) {
        long batches = Math.max(0L, elapsed / interval);
        return batches > Long.MAX_VALUE / batch ? Long.MAX_VALUE : batches * batch;
    }

    /**
     * What the stock line names as its content. A pack's member of this family grows whatever key its item
     * was built with, so the sentence cannot say "singularity" for the whole family; both places that print
     * the figure (here and Jade's drive panel) take the subject from the cell itself.
     */
    public Component stockSubject() {
        List<Entry> entries = growth().entries();
        if (entries.size() == 1) {
            return entries.getFirst().content().getDisplayName();
        }
        return net.minecraft.network.chat.ComponentUtils.formatList(
                entries.stream().map(entry -> entry.content().getDisplayName()).toList(),
                Component.literal(" / "));
    }

    /**
     * The preview reads the same arithmetic the network does, and never stamps: this runs on the client too,
     * and a client-side write to the stack would not reach the server. An unstamped cell previews empty.
     *
     * <p>This one line stays off on a multiplayer client where the stock line above does not: the preview is
     * built from the stack alone, with no level in the call to borrow the clock from. The number is the same
     * one either way, and it is readable from the hover text, so the preview is the cheaper half to lose.
     */
    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        if (!AEConfig.instance().isTooltipShowCellContent()) {
            return Optional.empty();
        }
        Bank bank = stack.get(bankComponent());
        long now = SingularityCellHandler.serverGameTime();
        if (bank == null || now < 0L) {
            return Optional.empty();
        }
        AEKey legacyKey = content();
        List<GenericStack> content = growth().entries().stream()
                .map(entry -> new GenericStack(entry.content(),
                        entry.readyAt(bank, now, legacyKey)))
                .filter(grown -> grown.amount() > 0L)
                .toList();
        return Optional.of(new StorageCellTooltipComponent(List.of(), content, false, true));
    }
}
