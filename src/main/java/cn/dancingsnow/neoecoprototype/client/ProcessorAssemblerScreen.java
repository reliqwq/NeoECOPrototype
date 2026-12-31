package cn.dancingsnow.neoecoprototype.client;

import appeng.client.gui.implementations.UpgradeableScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.ProgressBar;
import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifyStonecuttingAssemblerBlockEntity;
import cn.dancingsnow.neoecoprototype.menu.ProcessorAssemblerMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.io.Reader;
import java.util.EnumMap;
import java.util.Map;

/**
 * AE2's molecular assembler layout without the pattern slot. The style is our own copy because AE2
 * resolves every style path against its own namespace and keeps the dialog-title override private.
 *
 * <p>The pigmee machine opens with the pink style ({@code screens/pigmee_processor_assembler.json}),
 * the recolour following the PigmeeCraft team's pink AE2 GUIs; L1 and EC9 keep the grey original.
 * The slot geometry is identical between the two styles, only the textures and title differ.</p>
 */
public class ProcessorAssemblerScreen extends UpgradeableScreen<ProcessorAssemblerMenu> {
    /**
     * Loaded by {@link #loadStyle(SimplifyStonecuttingAssemblerBlockEntity.Family)} below with <b>our</b>
     * namespace. Do not move them into {@code assets/ae2/screens/}: that folder only works for screens
     * registered through AE2's {@code InitScreens}, which resolves paths against AE2's namespace. Nothing
     * references the files statically, so they look unused until opening the GUI throws and NeoForge
     * drops the client.
     */
    private static final Map<SimplifyStonecuttingAssemblerBlockEntity.Family, ResourceLocation> STYLES =
            Map.of(SimplifyStonecuttingAssemblerBlockEntity.Family.PIGMEE,
                    NeoECOPrototype.id("screens/pigmee_processor_assembler.json"));

    /** The grey original, used by every family without a style of its own. */
    private static final ResourceLocation DEFAULT_STYLE =
            NeoECOPrototype.id("screens/processor_assembler.json");

    private final ProcessorAssemblerMenu assemblerMenu;
    private final ProgressBar progressBar;
    private int lastProgressPercent = -1;

    /**
     * Parsed once and shared, the way AE2's StyleManager caches its style documents: a style is
     * immutable data, and re-reading the JSON on every open was what turned a missing file into a
     * disconnect. {@link NeoECOPrototypeClient} drops this when the resource manager reloads, so a
     * resource pack can still override the style.
     */
    private static final Map<SimplifyStonecuttingAssemblerBlockEntity.Family, ScreenStyle> CACHED_STYLES =
            new EnumMap<>(SimplifyStonecuttingAssemblerBlockEntity.Family.class);

    public ProcessorAssemblerScreen(ProcessorAssemblerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, sharedStyle(assemblerFamily(menu)));
        assemblerMenu = menu;
        progressBar = new ProgressBar(menu, style.getImage("progressBar"), ProgressBar.Direction.VERTICAL);
        widgets.add("progressBar", progressBar);
    }

    private static SimplifyStonecuttingAssemblerBlockEntity.Family assemblerFamily(ProcessorAssemblerMenu menu) {
        return menu.getHost() instanceof SimplifyStonecuttingAssemblerBlockEntity assembler
                ? assembler.getFamily()
                : SimplifyStonecuttingAssemblerBlockEntity.Family.L1;
    }

    private static ScreenStyle sharedStyle(SimplifyStonecuttingAssemblerBlockEntity.Family family) {
        return CACHED_STYLES.computeIfAbsent(family, ProcessorAssemblerScreen::loadStyle);
    }

    static void forgetStyle() {
        CACHED_STYLES.clear();
    }

    /**
     * AE2's StyleManager resolves every path against its own namespace and keeps the screen's text
     * override hook private, so the dialog title can only be changed with a style we ship ourselves.
     */
    private static ScreenStyle loadStyle(SimplifyStonecuttingAssemblerBlockEntity.Family family) {
        ResourceLocation style = STYLES.getOrDefault(family, DEFAULT_STYLE);
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(style)) {
            ScreenStyle loaded = ScreenStyle.GSON.fromJson(reader, ScreenStyle.class);
            loaded.validate();
            return loaded;
        } catch (Exception e) {
            throw new IllegalStateException("Could not load assembler screen style " + style, e);
        }
    }

    @Override
    protected void updateBeforeRender() {
        super.updateBeforeRender();
        if (!title.getString().isEmpty()) {
            setTextContent("dialog_title", title);
        }
        int max = assemblerMenu.getMaxProgress();
        int percent = max > 0 ? assemblerMenu.getCurrentProgress() * 100 / max : 0;
        if (percent != lastProgressPercent) {
            lastProgressPercent = percent;
            progressBar.setFullMsg(Component.literal(percent + "%"));
        }
    }
}
