package com.zacmods.ironhorse.train;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.entity.LocomotiveEntity;
import com.zacmods.ironhorse.registry.ModAttachments;
import com.zacmods.ironhorse.registry.ModEntities;

/**
 * Train couplings. Each coupled cart remembers the cart in front of it (its leader)
 * and every tick steers itself to stay a fixed distance behind it, which both pulls
 * and pushes. A chain of these is a train.
 */
public final class Couplings {
	/**
	 * Centre-to-centre distance between coupled carts, in blocks. Every body model is 1.6 blocks
	 * long buffer to buffer, so this leaves a small gap between buffers.
	 */
	public static final double SPACING = 1.7;
	/** Vanilla moves a minecart that has a rider this fraction of its velocity each tick. */
	private static final double RIDDEN_SPEED_FACTOR = 0.75;
	/** Further apart than this and the coupling snaps (derailment, teleport, and so on). */
	public static final double BREAK_DISTANCE = 6.0;
	/** How far apart two carts may be when you couple them. */
	public static final double MAX_COUPLE_DISTANCE = 4.0;

	private static final double CATCH_UP = 0.5;

	/** Each follower's record of its leader's path. Server thread only; forgotten with the cart. */
	private static final Map<AbstractMinecart, LeaderTrail> TRAILS = new WeakHashMap<>();

	/** Coupled carts seen ticking, to be steered at the end of the world tick. Server thread only. */
	private static final Set<AbstractMinecart> FOLLOWERS = Collections.newSetFromMap(new WeakHashMap<>());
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

	/** Engines, and any cart coupled behind another: these don't bounce off mobs or scoop them up. */
	public static boolean isInTrain(AbstractMinecart cart) {
		return cart instanceof LocomotiveEntity || leaderId(cart) != null;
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

	/**
	 * Runs at the start of every minecart's tick. Coupled carts are only noted here; they are
	 * steered once per game tick in {@link #steerFollowers}, after every cart has moved.
	 */
	public static void tick(AbstractMinecart cart) {
		if (cart.level() instanceof ServerLevel level && isInTrain(cart)) {
			rerail(level, cart);
			if (leaderId(cart) != null) {
				FOLLOWERS.add(cart);
			}
		}
	}

	/**
	 * Now and then a car ends up a fraction of a block below the rail it was running on. Vanilla
	 * then looks for the rail in the block underneath, finds none, and the car sits there for
	 * good. Put a train car that has slipped just under its rail straight back on top of it.
	 */
	static void rerail(ServerLevel level, AbstractMinecart cart) {
		double y = cart.getY();
		BlockPos at = BlockPos.containing(cart.getX(), y, cart.getZ());
		if (level.getBlockState(at).is(BlockTags.RAILS) || level.getBlockState(at.below()).is(BlockTags.RAILS)) {
			return;
		}
		BlockPos above = at.above();
		if (above.getY() - y < 0.25 && level.getBlockState(above).is(BlockTags.RAILS)) {
			cart.setPos(cart.getX(), above.getY() + 0.0625, cart.getZ());
			Vec3 v = cart.getDeltaMovement();
			cart.setDeltaMovement(v.x, 0.0, v.z);
			IronHorse.LOGGER.info("Put {} back on its rail at {}", cart.getType().getDescriptionId(), above.toShortString());
		}
	}

	/**
	 * Called at the end of each world tick. Steering here, after all carts have moved, means every
	 * follower sees its leader's final position for the tick. Steering inside each cart's own tick
	 * made the result depend on which of the two happened to tick first: when the leader went
	 * first, the follower added the leader's speed twice and crept a step too close.
	 */
	/**
	 * When a car is gone for good (broken, blown up, killed, or off through a portal), the car
	 * behind it lets go. A car that has merely unloaded with its chunk keeps its train: the link
	 * picks up again when it loads.
	 */
	public static void onCartRemoved(Entity entity) {
		if (!(entity instanceof AbstractMinecart cart)) {
			return;
		}
		Entity.RemovalReason reason = cart.getRemovalReason();
		if (reason == null || reason == Entity.RemovalReason.UNLOADED_TO_CHUNK || reason == Entity.RemovalReason.UNLOADED_WITH_PLAYER) {
			return;
		}
		AbstractMinecart follower = followerOf(cart);
		if (follower != null) {
			follower.removeAttached(ModAttachments.LEADER);
		}
	}

	public static void steerFollowers(ServerLevel level) {
		Iterator<AbstractMinecart> it = FOLLOWERS.iterator();
		while (it.hasNext()) {
			AbstractMinecart cart = it.next();
			if (cart.level() != level) {
				continue;
			}
			if (cart.isRemoved() || leaderId(cart) == null) {
				it.remove();
				continue;
			}
			steer(level, cart);
		}
	}

	private static void steer(ServerLevel level, AbstractMinecart cart) {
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
					SoundEvents.CHAIN.hitSound().orElseThrow().value(), SoundSource.NEUTRAL, 1.0F, 0.6F);
			return;
		}
		// Steer for the point SPACING back along the path the leader actually travelled.
		LeaderTrail trail = TRAILS.get(cart);
		if (trail == null || !trail.leader.equals(leader.getUUID())) {
			trail = new LeaderTrail(leader.getUUID());
			TRAILS.put(cart, trail);
		}
		trail.record(leader.position(), SPACING + 3.0, cart.position());
		Vec3 target = trail.pointBehind(SPACING, cart.position());

		// Close the gap to the target, plus keep pace with the leader. The leader's pace is how far
		// it actually moved along its track this tick:
		//  - not its velocity: vanilla moves a minecart with a rider only three quarters of its
		//    velocity, so a ridden engine's velocity overstates its speed (the car behind crept up
		//    and overlapped it);
		//  - and only the part along the track: leaving a corner, vanilla snaps a cart sideways
		//    back onto the rail, and copying that snap jerked each car behind backwards in turn.
		Vec3 moved = new Vec3(leader.getX() - leader.xo, 0.0, leader.getZ() - leader.zo);
		Vec3 along = trail.targetDirection;
		Vec3 head = trail.headDirection();
		double pace = moved.dot(head != null ? head : along);
		double vx = (target.x - cart.getX()) * CATCH_UP + along.x * pace;
		double vz = (target.z - cart.getZ()) * CATCH_UP + along.z * pace;
		double speed = Math.sqrt(vx * vx + vz * vz);
		if (speed > MAX_FOLLOW_SPEED) {
			vx *= MAX_FOLLOW_SPEED / speed;
			vz *= MAX_FOLLOW_SPEED / speed;
		}
		if (cart.isVehicle()) {
			// Same rule for a follower with a rider: ask for a bit more to get the distance we want.
			vx /= RIDDEN_SPEED_FACTOR;
			vz /= RIDDEN_SPEED_FACTOR;
		}
		cart.setDeltaMovement(vx, cart.getDeltaMovement().y, vz);
	}

	/** Takes one piece of fuel from a chest or hopper minecart coupled directly behind the engine. */
	public static void shovelFuelFromTender(LocomotiveEntity engine) {
		AbstractMinecart tender = followerOf(engine);
		if (!isTender(tender) || !(tender instanceof Container container)) {
			return;
		}
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			int value = engine.fuelValue(stack);
			if (value > 0 && engine.hasRoomFor(value)) {
				container.removeItem(slot, 1);
				engine.addFuelUnits(value);
				return;
			}
		}
	}

	/**
	 * Only a coal wagon, a chest minecart or a hopper minecart serves as a tender. A goods wagon
	 * coupled behind the engine is cargo, and the engine leaves it alone.
	 */
	public static boolean isTender(AbstractMinecart cart) {
		if (cart == null) {
			return false;
		}
		if (cart.getType() == ModEntities.COAL_WAGON) {
			return true;
		}
		net.minecraft.resources.Identifier id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(cart.getType());
		return id.getNamespace().equals("minecraft") && (id.getPath().equals("chest_minecart") || id.getPath().equals("hopper_minecart"));
	}
}
