package com.ironhorse.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;

import com.ironhorse.train.Couplings;

/** Lets every minecart, vanilla ones included, take part in a coupled train. */
@Mixin(AbstractMinecart.class)
public abstract class AbstractMinecartMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void ironhorse$followLeader(CallbackInfo ci) {
		Couplings.tick((AbstractMinecart) (Object) this);
	}

	/** Coupled carts don't bump into each other; the coupling keeps them apart. */
	@Inject(method = "canCollideWith", at = @At("HEAD"), cancellable = true)
	private void ironhorse$ignoreCoupledCollision(Entity other, CallbackInfoReturnable<Boolean> cir) {
		if (Couplings.areCoupled((AbstractMinecart) (Object) this, other)) {
			cir.setReturnValue(false);
		}
	}

	/** Optional: skip the cart-on-cart shove between coupled neighbours, if this method exists. */
	@Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true, require = 0)
	private void ironhorse$ignoreCoupledPush(Entity other, CallbackInfo ci) {
		if (Couplings.areCoupled((AbstractMinecart) (Object) this, other)) {
			ci.cancel();
		}
	}
}
