package net.fpvdrone;

import net.fpvdrone.entity.DroneEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class ModEntities {
	private static final RegistryKey<EntityType<?>> DRONE_KEY =
			RegistryKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(FpvDrone.MOD_ID, "drone"));

	public static final EntityType<DroneEntity> DRONE = Registry.register(
			Registries.ENTITY_TYPE, DRONE_KEY,
			EntityType.Builder.create(DroneEntity::new, SpawnGroup.MISC)
					.dimensions(0.7f, 0.5f)
					.eyeHeight(0.3f)
					.maxTrackingRange(10)
					.trackingTickInterval(1)
					.build(DRONE_KEY));

	private ModEntities() {}

	public static void init() {}
}
