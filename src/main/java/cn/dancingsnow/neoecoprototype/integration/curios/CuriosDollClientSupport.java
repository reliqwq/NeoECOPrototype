package cn.dancingsnow.neoecoprototype.integration.curios;

import cn.dancingsnow.neoecoprototype.item.decoration.FumoItem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Client-only Curios rendering; loaded only behind the Curios presence check. */
public final class CuriosDollClientSupport {
    private CuriosDollClientSupport() {
    }

    public static void registerRenderers() {
        for (Supplier<FumoItem> doll : CuriosDollSupport.DOLLS) {
            CuriosRendererRegistry.register(doll.get(), DollHeadRenderer::new);
        }
    }

    private static final class DollHeadRenderer implements ICurioRenderer {
        @Override
        public <T extends LivingEntity, M extends EntityModel<T>> void render(
                ItemStack stack,
                SlotContext slotContext,
                PoseStack poseStack,
                RenderLayerParent<T, M> renderLayerParent,
                MultiBufferSource bufferSource,
                int packedLight,
                float limbSwing,
                float limbSwingAmount,
                float partialTick,
                float ageInTicks,
                float netHeadYaw,
                float headPitch) {
            if (!(renderLayerParent.getModel() instanceof HeadedModel headedModel)) {
                return;
            }
            LivingEntity entity = slotContext.entity();
            poseStack.pushPose();
            if (entity.isBaby() && !(entity instanceof Villager)) {
                poseStack.translate(0.0F, 0.03125F, 0.0F);
                poseStack.scale(0.7F, 0.7F, 0.7F);
                poseStack.translate(0.0F, 1.0F, 0.0F);
            }
            headedModel.getHead().translateAndRotate(poseStack);
            CustomHeadLayer.translateToHead(poseStack, entity instanceof Villager || entity instanceof ZombieVillager);
            Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer()
                    .renderItem(entity, stack, ItemDisplayContext.HEAD, false, poseStack, bufferSource, packedLight);
            poseStack.popPose();
        }
    }
}
