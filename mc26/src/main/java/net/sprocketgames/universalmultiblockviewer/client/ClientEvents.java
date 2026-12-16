package net.sprocketgames.universalmultiblockviewer.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.sprocketgames.universalmultiblockviewer.UniversalMultiblockViewer;
import net.sprocketgames.universalmultiblockviewer.data.MultiblockDefinitionReloadListener;

/** Client-only resource registration keeps viewer data independent of server machine logic. */
@EventBusSubscriber(modid = UniversalMultiblockViewer.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {
    }

    @SubscribeEvent
    public static void registerReloadListeners(AddClientReloadListenersEvent event) {
        event.addListener(net.minecraft.resources.Identifier.fromNamespaceAndPath(UniversalMultiblockViewer.MOD_ID, "guides"), MultiblockDefinitionReloadListener.INSTANCE);
    }

    @SubscribeEvent
    public static void registerRenderer(net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent event) {
        event.register(BlockModelViewportRenderer.Scene.class, BlockModelViewportRenderer::new);
    }
}
