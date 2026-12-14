package cn.dancingsnow.neoecoprototype.blockentity.crafting;

import cn.dancingsnow.neoecoprototype.recipe.ProcessorAssemblerRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import net.minecraft.core.NonNullList;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * One accepted assembler job: the matched recipe, the run count the pushed pattern asked for, and the
 * pattern itself (kept only so the completion event can name it). Unlike the old wrapper this is plain
 * data - the machine owns the whole cycle now, so there is nothing for AE2's crafting grid to run, and
 * nothing here survives a save: an in-flight job is lost on load and providers re-push, exactly the
 * semantics the previous implementation had.
 */
public record SimplifyAssemblerJob(IPatternDetails pattern, ProcessorAssemblerRecipe recipe, long runs) {
    /** AE2 counts one slot's real demand in amount x multiplier. */
    public static long perCraft(IPatternDetails.IInput input) {
        GenericStack[] possible = input.getPossibleInputs();
        return possible.length == 0 ? 0 : possible[0].amount() * input.getMultiplier();
    }

    /** What one run of this recipe produces as an item, or zero when the recipe is fluid-only. */
    public long itemOutputPerRun() {
        return recipe.hasItemOutput() ? recipe.result().getCount() : 0;
    }

    /** The run count the pattern encodes, derived from whichever output half it states. */
    public static long requestedRuns(IPatternDetails pattern, ProcessorAssemblerRecipe recipe) {
        long runs = -1;
        for (GenericStack output : pattern.getOutputs()) {
            long perRun = output.what() instanceof AEItemKey && recipe.hasItemOutput()
                    ? recipe.result().getCount()
                    : output.what() instanceof appeng.api.stacks.AEFluidKey && recipe.hasFluidOutput()
                            ? recipe.fluidResult().getAmount() : 0;
            if (perRun <= 0 || output.amount() <= 0 || output.amount() % perRun != 0) return 0;
            long current = output.amount() / perRun;
            if (runs >= 0 && runs != current) return 0;
            runs = current;
        }
        return Math.max(0, runs);
    }

    /**
     * Consumes the job's materials from the pushed counters. Each slot accepts the actual keys its pattern
     * input validates, rather than only the template key: eco's component-insensitive processing wrapper
     * deliberately pushes another component variant of the same item.
     *
     * @return false when the counters do not hold exactly one job's demand
     */
    public static boolean consumeJobInputs(IPatternDetails pattern, KeyCounter[] inputs, Level level) {
        IPatternDetails.IInput[] slots = pattern.getInputs();
        List<CounterEntry> entries = new ArrayList<>();
        List<SlotConsumption> planned = new ArrayList<>();
        Map<KeyCounter, Map<AEItemKey, Long>> reserved = new IdentityHashMap<>();
        try {
            long supplied = 0;
            for (KeyCounter counter : inputs) {
                if (counter == null) return false;
                for (var entry : counter) {
                    long amount = entry.getLongValue();
                    if (amount < 0) return false;
                    if (amount == 0) continue;
                    supplied = Math.addExact(supplied, amount);
                    if (entry.getKey() instanceof AEItemKey key) {
                        entries.add(new CounterEntry(counter, key, amount));
                    }
                }
            }
            long demanded = 0;
            for (IPatternDetails.IInput input : slots) {
                GenericStack[] possible = input.getPossibleInputs();
                if (possible.length == 0 || !(possible[0].what() instanceof AEItemKey)) return false;
                long demand = Math.multiplyExact(possible[0].amount(), input.getMultiplier());
                if (demand <= 0) return false;
                demanded = Math.addExact(demanded, demand);
                long remaining = demand;
                for (CounterEntry entry : entries) {
                    if (remaining == 0) break;
                    if (!input.isValid(entry.key(), level)) continue;
                    long held = reserved.getOrDefault(entry.counter(), Map.of())
                            .getOrDefault(entry.key(), 0L);
                    long taken = Math.min(entry.amount() - held, remaining);
                    if (taken <= 0) continue;
                    reserved.computeIfAbsent(entry.counter(), ignored -> new HashMap<>())
                            .merge(entry.key(), taken, Long::sum);
                    planned.add(new SlotConsumption(entry.counter(), entry.key(), taken));
                    remaining -= taken;
                }
                if (remaining != 0) return false;
            }
            if (supplied != demanded) return false;
        } catch (ArithmeticException overflow) {
            return false;
        }
        for (SlotConsumption consumption : planned) {
            consumption.counter().remove(consumption.key(), consumption.amount());
        }
        for (KeyCounter counter : inputs) counter.removeZeros();
        return true;
    }

    private record CounterEntry(KeyCounter counter, AEItemKey key, long amount) {
    }

    private record SlotConsumption(KeyCounter counter, AEItemKey key, long amount) {
    }

    /**
     * The stacks one run of the recipe's ingredients unfolds into - the display grid's readout of what the
     * machine is working on. Purely cosmetic: the machine's accounting never looks at these.
     */
    public NonNullList<ItemStack> previewStacks() {
        var stacks = NonNullList.withSize(9, ItemStack.EMPTY);
        int slot = 0;
        for (Ingredient ingredient : recipe.ingredients()) {
            ItemStack[] choices = ingredient.getItems();
            // Copy: Ingredient.getItems() hands back its OWN stack array. Storing a stack by reference
            // lets whoever clears the preview inventory (block break, clearContent, reload) set that
            // shared stack to air, which silently corrupts the recipe's ingredient for the whole server
            // - every later pattern then matches air and the provider stops pushing to any assembler.
            if (slot < 9 && choices.length > 0) stacks.set(slot++, choices[0].copy());
        }
        return stacks;
    }

    /** Total fluid one completion delivers, or an empty stack for item-only recipes. */
    public FluidStack fluidOutput() {
        if (!recipe.hasFluidOutput()) return FluidStack.EMPTY;
        return recipe.fluidResult().copyWithAmount(
                (int) Math.min(Integer.MAX_VALUE, Math.multiplyExact(runs, recipe.fluidResult().getAmount())));
    }

    /** Total item output across all runs, capped to one stack as the ejection path demands. */
    public ItemStack itemOutput() {
        if (!recipe.hasItemOutput()) return ItemStack.EMPTY;
        ItemStack result = recipe.result().copy();
        result.setCount((int) Math.min(result.getMaxStackSize(),
                Math.multiplyExact(runs, result.getCount())));
        return result;
    }

    /** Vanilla container shape for the crafting event, which wants a Container beside the result. */
    public static net.minecraft.world.Container singleSlotContainer(ItemStack stack) {
        return new net.minecraft.world.Container() {
            @Override public int getContainerSize() { return 1; }
            @Override public boolean isEmpty() { return stack.isEmpty(); }
            @Override public ItemStack getItem(int slot) { return slot == 0 ? stack : ItemStack.EMPTY; }
            @Override public ItemStack removeItem(int slot, int amount) { return ItemStack.EMPTY; }
            @Override public ItemStack removeItemNoUpdate(int slot) { return ItemStack.EMPTY; }
            @Override public void setItem(int slot, ItemStack value) { }
            @Override public void setChanged() { }
            @Override public boolean stillValid(net.minecraft.world.entity.player.Player player) { return false; }
            @Override public void clearContent() { }
        };
    }
}
