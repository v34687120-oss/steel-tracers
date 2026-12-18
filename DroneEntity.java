package net.fpvdrone.entity;

import net.fpvdrone.DroneControl;
import net.fpvdrone.ModComponents;
import net.fpvdrone.ModItems;
import net.fpvdrone.net.InputPayload;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.UUID;

public class DroneEntity extends Entity {
	private static final TrackedData<Boolean> WARHEAD = DataTracker.registerData(DroneEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private static final TrackedData<Boolean> LINKED = DataTracker.registerData(DroneEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private static final TrackedData<Boolean> ACTIVE = DataTracker.registerData(DroneEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

	/** Impact speed (blocks/tick) above which an armed drone detonates. Gentle landings stay below it. */
	public static final double CRASH_SPEED = 0.45;
	public static final float EXPLOSION_POWER = 6.0f; // TNT = 4.0

	private UUID linkId;
	private UUID controllerId;
	private boolean armed;
	private boolean exploded;
	private float health = 5.0f;
	private float inYaw, inPitch;
	private int inFlags;

	public DroneEntity(EntityType<? extends DroneEntity> type, World world) {
		super(type, world);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		builder.add(WARHEAD, false);
		builder.add(LINKED, false);
		builder.add(ACTIVE, false);
	}

	// ---- state accessors ----
	public boolean hasWarhead() { return dataTracker.get(WARHEAD); }
	public boolean isLinked() { return dataTracker.get(LINKED); }
	public boolean isActive() { return dataTracker.get(ACTIVE); }
	public UUID getLinkId() { return linkId; }
	public UUID getControllerId() { return controllerId; }

	private void setTracked(TrackedData<Boolean> data, boolean value) {
		if (dataTracker.get(data) != value) dataTracker.set(data, value);
	}

	public void setController(UUID id) { this.controllerId = id; }
	public void setArmed(boolean armed) { this.armed = armed; }

	public void setInput(float yaw, float pitch, int flags) {
		this.inYaw = yaw;
		this.inPitch = pitch;
		this.inFlags = flags;
	}

	// ---- persistence (1.21.6 ReadView / WriteView) ----
	@Override
	protected void readCustomData(ReadView view) {
		setTracked(WARHEAD, view.getBoolean("warhead", false));
		health = view.getFloat("health", 5.0f);
		String link = view.getString("link", "");
		try {
			linkId = link.isEmpty() ? null : UUID.fromString(link);
		} catch (IllegalArgumentException e) {
			linkId = null;
		}
		setTracked(LINKED, linkId != null);
	}

	@Override
	protected void writeCustomData(WriteView view) {
		view.putBoolean("warhead", hasWarhead());
		view.putFloat("health", health);
		if (linkId != null) view.putString("link", linkId.toString());
	}

	// ---- interaction: bind remote / attach warhead / pick up ----
	@Override
	public ActionResult interact(PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		boolean remote = stack.isOf(ModItems.REMOTE);
		boolean warhead = stack.isOf(ModItems.WARHEAD);
		boolean pickup = stack.isEmpty() && player.isSneaking();
		if (!remote && !warhead && !pickup) return ActionResult.PASS;
		if (!(getWorld() instanceof ServerWorld sw)) return ActionResult.SUCCESS;

		if (remote) {
			UUID id = UUID.randomUUID();
			stack.set(ModComponents.LINK, id);
			linkId = id;
			setTracked(LINKED, true);
			playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);
			player.sendMessage(Text.translatable("message.fpvdrone.bound"), true);
		} else if (warhead) {
			if (!isLinked()) {
				player.sendMessage(Text.translatable("message.fpvdrone.need_link"), true);
			} else if (hasWarhead()) {
				player.sendMessage(Text.translatable("message.fpvdrone.has_warhead"), true);
			} else {
				stack.decrementUnlessCreative(1, player);
				setTracked(WARHEAD, true);
				playSound(SoundEvents.ENTITY_ARROW_HIT, 1.0f, 0.8f);
				player.sendMessage(Text.translatable("message.fpvdrone.warhead_attached"), true);
			}
		} else {
			DroneControl.stopByDrone(sw.getServer(), this);
			player.giveItemStack(new ItemStack(ModItems.DRONE));
			if (hasWarhead()) player.giveItemStack(new ItemStack(ModItems.WARHEAD));
			discard();
		}
		return ActionResult.SUCCESS;
	}

	// ---- shooting down ----
	@Override
	public boolean canHit() { return true; }

	@Override
	public boolean isPushable() { return false; }

	@Override
	public boolean damage(ServerWorld world, DamageSource source, float amount) {
		if (isRemoved() || exploded || isInvulnerableTo(world, source)) return false;
		health -= amount;
		if (health > 0) {
			playSound(SoundEvents.ENTITY_ARROW_HIT, 1.0f, 1.5f);
			return true;
		}
		world.spawnParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.2, getZ(), 12, 0.2, 0.1, 0.2, 0.02);
		if (armed && hasWarhead()) {
			explode(world); // a loaded drone shot down in flight detonates
		} else {
			DroneControl.stopByDrone(world.getServer(), this);
			drop(world, new ItemStack(ModItems.DRONE));
			if (hasWarhead()) drop(world, new ItemStack(ModItems.WARHEAD));
			discard();
		}
		return true;
	}

	private void drop(ServerWorld world, ItemStack stack) {
		world.spawnEntity(new ItemEntity(world, getX(), getY() + 0.2, getZ(), stack));
	}

	// ---- explosion ----
	public void detonate() {
		if (getWorld() instanceof ServerWorld sw && hasWarhead()) explode(sw);
	}

	private void explode(ServerWorld world) {
		if (exploded) return;
		exploded = true;
		Vec3d p = getPos();
		DroneControl.stopByDrone(world.getServer(), this);
		discard();
		world.createExplosion(null, p.x, p.y, p.z, EXPLOSION_POWER, World.ExplosionSourceType.TNT);
	}

	// ---- flight ----
	@Override
	public void tick() {
		super.tick();
		if (!(getWorld() instanceof ServerWorld sw) || exploded) return;

		ServerPlayerEntity pilot = null;
		if (controllerId != null && sw.getPlayerByUuid(controllerId) instanceof ServerPlayerEntity sp) pilot = sp;
		boolean controlled = pilot != null;

		Vec3d vel = getVelocity();
		if (controlled) {
			setYaw(inYaw);
			setPitch(inPitch);
			double yr = Math.toRadians(inYaw);
			Vec3d look = getRotationVector(inPitch, inYaw);
			Vec3d right = new Vec3d(-Math.cos(yr), 0, -Math.sin(yr));
			double f = bit(InputPayload.FORWARD) - bit(InputPayload.BACK);
			double r = bit(InputPayload.RIGHT) - bit(InputPayload.LEFT);
			Vec3d horiz = look.multiply(f).add(right.multiply(r));
			if (horiz.lengthSquared() > 1.0) horiz = horiz.normalize();
			horiz = horiz.multiply((inFlags & InputPayload.FAST) != 0 ? 1.1 : 0.6);
			double vy = (bit(InputPayload.UP) - bit(InputPayload.DOWN)) * 0.25;
			vel = vel.lerp(horiz.add(0, vy, 0), 0.2);
			if (age % 8 == 0) playSound(SoundEvents.ENTITY_BEE_LOOP, 0.5f, 1.6f);
		} else if (isOnGround()) {
			vel = new Vec3d(vel.x * 0.6, 0, vel.z * 0.6);
		} else {
			vel = new Vec3d(vel.x * 0.92, (vel.y - 0.04) * 0.98, vel.z * 0.92);
		}

		Vec3d pre = vel;
		setVelocity(vel);
		move(MovementType.SELF, vel); // block collisions: the drone cannot pass through terrain
		setVelocity(getVelocity());

		double impact = pre.length();
		boolean crashed = horizontalCollision || verticalCollision;
		if (armed && hasWarhead() && impact > CRASH_SPEED) {
			boolean hitEntity = false;
			if (!crashed) {
				final ServerPlayerEntity p = pilot;
				hitEntity = !getWorld().getOtherEntities(this, getBoundingBox().expand(0.15),
						e -> e != p && e.isAlive() && e instanceof LivingEntity).isEmpty();
			}
			if (crashed || hitEntity) {
				explode(sw);
				return;
			}
		}
		if (!controlled && isOnGround()) armed = false; // landed: safe again

		setTracked(ACTIVE, controlled || !isOnGround());
	}

	private int bit(int flag) {
		return (inFlags & flag) != 0 ? 1 : 0;
	}
}
