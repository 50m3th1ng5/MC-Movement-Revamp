package kl1d.movement_v2.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public class Movement_v2Client implements ClientModInitializer {

	private static final double DASH_SPEED = 0.8;
	private static final int DASH_COOLDOWN_TICKS = 40;
	private static int dashCooldown = 0;

	private static final double DOUBLE_JUMP_POWER = 0.42;
	private static final int JUMP_LOCKOUT_TICKS = 5;
	private static boolean canDoubleJump = false;
	private static boolean jumpKeyWasPressed = false;
	private static int jumpDelayTicks = 0;

	@Override
	public void onInitializeClient() {
		Key_Mappings.registerKeyMappings();

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (dashCooldown > 0) {
				dashCooldown--;
			}

			if (client.player != null && client.level != null) {
				if (client.player.onGround()) {
					canDoubleJump = true;
					jumpDelayTicks = JUMP_LOCKOUT_TICKS;
				} else if (jumpDelayTicks > 0) {
					jumpDelayTicks--;
				}

				while (Key_Mappings.dash.consumeClick()) {
					if (dashCooldown == 0) {
						Vec3 moveDirection = client.player.getDeltaMovement();

						double horizontalLengthSqr = moveDirection.x * moveDirection.x + moveDirection.z * moveDirection.z;

						Vec3 dashVelocity;

						if (horizontalLengthSqr > 0.001) {
							dashVelocity = new Vec3(moveDirection.x, 0.0, moveDirection.z)
									.normalize()
									.scale(DASH_SPEED);
						} else {
							Vec3 lookDirection = client.player.getLookAngle();
							dashVelocity = new Vec3(lookDirection.x, 0.0, lookDirection.z)
									.normalize()
									.scale(DASH_SPEED);
						}

						client.player.setDeltaMovement(dashVelocity);
						client.player.hurtMarked = true;
						dashCooldown = DASH_COOLDOWN_TICKS;

						for (int i = 0; i < 10; i++) {
							double offsetX = (client.level.getRandom().nextDouble() - 0.5) * 0.5;
							double offsetY = client.level.getRandom().nextDouble() * 0.5;
							double offsetZ = (client.level.getRandom().nextDouble() - 0.5) * 0.5;

							client.player.playSound(
                                    SoundEvents.SPEAR_WOOD_USE.value(),
                                    0.2F,
									3F
							);

							client.level.addParticle(
									ParticleTypes.CLOUD,
									client.player.getX() + offsetX,
									client.player.getY() + offsetY,
									client.player.getZ() + offsetZ,
									-dashVelocity.x * 0.2,
									0.0,
									-dashVelocity.z * 0.2
							);
						} // Fixed: Added missing closing bracket for the for-loop
					}
				}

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
			}
		});
	}
}
