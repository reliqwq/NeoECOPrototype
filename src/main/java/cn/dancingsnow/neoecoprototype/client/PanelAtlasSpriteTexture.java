package cn.dancingsnow.neoecoprototype.client;

import cn.dancingsnow.neoecoprototype.api.WidgetAtlas;
import cn.dancingsnow.neoecoprototype.api.PanelSpriteAtlas;
import com.lowdragmc.lowdraglib2.gui.texture.SpriteTexture;

/**
 * A {@link SpriteTexture} whose image is {@link WidgetAtlas#TEXTURE} and whose UV calls are relative to
 * one {@link PanelSpriteAtlas} cell. eco hands us a logical alias path and then cuts it with a hardcoded
 * {@code setSprite(0, 0, w, h)} (or {@code (0, 8, 13, 8)} for the second row of a 13x16 marker), so adding
 * the cell origin here is the only place that needs to know about the shared sheet.
 */
public final class PanelAtlasSpriteTexture extends SpriteTexture {
    private final PanelSpriteAtlas cell;

    public PanelAtlasSpriteTexture(PanelSpriteAtlas cell) {
        this.cell = cell;
        setImageLocation(WidgetAtlas.TEXTURE);
        super.setSprite(cell.u(), cell.v(), cell.width(), cell.height());
    }

    public PanelSpriteAtlas cell() {
        return cell;
    }

    @Override
    public SpriteTexture setSprite(int x, int y, int width, int height) {
        return super.setSprite(cell.u() + x, cell.v() + y, width, height);
    }

    @Override
    public SpriteTexture copy() {
        var copy = new PanelAtlasSpriteTexture(cell);
        copy.setSprite(spritePosition.getX() - cell.u(), spritePosition.getY() - cell.v(),
                spriteSize.getWidth(), spriteSize.getHeight());
        copy.setBorder(borderLT.getX(), borderLT.getY(), borderRB.getX(), borderRB.getY());
        copy.setColor(color);
        copy.setWrapMode(wrapMode);
        copy.copyTransform(this);
        return copy;
    }
}
