package com.blarrviv.perfectfit.mixin;

import com.blarrviv.perfectfit.Offsets;
import com.blarrviv.perfectfit.Pieces;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockStateBaseMixin {
	/** getCollisionShape often calls getShape: shift only once. */
	@Unique
	private static final ThreadLocal<int[]> perfectfit$depth = ThreadLocal.withInitial(() -> new int[1]);

	@WrapMethod(method = "getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;")
	private VoxelShape perfectfit$shape(BlockGetter level, BlockPos pos, CollisionContext context, Operation<VoxelShape> original) {
		VoxelShape shape = original.call(level, pos, context);
		return perfectfit$depth.get()[0] > 0 ? shape : perfectfit$move(shape, level, pos);
	}

	@WrapMethod(method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;")
	private VoxelShape perfectfit$collision(BlockGetter level, BlockPos pos, CollisionContext context, Operation<VoxelShape> original) {
		int[] depth = perfectfit$depth.get();
		VoxelShape shape;
		depth[0]++;
		try {
			shape = original.call(level, pos, context);
		} finally {
			depth[0]--;
		}

		return depth[0] > 0 ? shape : perfectfit$move(shape, level, pos);
	}

	@Unique
	private VoxelShape perfectfit$move(VoxelShape shape, BlockGetter level, BlockPos pos) {
		BlockState self = (BlockState) (Object) this;
		long value = Offsets.get(level, pos);
		if (value != 0L && !shape.isEmpty() && Offsets.eligible(self)) {
			Vec3 move = Offsets.vector(value);
			shape = shape.move(move.x, move.y, move.z);
		}

		// Extra pieces belong only to the block that really is in the cell.
		if (!Pieces.at(level, pos).isEmpty() && level.getBlockState(pos) == self) {
			shape = Pieces.join(shape, level, pos);
		}

		return shape;
	}
}
