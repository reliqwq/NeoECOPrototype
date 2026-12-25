package cn.dancingsnow.neoecoprototype.gametest;

import cn.dancingsnow.neoecoae.blocks.entity.storage.ECODriveBlockEntity;
import cn.dancingsnow.neoecoprototype.integration.jade.provider.EcoDriveSelfGrowProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.ITooltip;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

/**
 * Drives {@link EcoDriveSelfGrowProvider}'s real server and client callbacks with synthetic Jade
 * accessors, so a GameTest can assert the stock line on eco's LD drive after an L1 → L4/L9 swap
 * without standing up a render tooltip. The proxies answer only the members the provider touches;
 * anything else returns the Java default, which is enough for the two methods under test.
 */
public final class EcoDriveSelfGrowProbe {

    private EcoDriveSelfGrowProbe() {
    }

    /** Runs the provider's server write and client read against one eco drive, returning the lines it adds. */
    public static List<Component> tooltipOf(ECODriveBlockEntity drive, CompoundTag tag) {
        BlockAccessor accessor = (BlockAccessor) Proxy.newProxyInstance(
                BlockAccessor.class.getClassLoader(),
                new Class<?>[]{BlockAccessor.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getBlockEntity" -> drive;
                    case "getServerData" -> tag;
                    default -> defaultValue(method.getReturnType());
                });
        EcoDriveSelfGrowProvider.INSTANCE.appendServerData(tag, accessor);

        List<Component> lines = new ArrayList<>();
        ITooltip tooltip = (ITooltip) Proxy.newProxyInstance(
                ITooltip.class.getClassLoader(),
                new Class<?>[]{ITooltip.class},
                (proxy, method, args) -> {
                    if (("add".equals(method.getName()) || "append".equals(method.getName()))
                            && args != null && args.length > 0 && args[0] instanceof Component line) {
                        lines.add(line);
                    }
                    return defaultValue(method.getReturnType());
                });
        EcoDriveSelfGrowProvider.INSTANCE.appendTooltip(tooltip, accessor, null);
        return lines;
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive() || type == void.class) {
            return null;
        }
        if (type == boolean.class) return false;
        if (type == long.class) return 0L;
        if (type == double.class) return 0D;
        if (type == float.class) return 0F;
        if (type == short.class) return (short) 0;
        if (type == byte.class) return (byte) 0;
        if (type == char.class) return '\0';
        return 0;
    }
}
