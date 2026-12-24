package com.zacmods.ironhorse.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Puts a rail vehicle on the rail it's used on, as a minecart item does. On 1.21.1 the vanilla
 * minecart item can only make vanilla's own kinds of minecart, so the mod has its own.
 */
public class RailVehicleItem extends Item {
	private final EntityType<? extends AbstractMinecart> type;

	public RailVehicleItem(EntityType<? extends AbstractMinecart> type, Properties properties) {
		super(properties);
		this.type = type;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState rail = level.getBlockState(pos);
		if (!rail.is(BlockTags.RAILS)) {
			return InteractionResult.FAIL;
		}
		ItemStack stack = context.getItemInHand();
		if (level instanceof ServerLevel server) {
			AbstractMinecart vehicle = this.type.create(server);
			if (vehicle == null) {
				return InteractionResult.FAIL;
			}
			// Half a block higher on a sloping rail, as vanilla places minecarts.
			double lift = rail.getBlock() instanceof BaseRailBlock railBlock
					&& rail.getValue(railBlock.getShapeProperty()).isAscending() ? 0.5 : 0.0;
			vehicle.moveTo(pos.getX() + 0.5, pos.getY() + 0.0625 + lift, pos.getZ() + 0.5, 0.0F, 0.0F);
			Component name = stack.get(DataComponents.CUSTOM_NAME);
			if (name != null) {
				vehicle.setCustomName(name);
			}
			server.addFreshEntity(vehicle);
			server.gameEvent(GameEvent.ENTITY_PLACE, pos, GameEvent.Context.of(context.getPlayer(), server.getBlockState(pos.below())));
		}
		stack.shrink(1);
		return InteractionResult.sidedSuccess(level.isClientSide());
	}
}
