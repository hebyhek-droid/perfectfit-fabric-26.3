package com.blarrviv.perfectfit.client.mixin;

import com.blarrviv.perfectfit.Offsets;
import com.blarrviv.perfectfit.Pieces;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.impl.client.indigo.renderer.render.AltModelBlockRendererImpl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Draws shifted blocks. Fabric API's renderer handles block models. */
@Mixin(AltModelBlockRendererImpl.class)
abstract class IndigoRendererMixin {
	@Shadow
	private BlockPos pos;

	@Unique
	private boolean perfectfit$piece;

	/** After the real block, draw the extra pieces of the same cell. */
	@Inject(method = "tesselateBlock", at = @At("TAIL"))
	private void perfectfit$pieces(QuadEmitter output, float x, float y, float z, BlockAndTintGetter level, BlockPos at,
			BlockState blockState, BlockStateModel model, long seed, CallbackInfo ci) {
		if (perfectfit$piece) {
			return;
		}

		perfectfit$piece = true;
		try {
			for (Pieces.Piece piece : Pieces.at(Minecraft.getInstance().level, at)) {
				Vec3 move = Offsets.vector(piece.shift());
				BlockState state = piece.state();
				((AltModelBlockRendererImpl) (Object) this).tesselateBlock(output,
						(float) (x + move.x), (float) (y + move.y), (float) (z + move.z), level, at, state,
						Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state), state.getSeed(at));
			}
		} finally {
			perfectfit$piece = false;
		}
	}

	@WrapOperation(method = "tesselateBlock", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/state/BlockState;getOffset(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 perfectfit$offset(BlockState state, BlockPos at, Operation<Vec3> original) {
		Vec3 result = original.call(state, at);
		if (perfectfit$piece) {
			return result;
		}

		long value = Offsets.get(Minecraft.getInstance().level, at);
		return value == 0L ? result : result.add(Offsets.vector(value));
	}

	/** Never hide a face between blocks that are shifted differently. */
	@Inject(method = "shouldCullFace", at = @At("HEAD"), cancellable = true)
	private void perfectfit$cull(Direction direction, CallbackInfoReturnable<Boolean> cir) {
		if (direction != null && (perfectfit$piece || Offsets.get(Minecraft.getInstance().level, pos)
				!= Offsets.get(Minecraft.getInstance().level, pos.relative(direction)))) {
			cir.setReturnValue(false);
		}
	}
}
