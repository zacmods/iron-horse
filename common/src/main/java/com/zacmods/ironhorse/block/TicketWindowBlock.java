package com.zacmods.ironhorse.block;

import net.minecraft.world.ItemInteractionResult;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import com.zacmods.ironhorse.train.StationNames;

/**
 * A barred ticket office window that hangs on a wall. Hand it a piece of paper and it gives
 * back a ticket to the nearest station (a renamed paper, just a keepsake).
 */
public class TicketWindowBlock extends DecorativeFacingBlock {
	public TicketWindowBlock(Properties properties) {
		super(properties, FacingShapes.of(0, 0, 11, 16, 16, 16), false);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hitResult) {
		if (!stack.is(Items.PAPER) || stack.has(DataComponents.CUSTOM_NAME)) {
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}
		if (!level.isClientSide()) {
			ItemStack ticket = makeTicket(StationNames.nearest(level, pos));
			stack.consume(1, player);
			if (!player.getInventory().add(ticket)) {
				level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY(), player.getZ(), ticket));
			}
			level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.6F, 1.6F);
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide());
	}

	/** A paper named "Ticket to NAME", or "Platform Ticket" with no station nearby. */
	public static ItemStack makeTicket(String station) {
		ItemStack ticket = new ItemStack(Items.PAPER);
		Component name = station == null
				? Component.translatable("item.zacs_ironhorse.platform_ticket")
				: Component.translatable("item.zacs_ironhorse.ticket_to", station);
		ticket.set(DataComponents.CUSTOM_NAME, name.copy().withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GOLD)));
		return ticket;
	}
}
