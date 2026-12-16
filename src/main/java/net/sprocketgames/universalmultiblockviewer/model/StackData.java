package net.sprocketgames.universalmultiblockviewer.model;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;

/** Authored component identity. Decoding is deferred until registry validation, never done per frame. */
public final class StackData {
    public static final StackData EMPTY = new StackData(new JsonObject());
    private final JsonObject components;
    private final int hash;
    private volatile DataComponentPatch decoded;

    public StackData(JsonObject components) {
        this.components = components.deepCopy();
        this.hash = components.hashCode();
    }

    public boolean isEmpty() { return components.size() == 0; }

    public void resolve(String path) {
        if (isEmpty() || decoded != null) return;
        try {
            var access = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
            var ops = RegistryOps.create(JsonOps.INSTANCE, access);
            var patch = DataComponentPatch.CODEC.parse(ops, components.deepCopy()).getOrThrow();
            if (patch.entrySet().size() != components.size()) throw new IllegalArgumentException("incomplete component patch");
            decoded = patch;
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(path + ".components: " + e.getMessage(), e);
        }
    }

    public ItemStack apply(ItemStack stack) {
        if (!isEmpty()) stack.applyComponents(patch());
        return stack;
    }

    public boolean matches(ItemStack stack) {
        if (isEmpty()) return true;
        for (var entry : patch().entrySet()) {
            if (!entry.getValue().orElseThrow().equals(stack.get(entry.getKey()))) return false;
        }
        return true;
    }

    private DataComponentPatch patch() {
        if (decoded == null) throw new IllegalStateException("Unresolved guide item components");
        return decoded;
    }

    @Override public boolean equals(Object other) {
        return other instanceof StackData data && components.equals(data.components);
    }

    @Override public int hashCode() { return hash; }
}
