package com.zacmods.ironhorse.train;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.phys.Vec3;

/**
 * What goods loaders and unloaders are doing to each wagon, so a box van can open its doors and
 * an automatic train knows whether to wait, edge forward to the next wagon, or leave.
 * Server thread only; nothing here is saved.
 */
public final class FreightActivity {
	/** How a loader or unloader is getting on with the wagon under its chute. */
	public enum Progress {
		/** Goods moved this time. */
		WORKING,
		/** This wagon is finished: full (loader) or emptied of what this chute moves (unloader). */
		DONE,
		/** The store can't keep up: nothing left to load, or no room left to unload into. */
		STUCK
	}

	/** The last time a chute looked at a wagon. */
	private record Visit(BlockPos chute, long time, Progress progress, boolean hold) {
	}

	/** A visit counts as current for this long; loaders look every 4 ticks. */
	private static final int VISIT_TICKS = 10;

	private static final Map<AbstractMinecart, Long> LAST_WORKED = new WeakHashMap<>();
	private static final Map<AbstractMinecart, Visit> VISITS = new WeakHashMap<>();

	private FreightActivity() {
	}

	public static void markWorked(AbstractMinecart wagon, long gameTime) {
		LAST_WORKED.put(wagon, gameTime);
	}

	/** A chute over {@code chute} (the track block) looked at the wagon. */
	public static void markVisit(AbstractMinecart wagon, BlockPos chute, long gameTime, Progress progress, boolean hold) {
		VISITS.put(wagon, new Visit(chute.immutable(), gameTime, progress, hold));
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

	/** True if a chute set to "wait until full / empty" has a car of this train that isn't finished. */
	public static boolean trainHeld(AbstractMinecart engine, long gameTime) {
		AbstractMinecart car = engine;
		for (int i = 0; i < 64 && car != null; i++) {
			Visit visit = VISITS.get(car);
			if (visit != null && gameTime - visit.time() <= VISIT_TICKS && visit.hold() && visit.progress() != Progress.DONE) {
				return true;
			}
			car = Couplings.followerOf(car);
		}
		return false;
	}

	/**
	 * Loading run: true if a chute has finished the car under it and moving the train one car
	 * length the way {@code travel} points would bring another goods car of the train under it.
	 */
	public static boolean nextCarWaiting(AbstractMinecart engine, long gameTime, Vec3 travel) {
		java.util.List<AbstractMinecart> cars = new java.util.ArrayList<>();
		AbstractMinecart car = engine;
		for (int i = 0; i < 64 && car != null; i++) {
			cars.add(car);
			car = Couplings.followerOf(car);
		}
		for (AbstractMinecart under : cars) {
			Visit visit = VISITS.get(under);
			if (visit == null || gameTime - visit.time() > VISIT_TICKS || visit.progress() != Progress.DONE) {
				continue;
			}
			double chuteAlong = Vec3.atCenterOf(visit.chute()).dot(travel);
			for (AbstractMinecart other : cars) {
				if (other != under && other instanceof Container && other.position().dot(travel) < chuteAlong - 0.85) {
					return true;
				}
			}
		}
		return false;
	}
}
