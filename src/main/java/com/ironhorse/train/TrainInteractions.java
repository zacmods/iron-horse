package com.ironhorse.train;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;

import com.ironhorse.entity.LocomotiveEntity;
import com.ironhorse.registry.ModItems;

/** Right-click handling for the coupler and for fuelling locomotives. */
public final class TrainInteractions {
	/** Player UUID to the UUID of the cart they selected first with the coupler. */
	private static final Map<UUID, UUID> PENDING = new HashMap<>();

	private TrainInteractions() {
	}

	public static void init() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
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
			if (cart instanceof LocomotiveEntity engine && LocomotiveEntity.fuelValue(stack) > 0) {
				return fuel(player, level, hand, engine, stack);
			}
			if (cart instanceof LocomotiveEntity engine && stack.isEmpty() && player.isShiftKeyDown()) {
				return turnAround(player, level, engine);
			}
			return InteractionResult.PASS;
		});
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
			player.sendOverlayMessage(Component.translatable("message.ironhorse.fuel_full").withStyle(ChatFormatting.YELLOW));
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
			say(player, "message.ironhorse.auto_on", ChatFormatting.AQUA);
		} else {
			level.playSound(null, engine.getX(), engine.getY(), engine.getZ(), SoundEvents.COMPARATOR_CLICK, SoundSource.NEUTRAL, 1.0F, 0.6F);
			say(player, "message.ironhorse.auto_off", ChatFormatting.YELLOW);
		}
		return InteractionResult.SUCCESS;
	}

	/** Sneak-use with an empty hand turns a stopped engine end for end. */
	private static InteractionResult turnAround(Player player, Level level, LocomotiveEntity engine) {
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (engine.turnAround(player.getLookAngle())) {
			level.playSound(null, engine.getX(), engine.getY(), engine.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 1.0F, 0.7F);
			say(player, "message.ironhorse.turned_around", ChatFormatting.GREEN);
		} else {
			say(player, "message.ironhorse.stop_to_turn", ChatFormatting.YELLOW);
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
				level.playSound(null, cart.getX(), cart.getY(), cart.getZ(), SoundEvents.CHAIN_HIT, SoundSource.NEUTRAL, 1.0F, 0.8F);
				say(player, "message.ironhorse.uncoupled", ChatFormatting.YELLOW);
			} else {
				say(player, "message.ironhorse.not_coupled", ChatFormatting.GRAY);
			}
			return InteractionResult.SUCCESS;
		}

		UUID firstId = PENDING.get(player.getUUID());
		Entity first = firstId == null ? null : level.getEntity(firstId);

		if (!(first instanceof AbstractMinecart leader) || leader.isRemoved() || leader == cart) {
			// Start a new coupling: this cart will be the one in front.
			PENDING.put(player.getUUID(), cart.getUUID());
			level.playSound(null, cart.getX(), cart.getY(), cart.getZ(), SoundEvents.CHAIN_HIT, SoundSource.NEUTRAL, 0.8F, 1.3F);
			say(player, "message.ironhorse.selected", ChatFormatting.AQUA);
			return InteractionResult.SUCCESS;
		}

		PENDING.remove(player.getUUID());
		AbstractMinecart follower = cart;

		if (leader.distanceTo(follower) > Couplings.MAX_COUPLE_DISTANCE) {
			say(player, "message.ironhorse.too_far", ChatFormatting.RED);
		} else if (Couplings.leaderOf(follower) != null) {
			say(player, "message.ironhorse.already_has_leader", ChatFormatting.RED);
		} else if (Couplings.followerOf(leader) != null) {
			say(player, "message.ironhorse.already_has_follower", ChatFormatting.RED);
		} else if (Couplings.isAhead(leader, follower)) {
			say(player, "message.ironhorse.loop", ChatFormatting.RED);
		} else {
			Couplings.couple(leader, follower);
			level.playSound(null, follower.getX(), follower.getY(), follower.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.NEUTRAL, 1.0F, 1.0F);
			say(player, "message.ironhorse.coupled", ChatFormatting.GREEN);
		}
		return InteractionResult.SUCCESS;
	}

	private static void say(Player player, String key, ChatFormatting color) {
		player.sendOverlayMessage(Component.translatable(key).withStyle(color));
	}
}
