package com.thaumicoptics.registry;

import com.thaumicoptics.ThaumicOptics;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** Tags the mod reads. */
public final class ModTags {
    /** Anything a thaumaturge attunes mirrors with: Thaumaturge wands and common wand tags. */
    public static final TagKey<Item> WANDS = TagKey.create(Registries.ITEM, ThaumicOptics.id("wands"));

    private ModTags() {
    }
}
