package cn.dancingsnow.neoecoprototype.items;

import appeng.api.stacks.AEKey;
import appeng.api.storage.cells.ISaveProvider;
import cn.dancingsnow.neoecoae.api.IECOTier;
import cn.dancingsnow.neoecoae.api.storage.ECOCellType;
import cn.dancingsnow.neoecoae.grid.storage.cell.ECOInfiniteResourceCell;
import cn.dancingsnow.neoecoae.items.ECOInfiniteResourceCellItem;
import cn.dancingsnow.neoecoprototype.integration.lightning.LightningKeys;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Supplier;

/** Built-in supply matrix for AE2LT's two lightning keys, refilled every 30 seconds. */
public final class LightningSelfSupplyCellItem extends ECOInfiniteResourceCellItem {

    public LightningSelfSupplyCellItem(Item.Properties properties, IECOTier tier,
                                       Supplier<ECOCellType> cellType) {
        super(properties, tier, cellType, LightningKeys.keys(), "tooltip.neoecoae.infinite_resource");
    }

    @Override
    protected ECOInfiniteResourceCell createCellInventory(ItemStack stack, ISaveProvider container) {
        return new LightningSelfSupplyCell(stack, container);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines,
                                TooltipFlag tooltipFlag) {
        lines.add(Component.translatable("tooltip.neoecoprototype.lightning_matrix.contents",
                contents(suppliedKeys())).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.neoecoprototype.lightning_matrix.rate",
                LightningSelfSupplyCells.highVoltageBatch(),
                LightningSelfSupplyCells.extremeHighVoltageBatch(),
                LightningSelfSupplyCells.REFILL_TICKS / 20).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.neoecoprototype.lightning_matrix.sink")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    private static Component contents(List<AEKey> keys) {
        MutableComponent out = Component.empty();
        for (int i = 0; i < keys.size(); i++) {
            if (i > 0) {
                out.append(Component.literal(" / "));
            }
            out.append(keys.get(i).getDisplayName());
        }
        return out;
    }
}
