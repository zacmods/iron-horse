package com.zacmods.ironhorse.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.MinecartChest;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import com.zacmods.ironhorse.registry.ModBlocks;
import com.zacmods.ironhorse.registry.ModItems;

/**
 * The coal wagon: a tender with one row of storage. Coupled directly behind a steam or diesel
 * engine, the engine takes fuel from it as it needs it. Right-click it to fill it by hand; the
 * coaling stage, goods loaders and hoppers fill it too.
 */
public class TenderWagonEntity extends MinecartChest {
	public static final int SIZE = 9;

	public TenderWagonEntity(EntityType<? extends MinecartChest> type, Level level) {
		super(type, level);
	}

	@Override
	public BlockState getDefaultDisplayBlockState() {
		return ModBlocks.COAL_WAGON_BODY.defaultBlockState();
	}

	/** MinecartChest sits its chest higher; keep the plain minecart's offset. */
	@Override
	public int getDefaultDisplayOffset() {
		return 6;
	}

	@Override
	public AbstractMinecart.Type getMinecartType() {
		return AbstractMinecart.Type.CHEST;
	}

	@Override
	public int getContainerSize() {
		return SIZE;
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
		return new ChestMenu(MenuType.GENERIC_9x1, id, inventory, this, 1);
	}

	@Override
	protected Item getDropItem() {
		return ModItems.COAL_WAGON;
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(ModItems.COAL_WAGON);
	}
}
