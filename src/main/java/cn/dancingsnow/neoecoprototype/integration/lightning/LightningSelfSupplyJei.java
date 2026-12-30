package cn.dancingsnow.neoecoprototype.integration.lightning;

import cn.dancingsnow.neoecoprototype.integration.jei.SelfGrowYield;
import cn.dancingsnow.neoecoprototype.items.LightningSelfSupplyCells;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;

import java.util.List;

/**
 * The optional AE2LT half of the JEI yield page. Its class references {@link LightningKeys}, so the
 * plugin only calls this from inside its {@code ModList.isLoaded("ae2lt")} gate; the category itself
 * never names an ae2lt type.
 */
public final class LightningSelfSupplyJei {

    private LightningSelfSupplyJei() {
    }

    public static SelfGrowYield yield() {
        return new SelfGrowYield(ModRegistration.LIGHTNING_SELF_SUPPLY_MATRIX.get(), List.of(
                new SelfGrowYield.Product(LightningKeys.highVoltage(),
                        LightningSelfSupplyCells.highVoltageBatch(), LightningSelfSupplyCells.REFILL_TICKS),
                new SelfGrowYield.Product(LightningKeys.extremeHighVoltage(),
                        LightningSelfSupplyCells.extremeHighVoltageBatch(), LightningSelfSupplyCells.REFILL_TICKS)));
    }
}
