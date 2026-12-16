package net.sprocketgames.universalmultiblockviewer.model;

import java.util.Map;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

/** One exact block or block tag accepted by a structure position. */
public record BlockOption(Kind kind, ResourceLocation id, Map<String, String> stateProperties,
                          MaterialPresentation material, StackData data, PreviewModel model, Integer tint) {
    public BlockOption(Kind kind, ResourceLocation id, Map<String, String> properties, MaterialPresentation material) {
        this(kind, id, properties, material, StackData.EMPTY, PreviewModel.AUTO, null);
    }

    public enum PreviewModel { AUTO, BLOCK, ITEM }

    public boolean itemModel() {
        return model == PreviewModel.ITEM || (model == PreviewModel.AUTO && tint == null && !data.isEmpty());
    }

    public boolean automaticTint() {
        return model == PreviewModel.AUTO && tint == null && data.isEmpty();
    }

    public boolean previewOnly() { return itemModel() || tint != null || !data.isEmpty(); }

    public LookupItem presentedItem() {
        return new LookupItem(material.item() == null ? id : material.item(), data);
    }

    public BlockOption(Kind kind, ResourceLocation id) {
        this(kind, id, Map.of(), MaterialPresentation.DEFAULT);
    }

    public BlockOption(Kind kind, ResourceLocation id, Map<String, String> stateProperties) {
        this(kind, id, stateProperties, MaterialPresentation.DEFAULT);
    }

    public BlockOption {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(data, "data");
        stateProperties = Map.copyOf(Objects.requireNonNullElse(stateProperties, Map.of()));
        material = Objects.requireNonNullElse(material, MaterialPresentation.DEFAULT);
    }

    public enum Kind {
        BLOCK,
        TAG
    }
}
