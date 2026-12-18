package net.fpvdrone.net;

import io.netty.buffer.ByteBuf;
import net.fpvdrone.FpvDrone;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Client -> server: pilot look direction and pressed keys. */
public record InputPayload(float yaw, float pitch, int flags) implements CustomPayload {
	public static final int FORWARD = 1, BACK = 2, LEFT = 4, RIGHT = 8, UP = 16, DOWN = 32,
			DETONATE = 64, FAST = 128, EXIT = 256;

	public static final Id<InputPayload> ID = new Id<>(Identifier.of(FpvDrone.MOD_ID, "input"));
	public static final PacketCodec<ByteBuf, InputPayload> CODEC = PacketCodec.tuple(
			PacketCodecs.FLOAT, InputPayload::yaw,
			PacketCodecs.FLOAT, InputPayload::pitch,
			PacketCodecs.VAR_INT, InputPayload::flags,
			InputPayload::new);

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
