package com.zacmods.ironhorse.train;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import com.zacmods.ironhorse.entity.LocomotiveEntity;

/**
 * A one-line reminder of the controls, in chat, the first few times a player climbs into an
 * engine's cab. The keys shown are the player's own bindings (vanilla keybind text), so a
 * rebound key reads correctly. How many times a player has seen it is kept as player tags,
 * which save with the player.
 */
public final class CabHints {
	/** How many times each player is shown the hint. */
	public static final int TIMES = 3;
	private static final String TAG = "zacs_ironhorse.cab_hint_";

	private CabHints() {
	}

	/** A player has just taken the controls of this engine. Shows the hint if they're still due one. */
	public static void onBoard(ServerPlayer player, LocomotiveEntity engine) {
		for (int n = 1; n <= TIMES; n++) {
			if (player.addTag(TAG + n)) {
				player.sendSystemMessage(hint(engine));
				return;
			}
		}
	}

	private static MutableComponent key(String mapping) {
		return Component.keybind(mapping).withStyle(ChatFormatting.YELLOW);
	}

	public static Component hint(LocomotiveEntity engine) {
		Component sound = Component.translatable(engine.getKind() == LocomotiveEntity.Kind.STEAM
				? "message.zacs_ironhorse.cab_hint_whistle" : "message.zacs_ironhorse.cab_hint_horn");
		return Component.translatable("message.zacs_ironhorse.cab_hint",
				key("key.forward"), key("key.back"), key("key.jump"), sound, key("key.sneak"))
				.withStyle(ChatFormatting.GRAY);
	}
}
