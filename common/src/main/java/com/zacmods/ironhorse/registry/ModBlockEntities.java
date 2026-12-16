package com.zacmods.ironhorse.registry;

import java.util.Set;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.block.LuggageTrolleyBlockEntity;

public final class ModBlockEntities {
	public static final BlockEntityType<LuggageTrolleyBlockEntity> LUGGAGE_TROLLEY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, IronHorse.id("luggage_trolley"),
			new BlockEntityType<>(LuggageTrolleyBlockEntity::new, Set.of(ModBlocks.LUGGAGE_TROLLEY)));

	private ModBlockEntities() {
	}

	public static void init() {
	}
}
