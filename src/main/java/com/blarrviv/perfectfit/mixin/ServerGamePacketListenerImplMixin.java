package com.blarrviv.perfectfit.mixin;

import com.blarrviv.perfectfit.Offsets;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Without this the server rejects clicks on a shifted block. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	@WrapOperation(method = "handleUseItemOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/phys/Vec3;atCenterOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 perfectfit$center(Vec3i pos, Operation<Vec3> original) {
		Vec3 center = original.call(pos);
		return pos instanceof BlockPos block ? center.add(Offsets.vector(Offsets.get(player.level(), block))) : center;
	}
}
