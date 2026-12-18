package net.fpvdrone;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fpvdrone.entity.DroneEntity;
import net.fpvdrone.net.ControlPayload;
import net.fpvdrone.net.InputPayload;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.attribute.EntityAttribute;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-side piloting sessions: pilot UUID -> drone UUID. */
public final class DroneControl {
	public static final double RANGE = 128.0;
	private static final Map<UUID, UUID> SESSIONS = new HashMap<>();
	private static final Identifier FREEZE_ID = Identifier.of(FpvDrone.MOD_ID, "pilot_freeze");

	private DroneControl() {}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(DroneControl::tick);
		// being hurt breaks the link (the pilot's body is vulnerable while flying)
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (entity instanceof ServerPlayerEntity p && isPiloting(p)) stop(p);
			return true;
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> stop(handler.getPlayer()));
	}

	public static boolean isPiloting(ServerPlayerEntity p) {
		return SESSIONS.containsKey(p.getUuid());
	}

	public static void start(ServerPlayerEntity pilot, DroneEntity drone) {
		stop(pilot);
		drone.setController(pilot.getUuid());
		drone.setArmed(true);
		if (drone.isOnGround()) drone.setVelocity(0, 0.2, 0); // take off
		SESSIONS.put(pilot.getUuid(), drone.getUuid());
		freeze(pilot, true);
		ServerPlayNetworking.send(pilot, new ControlPayload(drone.getId(), true));
	}

	public static void stop(ServerPlayerEntity pilot) {
		UUID droneId = SESSIONS.remove(pilot.getUuid());
		MinecraftServer server = pilot.getServer();
		if (droneId != null && server != null) {
			DroneEntity d = find(server, droneId);
			if (d != null) d.setController(null);
		}
		freeze(pilot, false);
		if (droneId != null && ServerPlayNetworking.canSend(pilot, ControlPayload.ID)) {
			ServerPlayNetworking.send(pilot, new ControlPayload(-1, false));
		}
	}

	public static void stopByDrone(MinecraftServer server, DroneEntity drone) {
		if (server == null || drone.getControllerId() == null) return;
		ServerPlayerEntity p = server.getPlayerManager().getPlayer(drone.getControllerId());
		if (p != null) stop(p);
		else {
			SESSIONS.remove(drone.getControllerId());
			drone.setController(null);
		}
	}

	public static void onInput(ServerPlayerEntity player, InputPayload payload) {
		UUID droneId = SESSIONS.get(player.getUuid());
		if (droneId == null || player.getServer() == null) return;
		DroneEntity drone = find(player.getServer(), droneId);
		if (drone == null) return;
		int flags = payload.flags();
		if ((flags & InputPayload.EXIT) != 0) {
			stop(player);
			return;
		}
		if (!Float.isFinite(payload.yaw()) || !Float.isFinite(payload.pitch())) return;
		drone.setInput(payload.yaw(), MathHelper.clamp(payload.pitch(), -90f, 90f), flags);
		if ((flags & InputPayload.DETONATE) != 0) drone.detonate();
	}

	private static void tick(MinecraftServer server) {
		if (SESSIONS.isEmpty()) return;
		for (Map.Entry<UUID, UUID> e : new ArrayList<>(SESSIONS.entrySet())) {
			ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
			DroneEntity d = find(server, e.getValue());
			if (p == null) {
				SESSIONS.remove(e.getKey());
				if (d != null) d.setController(null);
				continue;
			}
			if (d == null || d.isRemoved()) {
				stop(p);
				continue;
			}
			if (!p.isAlive() || p.getWorld() != d.getWorld()) {
				stop(p);
			} else if (p.squaredDistanceTo(d) > RANGE * RANGE) {
				p.sendMessage(Text.translatable("message.fpvdrone.signal_lost"), true);
				stop(p);
			}
		}
	}

	private static DroneEntity find(MinecraftServer server, UUID id) {
		for (ServerWorld w : server.getWorlds()) {
			Entity e = w.getEntity(id);
			if (e instanceof DroneEntity d) return d;
		}
		return null;
	}

	/** The pilot stands still: movement speed and jump strength are zeroed with a temporary modifier. */
	private static void freeze(ServerPlayerEntity p, boolean on) {
		apply(p, EntityAttributes.MOVEMENT_SPEED, on);
		apply(p, EntityAttributes.JUMP_STRENGTH, on);
		if (on) p.setSprinting(false);
	}

	private static void apply(ServerPlayerEntity p, RegistryEntry<EntityAttribute> attr, boolean on) {
		EntityAttributeInstance inst = p.getAttributeInstance(attr);
		if (inst == null) return;
		if (on) {
			if (!inst.hasModifier(FREEZE_ID)) {
				inst.addTemporaryModifier(new EntityAttributeModifier(FREEZE_ID, -1.0,
						EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
			}
		} else {
			inst.removeModifier(FREEZE_ID);
		}
	}
}
