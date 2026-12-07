package cn.dancingsnow.neoecoprototype.integration.lightning;

import appeng.api.stacks.AEKey;
import com.moakiee.ae2lt.me.key.LightningKey;

import java.util.List;

/** The optional AE2LT half of the lightning matrix. Only loaded when ae2lt is present. */
public final class LightningKeys {
    private LightningKeys() {
    }

    public static List<AEKey> keys() {
        return List.of(highVoltage(), extremeHighVoltage());
    }

    public static AEKey highVoltage() {
        return LightningKey.HIGH_VOLTAGE;
    }

    public static AEKey extremeHighVoltage() {
        return LightningKey.EXTREME_HIGH_VOLTAGE;
    }
}
