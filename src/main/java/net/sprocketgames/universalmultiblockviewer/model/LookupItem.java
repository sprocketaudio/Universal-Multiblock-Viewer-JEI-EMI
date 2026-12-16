package net.sprocketgames.universalmultiblockviewer.model;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** A recipe browser association, optionally narrowed to a configured item. */
public record LookupItem(ResourceLocation id, StackData data) {
    public LookupItem(ResourceLocation id) { this(id, StackData.EMPTY); }

    public ItemStack stack() {
        return data.apply(new ItemStack(BuiltInRegistries.ITEM.get(id)));
    }

    public boolean matches(ItemStack stack) {
        return id.equals(BuiltInRegistries.ITEM.getKey(stack.getItem())) && data.matches(stack);
    }
}
