package com.ironhorse.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import com.ironhorse.registry.ModBlocks;
import com.ironhorse.registry.ModEntities;
import com.ironhorse.registry.ModItems;

/**
 * Rideable rolling stock: passenger coach, caboose, coal wagon and log wagon. Each is a
 * minecart that shows its own body model and drops its own item. Couple them behind a
 * locomotive with the Train Coupler. One class serves all four; the entity type decides which.
 */
public class WagonEntity extends Minecart {
	public WagonEntity(EntityType<?> type, Level level) {
		super(type, level);
	}

	@Override
	public BlockState getDefaultDisplayBlockState() {
		EntityType<?> type = this.getType();
		if (type == ModEntities.PASSENGER_COACH) {
			return ModBlocks.PASSENGER_COACH_BODY.defaultBlockState();
		}
		if (type == ModEntities.CABOOSE) {
			return ModBlocks.CABOOSE_BODY.defaultBlockState();
		}
		if (type == ModEntities.COAL_WAGON) {
			return ModBlocks.COAL_WAGON_BODY.defaultBlockState();
		}
		return ModBlocks.LOG_WAGON_BODY.defaultBlockState();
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
		return Items.MINECART;
	}
}
