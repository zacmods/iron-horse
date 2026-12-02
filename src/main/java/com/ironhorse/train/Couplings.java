package com.ironhorse.train;

import java.util.List;
import java.util.UUID;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import com.ironhorse.entity.LocomotiveEntity;
import com.ironhorse.registry.ModAttachments;

/**
 * Train couplings. Each coupled cart remembers the cart in front of it (its leader)
 * and every tick steers itself to stay a fixed distance behind it, which both pulls
 * and pushes. A chain of these is a train.
 */
public final class Couplings {
	/** Centre-to-centre distance between coupled carts, in blocks. */
	public static final double SPACING = 1.6;
	/** Further apart than this and the coupling snaps (derailment, teleport, and so on). */
	public static final double BREAK_DISTANCE = 6.0;
	/** How far apart two carts may be when you couple them. */
	public static final double MAX_COUPLE_DISTANCE = 4.0;

	private static final double SPRING = 0.3;
	private static final double MAX_FOLLOW_SPEED = 0.6;

	private Couplings() {
	}

	public static UUID leaderId(Entity cart) {
		return cart.getAttached(ModAttachments.LEADER);
	}

	/** The loaded cart this one is coupled behind, or null. */
	public static AbstractMinecart leaderOf(AbstractMinecart cart) {
		UUID id = leaderId(cart);
		if (id == null) {
			return null;
		}
		Entity entity = cart.level().getEntity(id);
		return entity instanceof AbstractMinecart leader && !leader.isRemoved() ? leader : null;
	}

	/** The cart coupled directly behind this one, or null. */
	public static AbstractMinecart followerOf(AbstractMinecart leader) {
		UUID self = leader.getUUID();
		List<AbstractMinecart> found = leader.level().getEntitiesOfClass(
				AbstractMinecart.class,
				leader.getBoundingBox().inflate(BREAK_DISTANCE),
				cart -> cart != leader && self.equals(leaderId(cart))
		);
		return found.isEmpty() ? null : found.get(0);
	}

	public static boolean areCoupled(Entity a, Entity b) {
		if (!(a instanceof AbstractMinecart) || !(b instanceof AbstractMinecart)) {
			return false;
		}
		return b.getUUID().equals(leaderId(a)) || a.getUUID().equals(leaderId(b));
	}

	/** True if following leaders from {@code start} ever reaches {@code target}. */
	public static boolean isAhead(AbstractMinecart start, AbstractMinecart target) {
		AbstractMinecart current = start;
		for (int i = 0; i < 128 && current != null; i++) {
			if (current == target) {
				return true;
			}
			current = leaderOf(current);
		}
		return false;
	}

	public static void couple(AbstractMinecart leader, AbstractMinecart follower) {
		follower.setAttached(ModAttachments.LEADER, leader.getUUID());
	}

	/** Detaches this cart from the cart in front and from the cart behind. Returns true if anything changed. */
	public static boolean uncoupleAll(AbstractMinecart cart) {
		boolean changed = cart.removeAttached(ModAttachments.LEADER) != null;
		AbstractMinecart follower = followerOf(cart);
		if (follower != null) {
			follower.removeAttached(ModAttachments.LEADER);
			changed = true;
		}
		return changed;
	}

	/** Runs at the start of every minecart's tick, on the server only. */
	public static void tick(AbstractMinecart cart) {
		if (!(cart.level() instanceof ServerLevel level)) {
			return;
		}
		if (leaderId(cart) == null) {
			return;
		}

		AbstractMinecart leader = leaderOf(cart);
		if (leader == null) {
			// Leader is in an unloaded chunk or gone. Keep the link; it is ignored until it loads.
			return;
		}

		Vec3 toLeader = leader.position().subtract(cart.position());
		double distance = toLeader.length();

		if (distance > BREAK_DISTANCE) {
			cart.removeAttached(ModAttachments.LEADER);
			level.playSound(null, cart.getX(), cart.getY(), cart.getZ(),
					SoundEvents.CHAIN_HIT, SoundSource.NEUTRAL, 1.0F, 0.6F);
			return;
		}
		if (distance < 1.0E-4) {
			return;
		}

		Vec3 dir = toLeader.scale(1.0 / distance);
		double leaderSpeed = leader.getDeltaMovement().dot(dir);
		double desired = Mth.clamp(leaderSpeed + (distance - SPACING) * SPRING, -MAX_FOLLOW_SPEED, MAX_FOLLOW_SPEED);

		Vec3 current = cart.getDeltaMovement();
		cart.setDeltaMovement(dir.x * desired, current.y, dir.z * desired);
	}

	/** Takes one piece of fuel from a chest or hopper minecart coupled directly behind the engine. */
	public static void shovelFuelFromTender(LocomotiveEntity engine) {
		AbstractMinecart tender = followerOf(engine);
		if (!(tender instanceof Container container)) {
			return;
		}
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			int value = LocomotiveEntity.fuelValue(stack);
			if (value > 0 && engine.hasRoomFor(value)) {
				container.removeItem(slot, 1);
				engine.addFuelUnits(value);
				return;
			}
		}
	}
}
