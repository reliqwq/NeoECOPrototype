package cn.dancingsnow.neoecoprototype.mixin;

/*
 * Version lock: NeoForge 21.1.251, eco 21.3.0. Checked against that jar on 2026-12-04:
 * ECOComputationDriveRenderer.renderFixed(BE,float,PoseStack,MultiBufferSource,int,int) calls its own
 * tessellateModel(PoseStack,MultiBufferSource,ResourceLocation,int,int) twice - the cell at offset 215,
 * the cable at offset 432 - both invokevirtual on the renderer class. The lower flip sits between them
 * at offsets 363-409. Remove this mixin when eco draws the cell under the same flip as the cable, or
 * when it exposes a cell orientation hook we can use instead.
 */

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The lower computation drive's cell has to be drawn upside down relative to the row above it.
 *
 * <p>A 1-4 migration replaces our L1 computation drive with eco's L4 drive, so the cell a player sees
 * afterwards is drawn by eco's renderer, not ours. That renderer draws the cell (offset 215) before
 * its lower-drive flip (offset 363), so both rows show the same face even though the cell model is not
 * vertically symmetric - the handle and pillars sit on specific rows. The cable flip cannot be reused:
 * it is a rotate-plus-mirror pair that cancels to identity for a disconnected cable.</p>
 *
 * <p>The two injections below bracket only the first tessellate call - the cell. They stash a pose and
 * rotate before it, then restore after it, so the cable draw and everything after are untouched.</p>
 */
@Mixin(cn.dancingsnow.neoecoae.client.renderer.blockentity.ECOComputationDriveRenderer.class)
public abstract class ECOComputationCellFlipMixin {
    private static final String RENDER_FIXED = "renderFixed(Lcn/dancingsnow/neoecoae/blocks/entity/"
            + "computation/ECOComputationDriveBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;II)V";
    private static final String TESSELLATE = "Lcn/dancingsnow/neoecoae/client/renderer/blockentity/"
            + "ECOComputationDriveRenderer;tessellateModel("
            + "Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;"
            + "Lnet/minecraft/resources/ResourceLocation;II)V";

    @Unique
    private boolean neoecoprototype$cellIsLower;

    @Inject(method = RENDER_FIXED, at = @At("HEAD"))
    private void neoecoprototype$rememberDriveRow(
            cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationDriveBlockEntity blockEntity,
            float partialTick, PoseStack poseStack, MultiBufferSource bufferSource,
            int packedLight, int packedOverlay, CallbackInfo ci) {
        this.neoecoprototype$cellIsLower = blockEntity.isLowerDrive();
    }

    @Inject(method = RENDER_FIXED,
            at = @At(value = "INVOKE", ordinal = 0, target = TESSELLATE, shift = At.Shift.BEFORE))
    private void neoecoprototype$beginCellFlip(
            cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationDriveBlockEntity blockEntity,
            float partialTick, PoseStack poseStack, MultiBufferSource bufferSource,
            int packedLight, int packedOverlay, CallbackInfo ci) {
        poseStack.pushPose();
        if (this.neoecoprototype$cellIsLower) {
            poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(180));
        }
    }

    @Inject(method = RENDER_FIXED,
            at = @At(value = "INVOKE", ordinal = 0, target = TESSELLATE, shift = At.Shift.AFTER))
    private void neoecoprototype$endCellFlip(
            cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationDriveBlockEntity blockEntity,
            float partialTick, PoseStack poseStack, MultiBufferSource bufferSource,
            int packedLight, int packedOverlay, CallbackInfo ci) {
        poseStack.popPose();
    }
}
