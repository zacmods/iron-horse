package com.zacmods.ironhorse.train;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;

/**
 * Remembers when goods were last moved into or out of each wagon, so a box van can open its
 * doors and an automatic train can wait at the platform until loading is finished.
 * Server thread only.
 */
public final class FreightActivity {
	private static final Map<AbstractMinecart, Long> LAST_WORKED = new WeakHashMap<>();

	private FreightActivity() {
	}

	public static void markWorked(AbstractMinecart wagon, long gameTime) {
		LAST_WORKED.put(wagon, gameTime);
	}

	public static boolean workedWithin(AbstractMinecart wagon, long gameTime, int ticks) {
		Long last = LAST_WORKED.get(wagon);
		return last != null && gameTime - last <= ticks;
	}

	/** True if goods moved in or out of any car of the engine's train in the last {@code ticks}. */
	public static boolean trainWorkedWithin(AbstractMinecart engine, long gameTime, int ticks) {
		AbstractMinecart car = engine;
		for (int i = 0; i < 64 && car != null; i++) {
			if (workedWithin(car, gameTime, ticks)) {
				return true;
			}
			car = Couplings.followerOf(car);
		}
		return false;
	}
}
