package com.example.smartspawner.mixin;

import com.example.smartspawner.SpawnerLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BaseSpawner.class)
public class BaseSpawnerMixin {
	@Unique
	private int smartspawner$ticks;

	@Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
	private void smartspawner$tick(ServerLevel level, BlockPos pos, CallbackInfo ci) {
		// Only spawner blocks. Spawner minecarts keep vanilla behaviour.
		if (!(level.getBlockEntity(pos) instanceof SpawnerBlockEntity be) || be.getSpawner() != (Object) this) {
			return;
		}
		// Blank and non-mob spawners keep vanilla behaviour.
		if (!SpawnerLogic.isSmart(be, level)) {
			return;
		}
		ci.cancel();

		if (level.getGameTime() % 8 == 0) {
			SpawnerLogic.feedHopper(be, level);
		}

		if (!level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SpawnerLogic.RANGE)) {
			return;
		}
		if (++smartspawner$ticks >= SpawnerLogic.CYCLE_TICKS) {
			smartspawner$ticks = 0;
			SpawnerLogic.generate(be, level);
		}
	}
}
