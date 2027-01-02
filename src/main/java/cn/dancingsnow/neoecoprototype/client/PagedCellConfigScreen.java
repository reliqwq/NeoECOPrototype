package cn.dancingsnow.neoecoprototype.client;

import appeng.api.config.ActionItems;
import appeng.api.config.CopyMode;
import appeng.api.config.FuzzyMode;
import appeng.api.config.Settings;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.Icon;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.ActionButton;
import appeng.client.gui.widgets.IconButton;
import appeng.client.gui.widgets.SettingToggleButton;
import appeng.client.gui.widgets.ToggleButton;
import appeng.client.gui.widgets.UpgradesPanel;
import appeng.api.inventories.InternalInventory;
import appeng.core.definitions.AEItems;
import appeng.core.localization.GuiText;
import appeng.menu.slot.DisabledSlot;
import appeng.menu.SlotSemantics;
import cn.dancingsnow.neoecoae.integration.jei.JeiBookmarkAccess;
import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.api.WidgetAtlas;
import cn.dancingsnow.neoecoprototype.menu.PagedCellConfigMenu;
import cn.dancingsnow.neoecoprototype.network.ImportJeiBookmarksPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.Reader;
import java.util.List;

/**
 * The paged cell configuration screen, built to AE2's own cell workbench conventions: every control
 * rides the leftmost vertical toolbar (help icon comes from the base screen, then page prev/next,
 * partition, clear, and the fuzzy toggle that only appears once a fuzzy card is installed in the
 * cell's upgrade slots), the mounted cell sits read-only where AE2's cell slot would be, and the
 * 63-slot editing grid plus player inventory fill the rest. Page and mark count live in the dynamic
 * dialog title.
 */
public class PagedCellConfigScreen extends AEBaseScreen<PagedCellConfigMenu> {
    private static final ResourceLocation STYLE = NeoECOPrototype.id("screens/paged_cell_config.json");

    /**
     * Parsed once and shared, same rationale as {@code ProcessorAssemblerScreen.CACHED_STYLES}: the
     * style is immutable data, and {@link NeoECOPrototypeClient} drops this on resource reloads so a
     * resource pack can still override it.
     */
    private static ScreenStyle cachedStyle;

    private final SettingToggleButton<FuzzyMode> fuzzyModeBtn;
    private final ToggleButton copyModeBtn;

    public PagedCellConfigScreen(PagedCellConfigMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, sharedStyle());

        if (menu.isClientSide() && menu.getCellSlot() == null) {
            // Display-only view of the mounted cell where AE2's workbench has its cell slot. The cell
            // stays in its drive during editing, so this is information, not an interaction point.
            // Hosts with an editable cell slot (the energized cell workbench) already bound a real
            // slot under the same semantic in the menu, so no preview is added there.
            menu.addClientSideSlot(new DisabledSlot(
                    new CellPreviewInventory(menu).toContainer(), 0), SlotSemantics.STORAGE_CELL);
        }

        // Same construction shape as AE2's CellWorkbenchScreen: build the buttons in the constructor
        // and stack them into the left toolbar. The two ActionButtons reuse AE2's own icons and
        // tooltip translations - COG is its partition action, CLOSE its clear action.
        addToLeftToolbar(new IconButton(btn -> menu.sendPrevPage()) {
            @Override
            public Icon getIcon() {
                return Icon.ARROW_LEFT;
            }

            @Override
            public List<Component> getTooltipMessage() {
                return List.of(Component.translatable(
                        "gui.neoecoprototype.paged_cell_config.prev_page"));
            }
        });
        addToLeftToolbar(new IconButton(btn -> menu.sendNextPage()) {
            @Override
            public Icon getIcon() {
                return Icon.ARROW_RIGHT;
            }

            @Override
            public List<Component> getTooltipMessage() {
                return List.of(Component.translatable(
                        "gui.neoecoprototype.paged_cell_config.next_page"));
            }
        });
        addToLeftToolbar(new ActionButton(ActionItems.COG, item -> menu.sendPartition()));
        addToLeftToolbar(new ActionButton(ActionItems.CLOSE, item -> menu.sendClear()));
        this.copyModeBtn = new ToggleButton(Icon.COPY_MODE_ON, Icon.COPY_MODE_OFF,
                GuiText.CopyMode.text(), GuiText.CopyModeDesc.text(),
                backwards -> menu.sendNextCopyMode());
        addToLeftToolbar(copyModeBtn);
        fuzzyModeBtn = new SettingToggleButton<>(Settings.FUZZY_MODE, menu.getFuzzyMode(),
                this::toggleFuzzyMode);
        addToLeftToolbar(fuzzyModeBtn);
        if (JeiBookmarkAccess.isAvailable()) {
            // eco's star button: pull the JEI bookmark list into the cell's partition marks. The
            // implementation is eco's own reusable access class; the icon is their widget texture so
            // the button reads as the same control it is on their workbench.
            addToLeftToolbar(new ImportBookmarksButton(menu));
        }

        // The cell's upgrade card strip below its preview slot, laid out by AE2's own panel; the
        // supplier gives it AE2's "Compatible Upgrades" hover listing, the way UpgradeableScreen feeds
        // its own upgrade strips.
        widgets.add("upgrades", new UpgradesPanel(menu.getSlots(SlotSemantics.UPGRADE), () -> {
            List<Component> lines = new java.util.ArrayList<>();
            lines.add(GuiText.CompatibleUpgrades.text());
            var stack = menu.getCellStack();
            if (stack != null && !stack.isEmpty()) {
                lines.addAll(appeng.api.upgrades.Upgrades.getTooltipLinesForMachine(stack.getItem()));
            }
            return lines;
        }));
    }

    /** AE2's own fuzzy ladder, cycled by the base widget's backwards flag. */
    private void toggleFuzzyMode(SettingToggleButton<FuzzyMode> btn, boolean backwards) {
        menu.sendSetFuzzyMode(btn.getNextValue(backwards));
    }

    @Override
    protected void updateBeforeRender() {
        super.updateBeforeRender();
        // The background has no spare band for a status line, so the page position rides in the title.
        setTextContent("dialog_title", Component.translatable(
                "gui.neoecoprototype.paged_cell_config.title",
                menu.getCurrentPage() + 1, menu.getPageCount()));

        // AE2's workbench shows the fuzzy toggle only while the cell carries a fuzzy card; mirror it.
        fuzzyModeBtn.set(menu.getFuzzyMode());
        fuzzyModeBtn.setVisibility(hasFuzzyCard());

        // AE2's copy mode tracks which icon the toggle shows; the enum rides the GuiSync channel.
        copyModeBtn.setState(menu.getCopyMode() == CopyMode.CLEAR_ON_REMOVE);
    }

    private boolean hasFuzzyCard() {
        IUpgradeInventory upgrades = menu.getUpgrades();
        return upgrades != null && upgrades.isInstalled(AEItems.FUZZY_CARD);
    }

    private static ScreenStyle sharedStyle() {
        if (cachedStyle == null) {
            try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(STYLE)) {
                ScreenStyle loaded = ScreenStyle.GSON.fromJson(reader, ScreenStyle.class);
                loaded.validate();
                cachedStyle = loaded;
            } catch (Exception e) {
                throw new IllegalStateException("Could not load paged cell config style " + STYLE, e);
            }
        }
        return cachedStyle;
    }

    static void forgetStyle() {
        cachedStyle = null;
    }

    /**
     * The star control: sends the client's JEI bookmarks to the server for import into the cell's
     * partition marks. A copy of eco's {@code JeiBookmarkButton}, down to the 16x16 button frame, the
     * {@code ECOIcon} toolbar backgrounds and the z=200 icon layer (below-z blits end up behind the
     * toolbar strip's background sprite), with the icon texture copied into our own assets.
     */
    private static final class ImportBookmarksButton extends Button {
        private ImportBookmarksButton(PagedCellConfigMenu menu) {
            super(0, 0, 16, 16, Component.translatable("gui.neoecoprototype.import_jei_bookmarks"),
                    btn -> sendBookmarks(menu), Button.DEFAULT_NARRATION);
            setTooltip(Tooltip.create(Component.translatable(
                    "gui.neoecoprototype.import_jei_bookmarks.tooltip")));
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int pressed = isHovered() ? 1 : 0;
            cn.dancingsnow.neoecoae.gui.theme.ECOIcon background = isHovered()
                    ? cn.dancingsnow.neoecoae.gui.theme.ECOIcon.TOOLBAR_BUTTON_BACKGROUND_HOVER
                    : isFocused()
                            ? cn.dancingsnow.neoecoae.gui.theme.ECOIcon.TOOLBAR_BUTTON_BACKGROUND_FOCUS
                            : cn.dancingsnow.neoecoae.gui.theme.ECOIcon.TOOLBAR_BUTTON_BACKGROUND;
            background.blit(graphics, getX() - 1, getY() + pressed, 100);
            var star = WidgetAtlas.JEI_STAR;
            graphics.blit(WidgetAtlas.TEXTURE, getX(), getY() + 2 + pressed, 200,
                    star.u(), star.v(), star.width(), star.height(),
                    WidgetAtlas.SIZE, WidgetAtlas.SIZE);
        }

        private static void sendBookmarks(PagedCellConfigMenu menu) {
            var keys = JeiBookmarkAccess.bookmarkedKeys();
            if (keys.isEmpty()) {
                return;
            }
            PacketDistributor.sendToServer(new ImportJeiBookmarksPayload(menu.containerId, keys));
        }
    }

    /** One read-only slot showing the drive's mounted cell, for the top-right display slot. */
    private static final class CellPreviewInventory implements InternalInventory {
        private final PagedCellConfigMenu menu;

        private CellPreviewInventory(PagedCellConfigMenu menu) {
            this.menu = menu;
        }

        @Override
        public int size() {
            return 1;
        }

        @Override
        public net.minecraft.world.item.ItemStack getStackInSlot(int slot) {
            var stack = menu.getCellStack();
            return stack == null ? net.minecraft.world.item.ItemStack.EMPTY : stack;
        }

        @Override
        public void setItemDirect(int slot, net.minecraft.world.item.ItemStack stack) {
            // display only
        }
    }
}
