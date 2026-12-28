package com.blarrviv.perfectfit.mixin;

import com.blarrviv.perfectfit.Offsets;
import com.blarrviv.perfectfit.Pieces;
import net.minecraft.core.Cursor3D;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shifted blocks stick out of their cell, so look one block further. */
@Mixin(BlockCollisions.class)
abstract class BlockCollisionsMixin {
	@Shadow
	@Final
	@Mutable
	private Cursor3D cursor;

	@Shadow
	@Final
	private AABB box;

	@Shadow
	@Final
	private CollisionGetter collisionGetter;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void perfectfit$widen(CallbackInfo ci) {
		int minX = Mth.floor(box.minX - 1.0E-7) - 1;
		int maxX = Mth.floor(box.maxX + 1.0E-7) + 1;
		int minZ = Mth.floor(box.minZ - 1.0E-7) - 1;
		int maxZ = Mth.floor(box.maxZ + 1.0E-7) + 1;

		for (int x = (minX - 1) >> 4; x <= (maxX + 1) >> 4; x++) {
			for (int z = (minZ - 1) >> 4; z <= (maxZ + 1) >> 4; z++) {
				LevelChunk chunk = Offsets.chunk((net.minecraft.world.level.BlockGetter) collisionGetter, x, z);
				if (chunk != null && (chunk.getAttached(Offsets.TYPE) != null || chunk.getAttached(Pieces.TYPE) != null)) {
					cursor = new Cursor3D(minX - 1, Mth.floor(box.minY - 1.0E-7) - 2, minZ - 1,
							maxX + 1, Mth.floor(box.maxY + 1.0E-7) + 2, maxZ + 1);
					return;
				}
			}
		}
	}
}
