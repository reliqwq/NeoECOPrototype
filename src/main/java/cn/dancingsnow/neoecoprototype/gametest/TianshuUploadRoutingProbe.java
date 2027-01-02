package cn.dancingsnow.neoecoprototype.gametest;

import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.stacks.AEItemKey;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import com.moakiee.ae2lt.logic.tianshu.terminal.TianshuPatternUploadRouting;
import java.lang.reflect.Method;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import java.util.List;

/** Optional-dependency probe: every ae2lt class reference stays out of the main GameTest file. */
public final class TianshuUploadRoutingProbe {
    private TianshuUploadRoutingProbe() {
    }

    public static void check(GameTestHelper helper) {
        var ours = new PatternContainerGroup(
                AEItemKey.of(ModRegistration.SIMPLIFY_CRAFTING_SYSTEM_BLOCK.get()),
                Component.literal("L1 Crafting System"), List.of());
        helper.assertTrue(TianshuPatternUploadRouting.isCraftingUploadGroup(ours),
                "the Tianshu encoding terminal must route crafting patterns to our L1 crafting host");

        var largeStation = new PatternContainerGroup(
                AEItemKey.of(ModRegistration.PROCESSOR_ASSEMBLY_WORKSTATION_CARD.get()),
                Component.literal("L1 Processor Assembly"), List.of());
        helper.assertTrue(TianshuPatternUploadRouting.isCraftingUploadGroup(largeStation),
                "the Tianshu encoding terminal must route crafting patterns to the large integrated "
                        + "working station running our processor-assembly card");

        Method byId;
        try {
            byId = TianshuPatternUploadRouting.class.getDeclaredMethod(
                    "isCraftingUploadGroupId", ResourceLocation.class);
            byId.setAccessible(true);
        } catch (ReflectiveOperationException failure) {
            helper.fail("ae2lt no longer has the isCraftingUploadGroupId whitelist hook: " + failure);
            return;
        }
        try {
            helper.assertTrue((Boolean) byId.invoke(null,
                    ResourceLocation.fromNamespaceAndPath("neoecoprototype", "simplify_crafting_system")),
                    "our L1 crafting controller id must be in the crafting upload whitelist");
            helper.assertTrue((Boolean) byId.invoke(null,
                    ResourceLocation.fromNamespaceAndPath("neoecoprototype",
                            "processor_assembly_workstation_card")),
                    "our large-workstation upgrade card id must be in the crafting upload whitelist");
            if (ModRegistration.ENHANCED_WORKSTATION_CARD != null) {
                helper.assertTrue((Boolean) byId.invoke(null,
                        ResourceLocation.fromNamespaceAndPath("neoecoprototype",
                                "enhanced_workstation_card")),
                        "our enhanced workstation card id must be in the crafting upload whitelist");
            }
            helper.assertTrue((Boolean) byId.invoke(null,
                    ResourceLocation.fromNamespaceAndPath("neoecoae", "crafting_system_l4")),
                    "control: eco's upstream L4 controller must stay in the whitelist");
            helper.assertFalse((Boolean) byId.invoke(null,
                    ResourceLocation.fromNamespaceAndPath("neoecoprototype", "processor_assembly")),
                    "control: the workstation module id is not the group icon item and must stay out");
            helper.assertFalse((Boolean) byId.invoke(null,
                    ResourceLocation.fromNamespaceAndPath("neoecoprototype", "simplify_pattern_provider")),
                    "control: our L1 pattern provider is a processing target, not a crafting machine");
            helper.assertFalse((Boolean) byId.invoke(null,
                    ResourceLocation.fromNamespaceAndPath("ae2", "pattern_provider")),
                    "control: AE2's plain pattern provider must not become a crafting upload target");
        } catch (ReflectiveOperationException failure) {
            helper.fail("could not read ae2lt's crafting upload whitelist: " + failure);
            return;
        }

        var control = new PatternContainerGroup(AEItemKey.of(Items.STICK),
                Component.literal("Stick"), List.of());
        helper.assertFalse(TianshuPatternUploadRouting.isCraftingUploadGroup(control),
                "control: an arbitrary group must still be rejected as a crafting upload target");
        helper.succeed();
    }
}
