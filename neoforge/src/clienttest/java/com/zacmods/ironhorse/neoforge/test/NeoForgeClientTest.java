package com.zacmods.ironhorse.neoforge.test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import com.zacmods.ironhorse.client.RailVehicleRenderer;
import com.zacmods.ironhorse.entity.LocomotiveEntity;
import com.zacmods.ironhorse.network.DriverInputPayload;
import com.zacmods.ironhorse.registry.ModAttachments;
import com.zacmods.ironhorse.registry.ModEntities;
import com.zacmods.ironhorse.registry.ModItems;
import com.zacmods.ironhorse.train.Couplings;

/**
 * A short check of Iron Horse on the NeoForge client, run by .github/workflows/neoforge-client.yml.
 * It creates a flat world, sets out every vehicle, checks they are drawn by Iron Horse's renderer,
 * couples two cars, drives an engine with the W key, takes screenshots and quits. Every result
 * is logged as "IRONHORSE-NEO: PASS ..." or "IRONHORSE-NEO: FAIL ...".
 */
@Mod(value = "zacs_ironhorse_test", dist = Dist.CLIENT)
public final class NeoForgeClientTest {
	private static final Logger LOG = LoggerFactory.getLogger("IRONHORSE-NEO");
	private static final int Y = -60;
	private static final int TIMEOUT_TICKS = 20 * 60 * 5;

	private final List<Step> steps = new ArrayList<>();
	private int current;
	private int wait;
	private int ticks;
	private int fails;
	private int passes;
	private volatile double driveStartX = Double.NaN;
	private volatile double driveEndX = Double.NaN;
	private volatile String coupledData = "";

	private record Step(String name, int delayAfter, Consumer<Minecraft> action, java.util.function.Predicate<Minecraft> ready) {
	}

	public NeoForgeClientTest(IEventBus modBus) {
		this.plan();
		NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> this.tick(Minecraft.getInstance()));
	}

	private void step(String name, int delayAfter, Consumer<Minecraft> action) {
		this.steps.add(new Step(name, delayAfter, action, mc -> true));
	}

	private void waitFor(String name, java.util.function.Predicate<Minecraft> ready) {
		this.steps.add(new Step(name, 0, mc -> { }, ready));
	}

	private void tick(Minecraft mc) {
		this.ticks++;
		if (this.ticks > TIMEOUT_TICKS) {
			this.fail("timed out at step " + (this.current < this.steps.size() ? this.steps.get(this.current).name() : "end"));
			this.finish(mc);
			return;
		}
		if (this.current >= this.steps.size()) {
			return;
		}
		if (this.wait > 0) {
			this.wait--;
			return;
		}
		Step step = this.steps.get(this.current);
		if (!step.ready().test(mc)) {
			return;
		}
		try {
			step.action().accept(mc);
		} catch (Throwable t) {
			LOG.error("step {} threw", step.name(), t);
			this.fail("step " + step.name() + " threw " + t);
		}
		this.wait = step.delayAfter();
		this.current++;
	}

	// ---------------------------------------------------------------- the test

	private void plan() {
		waitFor("title screen", mc -> mc.gui.screen() instanceof TitleScreen);
		step("create a flat world", 5, this::createWorld);
		waitFor("world loaded", mc -> mc.level != null && mc.player != null && mc.getSingleplayerServer() != null && mc.gui.screen() == null);
		step("lay track and set out the stock", 100, mc -> {
			MinecraftServer server = mc.getSingleplayerServer();
			server.execute(() -> {
				run(server, "gamemode creative @a");
				run(server, "time set noon");
				run(server, "fill -4 " + Y + " 0 70 " + Y + " 0 minecraft:rail[shape=east_west]");
				run(server, "fill -4 " + Y + " 6 200 " + Y + " 6 minecraft:rail[shape=east_west]");
				int x = 2;
				for (EntityType<?> type : ModEntities.ALL_RAIL_VEHICLES) {
					run(server, "summon " + BuiltInRegistries.ENTITY_TYPE.getKey(type) + " " + x + ".5 " + Y + " 0.5 {Tags:[\"stock\"]}");
					x += 4;
				}
				run(server, "setblock 6 " + Y + " -3 zacs_ironhorse:railway_signal");
				run(server, "setblock 10 " + Y + " -3 zacs_ironhorse:station_stop_board");
				run(server, "tp @a 14 " + (Y + 3) + " -8 facing 14 " + Y + " 0");
			});
		});
		step("put an engine on the driving line", 40, mc -> {
			// Summoned once the track has settled, so it sits on the rail.
			MinecraftServer server = mc.getSingleplayerServer();
			server.execute(() -> run(server, "summon zacs_ironhorse:locomotive 4.5 " + Y + " 6.5 {Tags:[\"drive\"],IronHorseFuel:24000,IronHorseHasHeading:1,IronHorseHeadingX:10000,IronHorseHeadingZ:0}"));
		});
		step("check the stock is drawn by Iron Horse", 2, this::checkRenderers);
		step("check the guide, the tab and the driver channel", 2, this::checkBasics);
		step("screenshot the stock", 20, mc -> screenshot(mc, "neo_01_stock"));
		step("couple two cars", 10, mc -> {
			MinecraftServer server = mc.getSingleplayerServer();
			server.execute(() -> {
				ServerLevel level = server.overworld();
				List<AbstractMinecart> stock = level.getEntitiesOfClass(AbstractMinecart.class,
						new net.minecraft.world.phys.AABB(0, Y - 2, -2, 80, Y + 4, 2), e -> e.entityTags().contains("stock"));
				stock.sort((a, b) -> Double.compare(a.getX(), b.getX()));
				AbstractMinecart leader = stock.get(3);
				AbstractMinecart follower = stock.get(4);
				Couplings.couple(leader, follower);
				follower.addTag("follower");
				StringBuilder out = new StringBuilder();
				run(server, "data get entity @e[tag=follower,limit=1]", out);
				this.coupledData = (ModAttachments.LEADER.get(follower) != null ? "attached " : "missing ") + out;
			});
		});
		step("check the coupling is saved with the car", 2, mc -> {
			check(this.coupledData.startsWith("attached ") && this.coupledData.contains("coupled_leader"),
					"a coupling is stored on the car and written into its saved data", this.coupledData.length() > 300 ? this.coupledData.substring(0, 300) : this.coupledData);
		});
		step("climb into the engine", 30, mc -> {
			MinecraftServer server = mc.getSingleplayerServer();
			server.execute(() -> {
				run(server, "ride @p mount @e[type=zacs_ironhorse:locomotive,tag=drive,limit=1]");
				this.driveStartX = findEngine(server).getX();
			});
		});
		step("check the player is riding", 5, mc -> check(mc.player.getVehicle() instanceof LocomotiveEntity,
				"the player is riding the engine", "vehicle: " + mc.player.getVehicle()));
		for (int i = 0; i < 3; i++) {
			// Three taps of W, three notches of throttle, the same as the Fabric test.
			step("press W", 3, mc -> mc.options.keyUp.setDown(true));
			step("release W", 4, mc -> mc.options.keyUp.setDown(false));
		}
		step("let it run", 60, mc -> { });
		step("screenshot from the cab", 5, mc -> screenshot(mc, "neo_02_driving"));
		step("measure", 2, mc -> {
			MinecraftServer server = mc.getSingleplayerServer();
			server.execute(() -> {
				LocomotiveEntity engine = findEngine(server);
				this.driveEndX = engine.getX();
				StringBuilder out = new StringBuilder();
				run(server, "data get entity @e[type=zacs_ironhorse:locomotive,tag=drive,limit=1]", out);
				java.util.regex.Matcher m = java.util.regex.Pattern.compile("(IronHorse\\w+|Pos|Motion|OnGround): (\\[[^]]*]|[^,}]+)").matcher(out);
				StringBuilder fields = new StringBuilder();
				while (m.find()) {
					fields.append(m.group()).append("; ");
				}
				this.coupledData = fields.toString();
			});
		});
		step("check the engine moved", 2, mc -> check(this.driveEndX > this.driveStartX + 3,
				"driving with W moves the engine (messages from client to server work)",
				"from x=" + this.driveStartX + " to x=" + this.driveEndX + "; engine data: " + this.coupledData));
		step("finish", 0, this::finish);
	}

	private void createWorld(Minecraft mc) {
		Screen previous = mc.gui.screen();
		CreateWorldScreen.openFresh(mc, () -> mc.gui.setScreen(previous));
		if (!(mc.gui.screen() instanceof CreateWorldScreen screen)) {
			throw new IllegalStateException("the create world screen did not open");
		}
		WorldCreationUiState state = screen.getUiState();
		Holder<WorldPreset> flat = state.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT);
		state.setWorldType(new WorldCreationUiState.WorldTypeEntry(flat));
		state.setSeed("1");
		state.setGenerateStructures(false);
		state.getGameRules().set(GameRules.ADVANCE_TIME, false, null);
		state.getGameRules().set(GameRules.ADVANCE_WEATHER, false, null);
		state.getGameRules().set(GameRules.SPAWN_MOBS, false, null);
		String label = Component.translatable("selectWorld.create").getString();
		if (!press(screen.children(), label)) {
			throw new IllegalStateException("no Create button");
		}
	}

	private static boolean press(List<? extends GuiEventListener> children, String label) {
		for (GuiEventListener child : children) {
			if (child instanceof Button button && label.equals(button.getMessage().getString())) {
				button.onPress(new MouseButtonInfo(0, 0));
				return true;
			}
			if (child instanceof LayoutElement layout && !(child instanceof AbstractWidget)) {
				List<AbstractWidget> inner = new ArrayList<>();
				layout.visitWidgets(inner::add);
				if (press(inner, label)) {
					return true;
				}
			}
		}
		return false;
	}

	private void checkRenderers(Minecraft mc) {
		Set<EntityType<?>> drawn = new HashSet<>();
		Set<EntityType<?>> wrong = new HashSet<>();
		for (Entity entity : mc.level.entitiesForRendering()) {
			if (!ModEntities.ALL_RAIL_VEHICLES.contains(entity.getType())) {
				continue;
			}
			Object renderer = mc.getEntityRenderDispatcher().getRenderer(entity);
			if (renderer instanceof RailVehicleRenderer) {
				drawn.add(entity.getType());
			} else {
				wrong.add(entity.getType());
			}
		}
		check(drawn.size() == ModEntities.ALL_RAIL_VEHICLES.size() && wrong.isEmpty(),
				"every vehicle type is on the client and drawn by Iron Horse's renderer",
				drawn.size() + " of " + ModEntities.ALL_RAIL_VEHICLES.size() + " drawn, wrong renderer for " + wrong);
	}

	private void checkBasics(Minecraft mc) {
		check(mc.player.getInventory().contains(stack -> stack.is(Items.WRITTEN_BOOK)),
				"the Railway Guide is given on joining", "");
		check(BuiltInRegistries.CREATIVE_MODE_TAB.getValue(ModItems.TAB_KEY) != null,
				"the Iron Horse creative tab is registered", "");
		check(mc.getConnection() != null && mc.getConnection().hasChannel(DriverInputPayload.TYPE),
				"the driver's controls channel is open", "");
	}

	private static LocomotiveEntity findEngine(MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(LocomotiveEntity.class,
				new net.minecraft.world.phys.AABB(-10, Y - 2, 4, 220, Y + 4, 9), e -> e.entityTags().contains("drive")).get(0);
	}

	// ---------------------------------------------------------------- helpers

	private static void run(MinecraftServer server, String command) {
		run(server, command, null);
	}

	private static void run(MinecraftServer server, String command, StringBuilder out) {
		CommandSource collector = new CommandSource() {
			@Override
			public void sendSystemMessage(Component message) {
				if (out != null) {
					out.append(message.getString()).append('\n');
				}
			}

			@Override
			public boolean acceptsSuccess() {
				return true;
			}

			@Override
			public boolean acceptsFailure() {
				return true;
			}

			@Override
			public boolean shouldInformAdmins() {
				return false;
			}
		};
		CommandSourceStack source = server.createCommandSourceStack().withSource(collector);
		server.getCommands().performPrefixedCommand(source, command);
	}

	private void screenshot(Minecraft mc, String name) {
		Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), image -> {
			try {
				Path dir = mc.gameDirectory.toPath().resolve("screenshots");
				Files.createDirectories(dir);
				image.writeToFile(dir.resolve(name + ".png"));
			} catch (Exception e) {
				LOG.error("screenshot {} failed", name, e);
			} finally {
				image.close();
			}
		});
	}

	private void check(boolean ok, String what, String detail) {
		if (ok) {
			this.passes++;
			LOG.info("IRONHORSE-NEO: PASS {}", what);
		} else {
			this.fail(what + (detail.isEmpty() ? "" : " (" + detail + ")"));
		}
	}

	private void fail(String what) {
		this.fails++;
		LOG.error("IRONHORSE-NEO: FAIL {}", what);
	}

	private void finish(Minecraft mc) {
		this.current = this.steps.size();
		if (this.fails == 0) {
			LOG.info("IRONHORSE-NEO: ALL {} CHECKS PASSED", this.passes);
		} else {
			LOG.info("IRONHORSE-NEO: {} passed, {} FAILED", this.passes, this.fails);
		}
		mc.stop();
	}
}
