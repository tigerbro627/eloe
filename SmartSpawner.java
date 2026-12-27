package com.example.smartspawner;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SmartSpawner implements ModInitializer {
	public static final String MOD_ID = "smartspawner";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Saved with the spawner in the world. */
	public static final AttachmentType<SpawnerData> DATA = AttachmentRegistry.createPersistent(
			Identifier.fromNamespaceAndPath(MOD_ID, "data"), SpawnerData.CODEC);
	/** Temporary cache, not saved. */
	public static final AttachmentType<Boolean> SMART = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath(MOD_ID, "smart"));

	@Override
	public void onInitialize() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || player.isSpectator()
					|| !(player instanceof ServerPlayer)
					|| !(level instanceof ServerLevel serverLevel)
					|| !(level.getBlockEntity(hit.getBlockPos()) instanceof SpawnerBlockEntity be)
					|| !SpawnerLogic.isSmart(be, serverLevel)) {
				return InteractionResult.PASS;
			}

			// Empty hand opens the menu. Items (spawn eggs, blocks) work as normal.
			if (!player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;

			player.openMenu(new SimpleMenuProvider(
					(id, inventory, p) -> new SpawnerMenu(id, inventory, be),
					Component.literal("Smart Spawner")));
			return InteractionResult.SUCCESS;
		});
	}
}
