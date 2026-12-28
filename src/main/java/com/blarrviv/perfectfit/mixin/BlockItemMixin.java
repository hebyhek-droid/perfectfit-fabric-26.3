package com.blarrviv.perfectfit.mixin;

import com.blarrviv.perfectfit.Placement;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
abstract class BlockItemMixin {
	@Inject(method = "place", at = @At("HEAD"), cancellable = true)
	private void perfectfit$share(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
		InteractionResult result = Placement.sharePlace((BlockItem) (Object) this, context);
		if (result != null) {
			cir.setReturnValue(result);
		}
	}

	@Inject(method = "place", at = @At("RETURN"))
	private void perfectfit$place(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if (cir.getReturnValue().consumesAction()) {
			Placement.afterPlace(context);
		}
	}
}
