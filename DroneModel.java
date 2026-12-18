package net.fpvdrone.client;

import net.fpvdrone.FpvDrone;
import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;

/** Code-defined quad-style drone model (plus-shaped frame, four rotors, camera, optional warhead). */
public class DroneModel extends EntityModel<DroneRenderState> {
	public static final EntityModelLayer LAYER = new EntityModelLayer(Identifier.of(FpvDrone.MOD_ID, "drone"), "main");

	private final ModelPart[] rotors = new ModelPart[4];
	private final ModelPart warhead;

	public DroneModel(ModelPart root) {
		super(root);
		for (int i = 0; i < 4; i++) rotors[i] = root.getChild("rotor" + i);
		warhead = root.getChild("warhead");
	}

	public static TexturedModelData getTexturedModelData() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();

		root.addChild("body", ModelPartBuilder.create().uv(0, 0).cuboid(-3f, -7f, -3f, 6f, 3f, 6f), ModelTransform.pivot(0f, 0f, 0f));
		root.addChild("arm_x", ModelPartBuilder.create().uv(0, 16).cuboid(-7f, -6.5f, -1f, 14f, 1f, 2f), ModelTransform.pivot(0f, 0f, 0f));
		root.addChild("arm_z", ModelPartBuilder.create().uv(0, 20).cuboid(-1f, -6.5f, -7f, 2f, 1f, 14f), ModelTransform.pivot(0f, 0f, 0f));
		root.addChild("camera", ModelPartBuilder.create().uv(0, 42).cuboid(-1f, -6.5f, -4.5f, 2f, 2f, 1.5f), ModelTransform.pivot(0f, 0f, 0f));

		float[][] pos = {{7f, 0f}, {-7f, 0f}, {0f, 7f}, {0f, -7f}};
		for (int i = 0; i < 4; i++) {
			root.addChild("rotor" + i, ModelPartBuilder.create()
							.uv(0, 38).cuboid(-1f, -1f, -1f, 2f, 1f, 2f)
							.uv(0, 32).cuboid(-3.5f, -1.5f, -0.5f, 7f, 0.5f, 1f),
					ModelTransform.pivot(pos[i][0], -6.5f, pos[i][1]));
		}
		root.addChild("warhead", ModelPartBuilder.create().uv(0, 48).cuboid(-2f, -4f, -2f, 4f, 4f, 4f), ModelTransform.pivot(0f, 0f, 0f));
		return TexturedModelData.of(data, 64, 64);
	}

	@Override
	public void setAngles(DroneRenderState state) {
		super.setAngles(state);
		float spin = state.active ? state.time * 2.4f : 0f;
		for (int i = 0; i < 4; i++) rotors[i].yaw = (i % 2 == 0 ? spin : -spin);
		warhead.visible = state.warhead;
	}
}
