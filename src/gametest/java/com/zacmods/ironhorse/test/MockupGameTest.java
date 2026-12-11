package com.zacmods.ironhorse.test;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;

/**
 * Not a test: photographs proposed pieces (shown with item_display entities, no blocks
 * registered) in a station scene and a lineside scene, for deciding what to build next.
 */
public class MockupGameTest implements FabricClientGameTest {
	private static void log(String message) {
		System.out.println("IRONHORSE-TEST: " + message);
	}

	private static void show(TestServerContext server, String model, double x, double y, double z) {
		server.runCommand(("summon item_display %.3f %.3f %.3f {item:{id:\"minecraft:stick\",count:1,components:{\"minecraft:item_model\":"
				+ "\"zacs_ironhorse:mockup_%s\"}},item_display:\"none\",brightness:{block:0,sky:15}}").formatted(x, y, z, model));
	}

	private static void wire(TestServerContext server, double x, double y, double z, double length) {
		server.runCommand(("summon item_display %.3f %.3f %.3f {item:{id:\"minecraft:stick\",count:1,components:{\"minecraft:item_model\":"
				+ "\"zacs_ironhorse:mockup_wire\"}},item_display:\"none\",brightness:{block:0,sky:15},transformation:{left_rotation:[0f,0f,0f,1f],"
				+ "right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%.3ff,1f,1f]}}").formatted(x, y, z, length));
	}

	private static void shot(ClientGameTestContext context, TestServerContext server, String name,
			double cx, double cy, double cz, double tx, double ty, double tz) {
		double dx = tx - cx;
		double dz = tz - cz;
		double dy = ty - (cy + 1.62);
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		server.runCommand("tp @a %.2f %.2f %.2f %.1f %.1f".formatted(cx, cy, cz, yaw, pitch));
		context.waitTicks(3);
		context.getInput().pressKey(InputConstants.KEY_F1);
		context.waitTicks(3);
		context.takeScreenshot(name);
		context.getInput().pressKey(InputConstants.KEY_F1);
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1600, 900);
		try (TestSingleplayerContext singleplayer = context.worldBuilder()
				.adjustSettings(creator -> creator.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE))
				.create()) {
			TestServerContext server = singleplayer.getServer();
			singleplayer.getConnection().waitForChunksRender();
			BlockPos o = context.computeOnClient(client -> client.player.blockPosition());
			int x = o.getX();
			int y = o.getY();
			int z = o.getZ();
			server.runCommand("time set noon");
			server.runCommand("weather clear");
			server.runCommand("kill @e[type=item]");

			// ------------------------------------------------ station scene
			server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 30, y, z + 5, x + 30, y, z + 5));
			server.runCommand("fill %d %d %d %d %d %d minecraft:smooth_stone".formatted(x - 12, y, z + 7, x + 16, y, z + 10));
			server.runCommand("fill %d %d %d %d %d %d zacs_ironhorse:platform_edge[facing=north]".formatted(x - 12, y, z + 6, x + 16, y, z + 6));
			// booking hall: brick walls, slab roof
			server.runCommand("fill %d %d %d %d %d %d minecraft:bricks".formatted(x - 5, y + 1, z + 11, x + 3, y + 4, z + 14));
			server.runCommand("fill %d %d %d %d %d %d minecraft:dark_oak_slab".formatted(x - 6, y + 5, z + 10, x + 4, y + 5, z + 15));
			show(server, "ticket_window", x - 0.5, y + 2.5, z + 11.5);
			server.runCommand("setblock %d %d %d zacs_ironhorse:station_clock[facing=north]".formatted(x + 2, y + 3, z + 10));
			// canopy: columns every four blocks, a bay over every block
			for (int i = -10; i <= 10; i += 4) {
				show(server, "canopy_column", x + i + 0.5, y + 1.5, z + 8.5);
			}
			for (int i = -11; i <= 11; i++) {
				show(server, "canopy", x + i + 0.5, y + 3.0, z + 8.5);
			}
			server.runCommand(("summon item_display %.3f %.3f %.3f {Rotation:[180f,0f],item:{id:\"minecraft:stick\",count:1,components:{\"minecraft:item_model\":"
					+ "\"zacs_ironhorse:mockup_name_sign\"}},item_display:\"none\",brightness:{block:0,sky:15}}").formatted(x + 14.5, y + 1.5, z + 8.5));
			show(server, "luggage_trolley", x + 4.5, y + 1.5, z + 9.5);
			show(server, "milk_churns", x + 6.5, y + 1.5, z + 9.5);
			show(server, "milk_churns", x + 7.3, y + 1.5, z + 10.3);
			server.runCommand("setblock %d %d %d zacs_ironhorse:platform_bench[facing=north]".formatted(x - 6, y + 1, z + 9));
			server.runCommand("setblock %d %d %d zacs_ironhorse:platform_bench[facing=north]".formatted(x - 8, y + 1, z + 9));
			server.runCommand("setblock %d %d %d zacs_ironhorse:platform_lamp".formatted(x - 12, y + 1, z + 7));
			server.runCommand("setblock %d %d %d zacs_ironhorse:platform_lamp".formatted(x + 16, y + 1, z + 7));
			server.runCommand("setblock %d %d %d zacs_ironhorse:departure_board[facing=north]".formatted(x + 10, y + 1, z + 10));
			server.runCommand("summon zacs_ironhorse:locomotive %.1f %d %.1f".formatted(x - 3.5, y, z + 5.5));
			server.runCommand("summon zacs_ironhorse:passenger_coach %.1f %d %.1f".formatted(x - 5.2, y, z + 5.5));
			server.runCommand("summon zacs_ironhorse:dining_car %.1f %d %.1f".formatted(x - 6.9, y, z + 5.5));

			// ------------------------------------------------ lineside scene
			int l = z + 40;
			server.runCommand("fill %d %d %d %d %d %d minecraft:rail[shape=east_west]".formatted(x - 40, y, l, x + 40, y, l));
			for (int i = -32; i <= 32; i += 8) {
				show(server, "pole_base", x + i + 0.5, y + 0.5, l + 3.5);
				show(server, "pole_top", x + i + 0.5, y + 2.5, l + 3.5);
				if (i < 32) {
					for (double off : new double[] {0.0, 0.25, 0.75, 1.0}) {
						wire(server, x + i + 4.5, y + 2.75, l + 3 + off, 8.0);
					}
				}
			}
			for (int i = -40; i <= 40; i++) {
				show(server, "fence", x + i + 0.5, y + 0.5, l + 6.5);
			}
			show(server, "milepost", x + 3.5, y + 0.5, l + 2.5);
			show(server, "gradient_post", x - 5.5, y + 0.5, l + 2.5);
			// signal box: brick base, glazed cabin, slab roof, lever frames inside, nameboard
			server.runCommand("fill %d %d %d %d %d %d minecraft:bricks".formatted(x + 14, y, l + 3, x + 18, y + 1, l + 5));
			server.runCommand("fill %d %d %d %d %d %d minecraft:glass_pane hollow".formatted(x + 14, y + 2, l + 3, x + 18, y + 3, l + 5));
			for (int[] c : new int[][] {{14, 3}, {18, 3}, {14, 5}, {18, 5}}) {
				server.runCommand("fill %d %d %d %d %d %d minecraft:spruce_log".formatted(x + c[0], y + 2, l + c[1], x + c[0], y + 3, l + c[1]));
			}
			server.runCommand("fill %d %d %d %d %d %d minecraft:spruce_slab".formatted(x + 13, y + 4, l + 2, x + 19, y + 4, l + 6));
			show(server, "lever_frame", x + 15.5, y + 2.5, l + 4.5);
			show(server, "lever_frame", x + 16.5, y + 2.5, l + 4.5);
			show(server, "lever_frame", x + 17.5, y + 2.5, l + 4.5);
			show(server, "box_nameboard", x + 16.5, y + 1.5, l + 2.5);
			server.runCommand("setblock %d %d %d zacs_ironhorse:railway_signal[facing=west]".formatted(x + 24, y, l - 2));
			server.runCommand("summon zacs_ironhorse:diesel_shunter %.1f %d %.1f".formatted(x - 12.5, y, l + 0.5));
			server.runCommand("summon zacs_ironhorse:goods_wagon %.1f %d %.1f".formatted(x - 14.2, y, l + 0.5));
			server.runCommand("summon zacs_ironhorse:box_van %.1f %d %.1f".formatted(x - 15.9, y, l + 0.5));

			context.waitTicks(20);
			singleplayer.getConnection().waitForChunksRender();
			context.waitTicks(20);

			shot(context, server, "m01_station_overview", x + 21, y + 4, z - 3, x + 2, y + 2, z + 9);
			shot(context, server, "m02_under_the_canopy", x - 15, y + 1.3, z + 8.5, x + 4, y + 2.6, z + 8.5);
			shot(context, server, "m03_name_sign", x + 14.5, y + 1.4, z + 3.2, x + 14.5, y + 2.3, z + 8.5);
			shot(context, server, "m04_ticket_window_trolley_churns", x + 3, y + 2.1, z + 5.8, x + 3, y + 2.0, z + 10.5);
			shot(context, server, "m05_lineside_overview", x - 22, y + 4, l - 8, x + 4, y + 1.5, l + 4);
			shot(context, server, "m06_mile_and_gradient_posts", x - 1, y + 0.2, l - 1.5, x - 1, y + 1.4, l + 2.5);
			shot(context, server, "m07_signal_box", x + 16.5, y + 1.8, l - 4, x + 16.5, y + 2.8, l + 4);
			// cutaway: lift out the back windows to look inside
			server.runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(x + 15, y + 2, l + 5, x + 17, y + 3, l + 5));
			context.waitTicks(10);
			shot(context, server, "m08_signal_box_inside", x + 16.5, y + 3.4, l + 7.6, x + 16.5, y + 2.4, l + 4.5);
			log("mockups photographed");
		}
	}
}
