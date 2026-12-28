package com.blarrviv.perfectfit;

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
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/** Block offsets in pixels (1/16 of a block), saved and synced per chunk. */
public final class Offsets {
	private record Entry(long pos, long value) {
	}

	private static final Codec<Entry> ENTRY = RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("p").forGetter(Entry::pos),
			Codec.LONG.fieldOf("v").forGetter(Entry::value)
	).apply(i, Entry::new));

	private static final Codec<Map<Long, Long>> CODEC = ENTRY.listOf().xmap(Offsets::toMap, Offsets::toList);

	public static final AttachmentType<Map<Long, Long>> TYPE = AttachmentRegistry.create(
			Identifier.fromNamespaceAndPath("perfectfit", "offsets"),
			builder -> builder
					.persistent(CODEC)
					.syncWith(ByteBufCodecs.map(HashMap::new, ByteBufCodecs.VAR_LONG, ByteBufCodecs.VAR_LONG),
							AttachmentSyncPredicate.all()));

	private Offsets() {
	}

	static void init() {
	}

	private static Map<Long, Long> toMap(List<Entry> list) {
		Map<Long, Long> map = new HashMap<>();
		list.forEach(e -> map.put(e.pos(), e.value()));
		return map;
	}

	private static List<Entry> toList(Map<Long, Long> map) {
		return map.entrySet().stream().map(e -> new Entry(e.getKey(), e.getValue())).toList();
	}

	public static long pack(int x, int y, int z) {
		return x & 0xFFFFL | (y & 0xFFFFL) << 16 | (z & 0xFFFFL) << 32;
	}

	public static boolean eligible(BlockState state) {
		return state.getRenderShape() == RenderShape.MODEL && !state.hasBlockEntity() && state.getFluidState().isEmpty();
	}

	public static LevelChunk chunk(BlockGetter level, int chunkX, int chunkZ) {
		return level instanceof Level world ? world.getChunkSource().getChunkNow(chunkX, chunkZ) : null;
	}

	public static long get(BlockGetter level, BlockPos pos) {
		LevelChunk chunk = level instanceof LevelChunk own ? own : chunk(level, pos.getX() >> 4, pos.getZ() >> 4);
		if (chunk == null) {
			return 0L;
		}

		Map<Long, Long> map = chunk.getAttached(TYPE);
		return map == null ? 0L : map.getOrDefault(pos.asLong(), 0L);
	}

	/** The map is replaced, never edited in place: render threads may be reading it. */
	public static void set(LevelChunk chunk, BlockPos pos, long value) {
		Map<Long, Long> old = chunk.getAttached(TYPE);
		if (value == 0L && (old == null || !old.containsKey(pos.asLong()))) {
			return;
		}

		Map<Long, Long> map = old == null ? new HashMap<>() : new HashMap<>(old);
		if (value == 0L) {
			map.remove(pos.asLong());
		} else {
			map.put(pos.asLong(), value);
		}

		chunk.setAttached(TYPE, map.isEmpty() ? null : map);
	}

	public static Vec3 vector(long value) {
		return value == 0L ? Vec3.ZERO : new Vec3((short) value / 16.0, (short) (value >>> 16) / 16.0, (short) (value >>> 32) / 16.0);
	}
}
