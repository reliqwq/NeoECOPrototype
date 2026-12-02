package cn.dancingsnow.neoecoprototype.gametest;

import cn.dancingsnow.neoecoae.blocks.entity.NEBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.storage.ECOStorageSystemBlockEntity;
import cn.dancingsnow.neoecoae.multiblock.calculator.NEStorageClusterCalculator;
import java.lang.reflect.Field;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public final class MigrationNeighborProbe {
    private static int recalculations;

    private MigrationNeighborProbe() {
    }

    public static Object install(ECOStorageSystemBlockEntity host) throws ReflectiveOperationException {
        Field field = NEBlockEntity.class.getDeclaredField("calculator");
        field.setAccessible(true);
        Object original = field.get(host);
        recalculations = 0;
        field.set(host, new CountingCalculator(host));
        return original;
    }

    public static int recalculations() {
        return recalculations;
    }

    public static void restore(ECOStorageSystemBlockEntity host, Object original)
            throws ReflectiveOperationException {
        Field field = NEBlockEntity.class.getDeclaredField("calculator");
        field.setAccessible(true);
        field.set(host, original);
    }

    private static final class CountingCalculator extends NEStorageClusterCalculator {
        private CountingCalculator(ECOStorageSystemBlockEntity host) {
            super(host);
        }

        @Override
        public void updateMultiblockAfterNeighborUpdate(ServerLevel level, BlockPos pos, BlockPos from) {
            recalculations++;
        }
    }
}
