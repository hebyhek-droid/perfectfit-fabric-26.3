package com.blarrviv.perfectfit.client;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.blarrviv.perfectfit.Offsets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class PerfectFitClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Redraw blocks when their offsets arrive from the server.
		ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> chunk.onAttachedSet(Offsets.TYPE).register((oldMap, newMap) -> {
			Set<Long> changed = new HashSet<>();
			if (oldMap != null) {
				changed.addAll(oldMap.keySet());
			}
			if (newMap != null) {
				changed.addAll(newMap.keySet());
			}

			for (long packed : changed) {
				BlockPos pos = BlockPos.of(packed);
				BlockState state = level.getBlockState(pos);
				level.sendBlockUpdated(pos, state, state, 3);
			}
		}));
	}
}
