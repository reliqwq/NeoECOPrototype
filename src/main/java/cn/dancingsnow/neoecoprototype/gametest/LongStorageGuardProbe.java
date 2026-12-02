package cn.dancingsnow.neoecoprototype.gametest;

import appeng.api.stacks.AEItemKey;
import cn.dancingsnow.neoecoprototype.items.LongStorageCellItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The long-storage matrix the GameTest reservoir guard uses, built at registry time because an
 * {@link Item} cannot be constructed after the registry freezes. Registered under the same sentinel
 * namespace as {@link SupplyCellGuardProbe} so no startup sweep by our own namespace ever sees it.
 * Reached only from {@code NeoECOPrototype}'s constructor behind the gametest gate.
 */
public final class LongStorageGuardProbe {

    public static final ResourceLocation CELL_ID =
            ResourceLocation.fromNamespaceAndPath(SupplyCellGuardProbe.NAMESPACE, "bound_long_cell");

    private static boolean initialised;
    private static volatile LongStorageCellItem cell;

    private LongStorageGuardProbe() {
    }

    public static void init(IEventBus modBus) {
        if (initialised) {
            return;
        }
        initialised = true;
        var items = DeferredRegister.create(Registries.ITEM, SupplyCellGuardProbe.NAMESPACE);
        items.register(CELL_ID.getPath(), LongStorageGuardProbe::build);
        items.register(modBus);
    }

    private static LongStorageCellItem build() {
        cell = new LongStorageCellItem(new Item.Properties(),
                () -> AEItemKey.of(Items.DIAMOND), null);
        return cell;
    }

    public static LongStorageCellItem cell() {
        return cell;
    }
}
