package cn.dancingsnow.neoecoprototype.mixin;

import cn.dancingsnow.neoecoae.api.storage.IBasicECOCellItem;
import cn.dancingsnow.neoecoae.grid.storage.cell.ECOStorageCell;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.item.ItemStack;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.util.ConfigInventory;

/**
 * Version lock: NeoForge 21.1.251, eco 21.3.3-0920014d. In that jar {@code ECOStorageCell}'s
 * {@code getCellType()}, {@code getUpgradesInventory()} and {@code getConfigInventory()} each cast
 * {@code cellStack.getItem()} to the concrete {@code ECOStorageCellItem} class, even though the
 * constructor only demands {@code IBasicECOCellItem}. Our pigmee portable matrix enters that engine
 * through {@code PigmeePortableCellEcoInterfaceMixin} (which puts {@code IBasicECOCellItem} on AE2's
 * {@code PortableCellItem}) but not the concrete class, so all three casts would throw
 * {@code ClassCastException} the moment a drive mounted the matrix.
 *
 * <p>Each injection answers from the interface instead, and falls back to eco's original body for
 * every real eco cell. Remove this mixin when eco reads those three through the interface, or when
 * it stops casting to the concrete item class (verifiable with {@code javap -c -p}).
 */
@Mixin(value = ECOStorageCell.class, remap = false)
public abstract class PigmeeStorageCellEcoBridgeMixin {

    @Shadow(remap = false)
    @Final
    protected ItemStack cellStack;

    @Inject(method = "getCellType", at = @At("HEAD"), cancellable = true, remap = false)
    private void neoecoprototype$cellTypeViaInterface(CallbackInfoReturnable<cn.dancingsnow.neoecoae.api.storage.ECOCellType> cir) {
        if (this.cellStack.getItem() instanceof IBasicECOCellItem item) {
            cir.setReturnValue(item.getCellType());
        }
    }

    @Inject(method = "getUpgradesInventory", at = @At("HEAD"), cancellable = true, remap = false)
    private void neoecoprototype$upgradesViaInterface(CallbackInfoReturnable<IUpgradeInventory> cir) {
        if (this.cellStack.getItem() instanceof IBasicECOCellItem item) {
            cir.setReturnValue(item.getUpgrades(this.cellStack));
        }
    }

    @Inject(method = "getConfigInventory", at = @At("HEAD"), cancellable = true, remap = false)
    private void neoecoprototype$configViaInterface(CallbackInfoReturnable<ConfigInventory> cir) {
        if (this.cellStack.getItem() instanceof IBasicECOCellItem item) {
            cir.setReturnValue(item.getConfigInventory(this.cellStack));
        }
    }
}
