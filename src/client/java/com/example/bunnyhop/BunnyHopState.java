package com.example.bunnyhop;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Client-side state: the on/off mode and the successful-hop counter. */
public final class BunnyHopState {
	/** A jump counts as a successful bunnyhop if it happens on the landing tick or one tick after it. */
	private static final int MAX_TICKS_AFTER_LANDING = 2;

	/** Minimum horizontal speed (blocks/tick) for a hop to be counted. */
	private static final double MIN_COUNTED_SPEED = 0.15;

	private static boolean enabled = false;
	private static int successfulHops = 0;
	/** Consecutive client ticks the player has been on the ground (0 while airborne). */
	private static int groundTicks = 0;

	private BunnyHopState() {
	}

	public static boolean isEnabled() {
		return enabled;
	}

	public static int getSuccessfulHops() {
		return successfulHops;
	}

	/** Flips the mode. Turning it on resets the counter. Returns the new state. */
	public static boolean toggle() {
		enabled = !enabled;
		if (enabled) {
			successfulHops = 0;
		}
		return enabled;
	}

	/** Called at the end of every client tick, after movement has been resolved. */
	public static void onClientTickEnd(LivingEntity player) {
		if (player == null || !player.onGround()) {
			groundTicks = 0;
		} else if (groundTicks < 1_000_000) {
			groundTicks++;
		}
	}

	/** Called right before a jump from the ground is performed. */
	public static void onJump(Vec3 velocityBeforeJump) {
		if (groundTicks <= MAX_TICKS_AFTER_LANDING
				&& BunnyHopPhysics.horizontalSpeed(velocityBeforeJump) >= MIN_COUNTED_SPEED) {
			successfulHops++;
		}
	}
}
