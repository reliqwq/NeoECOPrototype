package cn.dancingsnow.neoecoprototype.multiblock;

import cn.dancingsnow.neoecoae.all.NEBlocks;
import cn.dancingsnow.neoecoprototype.api.ScriptedComputationCores;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import net.minecraft.world.level.block.Block;

import java.util.Set;

/**
 * The blocks a family's cluster calculator accepts in a cell that family's definition table names a
 * different block for.
 *
 * <p>eco's shape definition is a program run against a virtual level, not a table of candidates: every
 * instruction ends in {@code MultiBlockContext.setBlock(pos, one state)}, {@code getLevel()} hands back
 * the dummy world rather than the standing one, and the resulting plan is read back as one wanted block
 * per position. So "this cell may wear either of two blocks" cannot be written into a definition at all.
 * Anything that then measures a machine off its plan - the expansion card counting how long a host
 * already is - sees a foreign block where the cluster sees a member, and calls a running machine
 * unformed.</p>
 *
 * <p>These are the whole gap, each pair named after the acceptance site that motivated it. Every block
 * here belongs to one family and to no plan, so identity alone answers both questions and nothing has to
 * know which machine it is looking at. eco's own L4/L6/L9 machines are in here too: their calculators
 * carry the same casing-or-switch clause, which is what first proved that the tables cannot express it
 * (I had written "eco's tables list exactly what their calculators take" without measuring, and a real
 * machine proved the opposite within one click).</p>
 *
 * <p>Known hole, deliberately not guessed at: {@code NECraftingClusterCalculator} also names
 * {@code NEBlocks.FX_MONITOR_CORE}, which no eco table lists. Which cell it wears is unmeasured, so a
 * formed L4 crafting host carrying one still stops the card - with a coordinate, which is how this one
 * gets found.</p>
 *
 * <p>The formation gate is not relaxed by this. Callers have to hear {@code isFormed()} say yes first,
 * so these sets cannot let a machine that really came apart pass as built - which is also what makes
 * them safe to read without a position: anything standing in a formed machine's own cell was accepted
 * there by the calculator.</p>
 */
public final class SimplifyOffTableMembers {

    /** The kind this family's calculator also accepts where its plan wants {@code wanted}. */
    public static Set<Block> alternatesFor(Block wanted) {
        // matchedComputationInterface takes either interface kind in the one interface cell, and the
        // storage and crafting calculators do the same for their own family.
        if (wanted == ModRegistration.SIMPLIFY_COMPUTATION_INTERFACE_BLOCK.get()) {
            return Set.of(ModRegistration.SIMPLIFY_COMPUTATION_NETWORK_INTERFACE_BLOCK.get());
        }
        if (wanted == ModRegistration.SIMPLIFY_STORAGE_INTERFACE_BLOCK.get()) {
            return Set.of(ModRegistration.SIMPLIFY_STORAGE_NETWORK_INTERFACE_BLOCK.get());
        }
        if (wanted == ModRegistration.SIMPLIFY_CRAFTING_INTERFACE_BLOCK.get()) {
            return Set.of(ModRegistration.SIMPLIFY_CRAFTING_NETWORK_INTERFACE_BLOCK.get());
        }
        // isShell lets the energized parallel core wear one casing cell of the outer column.
        if (wanted == ModRegistration.SIMPLIFY_COMPUTATION_CASING_BLOCK.get()) {
            return Set.of(ModRegistration.ENERGIZED_COMPUTATION_CORE_BLOCK.get());
        }
        // matchingThreadingCore lets the energized kind replace the first threading core. Script-made
        // cores wear the same class and are accepted by that same clause.
        if (wanted == ModRegistration.SIMPLIFY_COMPUTATION_THREADING_CORE_BLOCK.get()) {
            var scripted = ScriptedComputationCores.blocksOf(ScriptedComputationCores.Kind.THREADING);
            if (scripted.isEmpty()) {
                return Set.of(ModRegistration.ENERGIZED_COMPUTATION_THREADING_CORE_BLOCK.get());
            }
            var allowed = new java.util.HashSet<>(scripted);
            allowed.add(ModRegistration.ENERGIZED_COMPUTATION_THREADING_CORE_BLOCK.get());
            return Set.copyOf(allowed);
        }
        if (wanted == ModRegistration.SIMPLIFY_COMPUTATION_PARALLEL_CORE_BLOCK.get()) {
            return ScriptedComputationCores.blocksOf(ScriptedComputationCores.Kind.PARALLEL);
        }
        if (wanted == ModRegistration.SIMPLIFY_COMPUTATION_COOLING_CONTROLLER_BLOCK.get()) {
            return ScriptedComputationCores.blocksOf(ScriptedComputationCores.Kind.COOLING);
        }
        // eco's own clause, twice: validateCasingOrNetworkSwitch in both its computation and crafting
        // calculators takes either network switch in a cell its table can only write as casing.
        if (wanted == NEBlocks.COMPUTATION_CASING.get()) {
            return Set.of(NEBlocks.COMPUTATION_NETWORK_SWITCH.get(),
                    NEBlocks.COMPUTATION_HIGH_ENERGY_NETWORK_SWITCH.get());
        }
        if (wanted == NEBlocks.CRAFTING_CASING.get()) {
            return Set.of(NEBlocks.CRAFTING_NETWORK_SWITCH.get(),
                    NEBlocks.CRAFTING_HIGH_ENERGY_NETWORK_SWITCH.get());
        }
        return Set.of();
    }

    /**
     * Whether {@code standing} is one of those alternates - a block only a calculator can name, so a plan
     * that wants a different block there is not evidence it does not belong to the machine.
     *
     * <p>Kept by hand next to {@link #alternatesFor}: a new pair there without a line here means the
     * card stops on the swap path while still growing fine, which is the half that carries contents.</p>
     */
    public static boolean isOffTableMember(Block standing) {
        if (ScriptedComputationCores.kindOf(standing) != null) {
            return true;
        }
        return standing == ModRegistration.SIMPLIFY_COMPUTATION_NETWORK_INTERFACE_BLOCK.get()
                || standing == ModRegistration.SIMPLIFY_STORAGE_NETWORK_INTERFACE_BLOCK.get()
                || standing == ModRegistration.SIMPLIFY_CRAFTING_NETWORK_INTERFACE_BLOCK.get()
                || standing == ModRegistration.ENERGIZED_COMPUTATION_CORE_BLOCK.get()
                || standing == ModRegistration.ENERGIZED_COMPUTATION_THREADING_CORE_BLOCK.get()
                || standing == NEBlocks.COMPUTATION_NETWORK_SWITCH.get()
                || standing == NEBlocks.COMPUTATION_HIGH_ENERGY_NETWORK_SWITCH.get()
                || standing == NEBlocks.CRAFTING_NETWORK_SWITCH.get()
                || standing == NEBlocks.CRAFTING_HIGH_ENERGY_NETWORK_SWITCH.get();
    }

    private SimplifyOffTableMembers() {
    }
}
