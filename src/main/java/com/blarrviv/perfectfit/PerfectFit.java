package com.blarrviv.perfectfit;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.spongepowered.asm.mixin.MixinEnvironment;

public final class PerfectFit implements ModInitializer {
	@Override
	public void onInitialize() {
		Offsets.init();
		Pieces.init();
		PieceBreaking.init();

		// Used only by the GitHub Actions check: apply every mixin, then stop.
		if (Boolean.getBoolean("perfectfit.audit")) {
			ServerLifecycleEvents.SERVER_STARTED.register(server -> {
				try {
					MixinEnvironment.getCurrentEnvironment().audit();
					server.halt(false);
				} catch (Throwable error) {
					error.printStackTrace();
					Runtime.getRuntime().halt(1);
				}
			});
		}
	}
}
