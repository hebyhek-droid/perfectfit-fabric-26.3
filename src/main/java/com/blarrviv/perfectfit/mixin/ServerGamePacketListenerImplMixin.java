package com.blarrviv.perfectfit.mixin;

import com.blarrviv.perfectfit.Offsets;
import com.blarrviv.perfectfit.Pieces;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Without this the server rejects clicks on a shifted block. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	@Unique
	private Vec3 perfectfit$click;

	@WrapOperation(method = "handleUseItemOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/phys/BlockHitResult;getLocation()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 perfectfit$location(BlockHitResult hit, Operation<Vec3> original) {
		perfectfit$click = original.call(hit);
		return perfectfit$click;
	}

	@WrapOperation(method = "handleUseItemOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/phys/Vec3;atCenterOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 perfectfit$center(Vec3i pos, Operation<Vec3> original) {
		Vec3 center = original.call(pos);
		if (!(pos instanceof BlockPos block)) {
			return center;
		}

		// An extra piece may be far from the centre: accept clicks on the cell's shape.
		if (perfectfit$click != null && !Pieces.at(player.level(), block).isEmpty()) {
			VoxelShape shape = player.level().getBlockState(block).getShape(player.level(), block);
			if (!shape.isEmpty() && shape.bounds().move(block).inflate(0.001).contains(perfectfit$click)) {
				return perfectfit$click;
			}
		}

		return center.add(Offsets.vector(Offsets.get(player.level(), block)));
	}
}
