package com.example.smartspawner.mixin;

import com.example.smartspawner.SpawnerLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs however the spawner is removed: mined, blown up or replaced by a command. */
@Mixin(BlockEntity.class)
public class BlockEntityMixin {
	@Inject(method = "preRemoveSideEffects", at = @At("HEAD"))
	private void smartspawner$dropStorage(BlockPos pos, BlockState state, CallbackInfo ci) {
		if ((Object) this instanceof SpawnerBlockEntity be && be.getLevel() instanceof ServerLevel level) {
			SpawnerLogic.dropAll(be, level, pos);
		}
	}
}
