package com.example.smartspawner;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class SpawnerLogic {
	public static final int SLOTS = 45;
	public static final int CYCLE_TICKS = 400; // 20 seconds
	public static final double RANGE = 16;

	private SpawnerLogic() {
	}

	public static SpawnerData data(SpawnerBlockEntity be) {
		return be.getAttachedOrElse(SmartSpawner.DATA, SpawnerData.EMPTY);
	}

	public static void save(SpawnerBlockEntity be, SpawnerData data) {
		be.setAttached(SmartSpawner.DATA, data);
		be.setChanged();
	}

	/** The mob this spawner is set to, or null if it is blank. */
	public static EntityType<?> type(SpawnerBlockEntity be, ServerLevel level) {
		CompoundTag tag = be.saveWithoutMetadata(level.registryAccess());
		String id = tag.getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity").getStringOr("id", "");
		Identifier key = Identifier.tryParse(id);
		if (id.isEmpty() || key == null) return null;
		return BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);
	}

	public static boolean isSmart(SpawnerBlockEntity be, ServerLevel level) {
		// Cached per block entity so NBT is not serialised every tick.
		Boolean cached = be.getAttached(SmartSpawner.SMART);
		if (cached != null && level.getGameTime() % 20 != 0) return cached;
		EntityType<?> type = type(be, level);
		boolean smart = false;
		if (type != null) {
			Entity sample = type.create(level, EntitySpawnReason.SPAWNER);
			smart = sample instanceof Mob;
		}
		be.setAttached(SmartSpawner.SMART, smart);
		return smart;
	}

	/** Moves one stored item into an unlocked hopper directly below. */
	public static void feedHopper(SpawnerBlockEntity be, ServerLevel level) {
		BlockPos below = be.getBlockPos().below();
		if (!(level.getBlockEntity(below) instanceof HopperBlockEntity hopper)
				|| !level.getBlockState(below).getValue(HopperBlock.ENABLED)) {
			return;
		}
		SpawnerData data = data(be);
		List<ItemStack> items = new ArrayList<>();
		data.items().forEach(s -> items.add(s.copy()));

		for (ItemStack stored : items) {
			ItemStack left = HopperBlockEntity.addItem(null, hopper, stored.copyWithCount(1), Direction.UP);
			if (left.isEmpty()) {
				stored.shrink(1);
				items.removeIf(ItemStack::isEmpty);
				save(be, new SpawnerData(data.xp(), items));
				return;
			}
		}
	}

	/** Drops everything stored, then empties the storage so it can't drop twice. */
	public static void dropAll(SpawnerBlockEntity be, ServerLevel level, BlockPos pos) {
		SpawnerData data = data(be);
		save(be, SpawnerData.EMPTY);
		data.items().forEach(s -> Block.popResource(level, pos, s.copy()));
		if (data.xp() > 0) ExperienceOrb.award(level, Vec3.atCenterOf(pos), data.xp());
	}

	public static void generate(SpawnerBlockEntity be, ServerLevel level) {
		EntityType<?> type = type(be, level);
		if (type == null || !(type.create(level, EntitySpawnReason.SPAWNER) instanceof Mob mob)) return;

		Vec3 centre = Vec3.atCenterOf(be.getBlockPos());
		Player player = level.getNearestPlayer(centre.x, centre.y, centre.z, RANGE, false);
		if (player == null) return;
		mob.setPos(centre.x, centre.y, centre.z);

		SpawnerData old = data(be);
		List<ItemStack> items = new ArrayList<>();
		old.items().forEach(s -> items.add(s.copy()));
		long xp = old.xp();

		int kills = 2 + level.getRandom().nextInt(3); // 2 to 4 per cycle

		LootTable table = type.getDefaultLootTable()
				.map(key -> level.getServer().reloadableRegistries().getLootTable(key))
				.orElse(LootTable.EMPTY);

		for (int i = 0; i < kills; i++) {
			// Counted as a player kill so drops like blaze rods work.
			LootParams params = new LootParams.Builder(level)
					.withParameter(LootContextParams.THIS_ENTITY, mob)
					.withParameter(LootContextParams.ORIGIN, centre)
					.withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(player))
					.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
					.create(LootContextParamSets.ENTITY);
			for (ItemStack drop : table.getRandomItems(params)) {
				insert(items, drop);
			}
			xp += mob.getExperienceReward(level, player);
		}

		save(be, new SpawnerData((int) Math.min(xp, 1_000_000), items));
	}

	/** Merges a drop into storage. Anything past the last slot is discarded. */
	private static void insert(List<ItemStack> items, ItemStack drop) {
		if (drop.isEmpty()) return;
		for (ItemStack stored : items) {
			if (ItemStack.isSameItemSameComponents(stored, drop)) {
				int moved = Math.min(drop.getCount(), stored.getMaxStackSize() - stored.getCount());
				if (moved > 0) {
					stored.grow(moved);
					drop.shrink(moved);
				}
				if (drop.isEmpty()) return;
			}
		}
		while (!drop.isEmpty() && items.size() < SLOTS) {
			items.add(drop.split(drop.getMaxStackSize()));
		}
	}
}
