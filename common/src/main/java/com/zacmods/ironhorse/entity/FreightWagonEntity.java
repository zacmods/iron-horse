package com.zacmods.ironhorse.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.zacmods.ironhorse.block.FreightBodyBlock;
import com.zacmods.ironhorse.registry.ModBlocks;
import com.zacmods.ironhorse.registry.ModEntities;
import com.zacmods.ironhorse.registry.ModItems;
import com.zacmods.ironhorse.train.FreightActivity;

/**
 * Goods wagons: an open wagon, a container flat, a box van and a mail van. Each is a container on wheels,
 * opened with a right-click like a chest minecart, and works with hoppers and the goods loader
 * and unloader. What you see shows the load: crates pile up in the open wagon, containers
 * appear on the flat, and the box van's doors slide open while it's being worked.
 */
public class FreightWagonEntity extends MinecartChest {
	/** 0 to 4: how full (open wagon and container flat), or doors open (box van, 0 or 1). */
	private static final EntityDataAccessor<Integer> DATA_LOAD =
			SynchedEntityData.defineId(FreightWagonEntity.class, EntityDataSerializers.INT);

	/** Box van doors stay open this long after goods last moved. */
	private static final int DOORS_OPEN_TICKS = 40;

	public FreightWagonEntity(EntityType<? extends MinecartChest> type, Level level) {
		super(type, level);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_LOAD, 0);
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide() && this.tickCount % 5 == 0) {
			int load = this.hasDoors()
					? (FreightActivity.workedWithin(this, this.level().getGameTime(), DOORS_OPEN_TICKS) ? 1 : 0)
					: loadLevel(this);
			if (load != this.entityData.get(DATA_LOAD)) {
				this.entityData.set(DATA_LOAD, load);
			}
		}
	}

	/** Box vans and mail vans show open doors rather than their load. */
	private boolean hasDoors() {
		return this.getType() == ModEntities.BOX_VAN || this.getType() == ModEntities.MAIL_VAN;
	}

	/** 0 when empty, otherwise 1 to 4 by how full the wagon is (any goods at all show as 1). */
	public static int loadLevel(Container container) {
		float fill = fillFraction(container);
		return fill <= 0.0F ? 0 : Math.clamp(Mth.ceil(fill * 4.0F), 1, 4);
	}

	/** How full a container is, 0 to 1, counting how full each stack is (as comparators do). */
	public static float fillFraction(Container container) {
		int size = container.getContainerSize();
		if (size == 0) {
			return 0.0F;
		}
		float sum = 0.0F;
		for (int slot = 0; slot < size; slot++) {
			ItemStack stack = container.getItem(slot);
			if (!stack.isEmpty()) {
				sum += (float) stack.getCount() / Math.min(container.getMaxStackSize(), stack.getMaxStackSize());
			}
		}
		return sum / size;
	}

	/** The load level as the client last heard it. */
	public int getLoad() {
		return this.entityData.get(DATA_LOAD);
	}

	private Block body() {
		EntityType<?> type = this.getType();
		if (type == ModEntities.CONTAINER_FLAT) {
			return ModBlocks.CONTAINER_FLAT_BODY;
		}
		if (type == ModEntities.BOX_VAN) {
			return ModBlocks.BOX_VAN_BODY;
		}
		if (type == ModEntities.MAIL_VAN) {
			return ModBlocks.MAIL_VAN_BODY;
		}
		return ModBlocks.GOODS_WAGON_BODY;
	}

	@Override
	public BlockState getDefaultDisplayBlockState() {
		return this.body().defaultBlockState().setValue(FreightBodyBlock.LOAD, Math.clamp(this.getLoad(), 0, 4));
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
		// Container minecarts hold at most 36 stacks.
		return this.getType() == ModEntities.CONTAINER_FLAT ? 36 : 27;
	}

	@Override
	protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
		if (this.getContainerSize() == 36) {
			return new ChestMenu(MenuType.GENERIC_9x4, id, inventory, this, 4);
		}
		return ChestMenu.threeRows(id, inventory, this);
	}

	@Override
	protected Item getDropItem() {
		EntityType<?> type = this.getType();
		if (type == ModEntities.CONTAINER_FLAT) {
			return ModItems.CONTAINER_FLAT;
		}
		if (type == ModEntities.BOX_VAN) {
			return ModItems.BOX_VAN;
		}
		if (type == ModEntities.MAIL_VAN) {
			return ModItems.MAIL_VAN;
		}
		return ModItems.GOODS_WAGON;
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(this.getDropItem());
	}
}
