package com.zacmods.ironhorse.registry;


import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.platform.Platform;
import com.zacmods.ironhorse.block.LuggageTrolleyBlockEntity;

public final class ModBlockEntities {
	public static final BlockEntityType<LuggageTrolleyBlockEntity> LUGGAGE_TROLLEY = Platform.INSTANCE.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, IronHorse.id("luggage_trolley"),
			BlockEntityType.Builder.of(LuggageTrolleyBlockEntity::new, ModBlocks.LUGGAGE_TROLLEY).build(null));

	private ModBlockEntities() {
	}

	public static void init() {
	}
}
