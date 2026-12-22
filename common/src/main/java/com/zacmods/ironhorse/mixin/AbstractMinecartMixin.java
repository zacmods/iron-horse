package com.zacmods.ironhorse.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;

import com.zacmods.ironhorse.train.Couplings;
import com.zacmods.ironhorse.train.Passengers;

/** Lets every minecart, vanilla ones included, take part in a coupled train. */
@Mixin(AbstractMinecart.class)
public abstract class AbstractMinecartMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void zacs_ironhorse$followLeader(CallbackInfo ci) {
		Couplings.tick((AbstractMinecart) (Object) this);
	}

	/**
	 * Coupled carts don't bump into each other; the coupling keeps them apart. And trains aren't
	 * stopped dead by a mob standing on the line (vanilla treats pushable mobs as solid for a
	 * minecart): they pass through, and the engine throws the mob clear.
	 */
	@Inject(method = "canCollideWith", at = @At("HEAD"), cancellable = true)
	private void zacs_ironhorse$trainCollision(Entity other, CallbackInfoReturnable<Boolean> cir) {
		AbstractMinecart self = (AbstractMinecart) (Object) this;
		if (Couplings.areCoupled(self, other)
				|| (other instanceof LivingEntity && Couplings.isInTrain(self))) {
			cir.setReturnValue(false);
		}
	}

	/**
	 * Vanilla minecarts bounce back off whatever they touch and scoop up mobs as passengers.
	 * Coupled neighbours shouldn't shove each other, and trains (engines and coupled cars)
	 * shouldn't be stopped or boarded by a mob on the line: the engine clears it instead.
	 * The exception is an empty coach: a villager who walks into it, or a pet whose owner is
	 * riding the train, climbs in (see {@link Passengers}).
	 */
	@Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
	private void zacs_ironhorse$trainPush(Entity other, CallbackInfo ci) {
		AbstractMinecart self = (AbstractMinecart) (Object) this;
		if (!self.level().isClientSide() && Passengers.mayWalkAboard(self, other)) {
			other.startRiding(self);
			ci.cancel();
			return;
		}
		if (Couplings.areCoupled(self, other)
				|| (other instanceof LivingEntity && Couplings.isInTrain(self))) {
			ci.cancel();
		}
	}
}
