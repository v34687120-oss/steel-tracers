package net.fpvdrone.item;

import net.fpvdrone.ModEntities;
import net.fpvdrone.entity.DroneEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class DroneItem extends Item {
	public DroneItem(Settings settings) {
		super(settings);
	}

	@Override
	public ActionResult useOnBlock(ItemUsageContext ctx) {
		World world = ctx.getWorld();
		if (ctx.getSide() != Direction.UP) return ActionResult.FAIL;
		BlockPos pos = ctx.getBlockPos();
		// "ground or any sturdy block": the top face must be a full solid square
		if (!world.getBlockState(pos).isSideSolidFullSquare(world, pos, Direction.UP)) return ActionResult.FAIL;
		BlockPos above = pos.up();
		if (!world.getBlockState(above).getCollisionShape(world, above).isEmpty()) return ActionResult.FAIL;

		if (world instanceof ServerWorld sw) {
			DroneEntity drone = new DroneEntity(ModEntities.DRONE, sw);
			drone.setPosition(Vec3d.ofBottomCenter(above));
			drone.setYaw(ctx.getPlayerYaw());
			sw.spawnEntity(drone);
			ctx.getStack().decrementUnlessCreative(1, ctx.getPlayer());
		}
		return ActionResult.SUCCESS;
	}
}
