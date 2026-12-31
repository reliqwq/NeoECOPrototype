package cn.dancingsnow.neoecoprototype.mixin;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.items.tools.powered.PortableCellItem;
import cn.dancingsnow.neoecoae.api.IECOTier;
import cn.dancingsnow.neoecoae.api.storage.ECOCellType;
import cn.dancingsnow.neoecoae.api.storage.IBasicECOCellItem;
import cn.dancingsnow.neoecoprototype.api.SimplifyTier;
import cn.dancingsnow.neoecoprototype.items.SimplifyStorageCellItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Version lock: NeoForge 21.1.251, AE2 19.2.17, eco 21.3.3-0920014d. In those jars
 * {@code ECOStorageCell.<init>(ItemStack, ISaveProvider)} hard-rejects any stack whose item is not an
 * {@code IBasicECOCellItem} ("itemStack must be an ECOStorageCellItem", the else branch throws
 * {@code IllegalArgumentException}), and {@code PortableCellItem} cannot implement that interface in
 * Java because its own {@code getTier()} returns {@code StorageTier} while eco's returns
 * {@code IECOTier}. At the bytecode level two methods may share a name and parameters and differ only
 * in return type, so this mixin applies the interface to {@code PortableCellItem} and adds the second
 * {@code getTier} descriptor next to AE2's own; {@code getKeyType()} already matches eco's signature
 * and is supplied by AE2 itself.
 *
 * <p>The figures are the 1K item ladder (1024 bytes, 63 types, 8 per type) because the only consumer
 * is our {@code PigmeePortableEcoCellHandler}, whose {@code isCell} accepts just the pigmee portable
 * matrix; AE2's own portable cells gain the interface but no handler ever hands them to
 * {@code ECOStorageCell}, and eco's own handler still filters on its concrete
 * {@code ECOStorageCellItem} class. Remove this mixin when eco relaxes that constructor or ships an
 * adapter for foreign cell items, or when {@code IBasicECOCellItem}'s abstract methods change
 * (verifiable with {@code javap -c -p}).
 */
@Mixin(PortableCellItem.class)
public abstract class PigmeePortableCellEcoInterfaceMixin implements IBasicECOCellItem {

    @Unique
    @Override
    public long getBytes() {
        return 1024L;
    }

    @Unique
    @Override
    public int getBytesPerType() {
        return 8;
    }

    @Unique
    @Override
    public int getTotalTypes() {
        return 63;
    }

    @Unique
    @Override
    public IECOTier getTier() {
        return SimplifyTier.L1;
    }

    @Unique
    @Override
    public ECOCellType getCellType() {
        return SimplifyStorageCellItem.getItemCellType();
    }

    /** Both this interface and AE2's IBasicCellItem carry this default; one body settles the clash. */
    @Unique
    @Override
    public boolean isBlackListed(ItemStack stack, AEKey key) {
        return false;
    }

    /** AE2's own no-arg {@code getKeyType()} already satisfies eco's signature; kept for the record. */
    @Unique
    @Override
    public AEKeyType getKeyType() {
        return AEKeyType.items();
    }
}
