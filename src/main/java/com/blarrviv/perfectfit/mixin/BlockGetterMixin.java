package com.blarrviv.perfectfit.mixin;

import com.blarrviv.perfectfit.Offsets;
import com.blarrviv.perfectfit.Pieces;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets the crosshair hit the part of a block that sticks out of its cell. */
@Mixin(BlockGetter.class)
public interface BlockGetterMixin {
	@ModifyReturnValue(method = "clip", at = @At("RETURN"))
	private BlockHitResult perfectfit$clip(BlockHitResult current, ClipContext context) {
		BlockGetter level = (BlockGetter) this;
		Vec3 from = context.getFrom();
		Vec3 to = context.getTo();
		BlockHitResult[] best = {current};
		double[] distance = {current.getType() == HitResult.Type.MISS ? Double.MAX_VALUE : from.distanceToSqr(current.getLocation())};

		BlockGetter.traverseBlocks(from, to, context, (ctx, cell) -> {
			for (BlockPos pos : BlockPos.betweenClosed(cell.offset(-1, -1, -1), cell.offset(1, 1, 1))) {
				if (Offsets.get(level, pos) == 0L && Pieces.at(level, pos).isEmpty()) {
					continue;
				}

				BlockState state = level.getBlockState(pos);
				BlockHitResult hit = ctx.getBlockShape(state, level, pos).clip(from, to, pos.immutable());
				if (hit != null && from.distanceToSqr(hit.getLocation()) < distance[0]) {
					distance[0] = from.distanceToSqr(hit.getLocation());
					best[0] = hit;
				}
			}

			return null;
		}, ctx -> null);
		return best[0];
	}
}
