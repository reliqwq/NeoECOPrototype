package cn.dancingsnow.neoecoprototype.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.Icon;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.style.Text;
import appeng.client.gui.style.TextAlignment;
import appeng.client.gui.style.Position;
import appeng.client.gui.widgets.IconButton;
import appeng.core.localization.ButtonToolTips;
import appeng.menu.SlotSemantics;
import cn.dancingsnow.neoecoae.grid.storage.cell.ECOStorageCellSettings;
import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.api.WidgetAtlas;
import cn.dancingsnow.neoecoprototype.menu.EnergizedMEChestMenu;
import guideme.GuidesCommon;
import guideme.PageAnchor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.List;

public class EnergizedMEChestScreen extends AEBaseScreen<EnergizedMEChestMenu> {
    private static final ScreenStyle STYLE = loadStyle();
    private static final ResourceLocation GUIDE_ID = ResourceLocation.fromNamespaceAndPath("ae2", "guide");
    private static final ResourceLocation GUIDE_PAGE =
            NeoECOPrototype.id("neoecoprototype_intro/storage_system.md");
    private final Slot cellSlot;
    private final ToolbarButton guideButton;
    private final ToolbarButton cellWorkbenchButton;

    public EnergizedMEChestScreen(EnergizedMEChestMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, STYLE);
        widgets.addOpenPriorityButton();
        cellSlot = menu.getSlots(SlotSemantics.STORAGE_CELL).get(0);
        guideButton = new ToolbarButton(Icon.HELP, WidgetAtlas.BUTTON_FRAME_FIRST, 3,
                WidgetAtlas.CHEST_HELP_NORMAL, WidgetAtlas.CHEST_HELP_HOVER,
                pressed -> GuidesCommon.openGuide(getPlayer(), GUIDE_ID, PageAnchor.page(GUIDE_PAGE)),
                List.of(ButtonToolTips.OpenGuide.text(), ButtonToolTips.OpenGuideDetail.text()));
        cellWorkbenchButton = new ToolbarButton(Icon.COG, WidgetAtlas.BUTTON_FRAME_LAST, 1,
                WidgetAtlas.CHEST_GEAR_NORMAL, WidgetAtlas.CHEST_GEAR_HOVER,
                pressed -> menu.sendCellWorkbenchRequest(),
                List.of(Component.translatable("gui.neoecoprototype.energized_me_chest.configure")));
    }

    @Override
    protected boolean shouldAddToolbar() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        // Frame coordinates: the 18x20 button cell sits at x+3, y+3 in FIRST and x+3, y+1 in LAST,
        // so the two frames share their 1px divider row. The frames align with the panel's top edge
        // and right up to its left border; button art lands at leftPos-16, topPos+3 / topPos+24.
        guideButton.setPosition(leftPos - 19, topPos);
        cellWorkbenchButton.setPosition(leftPos - 19, topPos + 23);
        addRenderableWidget(guideButton);
        addRenderableWidget(cellWorkbenchButton);
    }

    @Override
    protected PageAnchor getHelpTopic() {
        return null;
    }

    private static ScreenStyle loadStyle() {
        try (InputStream input = EnergizedMEChestScreen.class.getResourceAsStream(
                "/assets/neoecoprototype/screens/energized_me_chest.json")) {
            ScreenStyle style = ScreenStyle.GSON.fromJson(
                    new InputStreamReader(input, StandardCharsets.UTF_8), ScreenStyle.class);
            style.validate();
            Text dialogTitle = style.getText().computeIfAbsent("dialog_title", ignored -> new Text());
            Position titlePosition = new Position();
            titlePosition.setLeft(14);
            titlePosition.setTop(6);
            dialogTitle.setPosition(titlePosition);
            dialogTitle.setAlign(TextAlignment.LEFT);
            return style;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load the Energized ME Chest screen style", e);
        }
    }

    @Override
    protected void updateBeforeRender() {
        super.updateBeforeRender();
        if (!title.getString().isEmpty()) {
            setTextContent("dialog_title", title);
        }
        cellWorkbenchButton.setVisibility(true);
        cellWorkbenchButton.active = ECOStorageCellSettings.canConfigure(cellSlot.getItem());
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 1 && !hasShiftDown() && cellSlot.hasItem()
                && ECOStorageCellSettings.canConfigure(cellSlot.getItem())
                && isHovering(cellSlot, mouseX, mouseY)) {
            menu.sendCellWorkbenchRequest();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private final class ToolbarButton extends IconButton {
        private static final int BUTTON_INSET_X = 3;

        private final Icon icon;
        private final WidgetAtlas frame;
        private final int buttonInsetY;
        private final WidgetAtlas normal;
        private final WidgetAtlas hover;
        private final List<Component> tooltipLines;

        private ToolbarButton(Icon icon, WidgetAtlas frame, int buttonInsetY,
                WidgetAtlas normal, WidgetAtlas hover, Button.OnPress onPress,
                List<Component> tooltipLines) {
            super(onPress);
            this.icon = icon;
            this.frame = frame;
            this.buttonInsetY = buttonInsetY;
            this.normal = normal;
            this.hover = hover;
            this.tooltipLines = tooltipLines;
            setWidth(frame.width());
            setHeight(frame.height());
        }

        @Override
        protected Icon getIcon() {
            return icon;
        }

        /** AE2's ITooltip route: header line white, detail lines gray, same as OpenGuideButton. */
        @Override
        public List<Component> getTooltipMessage() {
            return tooltipLines;
        }

        @Override
        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            if (!visible) {
                return;
            }
            graphics.blit(WidgetAtlas.TEXTURE, getX(), getY(),
                    frame.u(), frame.v(), frame.width(), frame.height(),
                    WidgetAtlas.SIZE, WidgetAtlas.SIZE);
            WidgetAtlas cell = isHovered() ? hover : normal;
            graphics.blit(WidgetAtlas.TEXTURE, getX() + BUTTON_INSET_X, getY() + buttonInsetY,
                    cell.u(), cell.v(), cell.width(), cell.height(),
                    WidgetAtlas.SIZE, WidgetAtlas.SIZE);
        }
    }
}
