package net.fpvdrone.net;

import io.netty.buffer.ByteBuf;
import net.fpvdrone.FpvDrone;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Server -> client: start or stop looking through the drone camera. */
public record ControlPayload(int droneId, boolean active) implements CustomPayload {
	public static final Id<ControlPayload> ID = new Id<>(Identifier.of(FpvDrone.MOD_ID, "control"));
	public static final PacketCodec<ByteBuf, ControlPayload> CODEC = PacketCodec.tuple(
			PacketCodecs.INTEGER, ControlPayload::droneId,
			PacketCodecs.BOOLEAN, ControlPayload::active,
			ControlPayload::new);

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
