package com.zacmods.ironhorse.train;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.zacmods.ironhorse.entity.WagonEntity;

/**
 * Villagers and pets riding in coaches. One passenger per car, as with any minecart.
 * <ul>
 * <li>A villager who walks into an empty coach (or caboose) gets in.</li>
 * <li>A tame pet gets in by itself only when its owner is riding the same train, so pets
 * follow you aboard but don't jump into every coach they pass.</li>
 * <li>Any animal you're leading on a lead gets in when you right-click an empty coach (with an
 * empty hand or a lead in it); you get the lead back.</li>
 * <li>Sneak-right-click a coach with an empty hand to let its animal or villager off.</li>
 * </ul>
 * Hostile mobs never board, and coal, log and goods wagons and engines never take mobs.
 */
public final class Passengers {
	/** How far away a mob on your lead can be when you send it aboard. */
	private static final double LEAD_REACH = 10.0;
	/** How far away an owner riding the train can be for a pet to follow them aboard. */
	private static final double OWNER_REACH = 24.0;
	/** After being let off, a mob won't walk back aboard for this long (30 seconds). */
	private static final long LET_OFF_COOLDOWN_TICKS = 600;
	/** Game time each mob was last let off. Server thread only; forgotten with the mob. */
	private static final Map<Entity, Long> LET_OFF = new WeakHashMap<>();

	private Passengers() {
	}

	private static boolean isEmptyCoach(AbstractMinecart cart) {
		return cart instanceof WagonEntity wagon && wagon.carriesPassengers() && !cart.isVehicle() && !cart.isRemoved();
	}

	/** Whether {@code other}, having walked into {@code cart}, should climb in. */
	public static boolean mayWalkAboard(AbstractMinecart cart, Entity other) {
		if (!isEmptyCoach(cart) || other.isPassenger() || other.isVehicle() || !other.isAlive()) {
			return false;
		}
		Long offAt = LET_OFF.get(other);
		if (offAt != null && cart.level().getGameTime() - offAt < LET_OFF_COOLDOWN_TICKS) {
			return false;
		}
		if (other instanceof AbstractVillager) {
			return true;
		}
		if (other instanceof TamableAnimal pet && pet.isTame() && !pet.isOrderedToSit()) {
			return ownerRidesTrain(pet, cart);
		}
		return false;
	}

	private static boolean ownerRidesTrain(TamableAnimal pet, AbstractMinecart cart) {
		List<Player> riders = cart.level().getEntitiesOfClass(Player.class, cart.getBoundingBox().inflate(OWNER_REACH),
				player -> player.getVehicle() instanceof AbstractMinecart && pet.getOwner() == player);
		for (Player owner : riders) {
			if (sameTrain((AbstractMinecart) owner.getVehicle(), cart)) {
				return true;
			}
		}
		return false;
	}

	/** The front car of the train this cart is in (the cart itself if it isn't coupled). */
	private static AbstractMinecart head(AbstractMinecart cart) {
		AbstractMinecart current = cart;
		for (int i = 0; i < 128; i++) {
			AbstractMinecart leader = Couplings.leaderOf(current);
			if (leader == null) {
				break;
			}
			current = leader;
		}
		return current;
	}

	public static boolean sameTrain(AbstractMinecart a, AbstractMinecart b) {
		return a == b || head(a) == head(b);
	}

	/** Mobs on this player's lead that could ride: anything but hostile mobs. Nearest first. */
	public static List<Mob> ledBy(Player player) {
		List<Mob> led = new ArrayList<>(player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(LEAD_REACH),
				mob -> mob.isAlive() && mob.getType().getCategory() != MobCategory.MONSTER && !mob.isPassenger() && mob.getLeashHolder() == player));
		led.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(player)));
		return led;
	}

	/**
	 * The player right-clicked {@code cart} with an empty hand while leading mobs. Puts the
	 * nearest one in and hands back its lead. Returns true if one got in. Server side only.
	 */
	public static boolean boardLed(Player player, AbstractMinecart cart, List<Mob> led) {
		if (!isEmptyCoach(cart)) {
			return false;
		}
		for (Mob mob : led) {
			if (!mob.startRiding(cart)) {
				continue;
			}
			if (mob.isLeashed()) {
				mob.removeLeash();
				if (!player.getAbilities().instabuild) {
					ItemStack lead = new ItemStack(Items.LEAD);
					if (!player.getInventory().add(lead)) {
						player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), lead));
					}
				}
			}
			return true;
		}
		return false;
	}

	/** Lets every animal and villager off this car (players stay). Returns how many got off. */
	public static int letOff(AbstractMinecart cart) {
		int count = 0;
		for (Entity rider : List.copyOf(cart.getPassengers())) {
			if (!(rider instanceof Player)) {
				rider.stopRiding();
				LET_OFF.put(rider, cart.level().getGameTime());
				count++;
			}
		}
		return count;
	}

	/** Whether this car has an animal or villager aboard. */
	public static boolean hasMobAboard(AbstractMinecart cart) {
		for (Entity rider : cart.getPassengers()) {
			if (!(rider instanceof Player)) {
				return true;
			}
		}
		return false;
	}
}
