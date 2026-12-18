package net.fpvdrone.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fpvdrone.ModEntities;
import net.fpvdrone.net.ControlPayload;
import net.fpvdrone.net.InputPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class FpvDroneClient implements ClientModInitializer {
	private static int droneId = -1;
	private static Perspective savedPerspective = Perspective.FIRST_PERSON;
	private static Vec3d lastPos;
	private static double speedKmh;

	private static KeyBinding viewKey, detonateKey, exitKey;

	@Override
	public void onInitializeClient() {
		EntityModelLayerRegistry.registerModelLayer(DroneModel.LAYER, DroneModel::getTexturedModelData);
		EntityRendererRegistry.register(ModEntities.DRONE, DroneRenderer::new);

		viewKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.fpvdrone.view", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.fpvdrone"));
		detonateKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.fpvdrone.detonate", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.fpvdrone"));
		exitKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.fpvdrone.exit", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, "category.fpvdrone"));

		ClientPlayNetworking.registerGlobalReceiver(ControlPayload.ID, (payload, ctx) -> {
			MinecraftClient client = ctx.client();
			if (payload.active() && client.world != null) {
				Entity e = client.world.getEntityById(payload.droneId());
				if (e != null) {
					droneId = e.getId();
					lastPos = e.getPos();
					savedPerspective = client.options.getPerspective();
					client.options.setPerspective(Perspective.FIRST_PERSON);
					client.setCameraEntity(e);
				}
			} else {
				stopLocal(client);
			}
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> droneId = -1);
		ClientTickEvents.END_CLIENT_TICK.register(FpvDroneClient::tick);
		HudRenderCallback.EVENT.register(FpvDroneClient::renderHud);
	}

	private static void stopLocal(MinecraftClient client) {
		if (droneId < 0) return;
		droneId = -1;
		if (client.player != null) client.setCameraEntity(client.player);
		client.options.setPerspective(savedPerspective);
	}

	private static void tick(MinecraftClient client) {
		if (droneId < 0) return;
		if (client.player == null || client.world == null) {
			droneId = -1;
			return;
		}
		Entity drone = client.world.getEntityById(droneId);
		if (drone == null || drone.isRemoved()) {
			stopLocal(client);
			return;
		}
		// the camera follows the pilot's mouse look
		drone.setYaw(client.player.getYaw());
		drone.setPitch(client.player.getPitch());

		Vec3d pos = drone.getPos();
		speedKmh = lastPos == null ? 0 : pos.distanceTo(lastPos) * 20.0 * 3.6;
		lastPos = pos;

		while (viewKey.wasPressed()) {
			boolean third = client.options.getPerspective() == Perspective.FIRST_PERSON;
			client.options.setPerspective(third ? Perspective.THIRD_PERSON_BACK : Perspective.FIRST_PERSON);
		}
		int flags = 0;
		while (detonateKey.wasPressed()) flags |= InputPayload.DETONATE;
		while (exitKey.wasPressed()) flags |= InputPayload.EXIT;
		if (client.currentScreen == null) {
			GameOptions o = client.options;
			if (o.forwardKey.isPressed()) flags |= InputPayload.FORWARD;
			if (o.backKey.isPressed()) flags |= InputPayload.BACK;
			if (o.leftKey.isPressed()) flags |= InputPayload.LEFT;
			if (o.rightKey.isPressed()) flags |= InputPayload.RIGHT;
			if (o.jumpKey.isPressed()) flags |= InputPayload.UP;
			if (o.sneakKey.isPressed()) flags |= InputPayload.DOWN;
			if (o.sprintKey.isPressed()) flags |= InputPayload.FAST;
		}
		if (ClientPlayNetworking.canSend(InputPayload.ID)) {
			ClientPlayNetworking.send(new InputPayload(client.player.getYaw(), client.player.getPitch(), flags));
		}
	}

	private static void renderHud(DrawContext ctx, net.minecraft.client.render.RenderTickCounter tickCounter) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (droneId < 0 || client.world == null || client.player == null) return;
		Entity drone = client.world.getEntityById(droneId);
		if (drone == null) return;

		int w = ctx.getScaledWindowWidth();
		int h = ctx.getScaledWindowHeight();
		int cx = w / 2, cy = h / 2;
		int green = 0xFF55FF55;

		// crosshair
		ctx.fill(cx - 8, cy, cx - 2, cy + 1, green);
		ctx.fill(cx + 3, cy, cx + 9, cy + 1, green);
		ctx.fill(cx, cy - 8, cx + 1, cy - 2, green);
		ctx.fill(cx, cy + 3, cx + 1, cy + 9, green);

		var tr = client.textRenderer;
		if ((client.world.getTime() / 10) % 2 == 0) {
			ctx.drawTextWithShadow(tr, Text.translatable("hud.fpvdrone.rec"), 10, 10, 0xFFFF4444);
		}
		ctx.drawTextWithShadow(tr, Text.translatable("hud.fpvdrone.title"), 10, 22, green);
		ctx.drawTextWithShadow(tr, Text.translatable("hud.fpvdrone.alt", String.format("%.1f", drone.getY())), 10, 34, green);
		ctx.drawTextWithShadow(tr, Text.translatable("hud.fpvdrone.speed", String.format("%.0f", speedKmh)), 10, 46, green);
		ctx.drawTextWithShadow(tr, Text.translatable("hud.fpvdrone.dist", String.format("%.0f", drone.distanceTo(client.player))), 10, 58, green);
		boolean warhead = drone instanceof net.fpvdrone.entity.DroneEntity d && d.hasWarhead();
		ctx.drawTextWithShadow(tr, Text.translatable(warhead ? "hud.fpvdrone.warhead_on" : "hud.fpvdrone.warhead_off"), 10, 70, warhead ? 0xFFFF8844 : 0xFFAAAAAA);

		ctx.drawTextWithShadow(tr, Text.translatable("hud.fpvdrone.hint",
				viewKey.getBoundKeyLocalizedText(), detonateKey.getBoundKeyLocalizedText(), exitKey.getBoundKeyLocalizedText()),
				10, h - 14, 0xFFCCCCCC);
	}
}
