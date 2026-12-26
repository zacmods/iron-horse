package com.zacmods.ironhorse.test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.MixinEnvironment;

import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import com.zacmods.ironhorse.client.RailVehicleRenderer;
import com.zacmods.ironhorse.block.PointsLeverBlock;
import com.zacmods.ironhorse.block.GradientPostBlock;
import com.zacmods.ironhorse.block.LeverFrameBlock;
import com.zacmods.ironhorse.block.MilePostBlock;
import com.zacmods.ironhorse.block.PoweredFacingBlock;
import com.zacmods.ironhorse.block.RailwaySignalBlock;
import com.zacmods.ironhorse.train.LeverLinks;
import com.zacmods.ironhorse.train.StationNames;
import com.zacmods.ironhorse.train.TrainChunkLoading;
import com.zacmods.ironhorse.train.Couplings;
import com.zacmods.ironhorse.train.LoaderSettings;
import com.zacmods.ironhorse.block.StopBoardBlock;
import com.zacmods.ironhorse.block.DepartureBoardBlock;
import com.zacmods.ironhorse.entity.TenderWagonEntity;
import com.zacmods.ironhorse.block.LuggageTrolleyBlockEntity;
import com.zacmods.ironhorse.block.MilkChurnsBlock;
import com.zacmods.ironhorse.block.PlatformCanopyBlock;
import com.zacmods.ironhorse.train.TelegraphWires;
import net.minecraft.world.level.block.FenceBlock;
import com.zacmods.ironhorse.entity.FreightWagonEntity;
import com.zacmods.ironhorse.block.PaintableBodyBlock;
import com.zacmods.ironhorse.block.DepartureBoardBlock;
import com.zacmods.ironhorse.block.TurntableBlock;
import com.zacmods.ironhorse.block.WaterTowerBlock;
import com.zacmods.ironhorse.train.GuideBook;
import com.zacmods.ironhorse.entity.LocomotiveEntity;
import com.zacmods.ironhorse.entity.PaintableMinecart;
import com.zacmods.ironhorse.train.TrainInteractions;
import com.zacmods.ironhorse.registry.ModEntities;
import com.zacmods.ironhorse.registry.ModBlocks;
import com.zacmods.ironhorse.train.Couplings;

/**
 * Starts the real game, builds a small railway, couples a train, drives it with real key
 * presses and takes screenshots. Results are printed with an "IRONHORSE-TEST" prefix.
 */
@SuppressWarnings("UnstableApiUsage")
public class IronHorseClientGameTest implements FabricClientGameTest {
	private final List<String> failures = new ArrayList<>();

	private static void log(String message) {
		System.out.println("IRONHORSE-TEST: " + message);
	}

	private void check(boolean ok, String what) {
		log((ok ? "PASS " : "FAIL ") + what);
		if (!ok) {
			this.failures.add(what);
		}
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);

		try (TestSingleplayerContext singleplayer = context.worldBuilder()
				.adjustSettings(creator -> creator.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			TestServerContext server = singleplayer.getServer();
			singleplayer.getConnection().waitForChunksRender();

			// Forces every mixin to apply now; a missing target method throws here.
			MixinEnvironment.getCurrentEnvironment().audit();
			log("PASS mixins applied");

			this.guideBookTest(context, singleplayer);

			BlockPos o = context.computeOnClient(client -> client.player.blockPosition());
			int x = o.getX();
			int y = o.getY();
			int z = o.getZ();
			int track = z + 5;
			log("origin " + x + " " + y + " " + z);

			buildScene(server, x, y, z, track);
			context.waitTicks(20);
			singleplayer.getConnection().waitForChunksRender();

			// ---------------------------------------------------- the train
			double[] offsets = {0.5, -1.1, -2.7, -4.3, -5.9};
			String[] types = {"locomotive", "coal_wagon", "passenger_coach", "log_wagon", "caboose"};
			for (int i = 0; i < types.length; i++) {
				server.runCommand("summon zacs_ironhorse:%s %.2f %d %.2f".formatted(types[i], x + offsets[i], y, track + 0.5));
			}
			context.waitTicks(10);

			int coupled = server.computeOnServer(s -> {
				ServerLevel level = singleplayer.getConnection().getServerLevel();
				List<AbstractMinecart> carts = level.getEntitiesOfClass(AbstractMinecart.class,
						new AABB(x - 12, y - 2, track - 2, x + 6, y + 3, track + 3), cart -> true);
				carts.sort(Comparator.comparingDouble((AbstractMinecart c) -> c.getX()).reversed());
				for (int i = 1; i < carts.size(); i++) {
					Couplings.couple(carts.get(i - 1), carts.get(i));
				}
				for (AbstractMinecart cart : carts) {
					if (cart instanceof LocomotiveEntity engine) {
						engine.addFuelUnits(LocomotiveEntity.FUEL_PER_COAL * 10);
					}
				}
				return carts.size();
			});
			check(coupled == 5, "five rail vehicles spawned and coupled (found " + coupled + ")");

			// Hotbar full of our items, so the screenshot shows every item icon.
			String[] hotbar = {"locomotive", "passenger_coach", "caboose", "coal_wagon", "log_wagon",
					"coupler", "station_stop_board", "crossing_gate", "platform_lamp"};
			for (int i = 0; i < hotbar.length; i++) {
				server.runCommand("item replace entity @a hotbar.%d with zacs_ironhorse:%s".formatted(i, hotbar[i]));
			}

			// ---------------------------------------------------- still shots
			shot(context, server, "01_train_side", x - 1, y + 1.5, track - 5, 0, 10);
			shot(context, server, "02_train_three_quarter", x + 5, y + 3.5, track - 4, 50, 25);
			shot(context, server, "03_station", x + 18, y + 4, track - 5, -40, 25);
			shot(context, server, "04_level_crossing", x - 12, y + 4, track - 7, 0, 30);
			shot(context, server, "05_lineside", x + 7, y + 2, track - 6, 20, 15);
			context.getInput().pressKey(InputConstants.KEY_F1); // show the HUD again
			shot(context, server, "06_hotbar_icons", x - 1, y + 1.5, track - 5, 0, 10);

			// ---------------------------------------------------- drive it
			server.runCommand("tp @a %.1f %d %.1f -90 10".formatted(x + 0.5, y + 1, track + 0.5));
			context.waitTicks(5);
			server.runCommand("ride @p mount @e[type=zacs_ironhorse:locomotive,limit=1]");
			context.waitTicks(10);
			boolean riding = context.computeOnClient(client -> client.player.getVehicle() instanceof LocomotiveEntity);
			check(riding, "player is riding the locomotive");

			context.getInput().lookAt(-90.0F, 10.0F); // look east, along the track
			context.waitTicks(5);
			double startX = engineX(singleplayer);
			for (int i = 0; i < 3; i++) {
				context.getInput().holdKeyFor(options -> options.keyUp, 3);
				context.waitTicks(4);
			}
			context.waitTicks(60);
			double movedX = engineX(singleplayer);
			check(movedX - startX > 3.0, "throttle moves the train east (moved %.2f blocks)".formatted(movedX - startX));
			context.takeScreenshot("07_driving_first_person");

			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(5);
			context.takeScreenshot("08_driving_third_person");

			checkCouplings(singleplayer);

			// ---------------------------------------------------- station stop
			try {
				int waited = server.waitFor(s -> {
					LocomotiveEntity engine = engine(singleplayer);
					Vec3 v = engine.getDeltaMovement();
					return engine.getX() > x + 20 && v.x * v.x + v.z * v.z < 1.0E-6;
				}, 600);
				double stopX = engineX(singleplayer);
				check(stopX > x + 24 && stopX < x + 33, "train stops at the station board near x+28 (stopped at x+%.1f after %d ticks)".formatted(stopX - x, waited));
			} catch (AssertionError | RuntimeException e) {
				check(false, "train stops at the station board (" + e.getMessage() + ")");
			}
			context.waitTicks(5);
			context.takeScreenshot("09_arrived_third_person");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

			// Facing: after driving east the engine's yaw should put its front east (yaw 180 in our scheme).
			float yaw = server.computeOnServer(s -> engine(singleplayer).getYRot());
			log("engine yaw after driving east: " + yaw);

			// ---------------------------------------------------- the train at the platform, from the side
			server.runCommand("ride @p dismount");
			context.waitTicks(5);
			context.getInput().pressKey(InputConstants.KEY_F1);
			double ex = engineX(singleplayer);
			shot(context, server, "10_at_platform_side", ex - 2, y + 2, track - 5, 0, 12);
			shot(context, server, "11_at_platform_front", ex + 5, y + 2.5, track + 0.5, 90, 15);
			context.getInput().pressKey(InputConstants.KEY_F1);

			// ---------------------------------------------------- the view from every vehicle
			// the coal wagon is a tender now: right-clicking it opens its storage, so nobody rides it
			String[] seats = {"locomotive", "passenger_coach", "log_wagon", "caboose"};
			for (int i = 0; i < seats.length; i++) {
				String seat = seats[i];
				server.runCommand("ride @p dismount");
				context.waitTicks(3);
				server.runCommand("execute as @p at @s run ride @s mount @e[type=zacs_ironhorse:%s,limit=1,sort=nearest]".formatted(seat));
				context.waitTicks(10);
				context.getInput().lookAt(-90.0F, 5.0F);
				context.waitTicks(5);
				double eye = context.computeOnClient(client -> client.player.getVehicle() == null ? -1.0
						: client.player.getEyeY() - client.player.getVehicle().getY());
				// Vanilla minecart riders sit with their eyes about 1.2 blocks up; roofs start around 1.6.
				check(eye > 0.9 && eye < 1.4, "rider eye height in the %s is %.3f (vanilla minecart ~1.21)".formatted(seat, eye));
				if (seat.equals("locomotive")) {
					boolean cabView = context.computeOnClient(client -> client.player.getVehicle() instanceof LocomotiveEntity engine
							&& engine.getDisplayBlockState().is(ModBlocks.LOCOMOTIVE_CAB_VIEW));
					check(cabView, "driver sees the cab view of the locomotive in first person");
				}
				context.takeScreenshot("%02d_first_person_%s".formatted(12 + i, seat));
			}
			server.runCommand("ride @p dismount");
			context.waitTicks(5);

			this.loopTest(context, singleplayer, x, y, z);
			this.signalTest(context, singleplayer, x, y, z + 50);
			this.shuttleTest(context, singleplayer, x, y, z + 58);
			this.pointsLeverTest(context, singleplayer, x, y, z + 66);
			this.freightLoaderTest(context, singleplayer, x, y, z + 74);
			this.freightLineupTest(context, singleplayer, x, y, z + 80);
			this.freightRunTest(context, singleplayer, x, y, z + 86);
			this.engineKindsTest(context, singleplayer, x, y, z + 94);
			this.paintAndCoachesTest(context, singleplayer, x, y, z + 102);
			this.coalingAndWaterTest(context, singleplayer, x, y, z + 110);
			this.bridgeAndTunnelTest(context, singleplayer, x, y, z + 118);
			this.departureBoardTest(context, singleplayer, x, y, z + 126);
			this.turntableTest(context, singleplayer, x, y, z + 134);
			this.linesideTest(context, singleplayer, x, y, z + 150);
			this.stationDressingTest(context, singleplayer, x, y, z + 170);
			this.tenderTest(context, singleplayer, x, y, z + 200);
			this.stopBoardTest(context, singleplayer, x, y, z + 206);
			this.stalledTest(context, singleplayer, x, y, z + 214);
			this.loadingRunTest(context, singleplayer, x, y, z + 222);
			this.chuteFilterTest(context, singleplayer, x, y, z + 230);
			this.waitUntilFullTest(context, singleplayer, x, y, z + 238);
			server.runCommand("kill @e[tag=ih14]");
			this.hillTest(context, singleplayer, x, y, z + 246);
			server.runCommand("kill @e[tag=ih14]");
			this.nextTrackTest(context, singleplayer, x, y, z + 254);
			server.runCommand("kill @e[tag=ih14]");
			this.saveAndReloadTest(context, singleplayer, x, y, z + 142);
			this.linesideAfterReloadTest(context, singleplayer);
			this.stationAfterReloadTest(context, singleplayer);
			this.chunkLoadingTest(context, singleplayer, x, y, z + 400);
		}

		if (!this.failures.isEmpty()) {
			throw new AssertionError("Iron Horse checks failed: " + this.failures);
		}
		log("ALL CHECKS PASSED");
	}

	/**
	 * An oval with four curves. A four-car train laps it at full throttle while we sample:
	 * the engine must always be drawn front-first, keep its speed through curves, and stay
	 * coupled. Then the engine is turned around and must drive the other way.
	 */
	private void loopTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int z) {
		TestServerContext server = singleplayer.getServer();
		int a = x - 10;
		int b = x + 30;
		int c = z + 20;
		int d = z + 36;
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(a + 1, y, c, b - 1, y, c));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(a + 1, y, d, b - 1, y, d));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=north_south]".formatted(a, y, c + 1, a, y, d - 1));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=north_south]".formatted(b, y, c + 1, b, y, d - 1));
		server.runCommand("setblock %d %d %d minecraft:rail[shape=south_east]".formatted(a, y, c));
		server.runCommand("setblock %d %d %d minecraft:rail[shape=south_west]".formatted(b, y, c));
		server.runCommand("setblock %d %d %d minecraft:rail[shape=north_west]".formatted(b, y, d));
		server.runCommand("setblock %d %d %d minecraft:rail[shape=north_east]".formatted(a, y, d));
		context.waitTicks(5);

		String[] types = {"locomotive", "coal_wagon", "passenger_coach", "caboose"};
		double[] xs = {x + 6.5, x + 4.9, x + 3.3, x + 1.7};
		for (int i = 0; i < types.length; i++) {
			server.runCommand("summon zacs_ironhorse:%s %.2f %d %.2f".formatted(types[i], xs[i], y, c + 0.5));
		}
		context.waitTicks(10);
		AABB loop = new AABB(a - 2, y - 2, c - 2, b + 2, y + 3, d + 2);
		int cars = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			List<AbstractMinecart> carts = level.getEntitiesOfClass(AbstractMinecart.class, loop, cart -> true);
			carts.sort(Comparator.comparingDouble((AbstractMinecart cart) -> cart.getX()).reversed());
			for (int i = 1; i < carts.size(); i++) {
				Couplings.couple(carts.get(i - 1), carts.get(i));
			}
			for (AbstractMinecart cart : carts) {
				if (cart instanceof LocomotiveEntity engine) {
					engine.addFuelUnits(LocomotiveEntity.FUEL_PER_COAL * 10);
				}
			}
			return carts.size();
		});
		check(cars == 4, "loop train spawned and coupled (found " + cars + ")");

		server.runCommand("tp @a %.1f %d %.1f -90 10".formatted(x + 6.5, y + 1, c + 0.5));
		context.waitTicks(5);
		server.runCommand("execute as @p at @s run ride @s mount @e[type=zacs_ironhorse:locomotive,limit=1,sort=nearest]");
		context.waitTicks(10);
		context.getInput().lookAt(-90.0F, 10.0F);
		context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(5);
		for (int i = 0; i < 5; i++) {
			context.getInput().holdKeyFor(options -> options.keyUp, 3);
			context.waitTicks(4);
		}

		context.runOnClient(client -> RailVehicleRenderer.suddenFlips = 0);
		int samples = 0;
		int wrongWay = 0;
		int loopFrontWrong = 0;
		double minSpeed = Double.MAX_VALUE;
		double curveSpeedSum = 0;
		int curveSamples = 0;
		double straightSpeedSum = 0;
		int straightSamples = 0;
		double maxGap = 0;
		double closestOnStraight = Double.MAX_VALUE;
		int minCars = Integer.MAX_VALUE;
		for (int i = 0; i < 160; i++) {
			context.waitTicks(5);
			double[] sample = server.computeOnServer(s -> {
				LocomotiveEntity engine = singleplayer.getConnection().getServerLevel()
						.getEntitiesOfClass(LocomotiveEntity.class, loop, e -> true).get(0);
				Vec3 v = engine.getDeltaMovement();
				double gap = 0;
				double closest = Double.MAX_VALUE;
				int count = 1;
				AbstractMinecart current = engine;
				AbstractMinecart next;
				while ((next = Couplings.followerOf(current)) != null && count < 10) {
					gap = Math.max(gap, next.distanceTo(current));
					if (!nearLoopCorner(next, a, b, c, d) && !nearLoopCorner(current, a, b, c, d)) {
						// Only pairs on straight track: across a corner the straight line between two
						// cars is shorter than the track between them.
						closest = Math.min(closest, next.distanceTo(current));
						if (next.distanceTo(current) < 1.6) {
							log("loop close pair %d: lead %.2f,%.2f v %.3f,%.3f  follow %.2f,%.2f v %.3f,%.3f  gap %.2f".formatted(count,
									current.getX() - x, current.getZ() - z, current.getDeltaMovement().x, current.getDeltaMovement().z,
									next.getX() - x, next.getZ() - z, next.getDeltaMovement().x, next.getDeltaMovement().z, next.distanceTo(current)));
						}
					}
					current = next;
					count++;
				}
				return new double[] {engine.getId(), engine.getX(), engine.getZ(), v.x, v.z, gap, count, engine.getYRot(), closest};
			});
			Float drawnYaw = context.computeOnClient(client -> RailVehicleRenderer.RENDERED_LOCOMOTIVE_YAW.get((int) sample[0]));
			String clientView = context.computeOnClient(client -> {
				var entity = client.level.getEntity((int) sample[0]);
				return entity == null ? "?" : "clientYaw=%.1f clientPos=%.2f,%.2f".formatted(entity.getYRot(), entity.getX(), entity.getZ());
			});
			double speed = Math.sqrt(sample[3] * sample[3] + sample[4] * sample[4]);
			maxGap = Math.max(maxGap, sample[5]);
			minCars = Math.min(minCars, (int) sample[6]);

			if (drawnYaw != null && speed > 0.05) {
				// The model's front points along (-cos yaw, -sin yaw); it must lead the motion.
				double frontX = -Math.cos(Math.toRadians(drawnYaw));
				double frontZ = -Math.sin(Math.toRadians(drawnYaw));
				samples++;
				double realX = -Math.cos(Math.toRadians(sample[7]));
				double realZ = -Math.sin(Math.toRadians(sample[7]));
				if (frontX * realX + frontZ * realZ < -0.5) {
					loopFrontWrong++;
				}
				// Backwards means more than 120 degrees off. Near 90 degrees is just the client's
				// view lagging a tick behind the server going round a corner.
				if ((frontX * sample[3] + frontZ * sample[4]) / speed < -0.5) {
					wrongWay++;
					log("drawn backwards at sample %d: serverPos=%.2f,%.2f vel=%.3f,%.3f drawnYaw=%.1f %s".formatted(
							i, sample[1], sample[2], sample[3], sample[4], drawnYaw, clientView));
				}
			}
			if (i >= 30) { // after the run-up to full speed
				minSpeed = Math.min(minSpeed, speed);
				int bx = (int) Math.floor(sample[1]);
				int bz = (int) Math.floor(sample[2]);
				boolean nearCurve = (Math.abs(bx - a) <= 1 || Math.abs(bx - b) <= 1) && (Math.abs(bz - c) <= 1 || Math.abs(bz - d) <= 1);
				closestOnStraight = Math.min(closestOnStraight, sample[8]);
				if (nearCurve) {
					curveSpeedSum += speed;
					curveSamples++;
				} else {
					straightSpeedSum += speed;
					straightSamples++;
				}
			}
			if (i == 45 || i == 75 || i == 105 || i == 135) {
				context.takeScreenshot("%02d_loop_%d".formatted(20 + i / 30, i));
			}
		}
		log("loop: %d moving samples, %d drawn backwards".formatted(samples, wrongWay));
		log("loop: min speed %.3f, avg on straights %.3f (%d), avg near curves %.3f (%d), max gap %.2f, min cars %d".formatted(
				minSpeed, straightSpeedSum / Math.max(1, straightSamples), straightSamples,
				curveSpeedSum / Math.max(1, curveSamples), curveSamples, maxGap, minCars));
		check(samples > 50 && wrongWay == 0, "engine drawn front-first all the way round the loop (%d of %d samples backwards)".formatted(wrongWay, samples));
		check(loopFrontWrong == 0, "drawn front matches the engine's real front round the loop (%d of %d samples wrong)".formatted(loopFrontWrong, samples));
		check(minSpeed > 0.2, "train keeps its speed through curves (slowest %.3f blocks/tick, full speed 0.36)".formatted(minSpeed));
		check(minCars == 4 && maxGap < 3.0, "loop train stays coupled (min cars %d, widest gap %.2f)".formatted(minCars, maxGap));
		// Each body is 1.6 blocks long buffer to buffer: closer than that and the models overlap.
		check(closestOnStraight >= 1.6, "coupled cars never overlap on straight track (closest %.2f, bodies are 1.6 long)".formatted(closestOnStraight));

		// ---- turn the engine around, then W must drive the other way
		server.runCommand("ride @p dismount"); // dead man's switch closes the throttle
		context.waitTicks(5);
		Vec3 before = server.computeOnServer(s -> {
			LocomotiveEntity engine = singleplayer.getConnection().getServerLevel()
					.getEntitiesOfClass(LocomotiveEntity.class, loop, e -> true).get(0);
			Vec3 v = engine.getDeltaMovement();
			engine.setDeltaMovement(0.0, v.y, 0.0);
			return new Vec3(-Math.cos(Math.toRadians(engine.getYRot())), 0, -Math.sin(Math.toRadians(engine.getYRot())));
		});
		context.waitTicks(2);
		boolean turned = server.computeOnServer(s -> {
			LocomotiveEntity engine = singleplayer.getConnection().getServerLevel()
					.getEntitiesOfClass(LocomotiveEntity.class, loop, e -> true).get(0);
			engine.setDeltaMovement(0.0, engine.getDeltaMovement().y, 0.0);
			return engine.turnAround(new Vec3(1, 0, 0));
		});
		check(turned, "a stopped engine can be turned around");
		server.runCommand("execute as @p at @s run ride @s mount @e[type=zacs_ironhorse:locomotive,limit=1,sort=nearest]");
		context.waitTicks(10);
		context.getInput().holdKeyFor(options -> options.keyUp, 3);
		context.waitTicks(40);
		Vec3 after = server.computeOnServer(s -> singleplayer.getConnection().getServerLevel()
				.getEntitiesOfClass(LocomotiveEntity.class, loop, e -> true).get(0).getDeltaMovement());
		double reverseDot = after.x * before.x + after.z * before.z;
		check(after.horizontalDistance() > 0.01 && reverseDot < 0,
				"after turning around, W drives the other way (velocity %.3f, %.3f vs old front %.2f, %.2f)".formatted(after.x, after.z, before.x, before.z));
		context.takeScreenshot("25_turned_around");
		server.runCommand("ride @p dismount");
		context.waitTicks(5);

		this.mobOnTheLineTest(context, singleplayer, x, y, a, b, c, d, loop);

		int flips = context.computeOnClient(client -> RailVehicleRenderer.suddenFlips);
		check(flips == 0, "engine never flips end for end on screen, checked every frame (%d sudden flips)".formatted(flips));
		context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
	}

	/**
	 * The reported case: the engine's front faces its train, so it is driven in reverse to pull
	 * the cars. A cow stands on the curve ahead. The train must not stop, the cow must be hurt
	 * and thrown clear, and the cars must still be trailing (pulled, not pushed) afterwards.
	 */
	private void mobOnTheLineTest(ClientGameTestContext context, TestSingleplayerContext singleplayer,
			int x, int y, int a, int b, int c, int d, AABB loop) {
		TestServerContext server = singleplayer.getServer();
		String box = "x=%d,y=%d,z=%d,dx=%d,dy=5,dz=%d".formatted(a - 3, y - 2, c - 3, b - a + 6, d - c + 6);
		for (String type : new String[] {"locomotive", "coal_wagon", "passenger_coach", "caboose"}) {
			server.runCommand("kill @e[type=zacs_ironhorse:%s,%s]".formatted(type, box));
		}
		server.runCommand("kill @e[type=minecraft:item,%s]".formatted(box));
		context.waitTicks(5);

		String[] types = {"locomotive", "coal_wagon", "passenger_coach", "caboose"};
		double[] xs = {x + 20.5, x + 18.9, x + 17.3, x + 15.7};
		for (int i = 0; i < types.length; i++) {
			server.runCommand("summon zacs_ironhorse:%s %.2f %d %.2f".formatted(types[i], xs[i], y, c + 0.5));
		}
		server.runCommand("summon minecraft:cow %d.5 %d %d.5 {NoAI:1b}".formatted(b, y, c));
		context.waitTicks(10);
		int cars = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			List<AbstractMinecart> carts = level.getEntitiesOfClass(AbstractMinecart.class, loop, cart -> true);
			carts.sort(Comparator.comparingDouble((AbstractMinecart cart) -> cart.getX()).reversed());
			for (int i = 1; i < carts.size(); i++) {
				Couplings.couple(carts.get(i - 1), carts.get(i));
			}
			LocomotiveEntity engine = (LocomotiveEntity) carts.get(0);
			engine.addFuelUnits(LocomotiveEntity.FUEL_PER_COAL * 10);
			engine.turnAround(new Vec3(-1, 0, 0)); // front faces west, toward its own cars
			return carts.size();
		});
		check(cars == 4, "reverse-running train spawned and coupled (found " + cars + ")");

		server.runCommand("tp @a %.1f %d %.1f 90 10".formatted(x + 20.5, y + 1, c + 0.5));
		context.waitTicks(5);
		server.runCommand("execute as @p at @s run ride @s mount @e[type=zacs_ironhorse:locomotive,limit=1,sort=nearest]");
		context.waitTicks(10);
		context.getInput().lookAt(-90.0F, 10.0F);
		for (int i = 0; i < 3; i++) {
			context.getInput().holdKeyFor(options -> options.keyDown, 3); // reverse, three notches
			context.waitTicks(4);
		}

		double minSpeed = Double.MAX_VALUE;
		int pushedSamples = 0;
		int backwardsFront = 0;
		int samples = 0;
		int drawnSamples = 0;
		int drawnWrong = 0;
		for (int i = 0; i < 50; i++) {
			context.waitTicks(4);
			double[] sample = server.computeOnServer(s -> {
				LocomotiveEntity engine = singleplayer.getConnection().getServerLevel()
						.getEntitiesOfClass(LocomotiveEntity.class, loop, e -> true).get(0);
				AbstractMinecart first = Couplings.followerOf(engine);
				Vec3 v = engine.getDeltaMovement();
				double yaw = Math.toRadians(engine.getYRot());
				return new double[] {v.x, v.z, first == null ? 0 : first.getX() - engine.getX(), first == null ? 0 : first.getZ() - engine.getZ(),
						-Math.cos(yaw), -Math.sin(yaw), first == null ? 0 : 1, engine.getId()};
			});
			Float drawn = context.computeOnClient(client -> RailVehicleRenderer.RENDERED_LOCOMOTIVE_YAW.get((int) sample[7]));
			if (drawn != null) {
				drawnSamples++;
				double dx = -Math.cos(Math.toRadians(drawn));
				double dz = -Math.sin(Math.toRadians(drawn));
				if (dx * sample[4] + dz * sample[5] < -0.5) {
					drawnWrong++; // drawn more than 120 degrees away from the engine's real front
				}
			}
			double speed = Math.sqrt(sample[0] * sample[0] + sample[1] * sample[1]);
			if (i >= 12) {
				minSpeed = Math.min(minSpeed, speed);
			}
			if (speed > 0.05) {
				samples++;
				if (sample[6] > 0 && sample[2] * sample[0] + sample[3] * sample[1] > 0) {
					pushedSamples++; // first car is ahead of the engine in the direction of travel
				}
				if (sample[4] * sample[0] + sample[5] * sample[1] > 0) {
					backwardsFront++; // in reverse, the front should face away from the motion
				}
			}
			if (i == 20) {
				context.takeScreenshot("26_reverse_through_curve");
			}
		}
		float cowHealth = server.computeOnServer(s -> {
			List<LivingEntity> cows = singleplayer.getConnection().getServerLevel()
					.getEntitiesOfClass(LivingEntity.class, new AABB(b - 12, y - 2, c - 12, b + 12, y + 6, c + 12),
							e -> BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals("cow"));
			return cows.isEmpty() ? 0.0F : cows.get(0).getHealth();
		});
		log("reverse run: %d moving samples, min speed %.3f, pushed %d, front wrong %d, cow health %.1f".formatted(
				samples, minSpeed, pushedSamples, backwardsFront, cowHealth));
		check(minSpeed > 0.1, "a cow on the line doesn't stop the train (slowest %.3f blocks/tick)".formatted(minSpeed));
		check(cowHealth < 10.0F, "the cow was hit (health %.1f of 10)".formatted(cowHealth));
		check(samples > 20 && pushedSamples == 0, "cars stay trailing behind the engine, pulled not pushed (%d of %d samples wrong)".formatted(pushedSamples, samples));
		check(backwardsFront == 0, "engine keeps its front through the curve in reverse (%d samples wrong)".formatted(backwardsFront));
		check(drawnSamples > 20 && drawnWrong == 0, "in reverse, the engine is drawn with its front facing its cars (%d of %d samples drawn backwards)".formatted(drawnWrong, drawnSamples));
		server.runCommand("ride @p dismount");
	}

	private static boolean nearLoopCorner(AbstractMinecart cart, int a, int b, int c, int d) {
		double cx = cart.getX();
		double cz = cart.getZ();
		return (Math.abs(cx - (a + 0.5)) < 2.5 || Math.abs(cx - (b + 0.5)) < 2.5)
				&& (Math.abs(cz - (c + 0.5)) < 2.5 || Math.abs(cz - (d + 0.5)) < 2.5);
	}

	private static LocomotiveEntity engineNear(TestSingleplayerContext singleplayer, AABB box) {
		List<LocomotiveEntity> engines = singleplayer.getConnection().getServerLevel()
				.getEntitiesOfClass(LocomotiveEntity.class, box, e -> true);
		if (engines.isEmpty()) {
			throw new AssertionError("no locomotive in " + box);
		}
		return engines.get(0);
	}

	/** Spawns an engine and coach on a straight east-west line and couples them. */
	private static void spawnPair(TestServerContext server, TestSingleplayerContext singleplayer, double engineX, int y, int line, AABB box) {
		server.runCommand("summon zacs_ironhorse:locomotive %.2f %d %.2f".formatted(engineX, y, line + 0.5));
		server.runCommand("summon zacs_ironhorse:passenger_coach %.2f %d %.2f".formatted(engineX - 1.7, y, line + 0.5));
		server.computeOnServer(s -> {
			List<AbstractMinecart> carts = singleplayer.getConnection().getServerLevel().getEntitiesOfClass(AbstractMinecart.class, box, c -> true);
			carts.sort(Comparator.comparingDouble((AbstractMinecart c) -> c.getX()).reversed());
			for (int i = 1; i < carts.size(); i++) {
				Couplings.couple(carts.get(i - 1), carts.get(i));
			}
			((LocomotiveEntity) carts.get(0)).addFuelUnits(LocomotiveEntity.FUEL_PER_COAL * 10);
			return carts.size();
		});
	}

	/** A driven train stops before a red signal facing it, waits, and goes when it turns green. */
	private void signalTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 10, y, line, x + 45, y, line));
		// Red, lamps facing west: applies to eastbound trains.
		server.runCommand("setblock %d %d %d zacs_ironhorse:railway_signal[facing=west]".formatted(x + 20, y, line - 2));
		// Red but facing east: for westbound trains only, so ours must ignore it.
		server.runCommand("setblock %d %d %d zacs_ironhorse:railway_signal[facing=east]".formatted(x + 30, y, line - 2));
		AABB box = new AABB(x - 12, y - 2, line - 3, x + 47, y + 3, line + 3);
		spawnPair(server, singleplayer, x - 4.5, y, line, box);
		context.waitTicks(5);

		server.runCommand("tp @a %.1f %d %.1f -90 10".formatted(x - 4.5, y + 1, line + 0.5));
		context.waitTicks(5);
		server.runCommand("execute as @p at @s run ride @s mount @e[type=zacs_ironhorse:locomotive,limit=1,sort=nearest]");
		context.waitTicks(10);
		context.getInput().lookAt(-90.0F, 10.0F);
		for (int i = 0; i < 3; i++) {
			context.getInput().holdKeyFor(options -> options.keyUp, 3);
			context.waitTicks(4);
		}

		try {
			server.waitFor(s -> {
				LocomotiveEntity e = engineNear(singleplayer, box);
				Vec3 v = e.getDeltaMovement();
				return e.getX() > x + 5 && v.x * v.x + v.z * v.z < 1.0E-6;
			}, 400);
		} catch (AssertionError | RuntimeException e) {
			check(false, "train stops for a red signal (" + e.getMessage() + ")");
			server.runCommand("ride @p dismount");
			return;
		}
		context.waitTicks(60);
		double heldX = server.computeOnServer(s -> engineNear(singleplayer, box).getX());
		check(heldX > x + 12 && heldX < x + 19.5, "train stops short of a red signal and stays there (engine at x+%.1f, signal at x+20)".formatted(heldX - x));
		context.takeScreenshot("27_held_at_red_signal");

		server.runCommand("setblock %d %d %d minecraft:redstone_block".formatted(x + 20, y - 1, line - 2));
		try {
			server.waitFor(s -> engineNear(singleplayer, box).getX() > x + 35, 600);
			check(true, "train moves off when the signal turns green, and ignores a signal facing the other way");
		} catch (AssertionError | RuntimeException e) {
			double nowX = server.computeOnServer(s -> engineNear(singleplayer, box).getX());
			check(false, "train moves off when the signal turns green, and ignores a signal facing the other way (engine at x+%.1f)".formatted(nowX - x));
		}
		server.runCommand("ride @p dismount");
		context.waitTicks(5);
	}

	/**
	 * Automatic running with nobody aboard: a line with a buffer stop at each end and a station
	 * in the middle. The train must stop at the station, run on, stop short of the far buffer,
	 * reverse, and stop at the station again on the way back.
	 */
	private void shuttleTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 10, y, line, x + 40, y, line));
		server.runCommand("setblock %d %d %d zacs_ironhorse:buffer_stop[facing=east]".formatted(x - 11, y, line));
		server.runCommand("setblock %d %d %d zacs_ironhorse:buffer_stop[facing=west]".formatted(x + 41, y, line));
		server.runCommand("setblock %d %d %d zacs_ironhorse:station_stop_board[facing=west]".formatted(x + 15, y, line - 2));
		AABB box = new AABB(x - 12, y - 2, line - 3, x + 43, y + 3, line + 3);
		spawnPair(server, singleplayer, x + 5.5, y, line, box);
		context.waitTicks(5);
		boolean on = server.computeOnServer(s -> engineNear(singleplayer, box).toggleAutomatic(new Vec3(1, 0, 0)));
		check(on, "a clock switches the engine to automatic running");
		server.runCommand("tp @a %.1f %d %.1f 180 30".formatted(x + 15.0, y + 6, line + 9.0));

		int stationStops = 0;
		boolean stoppedLast = false;
		boolean wentEast = false;
		boolean cameBack = false;
		double maxX = -Double.MAX_VALUE;
		double minGap = Double.MAX_VALUE;
		double minCoachX = Double.MAX_VALUE;
		for (int i = 0; i < 110; i++) {
			context.waitTicks(10);
			double[] sample = server.computeOnServer(s -> {
				LocomotiveEntity e = engineNear(singleplayer, box);
				AbstractMinecart coach = Couplings.followerOf(e);
				return new double[] {e.getX(), e.getDeltaMovement().x, e.getDeltaMovement().z,
						coach == null ? -1 : coach.distanceTo(e), e.isAutomatic() ? 1 : 0, coach == null ? 0 : coach.getX()};
			});
			double ex = sample[0];
			double speed = Math.sqrt(sample[1] * sample[1] + sample[2] * sample[2]);
			maxX = Math.max(maxX, ex);
			if (sample[3] > 0) {
				minCoachX = Math.min(minCoachX, sample[5]);
			}
			if (sample[3] > 0) {
				if (sample[3] < 1.6) {
					log("shuttle gap %.2f at tick %d, engine x+%.2f moving %.3f".formatted(sample[3], i * 10, ex - x, sample[1]));
				}
				minGap = Math.min(minGap, sample[3]);
			}
			if (sample[1] > 0.05) {
				wentEast = true;
			}
			if (wentEast && maxX > x + 30 && sample[1] < -0.05) {
				cameBack = true;
			}
			boolean stopped = speed < 1.0E-3;
			if (stopped && !stoppedLast && Math.abs(ex - (x + 15.5)) < 4.5) {
				stationStops++;
				log("shuttle stopped at the station (x+%.1f) at tick %d".formatted(ex - x, i * 10));
				if (stationStops == 1) {
					// Close up, side on, while it waits: the gap between engine and coach.
					server.runCommand("tp @a %.2f %.1f %.1f 180 12".formatted(ex - 0.85, y + 1.4, line + 3.3));
					context.waitTicks(8);
					context.takeScreenshot("29_coupling_gap_closeup");
					server.runCommand("tp @a %.1f %d %.1f 180 30".formatted(x + 15.0, y + 6, line + 9.0));
				}
			}
			stoppedLast = stopped;
			if (i == 55) {
				context.takeScreenshot("28_shuttle");
			}
		}
		log("shuttle: station stops %d, furthest east x+%.2f, reversed %s, closest gap %.2f".formatted(stationStops, maxX - x, cameBack, minGap));
		check(stationStops >= 2, "automatic train stops at the station in both directions (%d stops)".formatted(stationStops));
		check(cameBack, "automatic train reverses at the buffer stop and heads back");
		check(maxX < x + 40.6, "automatic train stops short of the buffer stop (furthest x+%.2f, buffer at x+41)".formatted(maxX - x));
		check(minCoachX > x - 10.2, "pushing its coach, the automatic train stops with the coach short of the buffer stop (coach got to x%.2f, buffer at x-11)".formatted(minCoachX - x));
		check(minGap >= 1.6, "pushed or pulled, the coach never overlaps the engine (closest %.2f)".formatted(minGap));
		server.computeOnServer(s -> engineNear(singleplayer, box).toggleAutomatic(new Vec3(1, 0, 0)));
	}

	/** Pulling the points lever switches the junction rail next to it, and back. */
	private void pointsLeverTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("setblock %d %d %d minecraft:rail[shape=north_south]".formatted(x + 31, y, line + 1));
		server.runCommand("setblock %d %d %d minecraft:rail[shape=east_west]".formatted(x + 30, y, line));
		server.runCommand("setblock %d %d %d minecraft:rail[shape=east_west]".formatted(x + 32, y, line));
		server.runCommand("setblock %d %d %d minecraft:rail".formatted(x + 31, y, line));
		server.runCommand("setblock %d %d %d zacs_ironhorse:points_lever[facing=north]".formatted(x + 31, y, line - 1));
		BlockPos junction = new BlockPos(x + 31, y, line);
		BlockPos lever = new BlockPos(x + 31, y, line - 1);
		String before = server.computeOnServer(s -> singleplayer.getConnection().getServerLevel().getBlockState(junction).toString());
		String thrown = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			PointsLeverBlock.pull(level, lever, level.getBlockState(lever));
			return level.getBlockState(junction).toString();
		});
		String back = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			PointsLeverBlock.pull(level, lever, level.getBlockState(lever));
			return level.getBlockState(junction).toString();
		});
		log("points: %s -> %s -> %s".formatted(before, thrown, back));
		server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			PointsLeverBlock.pull(level, lever, level.getBlockState(lever));
			return true;
		});
		server.runCommand("tp @a %.1f %.1f %.1f -25 35".formatted(x + 30.2, y + 2.2, line - 3.2));
		context.waitTicks(10);
		context.takeScreenshot("30_points_lever_thrown");
		check(!before.equals(thrown) && before.equals(back), "points lever switches the junction and switches it back");
	}


	// ---------------------------------------------------------------- freight

	private static Container containerAt(ServerLevel level, BlockPos pos) {
		Container container = HopperBlockEntity.getContainerAt(level, pos);
		if (container == null) {
			throw new AssertionError("no container at " + pos);
		}
		return container;
	}

	private static int countItems(Container container) {
		int total = 0;
		for (int i = 0; i < container.getContainerSize(); i++) {
			total += container.getItem(i).getCount();
		}
		return total;
	}

	private static int countItem(Container container, Item item) {
		int total = 0;
		for (int i = 0; i < container.getContainerSize(); i++) {
			ItemStack stack = container.getItem(i);
			if (stack.is(item)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	private static void fill(Container container, Item item, int stacks) {
		for (int i = 0; i < stacks; i++) {
			container.setItem(i, new ItemStack(item, item.getDefaultMaxStackSize()));
		}
		container.setChanged();
	}

	private static FreightWagonEntity wagonNear(ServerLevel level, EntityType<?> type, double wx, int y, double wz) {
		List<FreightWagonEntity> found = level.getEntitiesOfClass(FreightWagonEntity.class,
				new AABB(wx - 1.5, y - 1, wz - 1.5, wx + 1.5, y + 2, wz + 1.5), e -> e.getType() == type);
		if (found.isEmpty()) {
			throw new AssertionError("no " + type + " near " + wx + "," + wz);
		}
		return found.get(0);
	}

	/** A screenshot without the hand and HUD in the way, for the docs. */
	private static void cleanScreenshot(ClientGameTestContext context, String name) {
		context.getInput().pressKey(InputConstants.KEY_F1);
		context.waitTicks(2);
		context.takeScreenshot(name);
		context.getInput().pressKey(InputConstants.KEY_F1);
	}

	private static int clientLoad(ClientGameTestContext context, int entityId) {
		return context.computeOnClient(client -> client.level.getEntity(entityId) instanceof FreightWagonEntity wagon ? wagon.getLoad() : -1);
	}

	/**
	 * Loaders fill a goods wagon and a container flat from chests; an unloader empties a box van
	 * into a chest with its doors open while it works; a comparator reads the wagon's fill.
	 */
	private void freightLoaderTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 2, y, line, x + 16, y, line));
		int[] wagonX = {x, x + 6, x + 12};
		String[] types = {"goods_wagon", "container_flat", "box_van"};
		for (int k = 0; k < 3; k++) {
			server.runCommand("summon zacs_ironhorse:%s %.1f %d %.1f".formatted(types[k], wagonX[k] + 0.5, y, line + 0.5));
			server.runCommand("setblock %d %d %d minecraft:chest[facing=south]".formatted(wagonX[k], y, line + 2));
		}
		server.runCommand("setblock %d %d %d minecraft:comparator[facing=east]".formatted(x - 1, y, line + 1));
		context.waitTicks(10);

		int[] ids = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			fill(containerAt(level, new BlockPos(x, y, line + 2)), Items.COBBLESTONE, 10);
			fill(containerAt(level, new BlockPos(x + 6, y, line + 2)), Items.OAK_LOG, 20);
			FreightWagonEntity van = wagonNear(level, ModEntities.BOX_VAN, x + 12.5, y, line + 0.5);
			fill(van, Items.IRON_INGOT, 12);
			return new int[] {
					wagonNear(level, ModEntities.GOODS_WAGON, x + 0.5, y, line + 0.5).getId(),
					wagonNear(level, ModEntities.CONTAINER_FLAT, x + 6.5, y, line + 0.5).getId(),
					van.getId()};
		});
		// The loaders go in last, so they start on full chests.
		server.runCommand("setblock %d %d %d zacs_ironhorse:goods_loader[facing=north]".formatted(x, y, line + 1));
		server.runCommand("setblock %d %d %d zacs_ironhorse:goods_loader[facing=north]".formatted(x + 6, y, line + 1));
		server.runCommand("setblock %d %d %d zacs_ironhorse:goods_unloader[facing=north]".formatted(x + 12, y, line + 1));

		context.waitTicks(40);
		int doorsWhileWorking = clientLoad(context, ids[2]);
		// The container flat takes longest: 1280 logs at 4 a tick is 320 ticks.
		context.waitTicks(340);
		// Teleport right before each shot: the player falls if left in mid-air.
		server.runCommand("tp @a %.1f %.1f %.1f 0 25".formatted(x + 6.5, y + 2.5, line - 5.0));
		context.waitTicks(1);
		cleanScreenshot(context, "31_goods_loaders");

		int[] counts = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			int comparator = level.getBlockEntity(new BlockPos(x - 1, y, line + 1)) instanceof ComparatorBlockEntity c ? c.getOutputSignal() : -1;
			return new int[] {
					countItems((Container) level.getEntity(ids[0])), countItems(containerAt(level, new BlockPos(x, y, line + 2))),
					countItems((Container) level.getEntity(ids[1])), countItems(containerAt(level, new BlockPos(x + 6, y, line + 2))),
					countItems((Container) level.getEntity(ids[2])), countItems(containerAt(level, new BlockPos(x + 12, y, line + 2))),
					comparator};
		});
		int wagonLoad = clientLoad(context, ids[0]);
		int flatLoad = clientLoad(context, ids[1]);
		int doorsAfter = clientLoad(context, ids[2]);
		log("loaders: wagon %d (chest %d), flat %d (chest %d), van %d (chest %d), comparator %d; client loads %d %d, van doors %d then %d".formatted(
				counts[0], counts[1], counts[2], counts[3], counts[4], counts[5], counts[6], wagonLoad, flatLoad, doorsWhileWorking, doorsAfter));
		check(counts[0] == 640 && counts[1] == 0, "goods loader fills an open wagon from the chest behind it (%d of 640)".formatted(counts[0]));
		check(counts[2] == 1280 && counts[3] == 0, "goods loader fills a container flat (%d of 1280)".formatted(counts[2]));
		check(counts[4] == 0 && counts[5] == 768, "goods unloader empties a box van into the chest behind it (%d of 768)".formatted(counts[5]));
		check(wagonLoad == 2 && flatLoad == 3, "players see the load: open wagon level %d (want 2), container flat level %d (want 3)".formatted(wagonLoad, flatLoad));
		check(doorsWhileWorking == 1 && doorsAfter == 0, "box van doors open while it's unloaded, shut after (%d, then %d)".formatted(doorsWhileWorking, doorsAfter));
		// 640 cobblestone in 27 slots: 10/27 full, so 1 + floor(10/27 * 14) = 6
		check(counts[6] == 6, "a comparator reads how full the wagon under the loader is (%d, want 6)".formatted(counts[6]));
	}

	/** One of each load level side by side, for the screenshot and the client's view. */
	private void freightLineupTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 2, y, line, x + 22, y, line));
		int[] stacks = {0, 3, 10, 17, 27};
		for (int k = 0; k < 5; k++) {
			server.runCommand("summon zacs_ironhorse:goods_wagon %.1f %d %.1f".formatted(x + k * 2.5 + 0.5, y, line + 0.5));
		}
		server.runCommand("summon zacs_ironhorse:container_flat %.1f %d %.1f".formatted(x + 13.0, y, line + 0.5));
		server.runCommand("summon zacs_ironhorse:container_flat %.1f %d %.1f".formatted(x + 15.5, y, line + 0.5));
		server.runCommand("summon zacs_ironhorse:box_van %.1f %d %.1f".formatted(x + 18.0, y, line + 0.5));
		context.waitTicks(5);
		int[] ids = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			int[] result = new int[5];
			for (int k = 0; k < 5; k++) {
				FreightWagonEntity wagon = wagonNear(level, ModEntities.GOODS_WAGON, x + k * 2.5 + 0.5, y, line + 0.5);
				fill(wagon, Items.BARREL, stacks[k]);
				result[k] = wagon.getId();
			}
			fill(wagonNear(level, ModEntities.CONTAINER_FLAT, x + 13.0, y, line + 0.5), Items.BRICKS, 8);
			fill(wagonNear(level, ModEntities.CONTAINER_FLAT, x + 15.5, y, line + 0.5), Items.BRICKS, 30);
			return result;
		});
		context.waitTicks(20);
		StringBuilder seen = new StringBuilder();
		boolean right = true;
		for (int k = 0; k < 5; k++) {
			int load = clientLoad(context, ids[k]);
			seen.append(load).append(' ');
			right &= load == k;
		}
		check(right, "open wagons holding 0, 3, 10, 17 and 27 stacks show load levels 0 to 4 (saw %s)".formatted(seen.toString().trim()));
		// Eye 1.62 above the feet: looking down 30 degrees to the middle of the five open wagons.
		server.runCommand("tp @a %.1f %.1f %.1f 180 30".formatted(x + 5.5, y + 3.5, line + 8.0));
		context.waitTicks(1);
		cleanScreenshot(context, "32_freight_lineup");
	}

	/**
	 * An automatic goods train: loaded at the station, unloaded at the buffer stop at the far end.
	 * It must wait until the work is done each time, then carry on.
	 */
	private void freightRunTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 10, y, line, x + 40, y, line));
		server.runCommand("setblock %d %d %d zacs_ironhorse:buffer_stop[facing=east]".formatted(x - 11, y, line));
		server.runCommand("setblock %d %d %d zacs_ironhorse:buffer_stop[facing=west]".formatted(x + 41, y, line));
		server.runCommand("setblock %d %d %d zacs_ironhorse:station_stop_board[facing=west]".formatted(x + 15, y, line - 2));
		server.runCommand("summon zacs_ironhorse:locomotive %.2f %d %.2f".formatted(x + 5.5, y, line + 0.5));
		server.runCommand("summon zacs_ironhorse:goods_wagon %.2f %d %.2f".formatted(x + 3.8, y, line + 0.5));
		// Loader where the wagon stops at the station (engine about x+13.4, wagon 1.7 behind),
		// unloader where it stops at the far buffer stop (engine about x+38.9).
		for (int[] spot : new int[][] {{x + 11, 1}, {x + 37, 0}}) {
			server.runCommand("setblock %d %d %d minecraft:chest[facing=south]".formatted(spot[0], y, line + 2));
		}
		AABB box = new AABB(x - 12, y - 2, line - 3, x + 43, y + 3, line + 3);
		context.waitTicks(5);
		server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			List<AbstractMinecart> carts = level.getEntitiesOfClass(AbstractMinecart.class, box, c -> true);
			carts.sort(Comparator.comparingDouble((AbstractMinecart c) -> c.getX()).reversed());
			Couplings.couple(carts.get(0), carts.get(1));
			((LocomotiveEntity) carts.get(0)).addFuelUnits(LocomotiveEntity.FUEL_PER_COAL * 10);
			fill(containerAt(level, new BlockPos(x + 11, y, line + 2)), Items.WHEAT, 20);
			return true;
		});
		server.runCommand("setblock %d %d %d zacs_ironhorse:goods_loader[facing=north]".formatted(x + 11, y, line + 1));
		server.runCommand("setblock %d %d %d zacs_ironhorse:goods_unloader[facing=north]".formatted(x + 37, y, line + 1));
		server.computeOnServer(s -> engineNear(singleplayer, box).toggleAutomatic(new Vec3(1, 0, 0)));
		server.runCommand("tp @a %.1f %d %.1f 180 30".formatted(x + 15.0, y + 6, line + 9.0));

		int stationStopped = -1, stationLeft = -1, endStopped = -1, endLeft = -1;
		int loadedAtDeparture = -1;
		boolean screenshot = false;
		for (int i = 0; i < 150; i++) {
			context.waitTicks(10);
			double[] sample = server.computeOnServer(s -> {
				LocomotiveEntity e = engineNear(singleplayer, box);
				AbstractMinecart wagon = Couplings.followerOf(e);
				return new double[] {e.getX(), e.getDeltaMovement().x, wagon == null ? -1 : countItems((Container) wagon)};
			});
			boolean stopped = Math.abs(sample[1]) < 1.0E-3;
			boolean atStation = Math.abs(sample[0] - (x + 13.5)) < 3.0;
			boolean atEnd = sample[0] > x + 33;
			int tick = i * 10;
			if (stopped && atStation && stationStopped < 0) {
				stationStopped = tick;
			} else if (!stopped && stationStopped >= 0 && stationLeft < 0) {
				stationLeft = tick;
				loadedAtDeparture = (int) sample[2];
			}
			if (stopped && atEnd && endStopped < 0) {
				endStopped = tick;
			} else if (!stopped && endStopped >= 0 && endLeft < 0) {
				endLeft = tick;
			}
			if (stationStopped >= 0 && !screenshot && tick - stationStopped >= 100) {
				screenshot = true;
				server.runCommand("tp @a %.1f %.1f %.1f 20 25".formatted(x + 14.0, y + 2.5, line - 4.5));
				context.waitTicks(1);
				cleanScreenshot(context, "33_goods_train_loading");
				server.runCommand("tp @a %.1f %d %.1f 180 30".formatted(x + 15.0, y + 6, line + 9.0));
			}
			if (endLeft >= 0) {
				break;
			}
		}
		int delivered = server.computeOnServer(s -> countItems(containerAt(singleplayer.getConnection().getServerLevel(), new BlockPos(x + 37, y, line + 2))));
		log("goods train: station stop %d-%d (%d ticks, %d items aboard on leaving), end stop %d-%d (%d ticks), %d delivered".formatted(
				stationStopped, stationLeft, stationLeft - stationStopped, loadedAtDeparture, endStopped, endLeft, endLeft - endStopped, delivered));
		// 1280 wheat at 4 items a tick is 320 ticks: longer than the usual 160-tick station stop.
		check(stationLeft - stationStopped >= 300 && loadedAtDeparture == 1280,
				"automatic goods train waits at the station until it's loaded (%d ticks, %d of 1280 aboard)".formatted(stationLeft - stationStopped, loadedAtDeparture));
		check(endLeft - endStopped >= 300 && delivered == 1280,
				"automatic goods train waits at the end of the line until it's unloaded (%d ticks, %d of 1280 delivered)".formatted(endLeft - endStopped, delivered));
		server.computeOnServer(s -> engineNear(singleplayer, box).toggleAutomatic(new Vec3(1, 0, 0)));
	}


	// ---------------------------------------------------------------- engines and coaches

	private static LocomotiveEntity engineOfType(ServerLevel level, EntityType<?> type, AABB box) {
		List<LocomotiveEntity> found = level.getEntitiesOfClass(LocomotiveEntity.class, box, e -> e.getType() == type);
		if (found.isEmpty()) {
			throw new AssertionError("no " + type + " in " + box);
		}
		return found.get(0);
	}

	/**
	 * Diesel and electric engines: what each will burn, a diesel running on its own, and an
	 * electric that only goes once a powered rail has charged it.
	 */
	private void engineKindsTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		int dieselLine = line;
		int electricLine = line + 3;
		int flatLine = line + 6;
		for (int l : new int[] {dieselLine, electricLine, flatLine}) {
			server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 5, y, l, x + 45, y, l));
		}
		// a charging strip of three powered rails, switched on by redstone blocks underneath
		server.runCommand("fill %d %d %d %d %d %d minecraft:redstone_block".formatted(x, y - 1, electricLine, x + 2, y - 1, electricLine));
		server.runCommand("fill %d %d %d %d %d %d minecraft:powered_rail[shape=east_west]".formatted(x, y, electricLine, x + 2, y, electricLine));
		server.runCommand("summon zacs_ironhorse:diesel_shunter %.1f %d %.1f".formatted(x + 1.5, y, dieselLine + 0.5));
		server.runCommand("summon zacs_ironhorse:electric_locomotive %.1f %d %.1f".formatted(x + 1.5, y, electricLine + 0.5));
		server.runCommand("summon zacs_ironhorse:electric_locomotive %.1f %d %.1f".formatted(x + 1.5, y, flatLine + 0.5));
		server.runCommand("summon zacs_ironhorse:locomotive %.1f %d %.1f".formatted(x + 10.5, y, flatLine + 0.5));
		AABB dieselBox = new AABB(x - 6, y - 1, dieselLine - 1, x + 47, y + 2, dieselLine + 2);
		AABB electricBox = new AABB(x - 6, y - 1, electricLine - 1, x + 47, y + 2, electricLine + 2);
		AABB flatBox = new AABB(x - 6, y - 1, flatLine - 1, x + 47, y + 2, flatLine + 2);
		context.waitTicks(5);

		int[] values = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			LocomotiveEntity diesel = engineOfType(level, ModEntities.DIESEL_SHUNTER, dieselBox);
			LocomotiveEntity electric = engineOfType(level, ModEntities.ELECTRIC_LOCOMOTIVE, flatBox);
			LocomotiveEntity steam = engineOfType(level, ModEntities.LOCOMOTIVE, flatBox);
			boolean fuelled = diesel.tryAddFuel(new ItemStack(Items.OAK_LOG)) && diesel.tryAddFuel(new ItemStack(Items.COAL));
			return new int[] {
					diesel.fuelValue(new ItemStack(Items.OAK_PLANKS)), diesel.fuelValue(new ItemStack(Items.COAL)),
					steam.fuelValue(new ItemStack(Items.OAK_PLANKS)), steam.fuelValue(new ItemStack(Items.COAL)),
					electric.fuelValue(new ItemStack(Items.COAL)), fuelled ? 1 : 0};
		});
		log("fuel values: diesel planks %d coal %d, steam planks %d coal %d, electric coal %d".formatted(
				values[0], values[1], values[2], values[3], values[4]));
		// planks burn 300 ticks in a furnace and coal 1600, so planks are worth 300/1600 of a coal
		check(values[0] == LocomotiveEntity.FUEL_PER_COAL * 300 / 1600 && values[1] == LocomotiveEntity.FUEL_PER_COAL && values[5] == 1,
				"the diesel shunter burns anything a furnace does, as long as a furnace would (planks %d, coal %d)".formatted(values[0], values[1]));
		check(values[2] == 0 && values[3] == LocomotiveEntity.FUEL_PER_COAL && values[4] == 0,
				"the steam engine takes only coal, and the electric takes no fuel (%d, %d, %d)".formatted(values[2], values[3], values[4]));

		server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			engineOfType(level, ModEntities.DIESEL_SHUNTER, dieselBox).toggleAutomatic(new Vec3(1, 0, 0));
			engineOfType(level, ModEntities.ELECTRIC_LOCOMOTIVE, electricBox).toggleAutomatic(new Vec3(1, 0, 0));
			engineOfType(level, ModEntities.ELECTRIC_LOCOMOTIVE, flatBox).toggleAutomatic(new Vec3(1, 0, 0));
			return true;
		});
		context.waitTicks(10);
		int charge = server.computeOnServer(s -> engineOfType(singleplayer.getConnection().getServerLevel(), ModEntities.ELECTRIC_LOCOMOTIVE, electricBox).getFuel());
		double maxDieselSpeed = 0;
		for (int i = 0; i < 12; i++) {
			context.waitTicks(10);
			double v = server.computeOnServer(s -> {
				Vec3 m = engineOfType(singleplayer.getConnection().getServerLevel(), ModEntities.DIESEL_SHUNTER, dieselBox).getDeltaMovement();
				return Math.sqrt(m.x * m.x + m.z * m.z);
			});
			maxDieselSpeed = Math.max(maxDieselSpeed, v);
			if (i == 4) {
				server.runCommand("tp @a %.1f %.1f %.1f 0 20".formatted(x + 9.0, y + 2.5, line - 5.0));
				context.waitTicks(1);
				cleanScreenshot(context, "34_diesel_and_electric");
			}
		}
		double[] moved = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			LocomotiveEntity electric = engineOfType(level, ModEntities.ELECTRIC_LOCOMOTIVE, electricBox);
			return new double[] {
					engineOfType(level, ModEntities.DIESEL_SHUNTER, dieselBox).getX() - (x + 1.5),
					electric.getX() - (x + 1.5),
					engineOfType(level, ModEntities.ELECTRIC_LOCOMOTIVE, flatBox).getX() - (x + 1.5),
					electric.getFuel(), electric.getMaxFuel()};
		});
		log("engines: diesel moved %.1f (top %.3f), electric charged to %d, moved %.1f, %d/%d left; uncharged electric moved %.2f".formatted(
				moved[0], maxDieselSpeed, charge, moved[1], (int) moved[3], (int) moved[4], moved[2]));
		check(moved[0] > 10 && maxDieselSpeed < 0.305, "a diesel shunter runs on its own fuel, a little slower than steam (moved %.1f, top %.3f)".formatted(moved[0], maxDieselSpeed));
		check(charge > 0 && moved[1] > 10, "an electric engine charges on a powered rail and runs off it (charge %d, moved %.1f)".formatted(charge, moved[1]));
		check(Math.abs(moved[2]) < 0.1, "an electric engine with no charge stays put on plain rails (moved %.2f)".formatted(moved[2]));
		server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			engineOfType(level, ModEntities.DIESEL_SHUNTER, dieselBox).toggleAutomatic(new Vec3(1, 0, 0));
			engineOfType(level, ModEntities.ELECTRIC_LOCOMOTIVE, electricBox).toggleAutomatic(new Vec3(1, 0, 0));
			engineOfType(level, ModEntities.ELECTRIC_LOCOMOTIVE, flatBox).toggleAutomatic(new Vec3(1, 0, 0));
			return true;
		});
	}

	/** Dye repaints engines and coaches (and water washes them); the new coaches can be ridden. */
	private void paintAndCoachesTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 2, y, line, x + 30, y, line));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 2, y, line + 4, x + 30, y, line + 4));
		String[] stock = {"diesel_shunter", "electric_locomotive", "dining_car", "sleeping_car", "observation_car", "mail_van"};
		for (int k = 0; k < stock.length; k++) {
			server.runCommand("summon zacs_ironhorse:%s %.1f %d %.1f".formatted(stock[k], x + k * 2.5 + 0.5, y, line + 0.5));
		}
		String[] painted = {"locomotive", "passenger_coach", "passenger_coach", "passenger_coach", "caboose", "coal_wagon"};
		for (int k = 0; k < painted.length; k++) {
			server.runCommand("summon zacs_ironhorse:%s %.1f %d %.1f".formatted(painted[k], x + k * 2.5 + 0.5, y, line + 4.5));
		}
		context.waitTicks(5);
		AABB paintBox = new AABB(x - 3, y - 1, line + 3, x + 31, y + 2, line + 6);
		Item[] dyes = {Items.DYE.blue(), Items.DYE.red(), Items.DYE.yellow(), Items.DYE.lightBlue(), Items.DYE.purple(), Items.DYE.red()};
		int[][] result = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			ServerPlayer player = level.players().get(0);
			List<AbstractMinecart> carts = level.getEntitiesOfClass(AbstractMinecart.class, paintBox, c -> true);
			carts.sort(Comparator.comparingDouble(AbstractMinecart::getX));
			int[] paints = new int[carts.size()];
			int[] ids = new int[carts.size()];
			for (int k = 0; k < carts.size(); k++) {
				AbstractMinecart cart = carts.get(k);
				ids[k] = cart.getId();
				if (cart instanceof PaintableMinecart vehicle && vehicle.canBePainted()) {
					TrainInteractions.paint(player, level, vehicle, new ItemStack(dyes[k]));
					paints[k] = vehicle.getPaint();
				} else {
					paints[k] = -1;
				}
			}
			return new int[][] {paints, ids};
		});
		context.waitTicks(5);
		int[] clientPaints = new int[result[1].length];
		for (int k = 0; k < clientPaints.length; k++) {
			int id = result[1][k];
			clientPaints[k] = context.computeOnClient(client -> client.level.getEntity(id) instanceof AbstractMinecart cart
					&& cart.getDisplayBlockState().hasProperty(PaintableBodyBlock.PAINT)
					? cart.getDisplayBlockState().getValue(PaintableBodyBlock.PAINT) : -1);
		}
		log("paint: server %s, client sees %s".formatted(java.util.Arrays.toString(result[0]), java.util.Arrays.toString(clientPaints)));
		// blue 12, red 15, yellow 5, light blue 4, purple 11; the coal wagon can't be painted
		check(java.util.Arrays.equals(result[0], new int[] {12, 15, 5, 4, 11, -1}) && java.util.Arrays.equals(clientPaints, result[0]),
				"dye repaints engines and coaches, and every player sees the new colour (coal wagons stay as they are)");
		server.runCommand("tp @a %.1f %.1f %.1f 0 20".formatted(x + 6.5, y + 2.6, line - 4.5));
		context.waitTicks(1);
		cleanScreenshot(context, "35_new_rolling_stock");
		server.runCommand("tp @a %.1f %.1f %.1f 180 20".formatted(x + 6.5, y + 2.6, line + 9.5));
		context.waitTicks(1);
		cleanScreenshot(context, "36_painted");

		int washed = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			PaintableMinecart coach = (PaintableMinecart) level.getEntity(result[1][1]);
			TrainInteractions.paint(level.players().get(0), level, coach, new ItemStack(Items.WATER_BUCKET));
			return coach.getPaint();
		});
		check(washed == 0, "a water bucket washes the paint off (paint now %d)".formatted(washed));

		// the new coaches can be ridden; the mail van is a container
		String[] coaches = {"dining_car", "sleeping_car", "observation_car"};
		for (String coach : coaches) {
			server.runCommand("execute as @p at @s run ride @s mount @e[type=zacs_ironhorse:%s,limit=1,sort=nearest]".formatted(coach));
			context.waitTicks(3);
			String riding = server.computeOnServer(s -> {
				ServerPlayer player = singleplayer.getConnection().getServerLevel().players().get(0);
				return player.getVehicle() == null ? "nothing" : EntityType.getKey(player.getVehicle().getType()).getPath();
			});
			check(riding.equals(coach), "you can ride the %s (riding %s)".formatted(coach.replace('_', ' '), riding));
			server.runCommand("ride @p dismount");
			context.waitTicks(3);
		}
		int mailSlots = server.computeOnServer(s -> {
			List<FreightWagonEntity> vans = singleplayer.getConnection().getServerLevel().getEntitiesOfClass(FreightWagonEntity.class,
					new AABB(x - 3, y - 1, line - 1, x + 31, y + 2, line + 2), e -> e.getType() == ModEntities.MAIL_VAN);
			return vans.isEmpty() ? -1 : vans.get(0).getContainerSize();
		});
		check(mailSlots == 27, "the mail van holds 27 stacks of goods (%d)".formatted(mailSlots));
	}


	// ---------------------------------------------------------------- guide book and structures

	/** The guide is handed over on first joining, opens, and every page is photographed. */
	private void guideBookTest(ClientGameTestContext context, TestSingleplayerContext singleplayer) {
		TestServerContext server = singleplayer.getServer();
		context.waitTicks(5);
		String[] found = server.computeOnServer(s -> {
			ServerPlayer player = singleplayer.getConnection().getServerLevel().players().get(0);
			for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
				WrittenBookContent content = player.getInventory().getItem(i).get(DataComponents.WRITTEN_BOOK_CONTENT);
				if (content != null) {
					return new String[] {content.title().raw(), String.valueOf(content.pages().size()), String.valueOf(i)};
				}
			}
			return new String[] {"none", "0", "-1"};
		});
		log("guide in inventory: '%s', %s pages, slot %s".formatted(found[0], found[1], found[2]));
		check(found[0].equals(GuideBook.TITLE) && Integer.parseInt(found[1]) == GuideBook.PAGE_COUNT,
				"a new player is given the Railway Guide (%s pages)".formatted(found[1]));
		boolean again = server.computeOnServer(s -> GuideBook.giveIfNew(singleplayer.getConnection().getServerLevel().players().get(0)));
		check(!again, "the guide is only given once per player");

		server.runCommand("tp @a ~ ~ ~ 0 -30");
		server.computeOnServer(s -> {
			ServerPlayer player = singleplayer.getConnection().getServerLevel().players().get(0);
			player.getInventory().setSelectedSlot(Integer.parseInt(found[2]) < 9 ? Integer.parseInt(found[2]) : 0);
			if (Integer.parseInt(found[2]) >= 9) {
				player.getInventory().setItem(0, GuideBook.create());
			}
			return true;
		});
		context.waitTicks(5);
		context.getInput().holdKeyFor(options -> options.keyUse, 1);
		boolean open;
		try {
			context.waitForScreen(BookViewScreen.class);
			open = true;
		} catch (RuntimeException | AssertionError e) {
			open = false;
		}
		context.waitTicks(5);
		check(open, "right-clicking the guide opens it");
		for (int page = 1; page <= GuideBook.PAGE_COUNT && open; page++) {
			context.takeScreenshot("guide_%02d".formatted(page));
			context.getInput().pressKey(InputConstants.KEY_PAGEDOWN);
			context.waitTicks(1);
		}
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
	}

	/** Coaling stages fuel what each engine can burn; a water tower waters a steam engine. */
	private void coalingAndWaterTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 2, y, line, x + 24, y, line));
		String[] engines = {"locomotive", "diesel_shunter", "electric_locomotive"};
		for (int k = 0; k < 3; k++) {
			int ex = x + 2 + k * 6;
			server.runCommand("summon zacs_ironhorse:%s %.1f %d %.1f".formatted(engines[k], ex + 0.5, y, line + 0.5));
			server.runCommand("setblock %d %d %d minecraft:chest[facing=south]".formatted(ex, y, line + 2));
		}
		server.runCommand("summon zacs_ironhorse:locomotive %.1f %d %.1f".formatted(x + 20.5, y, line + 0.5));
		context.waitTicks(5);
		server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			containerAt(level, new BlockPos(x + 2, y, line + 2)).setItem(0, new ItemStack(Items.COAL, 10));
			containerAt(level, new BlockPos(x + 8, y, line + 2)).setItem(0, new ItemStack(Items.OAK_LOG, 5));
			containerAt(level, new BlockPos(x + 14, y, line + 2)).setItem(0, new ItemStack(Items.COAL, 10));
			return true;
		});
		for (int k = 0; k < 3; k++) {
			server.runCommand("setblock %d %d %d zacs_ironhorse:coaling_stage[facing=north]".formatted(x + 2 + k * 6, y, line + 1));
		}
		server.runCommand("setblock %d %d %d zacs_ironhorse:water_tower[facing=north,half=lower]".formatted(x + 20, y, line + 1));
		server.runCommand("setblock %d %d %d zacs_ironhorse:water_tower[facing=north,half=upper]".formatted(x + 20, y + 1, line + 1));
		context.waitTicks(40);
		AABB lineBox = new AABB(x - 3, y - 1, line - 1, x + 25, y + 2, line + 2);
		int[] r = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			List<LocomotiveEntity> all = level.getEntitiesOfClass(LocomotiveEntity.class, lineBox, e -> true);
			all.sort(Comparator.comparingDouble(LocomotiveEntity::getX));
			return new int[] {
					all.get(0).getFuel(), countItems(containerAt(level, new BlockPos(x + 2, y, line + 2))),
					all.get(1).getFuel(), countItems(containerAt(level, new BlockPos(x + 8, y, line + 2))),
					all.get(2).getFuel(), countItems(containerAt(level, new BlockPos(x + 14, y, line + 2))),
					WaterTowerBlock.isWatering(all.get(3), level.getGameTime()) ? 1 : 0};
		});
		log("coaling: steam %d (chest %d), diesel %d (chest %d), electric %d (chest %d); watering %d".formatted(r[0], r[1], r[2], r[3], r[4], r[5], r[6]));
		check(r[0] == 10 * LocomotiveEntity.FUEL_PER_COAL && r[1] == 0, "a coaling stage fuels a steam engine from the chest behind it (%d)".formatted(r[0]));
		check(r[2] == 5 * LocomotiveEntity.FUEL_PER_COAL * 300 / 1600 && r[3] == 0, "a coaling stage fuels a diesel with logs (%d)".formatted(r[2]));
		check(r[4] == 0 && r[5] == 10, "a coaling stage leaves an electric engine alone (%d, chest %d)".formatted(r[4], r[5]));
		check(r[6] == 1, "a steam engine stopped under the water tower takes water");
		server.runCommand("tp @a %.1f %.1f %.1f 0 15".formatted(x + 14.0, y + 2.5, line - 6.0));
		context.waitTicks(1);
		cleanScreenshot(context, "37_coaling_and_water");

		int[] broken = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			level.destroyBlock(new BlockPos(x + 20, y + 1, line + 1), true);
			int drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
					new AABB(x + 18, y - 1, line - 1, x + 23, y + 4, line + 4), e -> e.getItem().is(ModBlocks.WATER_TOWER.asItem()))
					.stream().mapToInt(e -> e.getItem().getCount()).sum();
			return new int[] {level.getBlockState(new BlockPos(x + 20, y, line + 1)).isAir() ? 1 : 0, drops};
		});
		check(broken[0] == 1 && broken[1] == 1, "breaking the top of a water tower takes the whole tower and drops one (%d)".formatted(broken[1]));
	}

	/** An automatic train crosses a girder bridge over a gap and runs through a tunnel portal. */
	private void bridgeAndTunnelTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x + 5, y - 3, line - 3, x + 11, y - 1, line + 3));
		server.runCommand("fill %d %d %d %d %d %d zacs_ironhorse:girder_bridge[axis=x]".formatted(x + 4, y - 1, line, x + 12, y - 1, line));
		server.runCommand("fill %d %d %d %d %d %d zacs_ironhorse:bridge_pier".formatted(x + 8, y - 3, line, x + 8, y - 2, line));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 4, y, line, x + 34, y, line));
		server.runCommand("setblock %d %d %d zacs_ironhorse:buffer_stop[facing=west]".formatted(x + 35, y, line));
		// tunnel mouth facing the approaching train, with the hillside behind it
		server.runCommand("fill %d %d %d %d %d %d minecraft:stone".formatted(x + 21, y, line - 2, x + 28, y + 3, line + 2));
		server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x + 21, y, line, x + 28, y + 1, line));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x + 21, y, line, x + 28, y, line));
		server.runCommand("setblock %d %d %d zacs_ironhorse:tunnel_portal[facing=west]".formatted(x + 20, y + 1, line));
		server.runCommand("summon zacs_ironhorse:locomotive %.1f %d %.1f".formatted(x - 2.5, y, line + 0.5));
		AABB box = new AABB(x - 5, y - 2, line - 2, x + 36, y + 3, line + 3);
		context.waitTicks(5);
		server.computeOnServer(s -> {
			LocomotiveEntity e = engineNear(singleplayer, box);
			e.addFuelUnits(LocomotiveEntity.FUEL_PER_COAL * 5);
			return e.toggleAutomatic(new Vec3(1, 0, 0));
		});
		double minY = Double.MAX_VALUE;
		double maxX = -Double.MAX_VALUE;
		boolean shot = false;
		for (int i = 0; i < 20; i++) {
			context.waitTicks(10);
			double[] p = server.computeOnServer(s -> {
				LocomotiveEntity e = engineNear(singleplayer, box);
				return new double[] {e.getX(), e.getY()};
			});
			minY = Math.min(minY, p[1]);
			maxX = Math.max(maxX, p[0]);
			if (!shot && p[0] > x + 6) {
				shot = true;
				server.runCommand("tp @a %.1f %.1f %.1f -30 12".formatted(x + 4.0, y + 1.6, line - 7.0));
				context.waitTicks(1);
				cleanScreenshot(context, "38_bridge_and_tunnel");
			}
		}
		log("bridge and tunnel: got to x+%.1f, lowest y %.2f (rail at %d)".formatted(maxX - x, minY, y));
		check(maxX > x + 26 && minY > y - 0.2, "a train crosses the girder bridge and runs through the tunnel portal (x+%.1f)".formatted(maxX - x));
		server.computeOnServer(s -> engineNear(singleplayer, box).toggleAutomatic(new Vec3(1, 0, 0)));
	}

	/** The departure board shows a train due, then at the platform, then gone; a comparator reads it. */
	private void departureBoardTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 30, y, line, x + 44, y, line));
		server.runCommand("setblock %d %d %d zacs_ironhorse:buffer_stop[facing=west]".formatted(x + 45, y, line));
		server.runCommand("setblock %d %d %d zacs_ironhorse:station_stop_board[facing=west]".formatted(x + 15, y, line - 2));
		server.runCommand("setblock %d %d %d zacs_ironhorse:departure_board[facing=south]".formatted(x + 14, y, line - 3));
		server.runCommand("setblock %d %d %d minecraft:comparator[facing=east]".formatted(x + 13, y, line - 3));
		server.runCommand("summon zacs_ironhorse:locomotive %.1f %d %.1f".formatted(x - 28.5, y, line + 0.5));
		AABB box = new AABB(x - 31, y - 2, line - 2, x + 46, y + 3, line + 3);
		BlockPos board = new BlockPos(x + 14, y, line - 3);
		context.waitTicks(5);
		server.computeOnServer(s -> {
			LocomotiveEntity e = engineNear(singleplayer, box);
			e.addFuelUnits(LocomotiveEntity.FUEL_PER_COAL * 5);
			return e.toggleAutomatic(new Vec3(1, 0, 0));
		});
		StringBuilder seen = new StringBuilder();
		int last = -1;
		int hereComparator = -1;
		int firstEta = -1;
		int lastEta = -1;
		boolean dueShot = false;
		boolean hereShot = false;
		for (int i = 0; i < 70; i++) {
			context.waitTicks(10);
			int[] st = server.computeOnServer(s -> {
				ServerLevel level = singleplayer.getConnection().getServerLevel();
				BlockState b = level.getBlockState(board);
				int comparator = level.getBlockEntity(new BlockPos(x + 13, y, line - 3)) instanceof ComparatorBlockEntity c ? c.getOutputSignal() : -1;
				return new int[] {b.getValue(DepartureBoardBlock.STATUS), b.getValue(DepartureBoardBlock.TENS) * 10 + b.getValue(DepartureBoardBlock.ONES), comparator};
			});
			if (st[0] != last) {
				seen.append(new String[] {"none", "DUE", "HERE", "GONE"}[st[0]]).append('(').append(st[1]).append(") ");
				last = st[0];
			}
			if (st[0] == DepartureBoardBlock.DUE) {
				if (firstEta < 0 && st[1] > 0) {
					firstEta = st[1];
				}
				lastEta = st[1];
				if (!dueShot && st[1] > 0 && st[1] < 6) {
					dueShot = true;
					server.runCommand("tp @a %.1f %.1f %.1f 180 5".formatted(x + 14.5, y + 0.2, line - 0.8));
					context.waitTicks(1);
					cleanScreenshot(context, "39_departure_board_due");
				}
			}
			if (st[0] == DepartureBoardBlock.HERE) {
				hereComparator = Math.max(hereComparator, st[2]);
				if (!hereShot && st[1] > 0) {
					hereShot = true;
					server.runCommand("tp @a %.1f %.1f %.1f 180 5".formatted(x + 14.5, y + 0.2, line + 2.5));
					context.waitTicks(1);
					cleanScreenshot(context, "40_departure_board_here");
				}
			}
			if (seen.toString().contains("GONE")) {
				break;
			}
		}
		log("departure board: %s; first ETA %d, last %d; comparator at the platform %d".formatted(seen.toString().trim(), firstEta, lastEta, hereComparator));
		String order = seen.toString();
		check(order.indexOf("DUE") >= 0 && order.indexOf("HERE") > order.indexOf("DUE") && order.indexOf("GONE") > order.indexOf("HERE"),
				"the departure board shows the train due, then here, then gone (%s)".formatted(order.trim()));
		check(firstEta > lastEta && lastEta >= 0, "the board counts down to the train's arrival (%d to %d)".formatted(firstEta, lastEta));
		check(hereComparator == 15, "a comparator reads 15 from the board while a train is at the platform (%d)".formatted(hereComparator));
		server.computeOnServer(s -> engineNear(singleplayer, box).toggleAutomatic(new Vec3(1, 0, 0)));
	}

	/** The turntable turns the rail and the engine on it; a coupled engine is refused. */
	private void turntableTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		BlockPos table = new BlockPos(x, y - 1, line);
		BlockPos railPos = table.above();
		server.runCommand("setblock %d %d %d zacs_ironhorse:turntable".formatted(x, y - 1, line));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x + 1, y, line, x + 12, y, line));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=north_south]".formatted(x, y, line - 6, x, y, line - 1));
		server.runCommand("setblock %d %d %d minecraft:rail".formatted(x, y, line));
		server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			level.setBlock(railPos, level.getBlockState(railPos).setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH), Block.UPDATE_CLIENTS);
			return true;
		});
		server.runCommand("summon zacs_ironhorse:locomotive %.1f %d %.1f".formatted(x + 0.5, y, line + 0.5));
		server.runCommand("summon zacs_ironhorse:passenger_coach %.1f %d %.1f".formatted(x + 0.5, y, line - 3.5));
		AABB box = new AABB(x - 1, y - 1, line - 1, x + 2, y + 2, line + 2);
		context.waitTicks(5);
		Object[] r = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			LocomotiveEntity e = engineNear(singleplayer, box);
			e.addFuelUnits(LocomotiveEntity.FUEL_PER_COAL * 5);
			e.turnAround(new Vec3(0, 0, -1));                   // front to the north
			float before = e.getFrontYaw();
			AbstractMinecart coach = level.getEntitiesOfClass(AbstractMinecart.class,
					new AABB(x - 1, y - 1, line - 5, x + 2, y + 2, line - 2), c -> !(c instanceof LocomotiveEntity)).get(0);
			Couplings.couple(e, coach);
			String refused = TurntableBlock.turn(level, table, true);
			Couplings.uncoupleAll(e);
			String turned = TurntableBlock.turn(level, table, true);
			RailShape shape = level.getBlockState(railPos).getValue(RailBlock.SHAPE);
			return new Object[] {refused, turned, shape.name(), before, e.getFrontYaw()};
		});
		log("turntable: coupled -> %s, uncoupled -> %s, rail %s, front yaw %.0f -> %.0f".formatted(r[0], r[1], r[2], (Float) r[3], (Float) r[4]));
		check(r[0] != null && r[1] == null, "the turntable refuses a coupled engine and turns an uncoupled one");
		check("EAST_WEST".equals(r[2]) && Math.abs(Math.abs((Float) r[4]) - 180.0F) < 1.0F && Math.abs((Float) r[3] - 90.0F) < 1.0F,
				"a quarter turn swings the rail and the engine from facing north to facing east");
		server.runCommand("tp @a %.1f %.1f %.1f -150 30".formatted(x - 2.5, y + 2.5, line + 5.0));
		context.waitTicks(1);
		cleanScreenshot(context, "41_turntable");
		server.computeOnServer(s -> engineNear(singleplayer, box).toggleAutomatic(new Vec3(1, 0, 0)));
		context.waitTicks(60);
		double moved = server.computeOnServer(s -> {
			List<LocomotiveEntity> found = singleplayer.getConnection().getServerLevel().getEntitiesOfClass(LocomotiveEntity.class,
					new AABB(x - 2, y - 1, line - 2, x + 14, y + 2, line + 2), e -> true);
			return found.isEmpty() ? -1.0 : found.get(0).getX() - (x + 0.5);
		});
		check(moved > 3, "the turned engine drives off along the new line (moved %.1f east)".formatted(moved));
	}


	/**
	 * Unloads a train with its chunks (saving it to disk) and loads it again: couplings, fuel,
	 * paint, the engine's front and a wagon's goods must all survive, and it must still run.
	 * Then breaks a car in the middle: the car behind must let go.
	 */
	/**
	 * On a double track a loader only works the line right in front of it, and leaves a wagon on
	 * the far line alone. A barrel clicked onto the top of a loader goes on top (it doesn't become
	 * the filter), and a piston can't shove a loader away from its settings.
	 */
	private void nextTrackTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("tp @a %d %d %d".formatted(x, y + 2, line - 5));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 4, y, line, x + 8, y, line));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 4, y, line + 1, x + 8, y, line + 1));
		BlockPos loader = new BlockPos(x, y, line - 1);
		server.runCommand("setblock %d %d %d minecraft:chest".formatted(x, y, line - 2));
		server.runCommand("setblock %d %d %d zacs_ironhorse:goods_loader[facing=south]".formatted(x, y, line - 1));
		server.computeOnServer(s -> {
			fill(containerAt(singleplayer.getConnection().getServerLevel(), new BlockPos(x, y, line - 2)), Items.COAL, 3);
			return true;
		});
		AbstractMinecart far = summonCart(singleplayer, "goods_wagon", x + 0.5, y, line + 1.5);
		context.waitTicks(40);
		int farFirst = server.computeOnServer(s -> countItems((Container) far));
		AbstractMinecart near = summonCart(singleplayer, "goods_wagon", x + 0.5, y, line + 0.5);
		context.waitTicks(60);
		int[] got = server.computeOnServer(s -> new int[] {countItems((Container) near), countItems((Container) far)});
		log("next track: far wagon %d then %d, near wagon %d".formatted(farFirst, got[1], got[0]));
		check(farFirst == 0 && got[1] == 0, "a loader leaves a wagon on the next track alone (%d, then %d)".formatted(farFirst, got[1]));
		check(got[0] == 192, "the loader fills the wagon on its own track (%d of 192)".formatted(got[0]));

		// a barrel clicked onto the top of the gantry is placed there
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:barrel");
		context.waitTicks(3);
		clickOn(context, server, x + 2.5, y, line - 0.5, x + 0.5, y + 1.0, line - 0.5);
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:air");
		boolean barrelOnTop = stateAt(singleplayer, loader.above()).is(net.minecraft.world.level.block.Blocks.BARREL);
		boolean noFilter = server.computeOnServer(s -> LoaderSettings.get(singleplayer.getConnection().getServerLevel(), loader).filter() == null);
		check(barrelOnTop && noFilter, "a barrel clicked onto a loader's top is placed there, not taken as its filter (placed %s, no filter %s)"
				.formatted(barrelOnTop, noFilter));

		// a piston can't push the loader away from its filter
		server.computeOnServer(s -> {
			LoaderSettings.set(singleplayer.getConnection().getServerLevel(), loader, new LoaderSettings.Settings(Items.COAL, false));
			return true;
		});
		server.runCommand("setblock %d %d %d minecraft:piston[facing=east]".formatted(x - 1, y, line - 1));
		server.runCommand("setblock %d %d %d minecraft:redstone_block".formatted(x - 2, y, line - 1));
		context.waitTicks(10);
		boolean stayed = stateAt(singleplayer, loader).is(ModBlocks.GOODS_LOADER);
		boolean kept = server.computeOnServer(s -> LoaderSettings.get(singleplayer.getConnection().getServerLevel(), loader).filter() == Items.COAL);
		check(stayed && kept, "a piston can't push a goods loader, so it keeps its filter (stayed %s, filter kept %s)".formatted(stayed, kept));
		server.computeOnServer(s -> {
			LoaderSettings.set(singleplayer.getConnection().getServerLevel(), loader, LoaderSettings.Settings.DEFAULT);
			return true;
		});
	}

	private void saveAndReloadTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 12, y, line, x + 40, y, line));
		server.runCommand("summon zacs_ironhorse:locomotive %.2f %d %.2f".formatted(x + 0.5, y, line + 0.5));
		server.runCommand("summon zacs_ironhorse:goods_wagon %.2f %d %.2f".formatted(x - 1.2, y, line + 0.5));
		server.runCommand("summon zacs_ironhorse:passenger_coach %.2f %d %.2f".formatted(x - 2.9, y, line + 0.5));
		server.runCommand("summon zacs_ironhorse:caboose %.2f %d %.2f".formatted(x - 4.6, y, line + 0.5));
		AABB box = new AABB(x - 13, y - 2, line - 2, x + 41, y + 3, line + 3);
		context.waitTicks(5);
		String[] before = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			List<AbstractMinecart> carts = level.getEntitiesOfClass(AbstractMinecart.class, box, c -> true);
			carts.sort(Comparator.comparingDouble((AbstractMinecart c) -> c.getX()).reversed());
			for (int i = 1; i < carts.size(); i++) {
				Couplings.couple(carts.get(i - 1), carts.get(i));
			}
			LocomotiveEntity engine = (LocomotiveEntity) carts.get(0);
			engine.addFuelUnits(12345);
			engine.setPaint(15);
			engine.turnAround(new Vec3(1, 0, 0));
			// Set to run automatically backwards, then stopped: it keeps that cruising notch.
			engine.toggleAutomatic(new Vec3(-1, 0, 0));
			engine.toggleAutomatic(new Vec3(-1, 0, 0));
			fill((Container) carts.get(1), Items.IRON_INGOT, 5);
			return new String[] {engine.getUUID().toString(), carts.get(1).getUUID().toString(),
					carts.get(2).getUUID().toString(), carts.get(3).getUUID().toString(), String.valueOf(engine.getFrontYaw())};
		});

		// Far away: the test area's chunks unload and the train is written to disk. Earlier tests
		// leave automatic trains running, which would keep the area loaded: switch that off here.
		server.runCommand("gamerule zacs_ironhorse:trains_keep_chunks_loaded false");
		server.runCommand("tp @a %d %d %d".formatted(x + 3000, y + 2, line));
		boolean unloaded = false;
		for (int i = 0; i < 60 && !unloaded; i++) {
			context.waitTicks(10);
			unloaded = server.computeOnServer(s -> singleplayer.getConnection().getServerLevel().getEntity(java.util.UUID.fromString(before[0])) == null);
		}
		check(unloaded, "the train unloads with its chunks when the player goes away");
		server.runCommand("gamerule zacs_ironhorse:trains_keep_chunks_loaded true");
		server.runCommand("tp @a %d %d %d".formatted(x, y + 2, line - 6));
		boolean back = false;
		for (int i = 0; i < 60 && !back; i++) {
			context.waitTicks(10);
			back = server.computeOnServer(s -> singleplayer.getConnection().getServerLevel().getEntity(java.util.UUID.fromString(before[3])) != null);
		}
		context.waitTicks(20);
		String after = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			Entity e0 = level.getEntity(java.util.UUID.fromString(before[0]));
			if (!(e0 instanceof LocomotiveEntity engine)) {
				return "engine missing";
			}
			AbstractMinecart wagon = Couplings.followerOf(engine);
			AbstractMinecart coach = wagon == null ? null : Couplings.followerOf(wagon);
			AbstractMinecart caboose = coach == null ? null : Couplings.followerOf(coach);
			return "fuel=%d paint=%d front=%.0f wagon=%s goods=%d coach=%s caboose=%s".formatted(engine.getFuel(), engine.getPaint(), engine.getFrontYaw(),
					wagon != null && wagon.getUUID().toString().equals(before[1]), wagon instanceof Container c ? countItems(c) : -1,
					coach != null && coach.getUUID().toString().equals(before[2]), caboose != null && caboose.getUUID().toString().equals(before[3]));
		});
		log("after reloading: " + after + " (front before " + before[4] + ")");
		check(back && after.equals("fuel=12345 paint=15 front=%.0f wagon=true goods=320 coach=true caboose=true".formatted(Float.parseFloat(before[4]))),
				"a train comes back from disk coupled, with its fuel, paint, front and goods (" + after + ")");
		int cruise = server.computeOnServer(s -> singleplayer.getConnection().getServerLevel()
				.getEntity(java.util.UUID.fromString(before[0])) instanceof LocomotiveEntity e ? e.getCruiseNotch() : 0);
		check(cruise == -LocomotiveEntity.AUTO_CRUISE_NOTCH,
				"an engine set to run automatically backwards keeps its full cruising speed after reloading (notch %d, want %d)"
						.formatted(cruise, -LocomotiveEntity.AUTO_CRUISE_NOTCH));

		server.computeOnServer(s -> ((LocomotiveEntity) singleplayer.getConnection().getServerLevel()
				.getEntity(java.util.UUID.fromString(before[0]))).toggleAutomatic(new Vec3(1, 0, 0)));
		context.waitTicks(60);
		double moved = server.computeOnServer(s -> singleplayer.getConnection().getServerLevel()
				.getEntity(java.util.UUID.fromString(before[0])).getX() - (x + 0.5));
		check(moved > 3, "a reloaded train still runs (moved %.1f)".formatted(moved));
		server.computeOnServer(s -> ((LocomotiveEntity) singleplayer.getConnection().getServerLevel()
				.getEntity(java.util.UUID.fromString(before[0]))).toggleAutomatic(new Vec3(1, 0, 0)));
		context.waitTicks(40);

		// Break the coach in the middle: the caboose must let go of it.
		server.runCommand("kill " + before[2]);
		context.waitTicks(5);
		boolean released = server.computeOnServer(s -> {
			Entity caboose = singleplayer.getConnection().getServerLevel().getEntity(java.util.UUID.fromString(before[3]));
			return caboose != null && Couplings.leaderId(caboose) == null;
		});
		check(released, "when a car in the middle is destroyed, the car behind it lets go");
	}


	// ---------------------------------------------------------------- lineside

	private BlockPos linesidePole;
	private BlockPos linesideFrame;
	private BlockPos linesideSignal;
	private BlockPos linesidePoints;

	private static int wires(TestSingleplayerContext singleplayer, BlockPos pole) {
		return singleplayer.getServer().computeOnServer(s -> TelegraphWires.count(singleplayer.getConnection().getServerLevel(), pole));
	}

	private static BlockState stateAt(TestSingleplayerContext singleplayer, BlockPos pos) {
		return singleplayer.getServer().computeOnServer(s -> singleplayer.getConnection().getServerLevel().getBlockState(pos));
	}

	/** Stands the player a little way in front of a block, looking at a point on it, and right-clicks. */
	private static void clickOn(ClientGameTestContext context, TestServerContext server, double px, double py, double pz,
			double tx, double ty, double tz) {
		// Aim from the eyes (tp's "facing" aims from the feet).
		double dx = tx - px, dy = ty - (py + 1.62), dz = tz - pz;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		server.runCommand("tp @a %.2f %.2f %.2f %.2f %.2f".formatted(px, py, pz, yaw, pitch));
		context.waitTicks(8);
		// Right-click whatever the crosshair is on, the way the use key does.
		String aimed = context.computeOnClient(client -> {
			if (!(client.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)
					|| hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
				return "nothing (" + client.hitResult + ")";
			}
			var result = client.gameMode.useItemOn(client.player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
			return client.level.getBlockState(hit.getBlockPos()) + " at " + hit.getBlockPos() + " hit " + hit.getLocation() + " -> " + result;
		});
		log("click: " + aimed);
		context.waitTicks(6);
	}

	/**
	 * Telegraph wires string themselves, restring when a pole is put in or taken out, and climb a
	 * hill. Mile and gradient posts change when clicked. The fence joins up. A lever frame lever is
	 * linked with the coupler by clicking, and pulling levers clears a signal and throws points.
	 */
	private void linesideTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("ride @p dismount");
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 12, y, line, x + 40, y, line));
		int poleZ = line - 3;
		for (int i = 0; i <= 24; i += 8) {
			int top = i == 24 ? y + 4 : y + 2;
			server.runCommand("fill %d %d %d %d %d %d zacs_ironhorse:telegraph_pole".formatted(x + i, y, poleZ, x + i, top - 1, poleZ));
			server.runCommand("setblock %d %d %d zacs_ironhorse:telegraph_pole_top[axis=x]".formatted(x + i, top, poleZ));
		}
		BlockPos p0 = new BlockPos(x, y + 2, poleZ);
		BlockPos p8 = new BlockPos(x + 8, y + 2, poleZ);
		BlockPos p16 = new BlockPos(x + 16, y + 2, poleZ);
		BlockPos p24 = new BlockPos(x + 24, y + 4, poleZ);
		BlockPos p4 = new BlockPos(x + 4, y + 2, poleZ);
		this.linesidePole = p0;
		context.waitTicks(5);
		String strung = "%d %d %d %d".formatted(wires(singleplayer, p0), wires(singleplayer, p8), wires(singleplayer, p16), wires(singleplayer, p24));
		check(strung.equals("3 3 3 0"), "telegraph wires string themselves from pole to pole, up a 2-block rise too (segments " + strung + ")");

		server.runCommand("setblock %d %d %d zacs_ironhorse:telegraph_pole_top[axis=x]".formatted(p4.getX(), p4.getY(), p4.getZ()));
		context.waitTicks(3);
		String between = "%d %d %d".formatted(wires(singleplayer, p0), wires(singleplayer, p4), wires(singleplayer, p8));
		server.runCommand("setblock %d %d %d minecraft:air".formatted(p4.getX(), p4.getY(), p4.getZ()));
		server.runCommand("setblock %d %d %d minecraft:air".formatted(p8.getX(), p8.getY(), p8.getZ()));
		context.waitTicks(3);
		String gap = "%d %d".formatted(wires(singleplayer, p0), wires(singleplayer, p4));
		server.runCommand("setblock %d %d %d zacs_ironhorse:telegraph_pole_top[axis=x]".formatted(p8.getX(), p8.getY(), p8.getZ()));
		context.waitTicks(3);
		String mended = "%d %d".formatted(wires(singleplayer, p0), wires(singleplayer, p8));
		log("wires: pole put in between " + between + ", two taken out " + gap + ", put back " + mended);
		check(between.equals("3 3 3") && gap.equals("0 0") && mended.equals("3 3"),
				"wires restring when a pole is put in, take down when the gap is too wide, and come back");
		long strays = server.computeOnServer(s -> (long) singleplayer.getConnection().getServerLevel().getEntitiesOfClass(net.minecraft.world.entity.Display.BlockDisplay.class,
				new AABB(x - 2, y - 2, poleZ - 2, x + 30, y + 8, poleZ + 2), e -> e.entityTags().contains(TelegraphWires.TAG)).size());
		check(strays == 9, "no stray wires are left behind (found " + strays + " segments, expected 9)");
		String shown = server.computeOnServer(s -> {
			try {
				var getter = net.minecraft.world.entity.Display.BlockDisplay.class.getDeclaredMethod("getBlockState");
				getter.setAccessible(true);
				StringBuilder blocks = new StringBuilder();
				for (var wire : singleplayer.getConnection().getServerLevel().getEntitiesOfClass(net.minecraft.world.entity.Display.BlockDisplay.class,
						new AABB(p0), e -> e.entityTags().contains(TelegraphWires.TAG))) {
					blocks.append(((BlockState) getter.invoke(wire)).is(ModBlocks.TELEGRAPH_WIRES) ? "wire " : "EMPTY ");
				}
				return blocks.toString().trim();
			} catch (ReflectiveOperationException e) {
				return "unreadable: " + e;
			}
		});
		check(shown.equals("wire wire wire"), "each wire segment shows the wire block (" + shown + ")");

		// mile post, gradient post and fence, on the other side of the line
		int sideZ = line + 2;
		server.runCommand("setblock %d %d %d zacs_ironhorse:mile_post[facing=north,tens=1,ones=2]".formatted(x + 2, y, sideZ));
		server.runCommand("setblock %d %d %d zacs_ironhorse:gradient_post[facing=north,left=0,right=3]".formatted(x + 5, y, sideZ));
		server.runCommand("fill %d %d %d %d %d %d zacs_ironhorse:lineside_fence".formatted(x - 6, y, line + 4, x + 30, y, line + 4));
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:air");
		context.waitTicks(3);
		BlockPos mile = new BlockPos(x + 2, y, sideZ);
		clickOn(context, server, x + 2.5, y, sideZ - 2.0, x + 2.5, y + 0.7, sideZ + 0.45);
		int counted = MilePostBlock.number(stateAt(singleplayer, mile));
		BlockPos grad = new BlockPos(x + 5, y, sideZ);
		// facing north: the left arm, seen from the front, is towards +X
		clickOn(context, server, x + 5.5, y, sideZ - 2.0, x + 5.75, y + 0.8, sideZ + 0.45);
		BlockState gs = stateAt(singleplayer, grad);
		BlockState fence = stateAt(singleplayer, new BlockPos(x, y, line + 4));
		BlockState fenceEnd = stateAt(singleplayer, new BlockPos(x + 29, y, line + 4));
		log("mile post 12 -> %d, gradient left %d right %d".formatted(counted, gs.getValue(GradientPostBlock.LEFT), gs.getValue(GradientPostBlock.RIGHT)));
		check(counted == 13, "right-clicking a mile post counts it up (12 -> " + counted + ")");
		check(gs.getValue(GradientPostBlock.LEFT) == 1 && gs.getValue(GradientPostBlock.RIGHT) == 3, "right-clicking a gradient post arm changes that arm only");
		check(fence.getValue(FenceBlock.EAST) && fenceEnd.getValue(FenceBlock.EAST) && !fence.getValue(FenceBlock.NORTH),
				"lineside fence joins up along its run");

		// a signal box: lever frame, a signal and a points lever beside a junction
		BlockPos frame = new BlockPos(x + 12, y, line - 6);
		BlockPos signal = new BlockPos(x + 20, y, line - 1);
		BlockPos points = new BlockPos(x + 31, y, line - 1);
		this.linesideFrame = frame;
		this.linesideSignal = signal;
		this.linesidePoints = points;
		server.runCommand("setblock %d %d %d minecraft:rail[shape=north_south]".formatted(x + 31, y, line + 1));
		server.runCommand("setblock %d %d %d minecraft:rail".formatted(x + 31, y, line));
		server.runCommand("setblock %d %d %d zacs_ironhorse:points_lever[facing=north]".formatted(points.getX(), points.getY(), points.getZ()));
		server.runCommand("setblock %d %d %d zacs_ironhorse:railway_signal[facing=west]".formatted(signal.getX(), signal.getY(), signal.getZ()));
		server.runCommand("fill %d %d %d %d %d %d minecraft:bricks".formatted(x + 10, y - 1, line - 8, x + 14, y - 1, line - 5));
		server.runCommand("fill %d %d %d %d %d %d minecraft:spruce_planks".formatted(x + 10, y, line - 8, x + 14, y + 2, line - 8));
		server.runCommand("setblock %d %d %d zacs_ironhorse:lever_frame[facing=south]".formatted(frame.getX(), frame.getY(), frame.getZ()));
		server.runCommand("setblock %d %d %d zacs_ironhorse:signal_box_nameboard[facing=south]".formatted(x + 12, y + 2, line - 7));
		context.waitTicks(3);

		// lever 1 linked in code, lever 3 by clicking with the coupler like a player would
		server.computeOnServer(s -> {
			LeverLinks.link(singleplayer.getConnection().getServerLevel(), frame, 0, signal);
			return true;
		});
		server.runCommand("item replace entity @a weapon.mainhand with zacs_ironhorse:coupler");
		context.waitTicks(3);
		clickOn(context, server, frame.getX() + 0.5, y, frame.getZ() + 2.4, frame.getX() + 0.5, y + 0.5, frame.getZ() + 0.6);
		clickOn(context, server, points.getX() + 0.5, y, points.getZ() - 1.8, points.getX() + 0.5, y + 0.4, points.getZ() + 0.4);
		BlockPos linked = server.computeOnServer(s -> LeverLinks.targets(singleplayer.getConnection().getServerLevel(), frame).get(2));
		check(points.equals(linked), "clicking lever 3 then a points lever with the coupler links them (got " + linked + ")");

		boolean redBefore = !stateAt(singleplayer, signal).getValue(PoweredFacingBlock.POWERED);
		boolean pointsBefore = stateAt(singleplayer, points).getValue(PoweredFacingBlock.POWERED);
		server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			LeverFrameBlock.pull(level, frame, level.getBlockState(frame), 0, null);
			return true;
		});
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:air");
		context.waitTicks(3);
		clickOn(context, server, frame.getX() + 0.5, y, frame.getZ() + 2.4, frame.getX() + 0.5, y + 0.5, frame.getZ() + 0.6);
		BlockState sig = stateAt(singleplayer, signal);
		BlockState pts = stateAt(singleplayer, points);
		BlockState fr = stateAt(singleplayer, frame);
		log("lever frame: signal %s, points %s, frame %s".formatted(sig, pts, fr));
		check(redBefore && sig.getValue(PoweredFacingBlock.POWERED) && sig.getValue(RailwaySignalBlock.LEVER),
				"pulling lever 1 clears its signal from 8 blocks away, with no redstone");
		check(!pointsBefore && pts.getValue(PoweredFacingBlock.POWERED) && fr.getValue(LeverFrameBlock.LEVERS[2]),
				"right-clicking lever 3 throws its points");

		server.runCommand("tp @a %.1f %.1f %.1f facing %d %d %d".formatted(x - 5.5, y + 2.5, line - 9.5, x + 14, y + 1, line));
		context.waitTicks(10);
		cleanScreenshot(context, "42_lineside");
		server.runCommand("tp @a %.1f %.1f %.1f facing %d %d %d".formatted(x + 3.8, y + 1.2, sideZ - 2.8, x + 4, y, sideZ));
		context.waitTicks(10);
		cleanScreenshot(context, "43_mile_and_gradient_posts");
		server.runCommand("tp @a %.1f %.1f %.1f facing %.1f %.1f %.1f".formatted(frame.getX() + 0.5, y + 0.6, frame.getZ() + 2.6,
				frame.getX() + 0.5, y + 0.3, frame.getZ() + 0.5));
		context.waitTicks(10);
		cleanScreenshot(context, "44_lever_frame");
		server.runCommand("tp @a %.1f %.1f %.1f facing %d %d %d".formatted(x + 4.5, y + 2.2, poleZ - 2.5, x + 12, y + 2, poleZ));
		context.waitTicks(10);
		cleanScreenshot(context, "45_telegraph_wires");
	}

	/** After the save-and-reload test: wires and lever links come back from disk; then the frame is broken. */
	private void linesideAfterReloadTest(ClientGameTestContext context, TestSingleplayerContext singleplayer) {
		TestServerContext server = singleplayer.getServer();
		BlockPos frame = this.linesideFrame;
		BlockPos signal = this.linesideSignal;
		server.runCommand("tp @a %d %d %d".formatted(frame.getX(), frame.getY() + 2, frame.getZ() + 4));
		context.waitTicks(40);
		int segments = wires(singleplayer, this.linesidePole);
		List<BlockPos> targets = server.computeOnServer(s -> LeverLinks.targets(singleplayer.getConnection().getServerLevel(), frame));
		BlockState sig = stateAt(singleplayer, signal);
		log("after reloading: wires " + segments + ", links " + targets + ", signal " + sig);
		check(segments == 3, "telegraph wires come back from disk");
		check(signal.equals(targets.get(0)) && this.linesidePoints.equals(targets.get(2)) && targets.get(1) == null,
				"lever frame links come back from disk");
		check(sig.getValue(PoweredFacingBlock.POWERED), "a signal held clear by a lever stays clear after reloading");

		server.runCommand("setblock %d %d %d minecraft:air destroy".formatted(frame.getX(), frame.getY(), frame.getZ()));
		context.waitTicks(3);
		BlockState after = stateAt(singleplayer, signal);
		List<BlockPos> gone = server.computeOnServer(s -> LeverLinks.targets(singleplayer.getConnection().getServerLevel(), frame));
		check(!after.getValue(PoweredFacingBlock.POWERED) && !after.getValue(RailwaySignalBlock.LEVER) && gone.stream().allMatch(t -> t == null),
				"breaking the lever frame forgets its links and its signal goes back to red");
	}


	// ---------------------------------------------------------------- station dressing

	private BlockPos stationSign;
	private BlockPos stationTrolley;

	/**
	 * The name sign shows a name on both faces and takes a new one from a name tag; the ticket
	 * window swaps paper for a ticket to that station; the trolley opens and holds goods; churns
	 * stack up to four; canopy squares join and keep a valance only on open edges.
	 */
	private void stationDressingTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("ride @p dismount");
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 12, y, line, x + 30, y, line));
		server.runCommand("fill %d %d %d %d %d %d zacs_ironhorse:platform_edge[facing=south]".formatted(x - 6, y - 1, line - 1, x + 26, y - 1, line - 1));
		server.runCommand("fill %d %d %d %d %d %d minecraft:smooth_stone".formatted(x - 6, y - 1, line - 6, x + 26, y - 1, line - 2));

		BlockPos sign = new BlockPos(x + 4, y, line - 3);
		this.stationSign = sign;
		server.runCommand("setblock %d %d %d zacs_ironhorse:station_name_sign[facing=south,half=lower]".formatted(sign.getX(), sign.getY(), sign.getZ()));
		server.runCommand("setblock %d %d %d zacs_ironhorse:station_name_sign[facing=south,half=upper]".formatted(sign.getX(), sign.getY() + 1, sign.getZ()));
		context.waitTicks(3);
		String before = server.computeOnServer(s -> StationNames.nameAt(singleplayer.getConnection().getServerLevel(), sign));
		int textsBefore = server.computeOnServer(s -> StationNames.textCount(singleplayer.getConnection().getServerLevel(), sign));
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:name_tag[minecraft:custom_name=\"Ironbridge\"]");
		context.waitTicks(3);
		clickOn(context, server, sign.getX() + 0.5, y, sign.getZ() + 2.6, sign.getX() + 0.5, y + 1.4, sign.getZ() + 0.45);
		String after = server.computeOnServer(s -> StationNames.nameAt(singleplayer.getConnection().getServerLevel(), sign));
		int textsAfter = server.computeOnServer(s -> StationNames.textCount(singleplayer.getConnection().getServerLevel(), sign));
		log("name sign: %s (%d texts) -> %s (%d texts)".formatted(before, textsBefore, after, textsAfter));
		check(before.equals(StationNames.DEFAULT) && textsBefore == 2, "a new station name sign shows STATION on both faces");
		check(after.equals("Ironbridge") && textsAfter == 2, "clicking the sign with a named name tag renames it, with no old text left behind");

		// ticket office window on a wall behind the platform
		BlockPos window = new BlockPos(x + 9, y + 1, line - 3);
		server.runCommand("fill %d %d %d %d %d %d minecraft:bricks".formatted(x + 7, y, line - 4, x + 11, y + 2, line - 4));
		server.runCommand("setblock %d %d %d zacs_ironhorse:ticket_office_window[facing=south]".formatted(window.getX(), window.getY(), window.getZ()));
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:paper 3");
		// in survival, so the paper is really used up
		server.runCommand("gamemode survival @a");
		context.waitTicks(3);
		clickOn(context, server, window.getX() + 0.5, y, window.getZ() + 2.1, window.getX() + 0.5, window.getY() + 0.5, window.getZ() + 0.25);
		server.runCommand("gamemode creative @a");
		String tickets = server.computeOnServer(s -> {
			var player = s.getPlayerList().getPlayers().get(0);
			int paper = player.getMainHandItem().is(net.minecraft.world.item.Items.PAPER) ? player.getMainHandItem().getCount() : 0;
			String ticket = "none";
			for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
				ItemStack stack = player.getInventory().getItem(i);
				// the server has no English text for the mod, so read the name's key and station
				var label = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
				if (label != null && label.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
						&& t.getKey().equals("item.zacs_ironhorse.ticket_to")) {
					ticket = "Ticket to " + t.getArgs()[0];
				}
			}
			return paper + " paper, ticket: " + ticket;
		});
		log("ticket window: " + tickets);
		check(tickets.equals("2 paper, ticket: Ticket to Ironbridge"), "the ticket window swaps a paper for a ticket to the nearest station (" + tickets + ")");

		// luggage trolley: opens like a dispenser and keeps what's put in it
		BlockPos trolley = new BlockPos(x + 13, y, line - 3);
		this.stationTrolley = trolley;
		server.runCommand("setblock %d %d %d zacs_ironhorse:luggage_trolley[facing=south]".formatted(trolley.getX(), trolley.getY(), trolley.getZ()));
		context.waitTicks(3);
		boolean stocked = server.computeOnServer(s -> {
			if (singleplayer.getConnection().getServerLevel().getBlockEntity(trolley) instanceof LuggageTrolleyBlockEntity t) {
				t.setItem(4, new ItemStack(net.minecraft.world.item.Items.APPLE, 5));
				return true;
			}
			return false;
		});
		check(stocked, "the luggage trolley has its 9-slot store");
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:air");
		context.waitTicks(3);
		clickOn(context, server, trolley.getX() + 0.5, y, trolley.getZ() + 2.2, trolley.getX() + 0.5, y + 0.5, trolley.getZ() + 0.5);
		context.waitForScreen(net.minecraft.client.gui.screens.inventory.DispenserScreen.class);
		cleanScreenshot(context, "46_luggage_trolley_open");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		check(true, "right-clicking the luggage trolley opens its 9 slots");

		// milk churns: click one with churns in hand to add another
		BlockPos churns = new BlockPos(x + 16, y, line - 3);
		server.runCommand("setblock %d %d %d zacs_ironhorse:milk_churns".formatted(churns.getX(), churns.getY(), churns.getZ()));
		server.runCommand("item replace entity @a weapon.mainhand with zacs_ironhorse:milk_churns 4");
		context.waitTicks(3);
		clickOn(context, server, churns.getX() + 0.5, y, churns.getZ() + 1.8, churns.getX() + 0.5, y + 0.74, churns.getZ() + 0.5);
		int count = stateAt(singleplayer, churns).getValue(MilkChurnsBlock.CHURNS);
		check(count == 2, "placing milk churns on churns adds one to the group (now " + count + ")");
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:air");
		server.runCommand("setblock %d %d %d zacs_ironhorse:milk_churns[churns=3]".formatted(churns.getX() + 1, y, churns.getZ()));

		// canopy: three squares in a known order, held up by columns
		int roof = y + 3;
		BlockPos first = new BlockPos(x - 2, roof, line - 3);
		for (int[] at : new int[][] {{x - 2, line - 3}, {x - 1, line - 3}, {x - 2, line - 2}}) {
			server.runCommand("setblock %d %d %d zacs_ironhorse:platform_canopy".formatted(at[0], roof, at[1]));
		}
		server.runCommand("fill %d %d %d %d %d %d zacs_ironhorse:platform_canopy".formatted(x - 5, roof, line - 3, x - 3, roof, line - 2));
		server.runCommand("fill %d %d %d %d %d %d zacs_ironhorse:platform_canopy".formatted(x, roof, line - 3, x + 2, roof, line - 2));
		server.runCommand("setblock %d %d %d zacs_ironhorse:platform_canopy".formatted(x - 1, roof, line - 2));
		context.waitTicks(3);
		BlockState c = stateAt(singleplayer, first);
		log("canopy corner: " + c);
		check(c.getValue(PlatformCanopyBlock.EAST) == false && c.getValue(PlatformCanopyBlock.SOUTH) == false,
				"canopy squares join: no valance between neighbouring squares");
		for (int cx : new int[] {x - 4, x + 1}) {
			server.runCommand("fill %d %d %d %d %d %d zacs_ironhorse:canopy_column".formatted(cx, y, line - 3, cx, roof - 1, line - 3));
		}
		server.runCommand("setblock %d %d %d zacs_ironhorse:platform_bench[facing=south]".formatted(x + 6, y, line - 3));
		server.runCommand("setblock %d %d %d zacs_ironhorse:platform_lamp".formatted(x + 11, y, line - 2));

		server.runCommand("tp @a %.1f %.1f %.1f facing %d %d %d".formatted(x + 6.5, y + 1.0, line + 6.5, x + 6, y + 1, line - 3));
		context.waitTicks(10);
		cleanScreenshot(context, "47_station_dressing");
		server.runCommand("tp @a %.1f %.1f %.1f facing %d %d %d".formatted(sign.getX() + 0.5, y + 0.2, sign.getZ() + 4.5, sign.getX(), y + 1, sign.getZ()));
		context.waitTicks(10);
		cleanScreenshot(context, "48_name_sign_front");
		server.runCommand("tp @a %.1f %.1f %.1f facing %d %d %d".formatted(sign.getX() + 0.5, y + 0.2, sign.getZ() - 4.0, sign.getX(), y + 1, sign.getZ()));
		context.waitTicks(10);
		cleanScreenshot(context, "49_name_sign_back");
		server.runCommand("tp @a %.1f %.1f %.1f facing %d %d %d".formatted(x + 12.5, y + 0.6, line + 0.5, x + 13, y, line - 3));
		context.waitTicks(10);
		cleanScreenshot(context, "50_window_trolley_churns");
	}

	/** After the save-and-reload test: the station name and the trolley's goods came back; then break the trolley. */
	private void stationAfterReloadTest(ClientGameTestContext context, TestSingleplayerContext singleplayer) {
		TestServerContext server = singleplayer.getServer();
		BlockPos sign = this.stationSign;
		BlockPos trolley = this.stationTrolley;
		server.runCommand("tp @a %d %d %d".formatted(trolley.getX(), trolley.getY() + 1, trolley.getZ() + 3));
		context.waitTicks(40);
		String name = server.computeOnServer(s -> StationNames.nameAt(singleplayer.getConnection().getServerLevel(), sign));
		int texts = server.computeOnServer(s -> StationNames.textCount(singleplayer.getConnection().getServerLevel(), sign));
		String goods = server.computeOnServer(s -> singleplayer.getConnection().getServerLevel().getBlockEntity(trolley) instanceof LuggageTrolleyBlockEntity t
				? t.getItem(4).getCount() + " " + t.getItem(4).getItem() : "no trolley");
		log("after reloading: station %s (%d texts), trolley %s".formatted(name, texts, goods));
		check(name.equals("Ironbridge") && texts == 2, "the station name comes back from disk");
		check(goods.equals("5 minecraft:apple"), "the trolley's goods come back from disk");

		server.runCommand("setblock %d %d %d minecraft:air destroy".formatted(trolley.getX(), trolley.getY(), trolley.getZ()));
		context.waitTicks(5);
		int apples = server.computeOnServer(s -> singleplayer.getConnection().getServerLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
				new AABB(trolley).inflate(3), e -> e.getItem().is(net.minecraft.world.item.Items.APPLE)).stream().mapToInt(e -> e.getItem().getCount()).sum());
		check(apples == 5, "breaking the trolley drops what was in it (" + apples + " apples)");

		// a group of four milk churns breaks into four churns
		int churns = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			level.setBlock(trolley, ModBlocks.MILK_CHURNS.defaultBlockState().setValue(MilkChurnsBlock.CHURNS, 4), Block.UPDATE_ALL);
			level.destroyBlock(trolley, true);
			return level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(trolley).inflate(3),
					e -> e.getItem().is(ModBlocks.MILK_CHURNS.asItem())).stream().mapToInt(e -> e.getItem().getCount()).sum();
		});
		check(churns == 4, "breaking a group of four milk churns drops all four (" + churns + ")");

		// take the top half down: the bottom goes with it, and the name text with that
		server.runCommand("setblock %d %d %d minecraft:air".formatted(sign.getX(), sign.getY() + 1, sign.getZ()));
		context.waitTicks(3);
		int left = server.computeOnServer(s -> StationNames.textCount(singleplayer.getConnection().getServerLevel(), sign));
		check(left == 0 && !stateAt(singleplayer, sign).is(ModBlocks.STATION_NAME_SIGN), "taking the sign's top down takes the whole sign and its name text with it");
	}


	// ---------------------------------------------------------------- chunk loading

	/**
	 * An automatic train keeps running with nobody near it, because it keeps its chunks loaded;
	 * with the gamerule off it unloads like anything else.
	 */
	private void chunkLoadingTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("ride @p dismount");
		server.runCommand("tp @a %d %d %d".formatted(x, y + 2, line - 4));
		context.waitTicks(60);
		server.runCommand("forceload add %d %d %d %d".formatted(x - 4, line, x + 300, line));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 4, y, line, x + 300, y, line));
		server.runCommand("forceload remove %d %d %d %d".formatted(x - 4, line, x + 300, line));
		server.runCommand("summon zacs_ironhorse:diesel_shunter %.1f %d %.1f {Tags:[\"ih_far_train\"]}".formatted(x + 0.5, y, line + 0.5));
		context.waitTicks(10);
		java.util.UUID id = server.computeOnServer(s -> {
			LocomotiveEntity engine = singleplayer.getConnection().getServerLevel().getEntitiesOfClass(LocomotiveEntity.class,
					new AABB(x - 4, y - 1, line - 1, x + 40, y + 3, line + 2), e -> e.entityTags().contains("ih_far_train")).get(0);
			engine.addFuelUnits(24000);
			engine.toggleAutomatic(new net.minecraft.world.phys.Vec3(1, 0, 0));
			return engine.getUUID();
		});
		context.waitTicks(40);
		String state = server.computeOnServer(s -> {
			var e = (LocomotiveEntity) singleplayer.getConnection().getServerLevel().getEntity(id);
			return "automatic=%s fuel=%d x=%.1f".formatted(e.isAutomatic(), e.getFuel(), e.getX());
		});
		log("far train set going: " + state);
		String rule = server.computeOnServer(s -> TrainChunkLoading.KEEP_LOADED.id() + " / " + TrainChunkLoading.KEEP_LOADED.getDescriptionId());
		log("gamerule: " + rule);

		server.runCommand("tp @a %d %d %d".formatted(x + 3000, y + 2, line));
		context.waitTicks(40);
		double start = server.computeOnServer(s -> {
			var e = singleplayer.getConnection().getServerLevel().getEntity(id);
			return e == null ? Double.NaN : e.getX();
		});
		context.waitTicks(100);
		double later = server.computeOnServer(s -> {
			var e = singleplayer.getConnection().getServerLevel().getEntity(id);
			return e == null ? Double.NaN : e.getX();
		});
		log("automatic train with nobody near: x %.1f -> %.1f".formatted(start, later));
		check(!Double.isNaN(later) && later > start + 15, "an automatic train keeps running with nobody near it");

		server.runCommand("gamerule zacs_ironhorse:trains_keep_chunks_loaded false");
		context.waitTicks(200);
		boolean gone = server.computeOnServer(s -> singleplayer.getConnection().getServerLevel().getEntity(id) == null);
		server.runCommand("gamerule zacs_ironhorse:trains_keep_chunks_loaded true");
		check(gone, "with the gamerule off, a train with nobody near unloads with its chunks");
		server.runCommand("tp @a %d %d %d".formatted(x, y + 2, line - 4));
		context.waitTicks(40);
		server.runCommand("kill @e[tag=ih_far_train]");
		context.waitTicks(5);
	}


	// ---------------------------------------------------------------- 1.4.0

	/** Summons a vehicle tagged for clearing up later, and returns it. */
	private static AbstractMinecart summonCart(TestSingleplayerContext singleplayer, String type, double x, int y, double z) {
		return singleplayer.getServer().computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			s.getCommands().performPrefixedCommand(
					s.createCommandSourceStack().withLevel(level).withSuppressedOutput(),
					"summon zacs_ironhorse:%s %.2f %d %.2f {Tags:[\"ih14\",\"ih14_new\"]}".formatted(type, x, y, z));
			List<AbstractMinecart> found = level.getEntitiesOfClass(AbstractMinecart.class, new AABB(x - 1, y - 1, z - 1, x + 1, y + 2, z + 1),
					c -> c.entityTags().contains("ih14_new"));
			AbstractMinecart cart = found.get(0);
			cart.removeTag("ih14_new");
			return cart;
		});
	}

	/** An engine only takes fuel from a tender: a coal wagon, not a goods wagon carrying coal. */
	private void tenderTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("tp @a %d %d %d".formatted(x, y + 2, line - 4));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 2, y, line, x + 16, y, line));
		LocomotiveEntity cargoEngine = (LocomotiveEntity) summonCart(singleplayer, "locomotive", x + 3.5, y, line + 0.5);
		AbstractMinecart goods = summonCart(singleplayer, "goods_wagon", x + 1.8, y, line + 0.5);
		LocomotiveEntity tenderEngine = (LocomotiveEntity) summonCart(singleplayer, "locomotive", x + 12.5, y, line + 0.5);
		AbstractMinecart tender = summonCart(singleplayer, "coal_wagon", x + 10.8, y, line + 0.5);
		server.computeOnServer(s -> {
			Couplings.couple(cargoEngine, goods);
			Couplings.couple(tenderEngine, tender);
			fill((Container) goods, Items.COAL, 1);
			((Container) tender).setItem(0, new ItemStack(Items.COAL, 10));
			return true;
		});
		context.waitTicks(60);
		int[] result = server.computeOnServer(s -> new int[] {
				countItems((Container) goods), cargoEngine.getFuel(), countItems((Container) tender), tenderEngine.getFuel()});
		log("tender: goods wagon coal %d, its engine fuel %d; coal wagon coal %d, its engine fuel %d".formatted(result[0], result[1], result[2], result[3]));
		check(tender instanceof TenderWagonEntity && ((Container) tender).getContainerSize() == TenderWagonEntity.SIZE, "the coal wagon has 9 slots of storage");
		check(result[0] == 64 && result[1] == 0, "an engine leaves the coal in a goods wagon behind it alone (cargo, not fuel)");
		check(result[2] < 10 && result[3] > 0, "an engine takes fuel from the coal wagon behind it");
	}

	/** A stop board belongs to the track beside it; a one-way board only stops trains coming at its front. */
	private void stopBoardTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("tp @a %d %d %d".formatted(x, y + 2, line - 4));
		// two tracks side by side; the board is beside the second one
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 4, y, line, x + 40, y, line));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 4, y, line + 1, x + 40, y, line + 1));
		server.runCommand("setblock %d %d %d zacs_ironhorse:station_stop_board[facing=north]".formatted(x + 12, y, line + 2));
		LocomotiveEntity engine = (LocomotiveEntity) summonCart(singleplayer, "diesel_shunter", x + 0.5, y, line + 0.5);
		server.computeOnServer(s -> {
			engine.addFuelUnits(20000);
			engine.toggleAutomatic(new net.minecraft.world.phys.Vec3(1, 0, 0));
			return true;
		});
		context.waitTicks(100);
		double passed = server.computeOnServer(s -> engine.getX());
		log("stop board on the next track: engine at x %.1f (board at %d)".formatted(passed, x + 12));
		check(passed > x + 20, "a train runs past a stop board that belongs to the next track");

		boolean[] oneWay = server.computeOnServer(s -> {
			ServerLevel level = singleplayer.getConnection().getServerLevel();
			BlockPos board = new BlockPos(x + 30, y, line - 1);
			level.setBlock(board, ModBlocks.STATION_STOP_BOARD.defaultBlockState()
					.setValue(StopBoardBlock.FACING, Direction.WEST).setValue(StopBoardBlock.ONE_WAY, true), 3);
			BlockState state = level.getBlockState(board);
			net.minecraft.world.phys.Vec3 at = new net.minecraft.world.phys.Vec3(x + 29.5, y, line + 0.5);
			return new boolean[] {
					StopBoardBlock.appliesTo(level, board, state, at, 1, 0),   // heading east, towards its front
					StopBoardBlock.appliesTo(level, board, state, at, -1, 0)}; // heading west, at its back
		});
		check(oneWay[0] && !oneWay[1], "a one-way stop board stops trains heading towards its front only");
		server.runCommand("kill @e[tag=ih14]");
	}

	/** An automatic engine out of fuel is stalled: the departure board says LATE. */
	private void stalledTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("tp @a %d %d %d".formatted(x, y + 2, line - 4));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 4, y, line, x + 20, y, line));
		LocomotiveEntity engine = (LocomotiveEntity) summonCart(singleplayer, "locomotive", x + 10.5, y, line + 0.5);
		server.computeOnServer(s -> engine.toggleAutomatic(new net.minecraft.world.phys.Vec3(1, 0, 0)));
		server.runCommand("setblock %d %d %d zacs_ironhorse:departure_board[facing=south]".formatted(x, y, line - 2));
		context.waitTicks(30);
		boolean stalled = server.computeOnServer(s -> engine.isStalled());
		int status = stateAt(singleplayer, new BlockPos(x, y, line - 2)).getValue(DepartureBoardBlock.STATUS);
		log("stalled engine: stalled %s, board status %d".formatted(stalled, status));
		check(stalled && status == DepartureBoardBlock.LATE, "an automatic engine with no fuel is stalled and the departure board shows LATE");
		server.runCommand("tp @a %.1f %.1f %.1f facing %d %d %d".formatted(x - 1.5, y + 1.6, line + 3.5, x, y + 1, line - 2));
		context.waitTicks(10);
		cleanScreenshot(context, "51_departure_board_late");
		server.runCommand("kill @e[tag=ih14]");
	}

	/** Builds an automatic train: an engine and goods wagons behind it, each wagon all but one slot full. */
	private List<AbstractMinecart> goodsTrain(TestSingleplayerContext singleplayer, int x, int y, int line, int wagons) {
		List<AbstractMinecart> train = new java.util.ArrayList<>();
		LocomotiveEntity engine = (LocomotiveEntity) summonCart(singleplayer, "diesel_shunter", x + 0.5 + wagons * 1.7, y, line + 0.5);
		train.add(engine);
		for (int k = 1; k <= wagons; k++) {
			train.add(summonCart(singleplayer, "goods_wagon", x + 0.5 + (wagons - k) * 1.7, y, line + 0.5));
		}
		singleplayer.getServer().computeOnServer(s -> {
			for (int k = 1; k < train.size(); k++) {
				Couplings.couple(train.get(k - 1), train.get(k));
				Container wagon = (Container) train.get(k);
				for (int slot = 0; slot < wagon.getContainerSize() - 1; slot++) {
					wagon.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
				}
			}
			engine.addFuelUnits(20000);
			return true;
		});
		return train;
	}

	/** One loader fills a three-wagon train: the train edges forward a wagon at a time. */
	private void loadingRunTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("tp @a %d %d %d".formatted(x + 20, y + 2, line - 5));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 4, y, line, x + 60, y, line));
		int board = x + 30;
		server.runCommand("setblock %d %d %d zacs_ironhorse:station_stop_board[facing=south]".formatted(board, y, line - 1));
		// The engine stops about a block past where it sees the board; the first wagon is 1.7 behind it.
		BlockPos loader = new BlockPos(board - 3, y, line - 1);
		server.runCommand("setblock %d %d %d minecraft:chest".formatted(loader.getX(), y, line - 2));
		server.computeOnServer(s -> {
			fill(containerAt(singleplayer.getConnection().getServerLevel(), new BlockPos(loader.getX(), y, line - 2)), Items.COAL, 4);
			return true;
		});
		server.runCommand("setblock %d %d %d zacs_ironhorse:goods_loader[facing=south]".formatted(loader.getX(), y, loader.getZ()));
		List<AbstractMinecart> train = goodsTrain(singleplayer, x, y, line, 3);
		server.computeOnServer(s -> ((LocomotiveEntity) train.get(0)).toggleAutomatic(new net.minecraft.world.phys.Vec3(1, 0, 0)));
		int[] coal = new int[3];
		for (int wait = 0; wait < 60; wait++) {
			context.waitTicks(20);
			coal = server.computeOnServer(s -> new int[] {
					countItem((Container) train.get(1), Items.COAL), countItem((Container) train.get(2), Items.COAL),
					countItem((Container) train.get(3), Items.COAL)});
			if (coal[0] == 64 && coal[1] == 64 && coal[2] == 64) {
				break;
			}
		}
		context.waitTicks(80);
		double leftAt = server.computeOnServer(s -> train.get(0).getX());
		log("loading run: coal in wagons %s; engine now at x %.1f (board at %d)".formatted(java.util.Arrays.toString(coal), leftAt, board));
		check(coal[0] == 64 && coal[1] == 64 && coal[2] == 64, "one loader fills every wagon: the train edges forward a wagon at a time");
		check(leftAt > board + 6, "after the last wagon the train sets off again");
		server.runCommand("kill @e[tag=ih14]");
	}

	/** A steam engine pulling four coaches climbs an 8-block hill without losing its speed. */
	private void hillTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		int foot = x + 24;
		int rise = 8;
		server.runCommand("tp @a %d %d %d".formatted(foot, y + rise + 4, line - 10));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 4, y, line, foot - 1, y, line));
		for (int k = 0; k < rise; k++) {
			if (k > 0) {
				server.runCommand("fill %d %d %d %d %d %d minecraft:stone".formatted(foot + k, y, line, foot + k, y + k - 1, line));
			}
			server.runCommand("setblock %d %d %d minecraft:rail[shape=ascending_east]".formatted(foot + k, y + k, line));
		}
		int top = foot + rise;
		server.runCommand("fill %d %d %d %d %d %d minecraft:stone".formatted(top, y + rise - 1, line, top + 60, y + rise - 1, line));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(top, y + rise, line, top + 60, y + rise, line));

		List<AbstractMinecart> train = new java.util.ArrayList<>();
		LocomotiveEntity engine = (LocomotiveEntity) summonCart(singleplayer, "locomotive", x + 0.5 + 4 * 1.7, y, line + 0.5);
		train.add(engine);
		for (int k = 1; k <= 4; k++) {
			train.add(summonCart(singleplayer, "passenger_coach", x + 0.5 + (4 - k) * 1.7, y, line + 0.5));
		}
		server.computeOnServer(s -> {
			for (int k = 1; k < train.size(); k++) {
				Couplings.couple(train.get(k - 1), train.get(k));
			}
			engine.addFuelUnits(20000);
			return engine.toggleAutomatic(new net.minecraft.world.phys.Vec3(1, 0, 0));
		});

		// Speed on the level, just before the hill: blocks travelled in one second.
		double flat = 0;
		for (int wait = 0; wait < 40; wait++) {
			context.waitTicks(5);
			if (server.computeOnServer(s -> engine.getX()) > foot - 10) {
				break;
			}
		}
		double a = server.computeOnServer(s -> engine.getX());
		context.waitTicks(20);
		flat = server.computeOnServer(s -> engine.getX()) - a;

		// A picture with the train halfway up the slope.
		for (int wait = 0; wait < 80; wait++) {
			context.waitTicks(2);
			if (server.computeOnServer(s -> engine.getY()) > y + rise / 2.0) {
				break;
			}
		}
		shot(context, server, "53_hill", foot + 2, y + rise + 3, line - 20, 0f, 15f);

		// Speed at the top, once the whole train has climbed.
		double climbed = 0;
		for (int wait = 0; wait < 80; wait++) {
			context.waitTicks(5);
			if (server.computeOnServer(s -> train.get(4).getY()) > y + rise - 0.2) {
				break;
			}
		}
		double b = server.computeOnServer(s -> engine.getX());
		context.waitTicks(20);
		climbed = server.computeOnServer(s -> engine.getX()) - b;
		double[] heights = server.computeOnServer(s -> train.stream().mapToDouble(AbstractMinecart::getY).toArray());
		boolean coupled = server.computeOnServer(s -> {
			for (int k = 1; k < train.size(); k++) {
				if (!Couplings.areCoupled(train.get(k - 1), train.get(k))) {
					return false;
				}
			}
			return true;
		});
		log("hill: %.2f blocks/s on the level, %.2f blocks/s after climbing %d blocks; car heights %s".formatted(
				flat * 1.0, climbed * 1.0, rise, java.util.Arrays.toString(heights)));
		check(flat > 3.0, "the train is running at speed before the hill");
		check(climbed > flat * 0.9, "after an 8-block climb the train keeps at least 90% of its speed");
		check(climbed < flat * 1.1, "a hill doesn't make the train faster than on the level");
		check(coupled && heights[4] > y + rise - 0.2, "the whole train climbs the hill and stays coupled");
	}

	/** A loader set to coal moves only coal, and shows coal above its gantry; clicking with an empty hand clears it. */
	private void chuteFilterTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("tp @a %d %d %d".formatted(x, y + 2, line - 4));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 4, y, line, x + 8, y, line));
		BlockPos loader = new BlockPos(x, y, line - 1);
		server.runCommand("setblock %d %d %d minecraft:chest".formatted(x, y, line - 2));
		server.runCommand("setblock %d %d %d zacs_ironhorse:goods_loader[facing=south]".formatted(x, y, line - 1));
		server.computeOnServer(s -> {
			Container chest = containerAt(singleplayer.getConnection().getServerLevel(), new BlockPos(x, y, line - 2));
			chest.setItem(0, new ItemStack(Items.DIRT, 32));
			chest.setItem(1, new ItemStack(Items.COAL, 32));
			return true;
		});
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:coal");
		context.waitTicks(3);
		clickOn(context, server, x + 0.5, y, line + 1.8, x + 0.5, y + 0.5, line - 0.2);
		int shown = server.computeOnServer(s -> LoaderSettings.displayCount(singleplayer.getConnection().getServerLevel(), loader));
		AbstractMinecart wagon = summonCart(singleplayer, "goods_wagon", x + 0.5, y, line + 0.5);
		context.waitTicks(40);
		int[] got = server.computeOnServer(s -> new int[] {countItem((Container) wagon, Items.COAL), countItem((Container) wagon, Items.DIRT)});
		log("filter: wagon has %d coal, %d dirt; item shown %d".formatted(got[0], got[1], shown));
		check(got[0] == 32 && got[1] == 0 && shown == 1, "a loader set to coal moves only coal, and shows coal above it");
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:air");
		context.waitTicks(3);
		// The wagon now stands in front of the loader, so click its side instead.
		clickOn(context, server, x + 2.4, y, line - 0.5, x + 1.0, y + 0.5, line - 0.5);
		context.waitTicks(40);
		int dirt = server.computeOnServer(s -> countItem((Container) wagon, Items.DIRT));
		int shownAfter = server.computeOnServer(s -> LoaderSettings.displayCount(singleplayer.getConnection().getServerLevel(), loader));
		check(dirt == 32 && shownAfter == 0, "an empty-hand click sets the loader back to moving everything");
		server.runCommand("tp @a %.1f %.1f %.1f facing %d %d %d".formatted(x + 3.5, y + 1.6, line + 3.5, x, y + 1, line - 1));
		context.waitTicks(10);
		server.computeOnServer(s -> {
			LoaderSettings.set(singleplayer.getConnection().getServerLevel(), loader, new LoaderSettings.Settings(Items.COAL, false));
			return true;
		});
		context.waitTicks(5);
		cleanScreenshot(context, "52_loader_filter");
		server.runCommand("kill @e[tag=ih14]");
	}

	/** A loader set to wait keeps an automatic train until its wagon is full, however long that takes. */
	private void waitUntilFullTest(ClientGameTestContext context, TestSingleplayerContext singleplayer, int x, int y, int line) {
		TestServerContext server = singleplayer.getServer();
		server.runCommand("tp @a %d %d %d".formatted(x + 20, y + 2, line - 5));
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 4, y, line, x + 60, y, line));
		int board = x + 30;
		server.runCommand("setblock %d %d %d zacs_ironhorse:station_stop_board[facing=south]".formatted(board, y, line - 1));
		BlockPos loader = new BlockPos(board - 3, y, line - 1);
		BlockPos chestPos = new BlockPos(loader.getX(), y, line - 2);
		server.runCommand("setblock %d %d %d minecraft:chest".formatted(chestPos.getX(), y, chestPos.getZ()));
		server.computeOnServer(s -> {
			containerAt(singleplayer.getConnection().getServerLevel(), chestPos).setItem(0, new ItemStack(Items.COAL, 10));
			return true;
		});
		server.runCommand("setblock %d %d %d zacs_ironhorse:goods_loader[facing=south]".formatted(loader.getX(), y, loader.getZ()));
		server.runCommand("tp @a %.1f %d %.1f facing %d %d %d".formatted(loader.getX() + 0.5, y, loader.getZ() + 2.8, loader.getX(), y, loader.getZ()));
		context.waitTicks(5);
		// sneak-click with an empty hand: wait until full
		server.runCommand("item replace entity @a weapon.mainhand with minecraft:air");
		context.getInput().holdKey(options -> options.keyShift);
		clickOn(context, server, loader.getX() + 0.5, y, loader.getZ() + 2.8, loader.getX() + 0.5, y + 0.5, loader.getZ() + 0.8);
		context.getInput().releaseKey(options -> options.keyShift);
		boolean hold = server.computeOnServer(s -> LoaderSettings.get(singleplayer.getConnection().getServerLevel(), loader).hold());
		check(hold, "sneak-clicking a loader sets it to wait until the wagon is full");
		List<AbstractMinecart> train = goodsTrain(singleplayer, x, y, line, 1);
		server.computeOnServer(s -> ((LocomotiveEntity) train.get(0)).toggleAutomatic(new net.minecraft.world.phys.Vec3(1, 0, 0)));
		// arrive (about 4 s), the usual 8 s at the station, then well past when it would have left
		context.waitTicks(560);
		double stillAt = server.computeOnServer(s -> train.get(0).getX());
		int coalWaiting = server.computeOnServer(s -> countItem((Container) train.get(1), Items.COAL));
		server.computeOnServer(s -> {
			containerAt(singleplayer.getConnection().getServerLevel(), chestPos).setItem(1, new ItemStack(Items.COAL, 64));
			return true;
		});
		context.waitTicks(200);
		double after = server.computeOnServer(s -> train.get(0).getX());
		int coalAfter = server.computeOnServer(s -> countItem((Container) train.get(1), Items.COAL));
		log("wait until full: after 28 s x %.1f with %d coal; after topping up x %.1f with %d coal (board at %d)".formatted(
				stillAt, coalWaiting, after, coalAfter, board));
		check(stillAt < board + 2 && coalWaiting == 10, "a train waits at a loader set to wait while its wagon isn't full");
		check(coalAfter == 64 && after > board + 6, "once the wagon is full the train leaves");
		server.runCommand("kill @e[tag=ih14]");
	}


	private static void buildScene(TestServerContext server, int x, int y, int z, int track) {
		server.runCommand("time set noon");
		// Keep command feedback out of the screenshots (rule name differs between versions; one will work).
		server.runCommand("gamerule send_command_feedback false");
		server.runCommand("gamerule sendCommandFeedback false");
		// track, ending in a buffer stop
		server.runCommand("fill %d %d %d %d %d %d minecraft:rail".formatted(x - 30, y, track, x + 45, y, track));
		server.runCommand("setblock %d %d %d zacs_ironhorse:buffer_stop[facing=west]".formatted(x + 46, y, track));

		// station platform on the south side of the line
		server.runCommand("fill %d %d %d %d %d %d zacs_ironhorse:platform_edge[facing=north]".formatted(x + 20, y, track + 1, x + 34, y, track + 1));
		server.runCommand("fill %d %d %d %d %d %d minecraft:smooth_stone".formatted(x + 20, y, track + 2, x + 34, y, track + 3));
		for (int lx : new int[] {x + 21, x + 26, x + 33}) {
			server.runCommand("setblock %d %d %d zacs_ironhorse:platform_lamp".formatted(lx, y + 1, track + 3));
		}
		server.runCommand("setblock %d %d %d zacs_ironhorse:platform_bench[facing=north]".formatted(x + 23, y + 1, track + 3));
		server.runCommand("setblock %d %d %d zacs_ironhorse:platform_bench[facing=north]".formatted(x + 30, y + 1, track + 3));
		server.runCommand("setblock %d %d %d zacs_ironhorse:station_clock[facing=north]".formatted(x + 28, y + 1, track + 3));
		server.runCommand("setblock %d %d %d zacs_ironhorse:station_stop_board[facing=west]".formatted(x + 28, y + 1, track + 2));

		// lineside on the north side
		server.runCommand("setblock %d %d %d zacs_ironhorse:whistle_post[facing=west]".formatted(x + 10, y, track - 2));
		server.runCommand("setblock %d %d %d zacs_ironhorse:railway_signal[facing=west]".formatted(x + 6, y, track - 2));
		server.runCommand("setblock %d %d %d minecraft:redstone_block".formatted(x + 6, y - 1, track - 2));

		// level crossing: a road across the line, gates and signals powered from below
		server.runCommand("fill %d %d %d %d %d %d minecraft:gray_concrete".formatted(x - 13, y - 1, track - 6, x - 11, y - 1, track + 6));
		server.runCommand("setblock %d %d %d zacs_ironhorse:crossing_gate[facing=south]".formatted(x - 14, y, track - 2));
		server.runCommand("setblock %d %d %d zacs_ironhorse:crossing_gate[facing=north]".formatted(x - 10, y, track + 2));
		server.runCommand("setblock %d %d %d zacs_ironhorse:crossing_signal[facing=north]".formatted(x - 14, y, track - 3));
		server.runCommand("setblock %d %d %d zacs_ironhorse:crossing_signal[facing=south]".formatted(x - 10, y, track + 3));
		for (int[] p : new int[][] {{x - 14, track - 2}, {x - 10, track + 2}, {x - 14, track - 3}, {x - 10, track + 3}}) {
			server.runCommand("setblock %d %d %d minecraft:redstone_block".formatted(p[0], y - 1, p[1]));
		}
	}

	/** Moves the player to a spot, waits for the view to settle, hides the HUD the first time, takes a screenshot. */
	private boolean hudHidden;

	private void shot(ClientGameTestContext context, TestServerContext server, String name, double px, double py, double pz, float yaw, float pitch) {
		server.runCommand("tp @a %.2f %.2f %.2f %.1f %.1f".formatted(px, py, pz, yaw, pitch));
		context.waitTicks(15);
		if (!this.hudHidden && !name.startsWith("06")) {
			context.getInput().pressKey(InputConstants.KEY_F1);
			this.hudHidden = true;
			context.waitTicks(2);
		}
		context.takeScreenshot(name);
	}

	private static LocomotiveEntity engine(TestSingleplayerContext singleplayer) {
		ServerLevel level = singleplayer.getConnection().getServerLevel();
		List<LocomotiveEntity> engines = level.getEntitiesOfClass(LocomotiveEntity.class,
				new AABB(-30_000_000, -64, -30_000_000, 30_000_000, 320, 30_000_000), e -> true);
		if (engines.isEmpty()) {
			throw new AssertionError("no locomotive in the world");
		}
		return engines.get(0);
	}

	private static double engineX(TestSingleplayerContext singleplayer) {
		return singleplayer.getServer().computeOnServer(s -> engine(singleplayer).getX());
	}

	private void checkCouplings(TestSingleplayerContext singleplayer) {
		String report = singleplayer.getServer().computeOnServer(s -> {
			LocomotiveEntity engine = engine(singleplayer);
			StringBuilder sb = new StringBuilder();
			AbstractMinecart current = engine;
			int count = 1;
			while (true) {
				AbstractMinecart next = Couplings.followerOf(current);
				if (next == null) {
					break;
				}
				sb.append("%.2f ".formatted(next.distanceTo(current)));
				current = next;
				count++;
			}
			return count + " cars, gaps: " + sb;
		});
		log("train while moving: " + report);
		check(report.startsWith("5 cars"), "all five cars still coupled while moving (" + report + ")");
	}
}
