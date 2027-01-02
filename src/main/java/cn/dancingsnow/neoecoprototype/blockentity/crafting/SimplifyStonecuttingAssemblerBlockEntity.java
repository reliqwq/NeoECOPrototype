package cn.dancingsnow.neoecoprototype.blockentity.crafting;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.crafting.IPatternDetails;
import appeng.api.implementations.IPowerChannelState;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.IUpgradeableObject;
import appeng.api.upgrades.UpgradeInventories;
import appeng.blockentity.grid.AENetworkedInvBlockEntity;
import appeng.util.inv.AppEngInternalInventory;
import appeng.util.inv.InternalInventoryHost;
import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig;
import cn.dancingsnow.neoecoprototype.recipe.ProcessorAssemblerRecipe;
import cn.dancingsnow.neoecoprototype.recipe.ProcessorAssemblerRecipes;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The L1 processor assembler as a standalone machine, in the shape ExtendedAE's own extended molecular
 * assembler proved on the same AE2: {@code AENetworkedInvBlockEntity + IUpgradeableObject + IGridTickable +
 * ICraftingMachine} - no subclass of AE2's assembler anywhere, so AE2's item-only completion path is not in
 * the picture and the fluid-output mixin that bridged it is gone.
 *
 * <p>A pattern provider pushes materials through {@link ICraftingMachine#pushPattern}; the machine matches
 * the push against its recipe family, consumes the whole batch, and runs its own cycle: progress at the
 * speed-card curve (10/13/17/20/25/50 per tick, the numbers the inherited assembler used) paid out of the
 * grid's energy service at the same per-card tax (1.0-5.0). Completion puts the item half into the grid's
 * storage first and only the refusal through the old ejection path (one stack to a facing inventory, the rest
 * in the output slot), while the fluid half rides the pending queue; a batch may state both halves.
 * There is no crafting grid to fill, so the old nine-slot refusal is gone with
 * the mixin - a 64x fluid pattern runs here like any other.
 *
 * <p>In-flight jobs are in-memory only and survive neither a save nor a pattern-inventory rebuild; the
 * pending fluid queue is persisted, exactly the split the previous implementation had.
 */
public class SimplifyStonecuttingAssemblerBlockEntity extends AENetworkedInvBlockEntity
        implements IUpgradeableObject, IGridTickable, ICraftingMachine, IPowerChannelState {
    public static final net.minecraft.resources.ResourceLocation OUTPUT_INVENTORY =
            NeoECOPrototype.id("assembler_output");
    public static final net.minecraft.resources.ResourceLocation PREVIEW_INVENTORY =
            NeoECOPrototype.id("assembler_preview");

    /** Progress per tick and its energy tax for zero through six speed cards - AE2's own assembler curve. */
    private static final int[] SPEED_RATE = {10, 13, 17, 20, 25, 50, 100};
    private static final double[] SPEED_TAX = {1.0, 1.3, 1.7, 2.0, 2.5, 5.0, 10.0};
    /** L1's cycle is 200% longer than the EC9's, so its progress bar advances a third as fast per tick. */
    private static final double L1_PROGRESS_FACTOR = 1.0D / 3.0D;
    /** Base L1 parallelism: at most four runs per cycle, independent of the EC9's server config cap. */
    public static final int L1_MAX_RUNS_PER_CYCLE = 4;
    /** The pigmee machine runs exactly one set per cycle and nothing more. */
    public static final int PIGMEE_MAX_RUNS_PER_CYCLE = 1;
    /**
     * The pigmee machine takes no speed cards at all: its GUI carries no upgrade column (AE2 widens the
     * window for one and our 176-wide background has no strip there, which showed the panel floating on
     * the world), so the cycle is a flat 30 s = {@value #PIGMEE_CYCLE_TICKS} ticks.
     */
    static final int PIGMEE_CYCLE_TICKS = 30 * 20;
    /** The pigmee machine draws a flat 10 AE per running tick, the base of AE2's own curve. */
    static final double PIGMEE_POWER_PER_TICK = 10.0;

    /** Progress units per tick for a pigmee cycle: 100 spread over the flat 600-tick clock. */
    static double pigmeeProgressPerTick() {
        return 100.0 / PIGMEE_CYCLE_TICKS;
    }

    private final AppEngInternalInventory outputInventory = new AppEngInternalInventory(this, 1);
    private final AppEngInternalInventory previewInventory = new AppEngInternalInventory(this, 9);
    private final appeng.util.inv.CombinedInternalInventory internalInventory =
            new appeng.util.inv.CombinedInternalInventory(previewInventory, outputInventory);
    private final IUpgradeInventory upgrades;

    @Nullable
    private SimplifyAssemblerJob activeJob;
    private double progress;
    private boolean isAwake;
    private boolean powered;
    private boolean dirtyOutput;

    /** Synced to the client through the stream; the TESR rebuilds the animation from these. */
    private byte animationSpeed;
    private ItemStack animationDisplay = ItemStack.EMPTY;

    private final List<GenericStack> pendingFluidOutputs = new ArrayList<>();
    private boolean pendingFluidOutputsDirty;

    /**
     * Which half of the split recipe family this machine answers. Both read declared and inscriber-derived
     * recipes; {@code L1} stays the basic machine - up to {@value #L1_MAX_RUNS_PER_CYCLE} runs per push (a
     * larger pattern is refused whole) and a cycle three times as long. {@code EC9} is the advanced machine: the EC9-only folder too, batched up
     * to the server config's per-cycle cap, at AE2's original speed. {@code PIGMEE} is the pigmee-flavoured
     * machine: the L1 recipe set at L1's pace, exactly {@value #PIGMEE_MAX_RUNS_PER_CYCLE} run per push,
     * no upgrade column, and its own slow clock - a flat 30 s per cycle.
     */
    public enum Family {
        L1, EC9, PIGMEE
    }

    private final Family family;

    /** Which flavour of the shared machine this instance is; the screen picks its style by it. */
    public Family getFamily() {
        return family;
    }

    public SimplifyStonecuttingAssemblerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        this(type, pos, state, Family.L1);
    }

    public SimplifyStonecuttingAssemblerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
            Family family) {
        super(type, pos, state);
        this.family = family;
        var machineItem = family == Family.EC9 ? ModRegistration.EC9_ASSEMBLER_ITEM.get()
                : family == Family.PIGMEE ? ModRegistration.PIGMEE_ASSEMBLER_ITEM.get()
                        : ModRegistration.SIMPLIFY_STONECUTTING_ASSEMBLER_ITEM.get();
        // The pigmee machine accepts no upgrades at all: an empty inventory registers no UPGRADE slots,
        // so its GUI shows no upgrade column and no card can ever go in.
        this.upgrades = family == Family.PIGMEE ? UpgradeInventories.empty()
                : UpgradeInventories.forMachine(machineItem, family == Family.EC9 ? 6 : 5, this::saveChanges);
        getMainNode().setVisualRepresentation(machineItem);
        getMainNode().setIdlePowerUsage(10.0)
                .addService(IGridTickable.class, this);
    }

    // ---------------------------------------------------------------- cycles

    @Override
    public TickRateModulation tickingRequest(IGridNode node, int ticksSinceLastCall) {
        ejectOutput();
        if (activeJob == null) {
            updateSleepiness();
            return outputInventory.getStackInSlot(0).isEmpty()
                    ? TickRateModulation.SLEEP : TickRateModulation.FASTER;
        }
        // The inherited assembler cannot start another cycle while output slot 9 is holding a stack. Keep
        // that same back-pressure: otherwise a second completed item batch would overwrite the first stack.
        if (activeJob.recipe().hasItemOutput() && !outputInventory.getStackInSlot(0).isEmpty()) {
            updateSleepiness();
            return TickRateModulation.FASTER;
        }
        int cards = upgrades.getInstalledUpgrades(appeng.core.definitions.AEItems.SPEED_CARD);
        if (family == Family.PIGMEE) {
            // The pigmee machine keeps AE2's base 10 AE/tick draw but stretches one run over its own
            // slower clock: a flat 30 s (600 ticks), no speed cards. AE2's userPower returns the AE
            // actually drawn (ticks x rate / tax), NOT the tick count, so the clock divides the draw
            // back out: progress accrues per powered tick, and a power-starved grid earns
            // proportionally fewer ticks just like the other families.
            int poweredTicks = userPower(ticksSinceLastCall, (int) PIGMEE_POWER_PER_TICK, 1.0)
                    / (int) PIGMEE_POWER_PER_TICK;
            progress += poweredTicks * pigmeeProgressPerTick();
        } else {
            int rate = SPEED_RATE[Math.min(cards, SPEED_RATE.length - 1)];
            double tax = SPEED_TAX[Math.min(cards, SPEED_TAX.length - 1)];
            // The EC9 keeps AE2's original curve; L1 takes three times as long per batch - the energy
            // service still draws the same AE per tick, only the bar fills at a third.
            int earned = userPower(ticksSinceLastCall, rate, tax);
            progress += family == Family.EC9 ? earned : earned * L1_PROGRESS_FACTOR;
        }
        // Same completion test as AE2's assembler: >= 100, so a fully upgraded EC9 finishes in one tick.
        // The earlier > 100 held a full bar on screen for an extra tick but cost the top speed tier.
        if (progress >= 100) {
            completeJob();
        }
        updateSleepiness();
        return isAwake ? TickRateModulation.FASTER : TickRateModulation.SLEEP;
    }

    @Override
    public TickingRequest getTickingRequest(IGridNode node) {
        return new TickingRequest(1, 1, !isAwake);
    }

    /** The inherited curve: extract the tick's AE from the grid, and advance by what was actually paid. */
    private int userPower(int ticks, int rate, double tax) {
        IGrid grid = getMainNode().getGrid();
        if (grid == null) return 0;
        IEnergyService energy = grid.getEnergyService();
        double drawn = energy.extractAEPower((double) ticks * rate * tax,
                Actionable.MODULATE, PowerMultiplier.CONFIG);
        return (int) (drawn / tax);
    }

    private void updateSleepiness() {
        boolean wantsWork = activeJob != null || !outputInventory.getStackInSlot(0).isEmpty();
        if (isAwake != wantsWork) {
            isAwake = wantsWork;
            getMainNode().ifPresent((grid, node) -> {
                if (isAwake) grid.getTickManager().wakeDevice(node);
                else grid.getTickManager().sleepDevice(node);
            });
        }
    }

    /**
     * One finished batch. The item half goes into the grid's storage first - this is an ME machine and a
     * batch larger than one stack has nowhere better to go - and only what the network refuses falls back to
     * the path the inherited machine used: one stack out through the neighbors, the rest waiting in the output
     * slot, and what fits in neither landing on the floor. The fluid half rides the pending queue. A recipe
     * may state both halves; neither is delivered twice.
     */
    private void completeJob() {
        SimplifyAssemblerJob job = activeJob;
        if (job == null || level == null || level.isClientSide) {
            activeJob = null;
            progress = 0;
            return;
        }
        ProcessorAssemblerRecipe recipe = job.recipe();
        if (recipe.hasItemOutput()) {
            long total = Math.multiplyExact(job.runs(), recipe.result().getCount());
            AEItemKey key = AEItemKey.of(recipe.result());
            long refused = total - insertIntoGrid(key, total);
            if (refused > 0) {
                ItemStack first = key.toStack(
                        (int) Math.min(refused, recipe.result().getMaxStackSize()));
                ItemStack rest = first.copy();
                for (Direction direction : Direction.values()) {
                    rest = pushTo(rest, direction);
                    if (rest.isEmpty()) break;
                }
                if (!rest.isEmpty()) outputInventory.setItemDirect(0, rest);
                long stranded = refused - first.getCount();
                if (stranded > 0) dropOnFloor(key, stranded);
            }
            ItemStack crafted = job.itemOutput();
            appeng.crafting.CraftingEvent.fireAutoCraftingEvent(level, job.pattern(), crafted,
                    SimplifyAssemblerJob.singleSlotContainer(crafted));
        }
        if (recipe.hasFluidOutput()) {
            FluidStack fluid = job.fluidOutput();
            if (!fluid.isEmpty()) {
                stageFluidOutput(AEFluidKey.of(fluid), fluid.getAmount());
                if (NeoECOPrototype.LOGGER.isDebugEnabled()) {
                    NeoECOPrototype.LOGGER.debug("[stonecutting assembler] completed {} runs of {} at {}: fluid"
                            + " staged {} mB, item output {}", job.runs(), recipe.result().isEmpty()
                            ? "<fluid>" : recipe.result().getHoverName().getString(),
                            worldPosition, fluid.getAmount(), job.itemOutput().isEmpty()
                                    ? "<none>" : job.itemOutput().getCount() + "x");
                }
            }
        }
        boolean handFed = job.pattern() == null;
        activeJob = null;
        progress = 0;
        // The pattern path filled the grid with a cosmetic preview, so clear it. A hand-fed job's grid
        // holds the player's real materials - the consumed units were already shrunk when the job began,
        // and any leftovers are theirs - so leave it alone or the next stack in the slot would vanish.
        if (!handFed) clearPreview();
        animationSpeed = 0;
        animationDisplay = ItemStack.EMPTY;
        markForUpdate();
        saveChanges();
    }

    // ---------------------------------------------------------------- pattern intake

    @Override
    public boolean acceptsPlans() {
        return activeJob == null;
    }

    @Override
    public PatternContainerGroup getCraftingMachineInfo() {
        int cards = upgrades.getInstalledUpgrades(appeng.core.definitions.AEItems.SPEED_CARD);
        List<Component> tooltip = cards > 0 ? List.of(Component.translatable(
                "gui.tooltips.ae2.CpuStatusCoProcessors", cards)) : List.of();
        var icon = family == Family.EC9 ? ModRegistration.EC9_ASSEMBLER_ITEM.get()
                : family == Family.PIGMEE ? ModRegistration.PIGMEE_ASSEMBLER_ITEM.get()
                        : ModRegistration.SIMPLIFY_STONECUTTING_ASSEMBLER_ITEM.get();
        return new PatternContainerGroup(AEItemKey.of(icon),
                hasCustomName() ? getCustomName() : getBlockState().getBlock().getName(), tooltip);
    }

    @Override
    public boolean pushPattern(IPatternDetails pattern, KeyCounter[] inputs, Direction direction) {
        if (level == null || level.isClientSide) return false;
        if (!pendingFluidOutputs.isEmpty() || activeJob != null) return false;
        ProcessorAssemblerRecipe recipe = matchRecipe(pattern);
        if (recipe == null) return false;
        long runs = SimplifyAssemblerJob.requestedRuns(pattern, recipe);
        if (!canRun(recipe, runs)) return false;
        if (!SimplifyAssemblerJob.consumeJobInputs(pattern, inputs, level)) return false;
        beginJob(pattern, recipe, runs);
        return true;
    }

    /**
     * Whether a matched push can run now. The run ceiling splits by family: L1 caps at
     * {@link #L1_MAX_RUNS_PER_CYCLE} runs and ignores config, while the EC9 reads the server config's
     * per-cycle cap. A refused push is silent: eco's fastpath keeps offering the same batch at a smaller
     * size on the next tick, so logging here only produced a stream of WARNs for jobs completing normally.
     */
    private boolean canRun(ProcessorAssemblerRecipe recipe, long runs) {
        long ec9Cap = family == Family.EC9
                ? NeoECOPrototypeServerConfig.processorAssemblerMaxRunsPerCycle()
                : 0;
        if (!isBatchWithinCap(runs, family, ec9Cap)) return false;
        return !(recipe.hasItemOutput()
                && NeoECOPrototypeServerConfig.isProcessorRecipeDisabled(recipe.result().getItem()));
    }

    static boolean isBatchWithinCap(long runs, Family family, long ec9Cap) {
        long cap = family == Family.EC9 ? ec9Cap
                : family == Family.PIGMEE ? PIGMEE_MAX_RUNS_PER_CYCLE : L1_MAX_RUNS_PER_CYCLE;
        return runs > 0 && runs <= cap;
    }

    @Nullable
    private ProcessorAssemblerRecipe matchRecipe(IPatternDetails pattern) {
        return ProcessorAssemblerRecipes.resolve(level, pattern, family == Family.EC9);
    }

    private void beginJob(IPatternDetails pattern, ProcessorAssemblerRecipe recipe, long runs) {
        activeJob = new SimplifyAssemblerJob(pattern, recipe, runs);
        progress = 0;
        fillPreview(recipe);
        int cards = upgrades.getInstalledUpgrades(appeng.core.definitions.AEItems.SPEED_CARD);
        animationSpeed = (byte) SPEED_RATE[Math.min(cards, SPEED_RATE.length - 1)];
        animationDisplay = recipe.hasItemOutput() ? recipe.result().copy() : ItemStack.EMPTY;
        markForUpdate();
        saveChanges();
        updateSleepiness();
    }

    private void fillPreview(ProcessorAssemblerRecipe recipe) {
        var stacks = new SimplifyAssemblerJob(null, recipe, 1).previewStacks();
        for (int slot = 0; slot < 9; slot++) previewInventory.setItemDirect(slot, stacks.get(slot));
    }

    private void clearPreview() {
        for (int slot = 0; slot < 9; slot++) previewInventory.setItemDirect(slot, ItemStack.EMPTY);
    }

    // ---------------------------------------------------------------- outputs

    /** Ejects the finished stack into whatever neighbors accept; leftovers wait in the output slot. */
    private void ejectOutput() {
        ItemStack stack = outputInventory.getStackInSlot(0);
        if (stack.isEmpty()) return;
        ItemStack rest = stack.copy();
        for (Direction direction : Direction.values()) {
            rest = pushTo(rest, direction);
            if (rest.isEmpty()) break;
        }
        if (ItemStack.matches(rest, stack)) return;
        outputInventory.setItemDirect(0, rest);
        saveChanges();
    }

    private ItemStack pushTo(ItemStack stack, Direction direction) {
        if (stack.isEmpty() || level == null) return stack;
        var neighbor = appeng.api.inventories.InternalInventory.wrapExternal(level,
                worldPosition.relative(direction), direction.getOpposite());
        return neighbor == null ? stack : neighbor.addItems(stack);
    }

    /**
     * The grid's own storage, asked for the whole batch first: this machine is an ME device, so its product
     * belongs in the network rather than in whatever chest happens to touch it. Returns how much was taken;
     * an offline machine takes none of it, which is what the neighbor fallback is for.
     */
    private long insertIntoGrid(AEItemKey what, long amount) {
        var grid = getMainNode().getGrid();
        if (grid == null || amount <= 0) return 0;
        return grid.getStorageService().getInventory().insert(what, amount,
                Actionable.MODULATE, appeng.api.networking.security.IActionSource.ofMachine(this));
    }

    /**
     * What neither the network nor a facing inventory could hold. The alternative is that the materials
     * simply stop existing, so the batch spawns as items on top of the machine instead.
     */
    private void dropOnFloor(AEItemKey what, long amount) {
        long left = amount;
        if (!(getLevel() instanceof ServerLevel serverLevel)) {
            NeoECOPrototype.LOGGER.warn("[stonecutting assembler] had no output for {} x {} at {}",
                    what, left, worldPosition);
            return;
        }
        var center = worldPosition.getCenter();
        int stackSize = what.toStack(1).getMaxStackSize();
        while (left > 0) {
            int count = (int) Math.min(stackSize, left);
            serverLevel.addFreshEntity(new ItemEntity(serverLevel, center.x, center.y, center.z,
                    new ItemStack(what.getItem(), count)));
            left -= count;
        }
    }

    private void stageFluidOutput(AEFluidKey key, long amount) {
        if (amount <= 0) return;
        addFluidOutput(pendingFluidOutputs, new GenericStack(key, amount));
        pendingFluidOutputsDirty = true;
    }

    private static void addFluidOutput(List<GenericStack> target, GenericStack addition) {
        if (addition == null || addition.amount() <= 0 || !(addition.what() instanceof AEFluidKey)) return;
        for (int i = 0; i < target.size(); i++) {
            GenericStack existing = target.get(i);
            if (existing.what().equals(addition.what())) {
                target.set(i, new GenericStack(existing.what(), Math.addExact(existing.amount(), addition.amount())));
                return;
            }
        }
        target.add(addition);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
            SimplifyStonecuttingAssemblerBlockEntity blockEntity) {
        if (level.isClientSide) return;
        blockEntity.flushPendingFluidOutputs();
        blockEntity.tryStartManualJob();
    }

    /**
     * Hand-fed cycle: the player fills the nine-slot grid, and the machine matches its contents against a
     * recipe and starts on its own - no AE2 pattern, no crafting job. The grid is a real inventory now, so
     * the materials stay visible until they are consumed here. Both families take min(non-empty slot counts)
     * runs capped by their per-cycle ceiling (4 for L1, config for EC9) and finish in a single cycle.
     */
    private void tryStartManualJob() {
        if (level == null || level.isClientSide) return;
        if (activeJob != null || !pendingFluidOutputs.isEmpty()) return;
        if (!powered) return;
        // Keep the same back-pressure as the pattern path: never start a new job while the output slot is
        // still holding the last batch, or a second result would overwrite it. Manual jobs always produce
        // an item here, so that slot is the one to guard.
        if (!outputInventory.getStackInSlot(0).isEmpty()) return;
        ItemStack[] held = new ItemStack[9];
        for (int slot = 0; slot < held.length; slot++) held[slot] = previewInventory.getStackInSlot(slot);
        ProcessorAssemblerRecipe recipe = ProcessorAssemblerRecipes.resolveByInputs(
                level, held, family == Family.EC9);
        if (recipe == null) return;
        if (NeoECOPrototypeServerConfig.isProcessorRecipeDisabled(recipe.result().getItem())) return;
        // matches() treats each non-empty slot as one unit per run; L1 caps at 4, EC9 at its config cap.
        long maxRuns = family == Family.EC9
                ? NeoECOPrototypeServerConfig.processorAssemblerMaxRunsPerCycle()
                : L1_MAX_RUNS_PER_CYCLE;
        long runs = consumeManualBatch(held, maxRuns);
        if (runs <= 0) return;
        for (int slot = 0; slot < held.length; slot++) previewInventory.setItemDirect(slot, held[slot]);
        activeJob = new SimplifyAssemblerJob(null, recipe, runs);
        progress = 0;
        int cards = upgrades.getInstalledUpgrades(appeng.core.definitions.AEItems.SPEED_CARD);
        animationSpeed = (byte) SPEED_RATE[Math.min(cards, SPEED_RATE.length - 1)];
        animationDisplay = recipe.result().copy();
        markForUpdate();
        saveChanges();
        updateSleepiness();
    }

    static long consumeManualBatch(ItemStack[] held, long maxRunsPerCycle) {
        long runs = maxRunsPerCycle;
        for (ItemStack stack : held) {
            if (!stack.isEmpty()) runs = Math.min(runs, stack.getCount());
        }
        if (runs <= 0) return 0;
        for (ItemStack stack : held) {
            if (!stack.isEmpty()) stack.shrink((int) runs);
        }
        return runs;
    }

    public void flushPendingFluidOutputs() {
        if (pendingFluidOutputs.isEmpty() || level == null || level.isClientSide) return;
        var grid = getMainNode().getGrid();
        if (grid == null) return;
        var storage = grid.getStorageService().getInventory();
        var source = appeng.api.networking.security.IActionSource.ofMachine(this);
        for (int i = 0; i < pendingFluidOutputs.size();) {
            GenericStack pending = pendingFluidOutputs.get(i);
            if (!(pending.what() instanceof AEFluidKey fluidKey) || pending.amount() <= 0) {
                pendingFluidOutputs.remove(i);
                saveChanges();
                continue;
            }
            long accepted = storage.insert(fluidKey, pending.amount(), Actionable.MODULATE, source);
            if (accepted <= 0) {
                i++;
                continue;
            }
            long left = pending.amount() - accepted;
            if (left == 0) {
                pendingFluidOutputs.remove(i);
                if (NeoECOPrototype.LOGGER.isDebugEnabled()) {
                    NeoECOPrototype.LOGGER.debug("[stonecutting assembler] flushed {} mB of {} into the network"
                            + " at {}", pending.amount(), fluidKey.getDisplayName().getString(), worldPosition);
                }
            } else {
                pendingFluidOutputs.set(i, new GenericStack(fluidKey, left));
            }
            saveChanges();
        }
    }

    public List<GenericStack> pendingFluidOutputs() {
        return List.copyOf(pendingFluidOutputs);
    }

    // ---------------------------------------------------------------- power state

    @Override
    public void onMainNodeStateChanged(appeng.api.networking.IGridNodeListener.State state) {
        if (state == appeng.api.networking.IGridNodeListener.State.GRID_BOOT) {
            return;
        }
        boolean nowPowered = false;
        IGrid grid = getMainNode().getGrid();
        if (grid != null && getMainNode().isPowered()) {
            nowPowered = grid.getEnergyService()
                    .extractAEPower(1.0, Actionable.SIMULATE, PowerMultiplier.CONFIG) > 1.0E-4;
        }
        if (nowPowered != powered) {
            powered = nowPowered;
            markForUpdate();
        }
    }

    @Override
    public boolean isPowered() {
        return powered;
    }

    @Override
    public boolean isActive() {
        return powered;
    }

    // ---------------------------------------------------------------- upgrades

    @Override
    public IUpgradeInventory getUpgrades() {
        return upgrades;
    }

    /** The pattern the machine is currently running, or null - the batch-cap guard reads this. */
    @Nullable
    public IPatternDetails getCurrentPattern() {
        return activeJob == null ? null : activeJob.pattern();
    }

    /** What the panel's progress bar and the TESR read back. */
    public int getCraftingProgress() {
        return (int) progress;
    }

    public byte getAnimationSpeed() {
        return animationSpeed;
    }

    public ItemStack getAnimationDisplay() {
        return animationDisplay;
    }

    public AppEngInternalInventory getOutputInventory() {
        return outputInventory;
    }

    public AppEngInternalInventory getPreviewInventory() {
        return previewInventory;
    }

    // ---------------------------------------------------------------- inventory plumbing

    @Override
    public appeng.api.inventories.InternalInventory getInternalInventory() {
        return internalInventory;
    }

    @Override
    public appeng.api.inventories.InternalInventory getSubInventory(net.minecraft.resources.ResourceLocation id) {
        if (OUTPUT_INVENTORY.equals(id)) return outputInventory;
        if (PREVIEW_INVENTORY.equals(id)) return previewInventory;
        return super.getSubInventory(id);
    }

    @Override
    protected appeng.api.inventories.InternalInventory getExposedInventoryForSide(Direction side) {
        return outputInventory;
    }

    @Override
    public void onChangeInventory(AppEngInternalInventory inv, int slot) {
        if (inv == outputInventory || inv == previewInventory) saveChanges();
    }

    @Override
    public void addAdditionalDrops(Level level, BlockPos pos, List<ItemStack> drops) {
        super.addAdditionalDrops(level, pos, drops);
        for (ItemStack card : upgrades) drops.add(card);
        for (GenericStack pending : pendingFluidOutputs) {
            if (pending.what() instanceof AEFluidKey fluid) {
                fluid.addDrops(pending.amount(), drops, level, pos);
            }
        }
    }

    @Override
    public void clearContent() {
        internalInventory.clear();
        upgrades.clear();
    }

    // ---------------------------------------------------------------- persistence

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        upgrades.writeToNBT(tag, "upgrades", registries);
        // The nine-slot grid is a real input inventory now: persist whatever the player put in it so a
        // reload does not eat their materials. The AE2 pattern path's cosmetic preview is harmless to
        // store as well - it is just copies of a recipe's ingredient choices.
        previewInventory.writeToNBT(tag, "assemblerGrid", registries);
        writeFluidOutputs(tag, "pendingFluidOutputs", pendingFluidOutputs, registries);
    }

    @Override
    public void loadTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadTag(tag, registries);
        upgrades.readFromNBT(tag, "upgrades", registries);
        previewInventory.readFromNBT(tag, "assemblerGrid", registries);
        pendingFluidOutputs.clear();
        readFluidOutputs(tag.getList("pendingFluidOutputs", Tag.TAG_COMPOUND), registries, pendingFluidOutputs);
    }

    private static void writeFluidOutputs(CompoundTag tag, String key, List<GenericStack> stacks,
            HolderLookup.Provider registries) {
        if (stacks.isEmpty()) return;
        ListTag outputs = new ListTag();
        for (GenericStack stack : stacks) outputs.add(GenericStack.writeTag(registries, stack));
        tag.put(key, outputs);
    }

    private static void readFluidOutputs(ListTag outputs, HolderLookup.Provider registries,
            List<GenericStack> target) {
        for (int i = 0; i < outputs.size(); i++) {
            GenericStack stack = GenericStack.readTag(registries, outputs.getCompound(i));
            if (stack != null && stack.what() instanceof AEFluidKey && stack.amount() > 0) target.add(stack);
        }
    }

    // ---------------------------------------------------------------- client sync

    @Override
    protected boolean readFromStream(RegistryFriendlyByteBuf buf) {
        boolean changed = super.readFromStream(buf);
        byte speed = buf.readByte();
        ItemStack display = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        changed |= speed != animationSpeed || !ItemStack.matches(display, animationDisplay);
        animationSpeed = speed;
        animationDisplay = display;
        powered = buf.readBoolean();
        return changed;
    }

    @Override
    protected void writeToStream(RegistryFriendlyByteBuf buf) {
        super.writeToStream(buf);
        buf.writeByte(animationSpeed);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, animationDisplay);
        buf.writeBoolean(powered);
    }
}
