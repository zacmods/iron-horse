package com.ironhorse.registry;

import java.util.List;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import com.ironhorse.IronHorse;
import com.ironhorse.entity.LocomotiveEntity;
import com.ironhorse.entity.WagonEntity;

public final class ModEntities {
	public static final EntityType<LocomotiveEntity> LOCOMOTIVE = register("locomotive", LocomotiveEntity::new);

	public static final EntityType<WagonEntity> PASSENGER_COACH = register("passenger_coach", WagonEntity::new);
	public static final EntityType<WagonEntity> CABOOSE = register("caboose", WagonEntity::new);
	public static final EntityType<WagonEntity> COAL_WAGON = register("coal_wagon", WagonEntity::new);
	public static final EntityType<WagonEntity> LOG_WAGON = register("log_wagon", WagonEntity::new);

	/** Every rail vehicle this mod adds, for renderer registration. */
	public static final List<EntityType<?>> ALL_RAIL_VEHICLES = List.of(LOCOMOTIVE, PASSENGER_COACH, CABOOSE, COAL_WAGON, LOG_WAGON);

	private ModEntities() {
	}

	/**
	 * Same hitbox, rider seat height and tracking settings as vanilla minecarts. Without the
	 * seat height, riders sit on top of the hitbox: half a block too high, heads in the roof.
	 */
	private static <T extends Entity> EntityType<T> register(String name, EntityType.EntityFactory<T> factory) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, IronHorse.id(name));
		return Registry.register(
				BuiltInRegistries.ENTITY_TYPE,
				key,
				EntityType.Builder.of(factory, MobCategory.MISC)
						.sized(0.98F, 0.7F)
						.passengerAttachments(0.1875F)
						.clientTrackingRange(8)
						.build(key)
		);
	}

	public static void init() {
	}
}
