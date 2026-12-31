package cn.dancingsnow.neoecoprototype.tooltip;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Appends the addon's own description lines to selected items, and the red "not implemented" note to
 * the Trinity parts.
 *
 * <p>Doing this through {@link ItemTooltipEvent} instead of overriding
 * {@code appendHoverText} keeps every description in one place and avoids
 * subclassing items that are already created through shared registration
 * helpers. The text itself lives in the language files, so only the key is
 * referenced here.
 */
@EventBusSubscriber(modid = NeoECOPrototype.MOD_ID)
public final class SimplifyTooltipHandler {

    private static final String PIGMEE_CELL_KEY = "item.neoecoprototype.pigmee_storage_cell.desc";
    private static final String PIGMEE_PORTABLE_KEY =
            "item.neoecoprototype.pigmee_portable_storage_cell.desc";
    private static final String PIGMEE_HOUSING_KEY =
            "item.neoecoprototype.pigmee_storage_matrix_housing.desc";
    private static final String CONCRETE_CELL_KEY =
            "item.neoecoprototype.simplify_concrete_storage_cell.desc";
    private static final String ALL_ITEMS_CELL_KEY =
            "item.neoecoprototype.all_items_creative_cell.desc";
    private static final String PATTERN_GENERATOR_KEY =
            "item.neoecoprototype.pattern_generator.desc";
    private static final String L4_COMPONENT_KEY =
            "item.neoecoprototype.simplify_storage_component_4m.desc";
    /** The 3-type small bulk matrix is upgraded to 10 types with a crafting-table recipe. */
    private static final String SMALL_BULK_CELL_KEY =
            "item.neoecoprototype.simplify_small_bulk_storage_cell.desc";
    /** The expansion card has no screen, so its rules have to be readable on the item itself. */
    private static final String EXPANSION_CARD_KEY =
            "item.neoecoprototype.simplify_structure_expansion_card.desc";
    /** Same reason: the bag is the only place a refund goes when the inventory is already full. */
    private static final String BACKUP_DRIVE_KEY = "item.neoecoprototype.backup_drive.desc";
    /** The rung drives carry no description; the creative disk keeps one purple line and nothing else. */
    private static final String MIGRATION_DRIVE_CREATIVE_KEY =
            "item.neoecoprototype.migration_drive_creative.desc";
    /** The CPU plushie is not in the guide, so its numbers have to live on the item itself. */
    private static final String YANG120_CPU_KEY = "item.neoecoprototype.fumo_doll_yang120_cpu.desc";
    /** The plain block also states its thread count on the item, in the same blue as the plushie. */
    private static final String CRAFTING_UNIT_KEY = "item.neoecoprototype.simplify_crafting_unit.desc";
    /** L1's fixed 4x parallelism is a property of the machine, unlike EC9's configurable batch cap. */
    private static final String L1_ASSEMBLER_KEY =
            "item.neoecoprototype.simplify_stonecutting_assembler.desc";
    private static final String EC9_ASSEMBLER_KEY =
            "item.neoecoprototype.ec9_processor_assembler.desc";
    /** The pigmee assembler states its wasteful deal on the item: two runs in, one product out. */
    private static final String PIGMEE_ASSEMBLER_KEY =
            "item.neoecoprototype.pigmee_processor_assembler.desc";
    /** Plain subsystem interfaces open no screen; they are one of the ingredients of the communication interface. */
    private static final String STORAGE_INTERFACE_KEY = "item.neoecoprototype.simplify_storage_interface.desc";
    private static final String COMPUTATION_INTERFACE_KEY =
            "item.neoecoprototype.simplify_computation_interface.desc";
    private static final String CRAFTING_INTERFACE_KEY =
            "item.neoecoprototype.simplify_crafting_interface.desc";
    /** Trinity is implemented but withheld from players; every one of its parts says so in red. */
    private static final String NOT_IMPLEMENTED_KEY = "item.neoecoprototype.not_implemented";

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        String key = descriptionKey(stack);
        if (MIGRATION_DRIVE_CREATIVE_KEY.equals(key)) {
            // Same purple the disk's name wears, so the line reads as part of the item rather than a note.
            event.getToolTip().add(Component.translatable(key)
                    .withStyle(style -> style.withColor(ModRegistration.NAME_THEME_TIER_L9)));
        } else if (YANG120_CPU_KEY.equals(key)) {
            // Blue like the plushie's own name, so the numbers read as part of the CPU rather than a note.
            event.getToolTip().add(Component.translatable(key).withStyle(ChatFormatting.BLUE));
        } else if (CRAFTING_UNIT_KEY.equals(key)) {
            // Same blue for the plain block's thread count, so both CPU blocks read the same way.
            event.getToolTip().add(Component.translatable(key).withStyle(ChatFormatting.BLUE));
        } else if (EXPANSION_CARD_KEY.equals(key)) {
            // § codes in a language file are not parsed in 1.21 - translatable routes through
            // FormattedText.of(String), which keeps them as glyphs. Colour by line shape instead:
            // a [Group] header in yellow, the body in grey. Keeps the card readable as short rows.
            for (String line : TooltipLines.split(Component.translatable(key).getString())) {
                ChatFormatting colour = line.startsWith("[") ? ChatFormatting.YELLOW : ChatFormatting.GRAY;
                event.getToolTip().add(Component.literal(line).withStyle(colour));
            }
        } else if (PIGMEE_CELL_KEY.equals(key)) {
            // The first line says the matrix fits an ME Drive, then a blank line and the signature;
            // pink just the pigmee's name inside the otherwise grey description.
            for (String line : TooltipLines.split(Component.translatable(key).getString())) {
                event.getToolTip().add(PigmeePink.tint(line, ChatFormatting.GRAY));
            }
        } else if (key != null) {
            // One component per line: the renderer draws a newline inside a component as a glyph box
            // instead of breaking the row. getString() resolves through the client language, which is
            // the only one there is here - ItemTooltipEvent never fires on a dedicated server.
            for (String line : TooltipLines.split(Component.translatable(key).getString())) {
                event.getToolTip().add(Component.literal(line).withStyle(ChatFormatting.GRAY));
            }
        }
        if (isNotImplemented(stack)) {
            event.getToolTip().add(Component.translatable(NOT_IMPLEMENTED_KEY).withStyle(ChatFormatting.RED));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onItemTooltipFont(ItemTooltipEvent event) {
        // Issue #24: this pass once ran on every tooltip in the game, flipping vanilla and other mods'
        // items to the Unicode font. The typography exists for our own items, so anything whose
        // registry id does not live in our namespace passes through untouched.
        var stack = event.getItemStack();
        if (!net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getKey(stack.getItem()).getNamespace().equals(NeoECOPrototype.MOD_ID)) {
            return;
        }
        var tooltip = event.getToolTip();
        // Line 0 is the item's own label: the default font reads better there, and the user asked to
        // keep it (2026-12-31). The unification exists for our grey description lines below it.
        for (int i = 1; i < tooltip.size(); i++) {
            tooltip.set(i, TooltipFontStyle.normalize(tooltip.get(i)));
        }
    }

    /**
     * Trinity controller and its three modules work, but are unreleased; see the JEI gate. The music family
     * is withheld the same way while its Data Energistics half is unfinished. The wireless family came out
     * of withholding on 2026-11-16, when its three crafts were decided: tab entry, recipes and no red line.
     * Public because a guard asks it on a stack rather than trusting that the withheld list was edited in
     * every place that matters.
     */
    public static boolean isNotImplemented(ItemStack stack) {
        return stack.is(ModRegistration.SIMPLIFY_TRINITY_CONTROLLER_ITEM.get())
                || stack.is(ModRegistration.SIMPLIFY_TRINITY_STORAGE_MODULE_ITEM.get())
                || stack.is(ModRegistration.SIMPLIFY_TRINITY_COMPUTATION_MODULE_ITEM.get())
                || stack.is(ModRegistration.SIMPLIFY_TRINITY_CRAFTING_MODULE_ITEM.get())
                // The music chain works, but the data type it feeds is not finished; a /give'd machine must
                // not read like something the player can go and build.
                || stack.is(ModRegistration.MUSIC_JUKEBOX_ITEM.get())
                || stack.is(ModRegistration.MUSIC_RECORDER_ITEM.get())
                || stack.is(ModRegistration.MUSIC_DATA_DISC_ITEM.get());
    }

    /** @return the language key of the extra line, or null when the item has none. */
    private static String descriptionKey(ItemStack stack) {
        if (stack.is(ModRegistration.PIGMEE_STORAGE_CELL.get())) {
            return PIGMEE_CELL_KEY;
        }
        if (stack.is(ModRegistration.PIGMEE_STORAGE_MATRIX_HOUSING.get())) {
            return PIGMEE_HOUSING_KEY;
        }
        // The crossover family registers only with pigmeecraft loaded; its suppliers answer null then.
        if (ModRegistration.pigmeeCompatLoaded() && stack.is(ModRegistration.PIGMEE_PORTABLE_STORAGE_CELL.get())) {
            return PIGMEE_PORTABLE_KEY;
        }
        if (stack.is(ModRegistration.SIMPLIFY_CONCRETE_STORAGE_CELL.get())) {
            return CONCRETE_CELL_KEY;
        }
        if (stack.is(ModRegistration.ALL_ITEMS_CREATIVE_CELL.get())) {
            return ALL_ITEMS_CELL_KEY;
        }
        if (stack.is(ModRegistration.PATTERN_GENERATOR.get())) {
            return PATTERN_GENERATOR_KEY;
        }
        var smallBulkCell = ModRegistration.SIMPLIFY_SMALL_BULK_CELL;
        if (smallBulkCell != null && stack.is(smallBulkCell.get())) {
            return SMALL_BULK_CELL_KEY;
        }
        // "ECO - L4 存储组件" / "ECO - L4 Storage Component".
        if (stack.is(ModRegistration.SIMPLIFY_STORAGE_COMPONENT_4M.get())) {
            return L4_COMPONENT_KEY;
        }
        if (stack.is(ModRegistration.SIMPLIFY_STRUCTURE_EXPANSION_CARD.get())) {
            return EXPANSION_CARD_KEY;
        }
        // The bag says its rules here and its contents in the item's own appendHoverText.
        if (stack.is(ModRegistration.BACKUP_DRIVE.get())) {
            return BACKUP_DRIVE_KEY;
        }
        if (stack.getItem() instanceof cn.dancingsnow.neoecoprototype.items.SimplifyMigrationDriveItem drive
                && drive.rung() == cn.dancingsnow.neoecoprototype.items.SimplifyMigrationDriveItem.Rung
                .STRAIGHT_TO_NINE) {
            return MIGRATION_DRIVE_CREATIVE_KEY;
        }
        if (stack.is(ModRegistration.FUMO_DOLL_YANG120_CPU_ITEM.get())) {
            return YANG120_CPU_KEY;
        }
        if (stack.is(ModRegistration.CRAFTING_UNIT_ITEM.get())) {
            return CRAFTING_UNIT_KEY;
        }
        if (stack.is(ModRegistration.SIMPLIFY_STONECUTTING_ASSEMBLER_ITEM.get())) {
            return L1_ASSEMBLER_KEY;
        }
        if (stack.is(ModRegistration.EC9_ASSEMBLER_ITEM.get())) {
            return EC9_ASSEMBLER_KEY;
        }
        if (ModRegistration.pigmeeCompatLoaded() && stack.is(ModRegistration.PIGMEE_ASSEMBLER_ITEM.get())) {
            return PIGMEE_ASSEMBLER_KEY;
        }
        if (stack.is(ModRegistration.SIMPLIFY_STORAGE_INTERFACE_ITEM.get())) {
            return STORAGE_INTERFACE_KEY;
        }
        if (stack.is(ModRegistration.SIMPLIFY_COMPUTATION_INTERFACE_ITEM.get())) {
            return COMPUTATION_INTERFACE_KEY;
        }
        if (stack.is(ModRegistration.SIMPLIFY_CRAFTING_INTERFACE_ITEM.get())) {
            return CRAFTING_INTERFACE_KEY;
        }
        return null;
    }

    private SimplifyTooltipHandler() {
    }
}
