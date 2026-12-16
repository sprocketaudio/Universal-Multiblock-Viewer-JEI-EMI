package net.sprocketgames.universalmultiblockviewer.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.Shapes;
import net.sprocketgames.universalmultiblockviewer.model.BlockOption;
import net.sprocketgames.universalmultiblockviewer.model.GridPos;
import net.sprocketgames.universalmultiblockviewer.model.LookupItem;
import net.sprocketgames.universalmultiblockviewer.viewer.PreviewTint;
import net.sprocketgames.universalmultiblockviewer.viewer.ViewerIngredientResolver;
import net.sprocketgames.universalmultiblockviewer.viewer.ViewerLayout;
import net.sprocketgames.universalmultiblockviewer.viewer.ViewerState;

public final class BlockModelViewportRenderer extends PictureInPictureRenderer<BlockModelViewportRenderer.Scene> {
    private static final Map<BlockOption, BlockState> DISPLAY_STATES = new java.util.WeakHashMap<>();
    private static final int FLOOR_GRID_MARGIN = 2;
    private final BlockModelRenderState model = new BlockModelRenderState();
    private final BlockDisplayContext context = BlockDisplayContext.create();

    record Scene(ViewerState viewer, int x0, int y0, int x1, int y1, ScreenRectangle scissorArea)
            implements PictureInPictureRenderState {
        public float scale() { return 1; }
        public ScreenRectangle bounds() {
            return PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea);
        }
    }

    BlockModelViewportRenderer(MultiBufferSource.BufferSource buffers) { super(buffers); }

    @Override public Class<Scene> getRenderStateClass() { return Scene.class; }
    @Override protected String getTextureLabel() { return "UMV preview"; }
    @Override protected float getTranslateY(int height, int guiScale) { return height / 2.0F; }

    public static void render(ViewerState state, GuiGraphicsExtractor graphics, int left, int top, int width, int height) {
        graphics.fill(left, top, left + width, top + height, state.darkViewportBackground() ? 0xFF0E0D0C : 0xFFD8D3C8);
        var rect = new ScreenRectangle(left, top, width, height).transformAxisAligned(graphics.pose());
        if (rect.width() <= 0 || rect.height() <= 0) return;
        var scene = new Scene(state, rect.left(), rect.top(), rect.right(), rect.bottom(), graphics.peekScissorStack());
        if (scene.bounds() != null) graphics.submitPictureInPictureRenderState(scene);
    }

    @Override
    protected void renderToTexture(Scene scene, PoseStack pose) {
        ViewerState state = scene.viewer();
        var client = Minecraft.getInstance();
        var dispatcher = client.gameRenderer.getFeatureRenderDispatcher();
        client.gameRenderer.getLighting().setupFor(Lighting.Entry.ITEMS_3D);
        int maxDimension = Math.max(state.variant().width(), Math.max(state.variant().height(), state.variant().depth()));
        float scale = Math.max(4.5F, 42.0F / maxDimension) * (float) state.zoom();
        pose.translate((float) state.panX(), (float) state.panY(), 0);
        // The PiP pass already reverses Z and applies the window GUI scale.
        pose.scale(scale, -scale, -scale);
        pose.mulPose(Axis.XP.rotationDegrees(32.0F + (float) state.pitch()));
        pose.mulPose(Axis.YP.rotationDegrees(45.0F + (float) state.yaw()));
        pose.translate(-state.variant().width() / 2.0F, -state.variant().height() / 2.0F, -state.variant().depth() / 2.0F);
        var cells = ViewerLayout.visibleCells(state);
        Map<BlockOption, Integer> itemColors = new java.util.HashMap<>();
        Map<BlockOption, ItemStackRenderState> items = new java.util.HashMap<>();
        for (var position : cells) {
            var option = state.displayedBlock(position);
            pose.pushPose();
            try {
                pose.translate(position.x(), position.y(), position.z());
                if (option.itemModel()) {
                    var item = items.computeIfAbsent(option, key -> {
                        var result = new ItemStackRenderState();
                        client.getItemModelResolver().updateForTopItem(result, ViewerIngredientResolver.stackFor(key),
                            ItemDisplayContext.NONE, client.level, client.player, 0);
                        return result;
                    });
                    if (!item.isEmpty()) {
                        pose.translate(0.5F, 0.5F, 0.5F);
                        item.submit(pose, dispatcher.getSubmitNodeStorage(), 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
                        continue;
                    }
                }
                client.getBlockModelResolver().update(model, resolve(option, position), context);
                var colors = model.tintLayers();
                if (option.tint() != null) {
                    int color = 0xFF000000 | option.tint();
                    if (colors.isEmpty()) colors.add(color);
                    else for (int i = 0; i < colors.size(); i++) colors.set(i, color);
                } else if (option.automaticTint() && client.level != null
                        && (colors.isEmpty() || PreviewTint.missing(colors.getInt(0)))) {
                    int rgb = itemColors.computeIfAbsent(option, key -> itemTint(client, key));
                    if (rgb != -1) {
                        if (colors.isEmpty()) colors.add(0xFF000000 | rgb);
                        else colors.set(0, 0xFF000000 | rgb);
                    }
                }
                model.submitMultiLayer(pose, dispatcher.getSubmitNodeStorage(), 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
            } finally {
                pose.popPose();
            }
        }
        dispatcher.renderAllFeatures();
        var lines = bufferSource.getBuffer(RenderTypes.lines());
        if (state.showFloorGrid()) renderFloorGrid(state, pose, lines);
        for (var pos : cells) {
            var style = outlineStyle(state, pos, state.variant().cells().get(pos));
            if (style != null) box(pose, lines, pos.x() - .003, pos.y() - .003, pos.z() - .003,
                pos.x() + 1.003, pos.y() + 1.003, pos.z() + 1.003, style.red(), style.green(), style.blue(), style.alpha());
        }
    }

    public static void box(PoseStack pose, VertexConsumer lines, double x, double y, double z,
                           double x1, double y1, double z1, float r, float g, float b, float a) {
        ShapeRenderer.renderShape(pose, lines, Shapes.box(0, 0, 0, x1 - x, y1 - y, z1 - z),
            x, y, z, ARGB.colorFromFloat(a, r, g, b), 2.0F);
    }

    // 26.1.2 resolves item tints on the model layers instead of a global item colour registry.
    private static final class TintProbe extends ItemStackRenderState {
        private LayerRenderState first;

        @Override
        public LayerRenderState newLayer() {
            var layer = super.newLayer();
            if (first == null) first = layer;
            return layer;
        }
    }

    private static int itemTint(Minecraft client, BlockOption option) {
        try {
            var probe = new TintProbe();
            client.getItemModelResolver().updateForTopItem(probe, ViewerIngredientResolver.stackFor(option),
                ItemDisplayContext.NONE, client.level, client.player, 0);
            if (probe.first == null || probe.first.tintLayers().isEmpty()) return -1;
            return PreviewTint.itemFallback(probe.first.tintLayers().getInt(0));
        } catch (RuntimeException unavailable) {
            // An optional item model must not prevent the normal block model from rendering.
            return -1;
        }
    }

    private static OutlineStyle outlineStyle(ViewerState state, GridPos position,
                                             net.sprocketgames.universalmultiblockviewer.model.BlockRequirement requirement) {
        if (position.equals(state.selected())) {
            return new OutlineStyle(1.0F, 0.08F, 0.04F, 1.0F);
        }
        if (state.hoveredMaterial() != null && usesPresentationItem(requirement, state.hoveredMaterial())) {
            // The material-strip pointer is intentionally below an explicit selection:
            // it is a temporary inspection aid, not a change to selection state.
            return new OutlineStyle(1.0F, 0.88F, 0.08F, 1.0F);
        }
        if (state.showAlternativeHighlights() && hasMultipleDistinctOptions(requirement)) {
            return new OutlineStyle(0.63F, 0.28F, 0.88F, 0.86F);
        }
        return requirement.optional() ? new OutlineStyle(0.82F, 0.55F, 0.18F, 0.70F) : null;
    }

    private record OutlineStyle(float red, float green, float blue, float alpha) { }

    private static void renderFloorGrid(ViewerState state, PoseStack pose, VertexConsumer vertices) {
        double floorY = state.variant().cells().keySet().stream().mapToInt(position -> position.y()).min().orElse(0) - 0.012D;
        float intensity = state.darkViewportBackground() ? 0.34F : 0.45F;
        int minimum = -FLOOR_GRID_MARGIN;
        int maximumX = state.variant().width() + FLOOR_GRID_MARGIN;
        int maximumZ = state.variant().depth() + FLOOR_GRID_MARGIN;
        for (int x = minimum; x <= maximumX; x++) {
            addLine(vertices, pose, x, floorY, minimum, x, floorY, maximumZ, intensity, intensity, intensity, 0.58F);
        }
        for (int z = minimum; z <= maximumZ; z++) {
            addLine(vertices, pose, minimum, floorY, z, maximumX, floorY, z, intensity, intensity, intensity, 0.58F);
        }
    }

    private static void addLine(VertexConsumer vertices, PoseStack pose,
                                double startX, double startY, double startZ, double endX, double endY, double endZ,
                                float red, float green, float blue, float alpha) {
        var normal = new org.joml.Vector3f((float)(endX - startX), 0, (float)(endZ - startZ)).normalize();
        var currentPose = pose.last();
        vertices.addVertex(currentPose, (float) startX, (float) startY, (float) startZ).setColor(red, green, blue, alpha).setNormal(currentPose, normal).setLineWidth(1.0F);
        vertices.addVertex(currentPose, (float) endX, (float) endY, (float) endZ).setColor(red, green, blue, alpha).setNormal(currentPose, normal).setLineWidth(1.0F);
    }

    private static BlockState resolve(BlockOption option, GridPos position) {
        if (option.kind() == BlockOption.Kind.TAG) {
            return ViewerIngredientResolver.blockFor(option).defaultBlockState();
        }
        BlockState resolved = DISPLAY_STATES.computeIfAbsent(option, ViewerIngredientResolver::stateFor);
        return withProceduralSign(option, resolved, position);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static BlockState withProceduralSign(BlockOption option, BlockState state, GridPos position) {
        if (option.stateProperties().containsKey("sign")
            || state.getBlock().asItem() != net.minecraft.world.item.Items.AIR) {
            return state;
        }
        Property property = state.getBlock().getStateDefinition().getProperty("sign");
        if (property == null || property.getPossibleValues().size() < 2) return state;
        var values = property.getPossibleValues().stream().toList();
        return (BlockState) state.setValue(property, (Comparable) values.get(proceduralSignIndex(position, values.size())));
    }

    static int proceduralSignIndex(GridPos position, int count) {
        int mixed = position.x() * 734287 + position.y() * 912931 + position.z() * 438289;
        return Math.floorMod(mixed ^ (mixed >>> 16), count);
    }

    private static boolean hasMultipleDistinctOptions(net.sprocketgames.universalmultiblockviewer.model.BlockRequirement requirement) {
        // States or rendered variants created by the same reusable tool are not separate
        // material choices. They remain valid internally, but should not trigger the A indicator.
        return requirement.options().stream()
            .map(BlockModelViewportRenderer::presentationKey)
            .distinct()
            .limit(2)
            .count() > 1;
    }

    /** A position matches a strip material when any valid alternative presents that same item. */
    private static boolean usesPresentationItem(net.sprocketgames.universalmultiblockviewer.model.BlockRequirement requirement,
                                                LookupItem item) {
        return requirement.options().stream().anyMatch(option -> presentationKey(option).item().equals(item));
    }

    private static PresentationKey presentationKey(BlockOption option) {
        var material = option.material();
        return new PresentationKey(option.presentedItem(), material.kind());
    }

    private record PresentationKey(LookupItem item, net.sprocketgames.universalmultiblockviewer.model.MaterialPresentation.Kind kind) { }
}
