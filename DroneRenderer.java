package net.fpvdrone.client;

import net.fpvdrone.FpvDrone;
import net.fpvdrone.entity.DroneEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

public class DroneRenderer extends EntityRenderer<DroneEntity, DroneRenderState> {
	private static final Identifier TEXTURE = Identifier.of(FpvDrone.MOD_ID, "textures/entity/drone.png");
	private final DroneModel model;

	public DroneRenderer(EntityRendererFactory.Context context) {
		super(context);
		this.model = new DroneModel(context.getPart(DroneModel.LAYER));
	}

	@Override
	public DroneRenderState createRenderState() {
		return new DroneRenderState();
	}

	@Override
	public void updateRenderState(DroneEntity entity, DroneRenderState state, float tickDelta) {
		super.updateRenderState(entity, state, tickDelta);
		state.yaw = entity.getYaw(tickDelta);
		state.time = entity.age + tickDelta;
		state.warhead = entity.hasWarhead();
		state.active = entity.isActive();
	}

	@Override
	public void render(DroneRenderState state, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light) {
		matrices.push();
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f - state.yaw));
		matrices.scale(-1.0f, -1.0f, 1.0f);
		model.setAngles(state);
		VertexConsumer vc = vertexConsumers.getBuffer(model.getLayer(TEXTURE));
		model.render(matrices, vc, light, OverlayTexture.DEFAULT_UV);
		matrices.pop();
		super.render(state, matrices, vertexConsumers, light);
	}
}
