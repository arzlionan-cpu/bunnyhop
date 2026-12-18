package com.example.bunnyhop.mixin;

import com.example.bunnyhop.BunnyHopPhysics;
import com.example.bunnyhop.BunnyHopState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

	/**
	 * Airborne local player: replace vanilla air movement with the strafe physics.
	 * On the ground nothing changes, so normal walking friction stays intact.
	 */
	@Inject(method = "travel", at = @At("HEAD"), cancellable = true)
	private void bunnyhop$travel(Vec3 travelVector, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!isActiveFor(self)) {
			return;
		}

		// After a jump the Y velocity is positive while the onGround flag may still be set for this tick.
		boolean airborne = !self.onGround() || self.getDeltaMovement().y > 0.0;
		if (!airborne) {
			return;
		}

		BunnyHopPhysics.airStep(self, travelVector);
		ci.cancel();
	}

	/**
	 * Bunnyhop jump: the same vertical impulse as vanilla, but without the sprint boost
	 * that vanilla adds along the view direction on every jump.
	 * Player.jumpFromGround calls super, so its stat and food-exhaustion code still runs.
	 */
	@Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
	private void bunnyhop$jumpFromGround(CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!isActiveFor(self)) {
			return;
		}

		Vec3 before = self.getDeltaMovement();
		BunnyHopState.onJump(before);
		self.setDeltaMovement(before.x, BunnyHopPhysics.JUMP_POWER, before.z);
		ci.cancel();
	}

	/** Only the local player, only while the mode is on, and only where vanilla movement is not needed. */
	private static boolean isActiveFor(LivingEntity self) {
		return BunnyHopState.isEnabled()
				&& self == Minecraft.getInstance().player
				&& !BunnyHopPhysics.isVanillaOnly(self);
	}
}
