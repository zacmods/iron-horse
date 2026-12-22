package com.zacmods.ironhorse.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.zacmods.ironhorse.registry.ModBlocks;
import com.zacmods.ironhorse.registry.ModEntities;
import com.zacmods.ironhorse.registry.ModItems;

/**
 * Rideable rolling stock: passenger coach, caboose, coal wagon and log wagon. Each is a
 * minecart that shows its own body model and drops its own item. Couple them behind a
 * locomotive with the Train Coupler. One class serves all four; the entity type decides which.
 */
public class WagonEntity extends PaintableMinecart {
	public WagonEntity(EntityType<?> type, Level level) {
		super(type, level);
	}

	/**
	 * Coaches and the caboose: cars that villagers and pets may ride in. Coal and log wagons
	 * carry loads, not passengers.
	 */
	public boolean carriesPassengers() {
		EntityType<?> type = this.getType();
		return type == ModEntities.PASSENGER_COACH || type == ModEntities.DINING_CAR
				|| type == ModEntities.SLEEPING_CAR || type == ModEntities.OBSERVATION_CAR
				|| type == ModEntities.CABOOSE;
	}

	@Override
	public BlockState getDefaultDisplayBlockState() {
		EntityType<?> type = this.getType();
		Block body;
		if (type == ModEntities.PASSENGER_COACH) {
			body = ModBlocks.PASSENGER_COACH_BODY;
		} else if (type == ModEntities.CABOOSE) {
			body = ModBlocks.CABOOSE_BODY;
		} else if (type == ModEntities.COAL_WAGON) {
			body = ModBlocks.COAL_WAGON_BODY;
		} else if (type == ModEntities.DINING_CAR) {
			body = ModBlocks.DINING_CAR_BODY;
		} else if (type == ModEntities.SLEEPING_CAR) {
			body = ModBlocks.SLEEPING_CAR_BODY;
		} else if (type == ModEntities.OBSERVATION_CAR) {
			body = ModBlocks.OBSERVATION_CAR_BODY;
		} else {
			body = ModBlocks.LOG_WAGON_BODY;
		}
		return this.painted(body.defaultBlockState());
	}

	@Override
	public Item getDropItem() {
		EntityType<?> type = this.getType();
		if (type == ModEntities.PASSENGER_COACH) {
			return ModItems.PASSENGER_COACH;
		}
		if (type == ModEntities.CABOOSE) {
			return ModItems.CABOOSE;
		}
		if (type == ModEntities.COAL_WAGON) {
			return ModItems.COAL_WAGON;
		}
		if (type == ModEntities.LOG_WAGON) {
			return ModItems.LOG_WAGON;
		}
		if (type == ModEntities.DINING_CAR) {
			return ModItems.DINING_CAR;
		}
		if (type == ModEntities.SLEEPING_CAR) {
			return ModItems.SLEEPING_CAR;
		}
		if (type == ModEntities.OBSERVATION_CAR) {
			return ModItems.OBSERVATION_CAR;
		}
		return Items.MINECART;
	}
}
