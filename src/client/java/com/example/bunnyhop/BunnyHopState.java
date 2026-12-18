package com.example.bunnyhop;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side state: the on/off mode and the successful-hop counter.
 *
 * <p>A hop succeeds when the jump comes on the landing tick or within HOP_WINDOW_TICKS after it,
 * at sprint speed or faster. A failed hop resets the counter to 0: the player landed and did not jump in time,
 * jumped too slowly, or left the ground without jumping (walked off an edge, fell).</p>
 */
public final class BunnyHopState {
	/** A jump counts as a hop if it happens on the landing tick or within this many ticks after it. */
	private static final int HOP_WINDOW_TICKS = 2;

	/** Minimum horizontal speed (blocks/tick) for a hop to count: a sprint. */
	private static final double MIN_COUNTED_SPEED = BunnyHopPhysics.SPRINT_SPEED;

	private static boolean enabled = false;
	private static int successfulHops = 0;

	/** True from the landing tick until the player jumps or the hop window closes. */
	private static boolean awaitingHop = false;
	/** Client ticks since the landing, counted while awaitingHop. */
	private static int ticksSinceLanding = 0;
	/** Whether the player was on the ground at the end of the previous client tick. */
	private static boolean wasOnGround = false;
	/** Whether a bunnyhop jump happened during the current client tick. */
	private static boolean jumpedThisTick = false;

	private BunnyHopState() {
	}

	public static boolean isEnabled() {
		return enabled;
	}

	public static int getSuccessfulHops() {
		return successfulHops;
	}

	/** Flips the mode and clears the counter and the hop state. Returns the new state. */
	public static boolean toggle() {
		enabled = !enabled;
		resetHopState();
		return enabled;
	}

	/** Called at the end of every client tick, after movement has been resolved. */
	public static void onClientTickEnd(LivingEntity player) {
		if (!enabled || player == null) {
			resetHopState();
			return;
		}

		boolean onGround = player.onGround();
		if (onGround) {
			if (!wasOnGround) {
				// Just landed: the next jump is the hop.
				awaitingHop = true;
				ticksSinceLanding = 0;
			} else if (awaitingHop) {
				ticksSinceLanding++;
				if (ticksSinceLanding > HOP_WINDOW_TICKS) {
					// Landed and did not jump in time.
					failHop();
				}
			}
		} else if (wasOnGround && !jumpedThisTick) {
			// Walked off an edge or fell without jumping.
			failHop();
		}

		wasOnGround = onGround;
		jumpedThisTick = false;
	}

	/**
	 * Called right before a bunnyhop jump from the ground.
	 * velocityBeforeJump is the velocity from before the jump, used for the speed check.
	 */
	public static void onJump(Vec3 velocityBeforeJump) {
		jumpedThisTick = true;
		if (!awaitingHop) {
			// Not chained to a landing, so this jump is not a hop.
			return;
		}
		awaitingHop = false;

		boolean inTime = ticksSinceLanding <= HOP_WINDOW_TICKS;
		boolean fastEnough = BunnyHopPhysics.horizontalSpeed(velocityBeforeJump) >= MIN_COUNTED_SPEED;
		if (inTime && fastEnough) {
			successfulHops++;
		} else {
			successfulHops = 0;
		}
	}

	private static void failHop() {
		successfulHops = 0;
		awaitingHop = false;
	}

	private static void resetHopState() {
		successfulHops = 0;
		awaitingHop = false;
		ticksSinceLanding = 0;
		wasOnGround = false;
		jumpedThisTick = false;
	}
}
