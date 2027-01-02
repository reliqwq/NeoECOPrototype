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
}
