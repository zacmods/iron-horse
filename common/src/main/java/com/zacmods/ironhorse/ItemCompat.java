package com.zacmods.ironhorse;

import org.jspecify.annotations.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Item helpers that newer Minecraft has built in. On 1.20.1 an item's custom name lives in its NBT
 * and there is no {@code ItemStack.consume}.
 */
public final class ItemCompat {
	private ItemCompat() {
	}

	/** The name the stack was given in an anvil (or by the mod), or null if it has none. */
	public static @Nullable Component customName(ItemStack stack) {
		return stack.hasCustomHoverName() ? stack.getHoverName() : null;
	}

	public static void setCustomName(ItemStack stack, Component name) {
		stack.setHoverName(name);
	}

	/** Uses up {@code count} of the stack, unless the player is in creative mode. */
	public static void consume(ItemStack stack, int count, @Nullable Player player) {
		if (player == null || !player.getAbilities().instabuild) {
			stack.shrink(count);
		}
	}
}
