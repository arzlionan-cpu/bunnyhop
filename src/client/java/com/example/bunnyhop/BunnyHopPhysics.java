package com.example.bunnyhop;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Counter-Strike style air strafing for the local player.
 * All speeds are in blocks per tick (20 ticks = 1 second).
 */
public final class BunnyHopPhysics {
	/**
	 * Max speed the wish direction can add in the air, like sv_air_max_wishspeed in Source.
	 * Bigger value = faster strafe gain. 0.05 gives roughly 0.28 -> 0.43 blocks/tick in 3 s of good strafing.
	 */
	public static final double AIR_WISH_CAP = 0.05;

	/** Air acceleration per second, like sv_airaccelerate in Source. */
	public static final double AIR_ACCELERATE = 10.0;

	/** Hard horizontal speed limit in blocks/tick (0.65 = 13 blocks/s). */
	public static final double MAX_SPEED = 0.65;

	/** Vanilla jump impulse, used without the vanilla sprint boost. */
	public static final double JUMP_POWER = 0.42;

	/** Vanilla gravity per tick. */
	public static final double GRAVITY = 0.08;

	private static final double TICK_SECONDS = 1.0 / 20.0;

	private BunnyHopPhysics() {
	}

	/**
	 * True when vanilla movement must stay in charge: water, lava, ladders, elytra,
	 * riding, creative/spectator flight, or no-gravity entities.
	 */
	public static boolean isVanillaOnly(LivingEntity entity) {
		if (entity.isInWater() || entity.isInLava()) {
			return true;
		}
		if (entity.onClimbable() || entity.isFallFlying() || entity.isPassenger() || entity.isNoGravity()) {
			return true;
		}
		return entity instanceof Player player && player.getAbilities().flying;
	}

	/**
	 * Replaces vanilla air movement for one tick.
	 *
	 * <ol>
	 * <li>Source-style accelerate: the horizontal velocity gains speed along the wish direction,
	 * but only up to AIR_WISH_CAP along that direction. Turning the view while strafing keeps adding speed.</li>
	 * <li>Normal collision move. A wall cancels only the component pointing into it,
	 * so the player slides along the wall and keeps the rest of the speed.</li>
	 * <li>Vanilla gravity and vertical damping. No horizontal air friction, so speed is kept while hopping.</li>
	 * </ol>
	 */
	public static void airStep(LivingEntity entity, Vec3 input) {
		Vec3 velocity = entity.getDeltaMovement();
		double vx = velocity.x;
		double vz = velocity.z;

		// input.x: strafe (positive = left), input.z: forward (positive = forward).
		// Rotate them by the body yaw the same way vanilla Entity.getInputVector does.
		double inX = input.x;
		double inZ = input.z;
		if (inX * inX + inZ * inZ > 1.0E-7) {
			double yaw = Math.toRadians(entity.getYRot());
			double sin = Math.sin(yaw);
			double cos = Math.cos(yaw);
			double wx = inX * cos - inZ * sin;
			double wz = inZ * cos + inX * sin;
			double length = Math.sqrt(wx * wx + wz * wz);
			wx /= length;
			wz /= length;

			double add = AIR_WISH_CAP - (vx * wx + vz * wz);
			if (add > 0.0) {
				double accel = Math.min(AIR_ACCELERATE * AIR_WISH_CAP * TICK_SECONDS, add);
				vx += wx * accel;
				vz += wz * accel;
			}
		}

		double speed = Math.sqrt(vx * vx + vz * vz);
		if (speed > MAX_SPEED) {
			vx *= MAX_SPEED / speed;
			vz *= MAX_SPEED / speed;
		}

		entity.setDeltaMovement(vx, velocity.y, vz);
		entity.move(MoverType.SELF, entity.getDeltaMovement());

		Vec3 moved = entity.getDeltaMovement();
		entity.setDeltaMovement(moved.x, (moved.y - GRAVITY) * 0.98, moved.z);
	}

	public static double horizontalSpeed(Vec3 velocity) {
		return Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
	}
}
