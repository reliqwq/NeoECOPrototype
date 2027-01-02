package cn.dancingsnow.neoecoprototype.mixin;

import cn.dancingsnow.neoecoprototype.api.PanelSpriteAtlas;
import cn.dancingsnow.neoecoprototype.client.PanelAtlasSpriteTexture;
import com.lowdragmc.lowdraglib2.gui.texture.SpriteTexture;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * LDLib2 2.2.40: {@code SpriteTexture.of(ResourceLocation)} constructs a plain SpriteTexture pointing at
 * that path. eco then calls {@code setSprite(0, 0, w, h)} on it, so a single shared sheet cannot serve
 * multiple panel icons unless the image location is swapped for the alias's lifetime.
 *
 * <p>Undo condition: LDLib2's {@code SpriteTexture.of} no longer returns a {@code SpriteTexture} built
 * from the location, or eco stops calling {@code SpriteTexture.of} on the paths our panel providers
 * return. {@code require = 1} makes either change fail at class transform time instead of silently
 * drawing a blank icon.
 */
@Mixin(value = SpriteTexture.class, remap = false)
public abstract class SpriteTexturePanelAtlasMixin {
    @Inject(method = "of(Lnet/minecraft/resources/ResourceLocation;)Lcom/lowdragmc/lowdraglib2/gui/texture/SpriteTexture;",
            at = @At("RETURN"), cancellable = true, require = 1)
    private static void neoecoprototype$panelAtlas(ResourceLocation location,
                                                   CallbackInfoReturnable<SpriteTexture> cir) {
        var cell = PanelSpriteAtlas.fromAlias(location);
        if (cell != null) {
            cir.setReturnValue(new PanelAtlasSpriteTexture(cell));
        }
    }
}
