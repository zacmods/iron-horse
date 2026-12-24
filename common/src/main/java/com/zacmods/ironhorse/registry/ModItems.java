package com.zacmods.ironhorse.registry;

import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.zacmods.ironhorse.platform.Platform;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.item.RailVehicleItem;

public final class ModItems {
	/** Placed on rails like any minecart item; spawns a locomotive. */
	public static final Item LOCOMOTIVE = register(
			"locomotive",
			props -> new RailVehicleItem(ModEntities.LOCOMOTIVE, props),
			new Item.Properties().stacksTo(1)
	);

	public static final Item PASSENGER_COACH = register(
			"passenger_coach",
			props -> new RailVehicleItem(ModEntities.PASSENGER_COACH, props),
			new Item.Properties().stacksTo(1)
	);

	public static final Item CABOOSE = register(
			"caboose",
			props -> new RailVehicleItem(ModEntities.CABOOSE, props),
			new Item.Properties().stacksTo(1)
	);

	public static final Item COAL_WAGON = register(
			"coal_wagon",
			props -> new RailVehicleItem(ModEntities.COAL_WAGON, props),
			new Item.Properties().stacksTo(1)
	);

	public static final Item LOG_WAGON = register(
			"log_wagon",
			props -> new RailVehicleItem(ModEntities.LOG_WAGON, props),
			new Item.Properties().stacksTo(1)
	);

	public static final Item GOODS_WAGON = register(
			"goods_wagon",
			props -> new RailVehicleItem(ModEntities.GOODS_WAGON, props),
			new Item.Properties().stacksTo(1)
	);

	public static final Item CONTAINER_FLAT = register(
			"container_flat",
			props -> new RailVehicleItem(ModEntities.CONTAINER_FLAT, props),
			new Item.Properties().stacksTo(1)
	);

	public static final Item BOX_VAN = register(
			"box_van",
			props -> new RailVehicleItem(ModEntities.BOX_VAN, props),
			new Item.Properties().stacksTo(1)
	);

	public static final Item DIESEL_SHUNTER = register(
			"diesel_shunter",
			props -> new RailVehicleItem(ModEntities.DIESEL_SHUNTER, props),
			new Item.Properties().stacksTo(1)
	);

	public static final Item ELECTRIC_LOCOMOTIVE = register(
			"electric_locomotive",
			props -> new RailVehicleItem(ModEntities.ELECTRIC_LOCOMOTIVE, props),
			new Item.Properties().stacksTo(1)
	);

	public static final Item DINING_CAR = register(
			"dining_car",
			props -> new RailVehicleItem(ModEntities.DINING_CAR, props),
			new Item.Properties().stacksTo(1)
	);

	public static final Item SLEEPING_CAR = register(
			"sleeping_car",
			props -> new RailVehicleItem(ModEntities.SLEEPING_CAR, props),
			new Item.Properties().stacksTo(1)
	);

	public static final Item OBSERVATION_CAR = register(
			"observation_car",
			props -> new RailVehicleItem(ModEntities.OBSERVATION_CAR, props),
			new Item.Properties().stacksTo(1)
	);

	public static final Item MAIL_VAN = register(
			"mail_van",
			props -> new RailVehicleItem(ModEntities.MAIL_VAN, props),
			new Item.Properties().stacksTo(1)
	);

	/** Reusable tool: use on two minecarts to couple them, sneak-use to uncouple. */
	public static final Item COUPLER = register(
			"coupler",
			Item::new,
			new Item.Properties().stacksTo(1)
	);

	public static final ResourceKey<CreativeModeTab> TAB_KEY =
			ResourceKey.create(BuiltInRegistries.CREATIVE_MODE_TAB.key(), IronHorse.id("zacs_ironhorse"));

	public static final CreativeModeTab TAB = Platform.INSTANCE.creativeTab()
			.icon(() -> new ItemStack(LOCOMOTIVE))
			.title(Component.translatable("itemGroup.zacs_ironhorse"))
			.displayItems((params, output) -> {
				// Rolling stock
				output.accept(LOCOMOTIVE);
				output.accept(DIESEL_SHUNTER);
				output.accept(ELECTRIC_LOCOMOTIVE);
				output.accept(PASSENGER_COACH);
				output.accept(DINING_CAR);
				output.accept(SLEEPING_CAR);
				output.accept(OBSERVATION_CAR);
				output.accept(CABOOSE);
				output.accept(COAL_WAGON);
				output.accept(LOG_WAGON);
				output.accept(GOODS_WAGON);
				output.accept(CONTAINER_FLAT);
				output.accept(BOX_VAN);
				output.accept(MAIL_VAN);
				output.accept(COUPLER);
				// Track and lineside
				output.accept(ModBlocks.BUFFER_STOP);
				output.accept(ModBlocks.RAILWAY_SIGNAL);
				output.accept(ModBlocks.STATION_STOP_BOARD);
				output.accept(ModBlocks.WHISTLE_POST);
				output.accept(ModBlocks.POINTS_LEVER);
				output.accept(ModBlocks.GOODS_LOADER);
				output.accept(ModBlocks.GOODS_UNLOADER);
				output.accept(ModBlocks.COALING_STAGE);
				output.accept(ModBlocks.WATER_TOWER);
				output.accept(ModBlocks.TURNTABLE);
				output.accept(ModBlocks.DEPARTURE_BOARD);
				output.accept(ModBlocks.TUNNEL_PORTAL);
				output.accept(ModBlocks.GIRDER_BRIDGE);
				output.accept(ModBlocks.BRIDGE_PIER);
				output.accept(ModBlocks.CROSSING_SIGNAL);
				output.accept(ModBlocks.CROSSING_GATE);
				// Lineside
				output.accept(ModBlocks.TELEGRAPH_POLE);
				output.accept(ModBlocks.TELEGRAPH_POLE_TOP);
				output.accept(ModBlocks.MILE_POST);
				output.accept(ModBlocks.GRADIENT_POST);
				output.accept(ModBlocks.LINESIDE_FENCE);
				output.accept(ModBlocks.LEVER_FRAME);
				output.accept(ModBlocks.SIGNAL_BOX_NAMEBOARD);
				// Station dressing
				output.accept(ModBlocks.STATION_NAME_SIGN);
				output.accept(ModBlocks.PLATFORM_CANOPY);
				output.accept(ModBlocks.CANOPY_COLUMN);
				output.accept(ModBlocks.TICKET_OFFICE_WINDOW);
				output.accept(ModBlocks.LUGGAGE_TROLLEY);
				output.accept(ModBlocks.MILK_CHURNS);
				// Station
				output.accept(ModBlocks.PLATFORM_EDGE);
				output.accept(ModBlocks.PLATFORM_LAMP);
				output.accept(ModBlocks.PLATFORM_BENCH);
				output.accept(ModBlocks.STATION_CLOCK);
			})
			.build();

	private ModItems() {
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		return Registry.register(BuiltInRegistries.ITEM, IronHorse.id(name), factory.apply(properties));
	}

	public static void init() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB_KEY, TAB);
	}
}
