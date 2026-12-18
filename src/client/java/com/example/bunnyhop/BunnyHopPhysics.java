package com.example.bunnyhop;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Counter-Strike style bunnyhop physics for the local player.
 * All speeds are in blocks per tick (20 ticks = 1 second).
 */
public final class BunnyHopPhysics {
	/**
	 * Vanilla sprint speed, about 5.6 blocks/s. It is the 1.0x mark on the speed display
	 * and the minimum speed for a jump to count as a successful hop.
	 */
	public static final double SPRINT_SPEED = 0.2806;

	/**
	 * Strafe cap, like sv_air_max_wishspeed in Source. The wish direction can add speed in the air
	 * only up to this value per tick. Bigger value = faster strafe gain and quicker direction changes.
	 */
	public static final double AIR_WISH_CAP = 0.08;

	/**
	 * Air acceleration, like sv_airaccelerate in Source. Together with AIR_WISH_CAP it sets
	 * how fast the velocity can turn while strafing.
	 */
	public static final double AIR_ACCELERATE = 12.0;

	/**
	 * Share of the velocity direction that turns toward the view each tick while only W is held in the air.
	 * The speed is kept, so the jump follows the mouse. A/D strafing does not use this, so strafe gain stays.
	 * 0 turns it off.
	 */
	public static final double AIR_CONTROL = 0.2;

	/**
	 * Speed added by every bunnyhop jump, along the current direction of travel (blocks/tick).
	 * 0.03 = 0.6 blocks/s per hop, so holding W and jumping speeds you up steadily.
	 */
	public static final double JUMP_BOOST = 0.03;

	/**
	 * Speed ceiling in blocks/tick (5.0 = 100 blocks/s). Raise it for even higher speeds.
	 * Far above this the game cannot load terrain fast enough under the player.
	 */
	public static final double MAX_SPEED = 5.0;

	/** Vanilla jump impulse, used without the vanilla sprint boost. */
	public static final double JUMP_POWER = 0.42;

	/** Vanilla gravity per tick. */
	public static final double GRAVITY = 0.08;

	private static final double TICK_SECONDS = 1.0 / 20.0;
	private static final double EPS = 1.0E-7;

	/** Below this speed (blocks/tick) the direction of travel is not meaningful, so a jump gets no boost. */
	private static final double MOVING_SPEED = 0.01;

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
	 * <li>Only W held: the velocity turns toward the view and keeps its length (AIR_CONTROL).
	 * Strafing does not do this, so it keeps its speed gain.</li>
	 * <li>Source-style accelerate: the velocity gains speed along the wish direction,
	 * but only up to AIR_WISH_CAP along it. Strafing with the mouse is what builds speed.</li>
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
		if (inX * inX + inZ * inZ > EPS) {
			double yaw = Math.toRadians(entity.getYRot());
			double sin = Math.sin(yaw);
			double cos = Math.cos(yaw);
			double wx = inX * cos - inZ * sin;
			double wz = inZ * cos + inX * sin;
			double length = Math.sqrt(wx * wx + wz * wz);
			wx /= length;
			wz /= length;

			double turnSpeed = Math.sqrt(vx * vx + vz * vz);
			if (Math.abs(inX) < 1.0E-3 && turnSpeed > EPS) {
				// Forward or back only: turn the velocity toward the wish direction, keeping its length.
				double nx = vx / turnSpeed * (1.0 - AIR_CONTROL) + wx * AIR_CONTROL;
				double nz = vz / turnSpeed * (1.0 - AIR_CONTROL) + wz * AIR_CONTROL;
				double nLength = Math.sqrt(nx * nx + nz * nz);
				vx = nx / nLength * turnSpeed;
				vz = nz / nLength * turnSpeed;
			}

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

	/**
	 * Horizontal scale for the velocity of a bunnyhop jump. The direction stays the same,
	 * JUMP_BOOST is added to the speed, and the result is capped at MAX_SPEED.
	 */
	public static double jumpScale(Vec3 velocity) {
		double speed = horizontalSpeed(velocity);
		if (speed < MOVING_SPEED) {
			return 1.0;
		}
		return Math.min(MAX_SPEED, speed + JUMP_BOOST) / speed;
	}

	public static double horizontalSpeed(Vec3 velocity) {
		return Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
	}
}
