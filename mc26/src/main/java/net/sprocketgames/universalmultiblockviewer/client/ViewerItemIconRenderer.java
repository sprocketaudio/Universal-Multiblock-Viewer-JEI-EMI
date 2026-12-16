package net.sprocketgames.universalmultiblockviewer.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** Keeps authored block models that extend beyond their voxel centred in the viewer's compact icon cells. */
public final class ViewerItemIconRenderer {
    private static final float SAFE_MODEL_SPAN = 1.04F;

    private ViewerItemIconRenderer() {
    }

    public static void render(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
        float scale = compactScale(stack);
        if (scale == 1.0F) {
            graphics.item(stack, x, y);
            return;
        }
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(x + 8.0F, y + 8.0F);
            graphics.pose().scale(scale, scale);
            graphics.pose().translate(-x - 8.0F, -y - 8.0F);
            graphics.item(stack, x, y);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    private static float compactScale(ItemStack stack) {
        var client = Minecraft.getInstance();
        var model = new net.minecraft.client.renderer.item.ItemStackRenderState();
        client.getItemModelResolver().updateForTopItem(model, stack, net.minecraft.world.item.ItemDisplayContext.GUI,
            client.level, client.player, 0);
        var bounds = model.getModelBoundingBox();
        double span = Math.max(bounds.getXsize(), Math.max(bounds.getYsize(), bounds.getZsize()));
        return Double.isFinite(span) && span > SAFE_MODEL_SPAN ? (float) (SAFE_MODEL_SPAN / span) : 1;
    }
}
