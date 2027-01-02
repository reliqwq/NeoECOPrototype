package cn.dancingsnow.neoecoprototype.gui;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The communication core's tree is a device summary in Lightning Tech's network-management grammar: devices
 * on the module's AE2 grid are grouped by type (with an xN count and click-to-expand rows), and the first
 * device of each wireless link group is marked as that group's node - the machine the link card brought
 * online, not the neighbours wired in around it. Virtual node faces are no longer listed as rows.
 */
class WirelessModuleDeviceSummaryTest {
    private static final Path UI = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/items/WirelessChannelModuleUI.java");
    private static final Path BE = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/blockentity/wireless/WirelessChannelModuleBlockEntity.java");
    private static final Path LINKS = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/event/WirelessLinks.java");

    @Test
    void theTreeCollectsEveryGridDeviceAndMarksTheLinkCardNode() throws Exception {
        String source = Files.readString(UI);
        String be = Files.readString(BE);
        assertTrue(be.contains("public IGrid networkGrid()"),
                "the module must expose its AE2 grid so the panel can see wired-in neighbours too");
        assertTrue(source.contains("module.networkGrid()") && source.contains("grid.getNodes()"),
                "the tree must enumerate the grid's devices, not just its six virtual node faces");
        assertTrue(source.contains("WirelessLinks.node(acting, pos)")
                && Files.readString(LINKS).contains("public static IGridNode node(ServerLevel acting, GlobalPos at)"),
                "the panel must be able to read a device's channels by position");
        assertTrue(source.contains("byGroup.computeIfAbsent(link.group()")
                && source.contains("nodePositions.add(links.get(0).far())"),
                "the first device of each link group is the node to mark");
        assertTrue(source.contains("linkedByCard = true") || source.contains("link != null, nodePositions.contains(pos)"),
                "the row must record whether the link card put this device online");
        assertTrue(source.contains("\"gui.neoecoprototype.wireless_module.link_node_badge\"")
                && source.contains("\"gui.neoecoprototype.wireless_module.tip_link_node\""),
                "the link-card node must carry a visible badge and an explanatory tooltip");
        assertFalse(source.contains("gui.neoecoprototype.wireless_module.node_name")
                || source.contains("gui.neoecoprototype.wireless_module.node_free")
                || source.contains("gui.neoecoprototype.wireless_module.node_unassigned"),
                "the meaningless node / free / unassigned rows are gone");
    }

    @Test
    void theTreeGroupsByTypeLikeLightningTechNetworkManagement() throws Exception {
        String source = Files.readString(UI);
        assertTrue(source.contains("record TypeGroup(String key, Component name, String icon, List<DeviceRow> devices)"),
                "devices must be grouped by type");
        assertTrue(source.contains("WirelessLinks.typeName(acting, pos)"),
                "the group name must come from the block's display name, not a virtual port index");
        assertTrue(source.contains("groups.computeIfAbsent(key,"),
                "devices of the same type must land in one group");
        assertTrue(source.contains("coloured(\"\\u00d7\" + group.devices().size(), TEXT_USED)"),
                "the group row must show the xN count the way Lightning Tech does");
        assertTrue(source.contains("gui.neoecoprototype.wireless_module.tip_group_expand")
                && source.contains("gui.neoecoprototype.wireless_module.tip_group_collapse"),
                "expanding a type group must say how many devices it holds");
        assertTrue(source.contains("expandedGroups.put(key, !expandedGroups.getOrDefault(key, false))"),
                "clicking a type group must fold or unfold its device rows");
        assertTrue(source.contains("row.coords().getString()"),
                "an expanded device row must show its coordinates");
    }

    @Test
    void theGroupAndNodeLabelsAreHandWrittenInBothLanguages() throws Exception {
        String[] keys = {
                "gui.neoecoprototype.wireless_module.tip_group_expand",
                "gui.neoecoprototype.wireless_module.tip_group_collapse",
                "gui.neoecoprototype.wireless_module.link_node_badge",
                "gui.neoecoprototype.wireless_module.tip_link_node"
        };
        var zh = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/neoecoprototype/lang/zh_cn.json"))).getAsJsonObject();
        var en = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/neoecoprototype/lang/en_us.json"))).getAsJsonObject();
        for (String key : keys) {
            assertTrue(zh.has(key), "zh_cn.json misses " + key);
            assertTrue(en.has(key), "en_us.json misses " + key);
        }
        assertEquals("%1$s 个设备 · 点击展开",
                zh.get(keys[0]).getAsString());
        assertEquals("%1$s 个设备 · 点击收起",
                zh.get(keys[1]).getAsString());
        assertEquals("节点", zh.get(keys[2]).getAsString());
        assertEquals("Node", en.get(keys[2]).getAsString());
    }

    @Test
    void theHighlightButtonLocatesAndOpensTheSelectedDevice() throws Exception {
        String source = Files.readString(UI);
        assertTrue(source.contains("sideButton(3, \"gui.neoecoprototype.wireless_module.tip_highlight\",\n"
                        + "                panel::highlightSelected)"),
                "the left-hand highlight button must own the locate + open action");
        assertFalse(source.contains("openDeviceMenu(slot);"),
                "clicking a device row must only select it, not open its GUI");
        assertTrue(source.contains("private void openDeviceMenu(GlobalPos at)"),
                "the panel must have a dedicated far-GUI opener");
        assertTrue(source.contains("state.useItemOn(ItemStack.EMPTY, acting, server,"),
                "the opener must reuse the block's own right-click behaviour instead of hand-coding menu types");
        assertTrue(source.contains("at.dimension().equals(acting.dimension())")
                        && source.contains("getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null"),
                "cross-dimension and unloaded targets must be rejected before sending a menu packet");
        assertTrue(source.contains("server.containerMenu == before"),
                "a target with no menu must report that instead of silently doing nothing");
        assertTrue(source.contains("sendHighlight(server, pinned);")
                        && source.contains("sendHighlight(server, link.far());")
                        && source.contains("announceCoords(pinned);")
                        && source.contains("announceCoords(link.far());")
                        && source.contains("openDeviceMenu(at);"),
                "the highlight button must outline both ends, print both coordinates and open the selected device's GUI");
        assertTrue(source.contains("new HighlightBlockPayload(at.dimension(), at.pos(),"
                        + " HighlightBlockPayload.OPEN_MENU_TICKS)"),
                "the highlight packet must carry the ten-second duration");
        assertTrue(source.contains("ClickEvent.Action.COPY_TO_CLIPBOARD")
                        && source.contains("HoverEvent.Action.SHOW_TEXT")
                        && source.contains("message.neoecoprototype.wireless_module.copy_coords")
                        && source.contains("message.neoecoprototype.wireless_module.location_message"),
                "the chat coordinate line must copy dimension and position on click like Lightning Tech");
        String[] keys = {
                "message.neoecoprototype.wireless_module.open_cross_dimension",
                "message.neoecoprototype.wireless_module.open_unloaded",
                "message.neoecoprototype.wireless_module.open_no_menu",
                "message.neoecoprototype.wireless_module.copy_coords",
                "message.neoecoprototype.wireless_module.location_message",
                "gui.neoecoprototype.wireless_module.tip_highlight"
        };
        var zh = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/neoecoprototype/lang/zh_cn.json"))).getAsJsonObject();
        var en = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/neoecoprototype/lang/en_us.json"))).getAsJsonObject();
        for (String key : keys) {
            assertTrue(zh.has(key) && en.has(key), "both languages need " + key);
        }
    }

    @Test
    void theGroupFoldArrowsAndPortTooltipUseTheArtwork() throws Exception {
        String source = Files.readString(UI);
        assertTrue(Files.exists(Path.of(
                        "src/main/resources/assets/neoecoprototype/textures/gui/widget/tree_toggle.png")),
                "the fold chevrons must ship as their own sheet");
        assertTrue(source.contains("treeMarks[slot] = expanded ? 2 : 1")
                        && source.contains("TOGGLE_COLLAPSED_U = 3")
                        && source.contains("TOGGLE_EXPANDED_U = 19"),
                "fold arrows must come from 加号与减号.png instead of text plus and minus");
        assertFalse(source.contains("Component.literal(expanded ? \"\\u2212\" : \"+\")"),
                "the old text plus and minus are gone");
        assertTrue(source.contains("class PortTooltipOverlay")
                        && source.contains("left(PORT_X + PORT_WIDTH + 1)")
                        && source.contains("index * PORT_PITCH")
                        && source.contains("panel.updatePortTooltip(event.x, event.y)"),
                "the port reading must sit beside its own card instead of following the pointer onto the tree");
        assertTrue(source.contains("value -> clientPortTips[index] = value"),
                "the fixed overlay needs a client-side sink for the port tooltip text");
    }

    @Test
    void deviceTooltipsShowIdentityAndStateWhileCoordsGoToChat() throws Exception {
        String source = Files.readString(UI);
        assertFalse(source.contains("WirelessLinks.nameAndCoordinates"),
                "the device tooltip must not carry an @x,y,z coordinate any more");
        assertTrue(source.contains("treeTips[slot] = deviceTip(row);"),
                "the device tooltip must come from the Lightning Tech style helper");
        assertTrue(source.contains("BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()"),
                "the tooltip must show the block's registry id like Lightning Tech's network management");
        assertTrue(source.contains("gui.neoecoprototype.wireless_module.tip_working"),
                "the tooltip must show the working state");
        assertTrue(source.contains("gui.neoecoprototype.wireless_module.tip_highlight"),
                "the button's tooltip must state that it highlights and opens the device's GUI");
        assertTrue(source.contains("announceCoords(pinned);")
                        && source.contains("announceCoords(link.far());"),
                "pressing the highlight button must print both ends in chat for copying");

        String payload = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/network/HighlightBlockPayload.java"));
        assertTrue(payload.contains("OPEN_MENU_TICKS = 200"),
                "ten seconds at 20 ticks per second must be the open-menu highlight duration");
        assertTrue(payload.contains("ByteBufCodecs.VAR_INT, HighlightBlockPayload::ticks"),
                "the highlight duration must survive the wire");
        String client = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/client/NeoECOPrototypeClient.java"));
        assertTrue(client.contains("payload.position(), payload.ticks()"),
                "the client must honour the duration the packet carries");

        var zh = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/neoecoprototype/lang/zh_cn.json"))).getAsJsonObject();
        var en = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/neoecoprototype/lang/en_us.json"))).getAsJsonObject();
        String key = "gui.neoecoprototype.wireless_module.tip_working";
        assertTrue(zh.has(key) && en.has(key), "both languages need " + key);
        assertEquals("工作中", zh.get(key).getAsString());
        assertEquals("Working", en.get(key).getAsString());
    }
}
