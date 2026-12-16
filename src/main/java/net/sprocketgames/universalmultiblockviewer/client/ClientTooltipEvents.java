package net.sprocketgames.universalmultiblockviewer.client;

import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.sprocketgames.universalmultiblockviewer.UniversalMultiblockViewer;
import net.sprocketgames.universalmultiblockviewer.data.MultiblockDefinitionRegistry;

/** Adds one concise discovery hint to items that open one or more loaded viewer guides. */
@EventBusSubscriber(modid = UniversalMultiblockViewer.MOD_ID, value = Dist.CLIENT)
public final class ClientTooltipEvents {
    private static final int GUIDE_AMBER = 0xFFD19545;

    private ClientTooltipEvents() {
    }

    @SubscribeEvent
    public static void addGuideHint(ItemTooltipEvent event) {
        boolean uses = MultiblockDefinitionRegistry.all().stream().anyMatch(definition -> definition.useLookups().stream().anyMatch(item -> item.matches(event.getItemStack())));
        boolean recipes = MultiblockDefinitionRegistry.all().stream().anyMatch(definition -> definition.recipeLookups().stream().anyMatch(item -> item.matches(event.getItemStack())));
        if (!uses && !recipes) return;
        String text = uses && recipes ? "Press R or U for Multiblock Guide"
            : recipes ? "Press R for Multiblock Guide" : "Press U for Multiblock Guide";
        event.getToolTip().add(Component.literal(text).withColor(GUIDE_AMBER));
    }
}
