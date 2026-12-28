package com.blarrviv.perfectfit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Extra blocks sharing a cell with the real block: full blocks, slabs and stairs. */
public final class Pieces {
	public record Piece(BlockState state, long shift) {
		public VoxelShape shape() {
			Vec3 move = Offsets.vector(shift);
			return state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).move(move.x, move.y, move.z);
		}
	}

	private record Cell(long pos, List<Piece> pieces) {
	}

	private static final Codec<Piece> PIECE = RecordCodecBuilder.create(i -> i.group(
			BlockState.CODEC.fieldOf("state").forGetter(Piece::state),
			Codec.LONG.fieldOf("shift").forGetter(Piece::shift)
	).apply(i, Piece::new));

	private static final Codec<Cell> CELL = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("pos").forGetter(Cell::pos),
			PIECE.listOf().fieldOf("pieces").forGetter(Cell::pieces)
	).apply(i, Cell::new));

	private static final Codec<Map<Long, List<Piece>>> CODEC = CELL.listOf().xmap(cells -> {
		Map<Long, List<Piece>> map = new HashMap<>();
		cells.forEach(c -> map.put(c.pos(), c.pieces()));
		return map;
	}, map -> map.entrySet().stream().map(e -> new Cell(e.getKey(), e.getValue())).toList());

	private static final StreamCodec<io.netty.buffer.ByteBuf, Piece> STREAM = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, piece -> Block.getId(piece.state()),
			ByteBufCodecs.VAR_LONG, Piece::shift,
			(id, shift) -> new Piece(Block.stateById(id), shift));

	public static final AttachmentType<Map<Long, List<Piece>>> TYPE = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath("perfectfit", "pieces"),
			builder -> builder
					.persistent(CODEC)
					.syncWith(ByteBufCodecs.map(HashMap::new, ByteBufCodecs.VAR_LONG, STREAM.apply(ByteBufCodecs.list())),
							AttachmentSyncPredicate.all()));

	private Pieces() {
	}

	static void init() {
	}

	public static boolean pieceable(BlockState state) {
		if (!Offsets.eligible(state)) {
			return false;
		}

		if (state.getBlock() instanceof SlabBlock) {
			return state.getValue(SlabBlock.TYPE) != SlabType.DOUBLE;
		}

		return state.getBlock() instanceof StairBlock
				|| state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
	}

	public static List<Piece> at(BlockGetter level, BlockPos pos) {
		LevelChunk chunk = level instanceof LevelChunk own ? own : Offsets.chunk(level, pos.getX() >> 4, pos.getZ() >> 4);
		if (chunk == null) {
			return List.of();
		}

		Map<Long, List<Piece>> map = chunk.getAttached(TYPE);
		return map == null ? List.of() : map.getOrDefault(pos.asLong(), List.of());
	}

	/** The map is replaced, never edited in place: render threads may be reading it. */
	public static void set(LevelChunk chunk, BlockPos pos, List<Piece> pieces) {
		Map<Long, List<Piece>> old = chunk.getAttached(TYPE);
		if (pieces.isEmpty() && (old == null || !old.containsKey(pos.asLong()))) {
			return;
		}

		Map<Long, List<Piece>> map = old == null ? new HashMap<>() : new HashMap<>(old);
		if (pieces.isEmpty()) {
			map.remove(pos.asLong());
		} else {
			map.put(pos.asLong(), List.copyOf(pieces));
		}

		chunk.setAttached(TYPE, map.isEmpty() ? null : map);
	}

	public static void add(LevelChunk chunk, BlockPos pos, Piece piece) {
		List<Piece> pieces = new ArrayList<>(at(chunk, pos));
		pieces.add(piece);
		set(chunk, pos, pieces);
	}

	/** Adds the extra pieces of the cell to the shape of its real block. */
	public static VoxelShape join(VoxelShape shape, BlockGetter level, BlockPos pos) {
		for (Piece piece : at(level, pos)) {
			shape = Shapes.or(shape, piece.shape());
		}

		return shape;
	}
}
