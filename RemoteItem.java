package net.fpvdrone.item;

import net.fpvdrone.DroneControl;
import net.fpvdrone.ModComponents;
import net.fpvdrone.ModEntities;
import net.fpvdrone.entity.DroneEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.List;
import java.util.UUID;

public class RemoteItem extends Item {
	public RemoteItem(Settings settings) {
		super(settings);
	}

	// Binding happens in DroneEntity#interact (right click on the drone with the remote).
	@Override
	public ActionResult use(World world, PlayerEntity user, Hand hand) {
		if (!(world instanceof ServerWorld sw) || !(user instanceof ServerPlayerEntity player)) {
			return ActionResult.SUCCESS;
		}
		if (DroneControl.isPiloting(player)) {
			DroneControl.stop(player);
			return ActionResult.SUCCESS;
		}
		ItemStack stack = user.getStackInHand(hand);
		UUID link = stack.get(ModComponents.LINK);
		if (link == null) {
			player.sendMessage(Text.translatable("message.fpvdrone.no_link"), true);
			return ActionResult.FAIL;
		}
		Box box = new Box(player.getBlockPos()).expand(DroneControl.RANGE);
		List<DroneEntity> found = sw.getEntitiesByType(ModEntities.DRONE, box, d -> link.equals(d.getLinkId()) && d.isAlive());
		if (found.isEmpty()) {
			player.sendMessage(Text.translatable("message.fpvdrone.not_found"), true);
			return ActionResult.FAIL;
		}
		DroneControl.start(player, found.get(0));
		return ActionResult.SUCCESS;
	}
}
