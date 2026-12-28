package com.blarrviv.perfectfit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class Placement {
	private static final int MAX_SHIFT = 16;

	private Placement() {
	}

	public static void afterPlace(BlockPlaceContext context) {
		Level level = context.getLevel();
		if (level.isClientSide()) {
			return;
		}

		BlockPos pos = context.getClickedPos().immutable();
		BlockState placed = level.getBlockState(pos);
		if (!Offsets.eligible(placed)) {
			return;
		}

		Direction face = context.replacingClickedOnBlock() ? Direction.UP : context.getClickedFace();
		long value = solve(level, pos, placed, face);
		if (value == 0L) {
			return;
		}

		Offsets.set(level.getChunkAt(pos), pos, value);
		if (placed.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
				&& placed.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER) {
			Offsets.set(level.getChunkAt(pos.above()), pos.above(), value);
		}
	}

	private static long solve(Level level, BlockPos pos, BlockState placed, Direction face) {
		BlockPos against = pos.relative(face.getOpposite());
		BlockState support = level.getBlockState(against);
		// Already includes the support's own offset.
		VoxelShape supportShape = support.getShape(level, against);
		Vec3 inherited = Offsets.vector(Offsets.get(level, against));
		int[] shift = {(int) Math.round(inherited.x * 16), (int) Math.round(inherited.y * 16), (int) Math.round(inherited.z * 16)};

		if (!supportShape.isEmpty()) {
			Direction.Axis axis = face.getAxis();
			boolean positive = face.getAxisDirection() == Direction.AxisDirection.POSITIVE;
			double edge = positive ? supportShape.max(axis) : supportShape.min(axis);
			shift[axis.ordinal()] = (int) Math.round(edge * 16) - (positive ? 16 : 0);
		}

		for (int part : shift) {
			if (Math.abs(part) > MAX_SHIFT) {
				return 0L;
			}
		}

		long value = Offsets.pack(shift[0], shift[1], shift[2]);
		return value != 0L && collides(level, pos, placed, value) ? 0L : value;
	}

	private static boolean collides(Level level, BlockPos pos, BlockState placed, long value) {
		Vec3 move = Offsets.vector(value);
		VoxelShape own = placed.getShape(level, pos).move(move.x, move.y, move.z);
		if (own.isEmpty()) {
			return false;
		}

		for (BlockPos other : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
			if (other.equals(pos)) {
				continue;
			}

			VoxelShape theirs = level.getBlockState(other).getCollisionShape(level, other, net.minecraft.world.phys.shapes.CollisionContext.empty());
			if (!theirs.isEmpty() && Shapes.joinIsNotEmpty(own,
					theirs.move(other.getX() - pos.getX(), other.getY() - pos.getY(), other.getZ() - pos.getZ()), BooleanOp.AND)) {
				return true;
			}
		}

		return false;
	}
}
