package kl1d.movement_v2.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

public class Movement_v2Client implements ClientModInitializer {
	private static final double DASH_SPEED = 0.8;
	private static final int DASH_COOLDOWN_TICKS = 40;
	private static int dashCooldown = 0;

	private static final double DOUBLE_JUMP_POWER = 0.5;
	private static final int JUMP_LOCKOUT_TICKS = 5;
	private static boolean canDoubleJump = false;
	private static boolean jumpKeyWasPressed = false;
	private static int jumpDelayTicks = 0;

	private static boolean dashKeyWasPressed = false;

	@Override
	public void onInitializeClient() {
		Key_Mappings.registerKeyMappings();

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (dashCooldown > 0) {
				dashCooldown--;
			}

			if (client.player == null || client.level == null) return;

			if (client.player.onGround()) {
				canDoubleJump = true;
				jumpDelayTicks = JUMP_LOCKOUT_TICKS;
			} else if (jumpDelayTicks > 0) {
				jumpDelayTicks--;
			}

			boolean isDashPressed = Key_Mappings.dash.isDown();

			if (isDashPressed && !dashKeyWasPressed) {
				if (dashCooldown == 0) {
					Vec3 dashVelocity = Vec3.ZERO;

					boolean pressingForward = client.options.keyUp.isDown();
					boolean pressingBack    = client.options.keyDown.isDown();
					boolean pressingLeft    = client.options.keyLeft.isDown();
					boolean pressingRight   = client.options.keyRight.isDown();

					float yaw = client.player.getYRot();
					Vec3 forwardVector = Vec3.directionFromRotation(0, yaw).normalize();
					Vec3 rightVector = Vec3.directionFromRotation(0, yaw + 90F).normalize();

					if (pressingBack && !pressingForward && !pressingLeft && !pressingRight) {
						dashVelocity = forwardVector.scale(-DASH_SPEED);
					}
					else {
						double moveX = 0;
						double moveZ = 0;

						if (pressingForward) {
							moveX += forwardVector.x;
							moveZ += forwardVector.z;
						}
						if (pressingBack) {
							moveX -= forwardVector.x;
							moveZ -= forwardVector.z;
						}
						if (pressingLeft) {
							moveX -= rightVector.x;
							moveZ -= rightVector.z;
						}
						if (pressingRight) {
							moveX += rightVector.x;
							moveZ += rightVector.z;
						}

						if (moveX != 0 || moveZ != 0) {
							dashVelocity = new Vec3(moveX, 0.0, moveZ).normalize().scale(DASH_SPEED);
						} else {
							dashVelocity = forwardVector.scale(DASH_SPEED);
						}
					}

					client.player.setDeltaMovement(dashVelocity);
					client.player.hurtMarked = true;
					dashCooldown = DASH_COOLDOWN_TICKS;

					client.player.playSound(SoundEvents.SPEAR_WOOD_USE.value(), 0.6F, 1.5F);
					for (int i = 0; i < 10; i++) {
						double offsetX = (client.level.getRandom().nextDouble() - 0.5) * 0.5;
						double offsetY = client.level.getRandom().nextDouble() * 0.5;
						double offsetZ = (client.level.getRandom().nextDouble() - 0.5) * 0.5;
						client.level.addParticle(
								ParticleTypes.CLOUD,
								client.player.getX() + offsetX,
								client.player.getY() + offsetY,
								client.player.getZ() + offsetZ,
								-dashVelocity.x * 0.2, 0.0, -dashVelocity.z * 0.2
						);
					}
				}
			}
			dashKeyWasPressed = isDashPressed;

			boolean isJumpPressed = client.options.keyJump.isDown();

			if (isJumpPressed && !jumpKeyWasPressed) {
				if (!client.player.onGround() && canDoubleJump && jumpDelayTicks == 0 && !client.player.isFallFlying()) {
					Vec3 currentVelocity = client.player.getDeltaMovement();
					double speedMultiplier = client.player.isSprinting() ? 1.4 : 1.1;

					client.player.setDeltaMovement(new Vec3(
							currentVelocity.x * speedMultiplier,
							DOUBLE_JUMP_POWER,
							currentVelocity.z * speedMultiplier
					));

					client.player.hurtMarked = true;
					canDoubleJump = false;
				}
			}
			jumpKeyWasPressed = isJumpPressed;
		});
	}
}