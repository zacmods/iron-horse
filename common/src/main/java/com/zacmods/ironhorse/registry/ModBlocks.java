package com.zacmods.ironhorse.registry;

import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.block.BufferStopBlock;
import com.zacmods.ironhorse.block.CrossingSignalBlock;
import com.zacmods.ironhorse.block.DecorativeFacingBlock;
import com.zacmods.ironhorse.block.FacingShapes;
import com.zacmods.ironhorse.block.LocomotiveBodyBlock;
import com.zacmods.ironhorse.block.FreightBodyBlock;
import com.zacmods.ironhorse.block.GoodsTransferBlock;
import net.minecraft.world.level.material.PushReaction;

import com.zacmods.ironhorse.block.BridgePierBlock;
import com.zacmods.ironhorse.block.CoalingStageBlock;
import com.zacmods.ironhorse.block.DepartureBoardBlock;
import com.zacmods.ironhorse.block.GirderBridgeBlock;
import com.zacmods.ironhorse.block.EngineBodyBlock;
import com.zacmods.ironhorse.block.PaintableBodyBlock;
import com.zacmods.ironhorse.block.TunnelPortalBlock;
import com.zacmods.ironhorse.block.TurntableBlock;
import com.zacmods.ironhorse.block.WaterTowerBlock;
import com.zacmods.ironhorse.block.PointsLeverBlock;
import com.zacmods.ironhorse.block.GradientPostBlock;
import com.zacmods.ironhorse.block.LeverFrameBlock;
import com.zacmods.ironhorse.block.MilePostBlock;
import com.zacmods.ironhorse.block.PostBlock;
import com.zacmods.ironhorse.block.StopBoardBlock;
import com.zacmods.ironhorse.block.LuggageTrolleyBlock;
import com.zacmods.ironhorse.block.MilkChurnsBlock;
import com.zacmods.ironhorse.block.PlatformCanopyBlock;
import com.zacmods.ironhorse.block.StationNameSignBlock;
import com.zacmods.ironhorse.block.TicketWindowBlock;
import com.zacmods.ironhorse.block.RailwaySignalBlock;
import com.zacmods.ironhorse.block.TelegraphPoleTopBlock;
import net.minecraft.world.level.block.FenceBlock;
import com.zacmods.ironhorse.block.PoweredFacingBlock;

public final class ModBlocks {
	// ------------------------------------------------------------------
	// Display bodies. Not placeable: each one is the model a rail vehicle
	// shows inside its minecart, the way the furnace minecart shows a furnace.
	// ------------------------------------------------------------------

	public static final Block LOCOMOTIVE_BODY = engineBody("locomotive_body");
	/** The locomotive as its driver sees it in first person: no chimney, dome or lamp in the way. */
	public static final Block LOCOMOTIVE_CAB_VIEW = engineBody("locomotive_cab_view");
	public static final Block DIESEL_SHUNTER_BODY = engineBody("diesel_shunter_body");
	public static final Block DIESEL_SHUNTER_CAB_VIEW = engineBody("diesel_shunter_cab_view");
	public static final Block ELECTRIC_LOCOMOTIVE_BODY = engineBody("electric_locomotive_body");
	public static final Block ELECTRIC_LOCOMOTIVE_CAB_VIEW = engineBody("electric_locomotive_cab_view");
	public static final Block PASSENGER_COACH_BODY = paintableBody("passenger_coach_body");
	public static final Block DINING_CAR_BODY = paintableBody("dining_car_body");
	public static final Block SLEEPING_CAR_BODY = paintableBody("sleeping_car_body");
	public static final Block OBSERVATION_CAR_BODY = paintableBody("observation_car_body");
	public static final Block CABOOSE_BODY = paintableBody("caboose_body");
	public static final Block COAL_WAGON_BODY = body("coal_wagon_body");
	public static final Block LOG_WAGON_BODY = body("log_wagon_body");
	public static final Block GOODS_WAGON_BODY = freightBody("goods_wagon_body");
	public static final Block CONTAINER_FLAT_BODY = freightBody("container_flat_body");
	public static final Block BOX_VAN_BODY = freightBody("box_van_body");
	public static final Block MAIL_VAN_BODY = freightBody("mail_van_body");

	// ------------------------------------------------------------------
	// Track and lineside
	// ------------------------------------------------------------------

	public static final Block BUFFER_STOP = register(
			"buffer_stop",
			BufferStopBlock::new,
			metal(3.0F)
	);

	public static final Block CROSSING_SIGNAL = register(
			"crossing_signal",
			CrossingSignalBlock::new,
			metal(2.0F).lightLevel(CrossingSignalBlock::lightLevel)
	);

	/** Red normally, green while powered or while a linked lever frame lever is pulled. */
	public static final Block RAILWAY_SIGNAL = register(
			"railway_signal",
			props -> new RailwaySignalBlock(props, FacingShapes.of(4.5, 0, 5.5, 11.5, 16, 10.5)),
			metal(2.0F).lightLevel(state -> 6)
	);

	/** Arm up normally, lowered across the road while powered. */
	public static final Block CROSSING_GATE = register(
			"crossing_gate",
			props -> new PoweredFacingBlock(props, FacingShapes.of(5, 0, 5, 11, 14, 11)),
			metal(2.0F)
	);

	/** Locomotives passing an unpowered stop board brake to a halt beside it. Power it to let trains run through. */
	public static final Block STATION_STOP_BOARD = register(
			"station_stop_board",
			props -> new StopBoardBlock(props, FacingShapes.of(0, 0, 6.5, 16, 16, 9.5)),
			metal(1.5F)
	);

	/** Locomotives passing it blow their whistle. */
	public static final Block WHISTLE_POST = register(
			"whistle_post",
			props -> new DecorativeFacingBlock(props, FacingShapes.of(3, 0, 6.5, 13, 16, 9.5), false),
			metal(1.5F)
	);

	/** Pull it to switch the junction rail next to it. */
	public static final Block POINTS_LEVER = register(
			"points_lever",
			props -> new PointsLeverBlock(props, FacingShapes.of(4, 0, 4, 12, 13, 12)),
			metal(1.5F)
	);

	// ------------------------------------------------------------------
	// Freight
	// ------------------------------------------------------------------

	/**
	 * Fills the stopped wagon under its chute from the container behind or above it. Loaders keep
	 * their item filter and wait setting by position, so a piston can't move them (as with the
	 * lever frame and the station name sign): a pushed loader used to lose its settings.
	 */
	public static final Block GOODS_LOADER = register(
			"goods_loader",
			props -> new GoodsTransferBlock(props, FacingShapes.of(2, 0, 2, 14, 16, 14), true),
			metal(3.0F).pushReaction(PushReaction.IMMOVEABLE)
	);

	/** Empties the stopped wagon under its chute into the container behind or below it. */
	public static final Block GOODS_UNLOADER = register(
			"goods_unloader",
			props -> new GoodsTransferBlock(props, FacingShapes.of(2, 0, 2, 14, 16, 14), false),
			metal(3.0F).pushReaction(PushReaction.IMMOVEABLE)
	);

	// ------------------------------------------------------------------
	// Big structures and working gadgets
	// ------------------------------------------------------------------

	/** Two blocks high; pours water into a steam engine stopped under its spout. */
	// A piston breaks it, as it would a door, rather than splitting the two halves.
	public static final Block WATER_TOWER = register("water_tower", WaterTowerBlock::new, wood(2.0F).pushReaction(PushReaction.POPPED));

	/** Fuels a steam or diesel engine stopped under its chute from the container behind it. */
	public static final Block COALING_STAGE = register(
			"coaling_stage",
			props -> new CoalingStageBlock(props, FacingShapes.of(1, 0, 3, 15, 16, 15)),
			wood(2.0F)
	);

	/** Stone tunnel mouth, placed in the block above the rail; trains pass through it. */
	public static final Block TUNNEL_PORTAL = register(
			"tunnel_portal",
			props -> new TunnelPortalBlock(props, FacingShapes.of(0, 12, 0, 16, 16, 4)),
			stone(2.0F)
	);

	/** Steel deck girders and low side trusses; lay the rail on top. */
	public static final Block GIRDER_BRIDGE = register("girder_bridge", GirderBridgeBlock::new, metal(4.0F));

	/** Stone pier to hold a bridge up. */
	public static final Block BRIDGE_PIER = register("bridge_pier", BridgePierBlock::new, stone(2.0F));

	/** Shows the next train: due (with seconds), at the platform, or just gone. */
	public static final Block DEPARTURE_BOARD = register(
			"departure_board",
			props -> new DepartureBoardBlock(props, FacingShapes.of(0, 0, 6, 16, 16, 10)),
			metal(1.5F)
	);

	/** Turns the rail on top, and the engine standing on it, a quarter turn. */
	public static final Block TURNTABLE = register("turntable", TurntableBlock::new, stone(3.0F));

	// ------------------------------------------------------------------
	// Lineside
	// ------------------------------------------------------------------

	/** A length of pole; stack as many as you like and cap them with a pole top. */
	public static final Block TELEGRAPH_POLE = register(
			"telegraph_pole",
			props -> new PostBlock(props, Block.box(6.5, 0, 6.5, 9.5, 16, 9.5)),
			wood(2.0F)
	);

	/** Crossarm and insulators; wires string themselves to the next pole top along the line. */
	// Wires are kept by position, so a piston may not move it.
	public static final Block TELEGRAPH_POLE_TOP = register("telegraph_pole_top", TelegraphPoleTopBlock::new,
			wood(2.0F).pushReaction(PushReaction.IMMOVEABLE));

	/** Not placeable: the four wires that the wire display entities show. */
	public static final Block TELEGRAPH_WIRES = registerBlockOnly("telegraph_wires", Block::new,
			BlockBehaviour.Properties.of().noOcclusion());

	/** Shows a number from 0 to 99; right-click to count up, sneak-click to count down. */
	public static final Block MILE_POST = register(
			"mile_post",
			props -> new MilePostBlock(props, FacingShapes.of(3, 0, 7, 13, 15, 9)),
			metal(1.5F)
	);

	/** Two arms showing the gradient each way: L for level, or 1 in 50, 100, 200 or 330. */
	public static final Block GRADIENT_POST = register(
			"gradient_post",
			props -> new GradientPostBlock(props, FacingShapes.of(1, 0, 7, 15, 16, 9)),
			metal(1.5F)
	);

	/** Concrete posts and wire; joins up like a fence and keeps mobs off the line. */
	public static final Block LINESIDE_FENCE = register("lineside_fence", FenceBlock::new,
			BlockBehaviour.Properties.of().strength(2.0F, 6.0F).sound(BlockSoundSets.STONE).requiresCorrectToolForDrops());

	/** Four levers, each linkable to a railway signal or points lever up to 64 blocks away. */
	public static final Block LEVER_FRAME = register("lever_frame", LeverFrameBlock::new,
			metal(2.0F).pushReaction(PushReaction.IMMOVEABLE));

	/** A three-block-wide SIGNAL BOX board for the front of a signal box; place it against the wall. */
	public static final Block SIGNAL_BOX_NAMEBOARD = register(
			"signal_box_nameboard",
			props -> new DecorativeFacingBlock(props, FacingShapes.of(0, 4, 15, 16, 11, 16), false),
			wood(1.0F)
	);

	// ------------------------------------------------------------------
	// Station
	// ------------------------------------------------------------------

	/** Three-block running-in board; shows the name given in an anvil or by a name tag. */
	public static final Block STATION_NAME_SIGN = register("station_name_sign", StationNameSignBlock::new,
			metal(2.0F).pushReaction(PushReaction.IMMOVEABLE));

	/** A square of canopy roof; squares join, with a valance round the open edges. */
	public static final Block PLATFORM_CANOPY = register("platform_canopy", PlatformCanopyBlock::new, wood(1.5F));

	/** Cast-iron column to hold the canopy up. */
	public static final Block CANOPY_COLUMN = register(
			"canopy_column",
			props -> new PostBlock(props, Block.box(5.5, 0, 5.5, 10.5, 16, 10.5)),
			metal(2.0F)
	);

	/** Barred window for the booking hall wall; swaps paper for a ticket. */
	public static final Block TICKET_OFFICE_WINDOW = register("ticket_office_window", TicketWindowBlock::new, wood(1.5F));

	/** A trolley piled with trunks; holds 9 stacks. */
	public static final Block LUGGAGE_TROLLEY = register("luggage_trolley", LuggageTrolleyBlock::new, wood(1.5F));

	/** One to four milk churns. */
	public static final Block MILK_CHURNS = register("milk_churns", MilkChurnsBlock::new, metal(1.0F));

	/** Full block with a yellow safety line along the edge you face when placing it. */
	public static final Block PLATFORM_EDGE = register(
			"platform_edge",
			props -> new DecorativeFacingBlock(props, FacingShapes.of(0, 0, 0, 16, 16, 16), true),
			BlockBehaviour.Properties.of().strength(1.5F, 6.0F).sound(BlockSoundSets.STONE).requiresCorrectToolForDrops()
	);

	public static final Block PLATFORM_LAMP = register(
			"platform_lamp",
			props -> new DecorativeFacingBlock(props, FacingShapes.of(4.5, 0, 4.5, 11.5, 16, 11.5), false),
			metal(1.5F).lightLevel(state -> 15)
	);

	public static final Block PLATFORM_BENCH = register(
			"platform_bench",
			props -> new DecorativeFacingBlock(props, FacingShapes.of(0, 0, 5, 16, 14, 13), false),
			BlockBehaviour.Properties.of().strength(2.0F, 3.0F).sound(BlockSoundSets.WOOD).noOcclusion()
	);

	public static final Block STATION_CLOCK = register(
			"station_clock",
			props -> new DecorativeFacingBlock(props, FacingShapes.of(3, 0, 6.5, 13, 16, 9.5), false),
			metal(1.5F)
	);

	private ModBlocks() {
	}

	private static BlockBehaviour.Properties wood(float hardness) {
		return BlockBehaviour.Properties.of()
				.strength(hardness, 3.0F)
				.sound(BlockSoundSets.WOOD)
				.noOcclusion();
	}

	private static BlockBehaviour.Properties stone(float hardness) {
		return BlockBehaviour.Properties.of()
				.strength(hardness, 6.0F)
				.sound(BlockSoundSets.STONE)
				.requiresCorrectToolForDrops()
				.noOcclusion();
	}

	private static BlockBehaviour.Properties metal(float hardness) {
		return BlockBehaviour.Properties.of()
				.strength(hardness, 6.0F)
				.sound(BlockSoundSets.METAL)
				.requiresCorrectToolForDrops()
				.noOcclusion();
	}

	private static Block engineBody(String name) {
		return registerBlockOnly(name, EngineBodyBlock::new,
				BlockBehaviour.Properties.of().sound(BlockSoundSets.METAL).noOcclusion());
	}

	private static Block paintableBody(String name) {
		return registerBlockOnly(name, PaintableBodyBlock::new,
				BlockBehaviour.Properties.of().sound(BlockSoundSets.METAL).noOcclusion());
	}

	private static Block freightBody(String name) {
		return registerBlockOnly(name, FreightBodyBlock::new,
				BlockBehaviour.Properties.of().sound(BlockSoundSets.METAL).noOcclusion());
	}

	private static Block body(String name) {
		return registerBlockOnly(name, LocomotiveBodyBlock::new,
				BlockBehaviour.Properties.of().sound(BlockSoundSets.METAL).noOcclusion());
	}

	private static Block registerBlockOnly(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, IronHorse.id(name));
		Block block = factory.apply(properties.setId(key));
		return Registry.register(BuiltInRegistries.BLOCK, key, block);
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		Identifier id = IronHorse.id(name);
		BlockItemId ids = BlockItemId.create(id, id);

		Block block = factory.apply(properties.setId(ids.block()));
		Registry.register(BuiltInRegistries.BLOCK, ids.block(), block);

		BlockItem item = new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(ids.item()));
		Registry.register(BuiltInRegistries.ITEM, ids.item(), item);

		return block;
	}

	public static void init() {
	}
}
