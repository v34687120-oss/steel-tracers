package net.fpvdrone;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fpvdrone.net.ControlPayload;
import net.fpvdrone.net.InputPayload;

public class FpvDrone implements ModInitializer {
	public static final String MOD_ID = "fpvdrone";

	@Override
	public void onInitialize() {
		ModComponents.init();
		ModItems.init();
		ModEntities.init();

		PayloadTypeRegistry.playC2S().register(InputPayload.ID, InputPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(ControlPayload.ID, ControlPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(InputPayload.ID,
				(payload, ctx) -> DroneControl.onInput(ctx.player(), payload));

		DroneControl.init();
	}
}
