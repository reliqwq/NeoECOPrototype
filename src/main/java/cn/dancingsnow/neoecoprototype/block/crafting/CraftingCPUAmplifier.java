package cn.dancingsnow.neoecoprototype.block.crafting;

/**
 * Tuning for the virtual co-processors the yang咪 plushie contributes on top of AE2's own count.
 *
 * <p>Kept here rather than in the mixin because Mixin forbids non-private static fields in a mixin class.
 * This is a compile-time constant, so both the mixin and the tests inline it with no runtime coupling.</p>
 */
public final class CraftingCPUAmplifier {
    /**
     * Virtual threads added for the yang咪 plushie. Its type reports twelve to AE2, so twelve plus these
     * one hundred and eight make the one hundred and twenty co-processors it is meant to expose. Keeping
     * the declared number at twelve is what lets it pass the sixteen-per-block gate at formation.
     */
    public static final int VIRTUAL_THREADS_PER_YANG_DOLL = 108;

    private CraftingCPUAmplifier() {
    }
}
