package net.fpvdrone;

import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;

import java.util.UUID;

public final class ModComponents {
	/** Link id stored on the remote; the drone stores the same id. */
	public static final ComponentType<UUID> LINK = Registry.register(
			Registries.DATA_COMPONENT_TYPE,
			Identifier.of(FpvDrone.MOD_ID, "link"),
			ComponentType.<UUID>builder().codec(Uuids.CODEC).packetCodec(Uuids.PACKET_CODEC).build());

	private ModComponents() {}

	public static void init() {}
}
