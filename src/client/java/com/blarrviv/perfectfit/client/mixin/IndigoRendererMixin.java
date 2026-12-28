package com.blarrviv.perfectfit.client.mixin;

import com.blarrviv.perfectfit.Offsets;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.AltModelBlockRendererImpl;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Draws shifted blocks. Fabric API's renderer handles block models. */
@Mixin(AltModelBlockRendererImpl.class)
abstract class IndigoRendererMixin {
	@Shadow
	private BlockPos pos;

	@WrapOperation(method = "tesselateBlock", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/state/BlockState;getOffset(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 perfectfit$offset(BlockState state, BlockPos at, Operation<Vec3> original) {
		Vec3 result = original.call(state, at);
		long value = Offsets.get(Minecraft.getInstance().level, at);
		return value == 0L ? result : result.add(Offsets.vector(value));
	}

	/** Never hide a face between blocks that are shifted differently. */
	@Inject(method = "shouldCullFace", at = @At("HEAD"), cancellable = true)
	private void perfectfit$cull(Direction direction, CallbackInfoReturnable<Boolean> cir) {
		if (direction != null && Offsets.get(Minecraft.getInstance().level, pos)
				!= Offsets.get(Minecraft.getInstance().level, pos.relative(direction))) {
			cir.setReturnValue(false);
		}
	}
}
