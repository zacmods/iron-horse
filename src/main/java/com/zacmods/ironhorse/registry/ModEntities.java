package com.zacmods.ironhorse.registry;

import java.util.List;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import com.zacmods.ironhorse.IronHorse;
import com.zacmods.ironhorse.entity.FreightWagonEntity;
import com.zacmods.ironhorse.entity.LocomotiveEntity;
import com.zacmods.ironhorse.entity.TenderWagonEntity;
import com.zacmods.ironhorse.entity.WagonEntity;

public final class ModEntities {
	public static final EntityType<LocomotiveEntity> LOCOMOTIVE = register("locomotive", LocomotiveEntity::new);

	public static final EntityType<WagonEntity> PASSENGER_COACH = register("passenger_coach", WagonEntity::new);
	public static final EntityType<WagonEntity> CABOOSE = register("caboose", WagonEntity::new);
	/** The tender: one row of storage the engine in front takes fuel from. */
	public static final EntityType<TenderWagonEntity> COAL_WAGON = register("coal_wagon", TenderWagonEntity::new);
	public static final EntityType<WagonEntity> LOG_WAGON = register("log_wagon", WagonEntity::new);

	public static final EntityType<FreightWagonEntity> GOODS_WAGON = register("goods_wagon", FreightWagonEntity::new);
	public static final EntityType<FreightWagonEntity> CONTAINER_FLAT = register("container_flat", FreightWagonEntity::new);
	public static final EntityType<FreightWagonEntity> BOX_VAN = register("box_van", FreightWagonEntity::new);
	public static final EntityType<FreightWagonEntity> MAIL_VAN = register("mail_van", FreightWagonEntity::new);
	public static final EntityType<LocomotiveEntity> DIESEL_SHUNTER = register("diesel_shunter", LocomotiveEntity::new);
	public static final EntityType<LocomotiveEntity> ELECTRIC_LOCOMOTIVE = register("electric_locomotive", LocomotiveEntity::new);
	public static final EntityType<WagonEntity> DINING_CAR = register("dining_car", WagonEntity::new);
	public static final EntityType<WagonEntity> SLEEPING_CAR = register("sleeping_car", WagonEntity::new);
	public static final EntityType<WagonEntity> OBSERVATION_CAR = register("observation_car", WagonEntity::new);

	/** Every rail vehicle this mod adds, for renderer registration. */
	public static final List<EntityType<?>> ALL_RAIL_VEHICLES = List.of(LOCOMOTIVE, PASSENGER_COACH, CABOOSE, COAL_WAGON, LOG_WAGON,
			GOODS_WAGON, CONTAINER_FLAT, BOX_VAN, MAIL_VAN, DIESEL_SHUNTER, ELECTRIC_LOCOMOTIVE,
			DINING_CAR, SLEEPING_CAR, OBSERVATION_CAR);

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
