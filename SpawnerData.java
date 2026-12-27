package com.example.smartspawner;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public record SpawnerData(int xp, List<ItemStack> items) {
	public static final SpawnerData EMPTY = new SpawnerData(0, List.of());

	public static final Codec<SpawnerData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("xp").forGetter(SpawnerData::xp),
			ItemStack.CODEC.listOf().fieldOf("items").forGetter(SpawnerData::items)
	).apply(i, SpawnerData::new));
}
