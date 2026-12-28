package com.blarrviv.perfectfit;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A hit on a shared cell breaks only the piece under the crosshair. */
final class PieceBreaking {
	private PieceBreaking() {
	}

	static void init() {
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			if (level.isClientSide()) {
				return true;
			}

			List<Pieces.Piece> pieces = new ArrayList<>(Pieces.at(level, pos));
			if (pieces.isEmpty()) {
				return true;
			}

			Vec3 from = player.getEyePosition();
			Vec3 to = from.add(player.getViewVector(1.0F).scale(player.blockInteractionRange() + 2));
			Vec3 move = Offsets.vector(Offsets.get(level, pos));
			VoxelShape primary = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).move(move.x, move.y, move.z);

			int target = -1;
			double best = distance(primary, from, to, pos);
			for (int i = 0; i < pieces.size(); i++) {
				double distance = distance(pieces.get(i).shape(), from, to, pos);
				if (distance < best) {
					best = distance;
					target = i;
				}
			}

			LevelChunk chunk = level.getChunkAt(pos);
			if (target >= 0) {
				drop(level, player, pos, pieces.remove(target).state());
				Pieces.set(chunk, pos, pieces);
			} else {
				// The real block goes: the first extra piece takes its place.
				drop(level, player, pos, state);
				Pieces.Piece next = pieces.remove(0);
				Pieces.set(chunk, pos, List.of());
				level.setBlock(pos, next.state(), Block.UPDATE_ALL);
				Offsets.set(chunk, pos, next.shift());
				Pieces.set(chunk, pos, pieces);
			}

			return false;
		});
	}

	private static double distance(VoxelShape shape, Vec3 from, Vec3 to, BlockPos pos) {
		BlockHitResult hit = shape.clip(from, to, pos);
		return hit == null ? Double.MAX_VALUE : from.distanceToSqr(hit.getLocation());
	}

	private static void drop(Level level, Player player, BlockPos pos, BlockState state) {
		if (!player.isCreative() && player.hasCorrectToolForDrops(state)) {
			Block.dropResources(state, level, pos);
		}

		level.playSound(null, pos, state.getSoundType().getBreakSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
	}
}
