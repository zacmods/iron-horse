package com.zacmods.ironhorse.train;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import com.zacmods.ironhorse.entity.LocomotiveEntity;
import com.zacmods.ironhorse.entity.PaintableMinecart;
import com.zacmods.ironhorse.entity.WagonEntity;
import com.zacmods.ironhorse.registry.ModItems;

/** Right-click handling for the coupler, fuelling locomotives, and putting animals in coaches. */
public final class TrainInteractions {
	/** Player UUID to the UUID of the cart they selected first with the coupler. */
	private static final Map<UUID, UUID> PENDING = new HashMap<>();

	private TrainInteractions() {
	}

	/** Forgets a half-made coupling when its player leaves. */
	public static void onDisconnect(Player player) {
		PENDING.remove(player.getUUID());
	}

	/**
	 * A player right-clicked an entity. Returns PASS to let the click go on as normal, or the
	 * result of using a coupler, clock, paint, fuel or an empty hand on one of our vehicles.
	 */
	public static InteractionResult onUseEntity(Player player, Level level, InteractionHand hand, Entity entity) {
		if (player.isSpectator() || !(entity instanceof AbstractMinecart cart)) {
			return InteractionResult.PASS;
		}
		ItemStack stack = player.getItemInHand(hand);

		if (stack.is(ModItems.COUPLER)) {
			return useCoupler(player, level, cart);
		}
		if (cart instanceof LocomotiveEntity engine && stack.is(Items.CLOCK)) {
			return toggleAutomatic(player, level, engine);
		}
		if (cart instanceof PaintableMinecart vehicle && vehicle.canBePainted()
				&& (Paints.paintFor(stack) > 0 || stack.is(Items.WATER_BUCKET))) {
			return paint(player, level, vehicle, stack);
		}
		if (cart instanceof LocomotiveEntity engine && engine.fuelValue(stack) > 0) {
			return fuel(player, level, hand, engine, stack);
		}
		if (cart instanceof LocomotiveEntity engine && stack.isEmpty() && player.isShiftKeyDown()) {
			return turnAround(player, level, engine);
		}
		if (cart instanceof WagonEntity coach && coach.carriesPassengers() && (stack.isEmpty() || stack.is(Items.LEAD))) {
			if (player.isShiftKeyDown() && stack.isEmpty() && Passengers.hasMobAboard(coach)) {
				return letOff(player, level, coach);
			}
			if (!player.isShiftKeyDown() && !coach.isVehicle()) {
				List<Mob> led = Passengers.ledBy(player);
				if (!led.isEmpty()) {
					// The animal on your lead gets in rather than you.
					if (!level.isClientSide() && Passengers.boardLed(player, coach, led)) {
						level.playSound(null, coach.getX(), coach.getY(), coach.getZ(), SoundEvents.CHAIN.hitSound().orElseThrow().value(), SoundSource.NEUTRAL, 0.6F, 1.4F);
					}
					return InteractionResult.SUCCESS;
				}
			}
		}
		return InteractionResult.PASS;
	}

	/** Sneak-use with an empty hand lets a coach's animal or villager off. */
	private static InteractionResult letOff(Player player, Level level, WagonEntity coach) {
		if (!level.isClientSide() && Passengers.letOff(coach) > 0) {
			say(player, "message.zacs_ironhorse.passenger_off", ChatFormatting.AQUA);
		}
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult fuel(Player player, Level level, InteractionHand hand, LocomotiveEntity engine, ItemStack stack) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (engine.tryAddFuel(stack)) {
			stack.consume(1, player);
			level.playSound(null, engine.getX(), engine.getY(), engine.getZ(),
					SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.35F, 1.6F);
		} else {
			player.sendOverlayMessage(Component.translatable("message.zacs_ironhorse.fuel_full").withStyle(ChatFormatting.YELLOW));
		}
		return InteractionResult.SUCCESS;
	}

	/**
	 * Right-click an engine or coach with a dye to paint it that colour (uses up the dye), or
	 * with a water bucket to wash it back to its original livery (keeps the water).
	 */
	public static InteractionResult paint(Player player, Level level, PaintableMinecart vehicle, ItemStack stack) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		int paint = Paints.paintFor(stack);
		if (vehicle.getPaint() == paint) {
			return InteractionResult.PASS;
		}
		vehicle.setPaint(paint);
		if (paint > 0) {
			stack.consume(1, player);
			level.playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(), SoundEvents.DYE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
		} else {
			level.playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.8F, 1.2F);
		}
		return InteractionResult.SUCCESS;
	}

	/** Use a clock on an engine to switch automatic running on or off. */
	private static InteractionResult toggleAutomatic(Player player, Level level, LocomotiveEntity engine) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (engine.toggleAutomatic(player.getLookAngle())) {
			level.playSound(null, engine.getX(), engine.getY(), engine.getZ(), SoundEvents.COMPARATOR_CLICK, SoundSource.NEUTRAL, 1.0F, 1.2F);
			say(player, "message.zacs_ironhorse.auto_on", ChatFormatting.AQUA);
		} else {
			level.playSound(null, engine.getX(), engine.getY(), engine.getZ(), SoundEvents.COMPARATOR_CLICK, SoundSource.NEUTRAL, 1.0F, 0.6F);
			say(player, "message.zacs_ironhorse.auto_off", ChatFormatting.YELLOW);
		}
		return InteractionResult.SUCCESS;
	}

	/** Sneak-use with an empty hand turns a stopped engine end for end. */
	private static InteractionResult turnAround(Player player, Level level, LocomotiveEntity engine) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (engine.turnAround(player.getLookAngle())) {
			level.playSound(null, engine.getX(), engine.getY(), engine.getZ(), SoundEvents.CHAIN.placeSound().orElseThrow().value(), SoundSource.NEUTRAL, 1.0F, 0.7F);
			say(player, "message.zacs_ironhorse.turned_around", ChatFormatting.GREEN);
		} else {
			say(player, "message.zacs_ironhorse.stop_to_turn", ChatFormatting.YELLOW);
		}
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult useCoupler(Player player, Level level, AbstractMinecart cart) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		if (player.isShiftKeyDown()) {
			PENDING.remove(player.getUUID());
			if (Couplings.uncoupleAll(cart)) {
				level.playSound(null, cart.getX(), cart.getY(), cart.getZ(), SoundEvents.CHAIN.hitSound().orElseThrow().value(), SoundSource.NEUTRAL, 1.0F, 0.8F);
				say(player, "message.zacs_ironhorse.uncoupled", ChatFormatting.YELLOW);
			} else {
				say(player, "message.zacs_ironhorse.not_coupled", ChatFormatting.GRAY);
			}
			return InteractionResult.SUCCESS;
		}

		UUID firstId = PENDING.get(player.getUUID());
		Entity first = firstId == null ? null : level.getEntity(firstId);

		if (!(first instanceof AbstractMinecart leader) || leader.isRemoved() || leader == cart) {
			// Start a new coupling: this cart will be the one in front.
			PENDING.put(player.getUUID(), cart.getUUID());
			level.playSound(null, cart.getX(), cart.getY(), cart.getZ(), SoundEvents.CHAIN.hitSound().orElseThrow().value(), SoundSource.NEUTRAL, 0.8F, 1.3F);
			say(player, "message.zacs_ironhorse.selected", ChatFormatting.AQUA);
			return InteractionResult.SUCCESS;
		}

		PENDING.remove(player.getUUID());
		AbstractMinecart follower = cart;

		if (leader.distanceTo(follower) > Couplings.MAX_COUPLE_DISTANCE) {
			say(player, "message.zacs_ironhorse.too_far", ChatFormatting.RED);
		} else if (Couplings.leaderOf(follower) != null) {
			say(player, "message.zacs_ironhorse.already_has_leader", ChatFormatting.RED);
		} else if (Couplings.followerOf(leader) != null) {
			say(player, "message.zacs_ironhorse.already_has_follower", ChatFormatting.RED);
		} else if (Couplings.isAhead(leader, follower)) {
			say(player, "message.zacs_ironhorse.loop", ChatFormatting.RED);
		} else {
			Couplings.couple(leader, follower);
			level.playSound(null, follower.getX(), follower.getY(), follower.getZ(), SoundEvents.CHAIN.placeSound().orElseThrow().value(), SoundSource.NEUTRAL, 1.0F, 1.0F);
			say(player, "message.zacs_ironhorse.coupled", ChatFormatting.GREEN);
		}
		return InteractionResult.SUCCESS;
	}

	private static void say(Player player, String key, ChatFormatting color) {
		player.sendOverlayMessage(Component.translatable(key).withStyle(color));
	}
}
