package kl1d.movement_v2.client;

import kl1d.movement_v2.Movement_v2Server.DashPayload;
import kl1d.movement_v2.Movement_v2Server.DoubleJumpPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.phys.Vec3;

public class Movement_v2Client implements ClientModInitializer {
	private static final double DASH_SPEED = 0.8;
	private static final int DASH_COOLDOWN_TICKS = 40;
	private static int dashCooldown = 0;

	private static final double DOUBLE_JUMP_POWER = 0.5;
	private static boolean canDoubleJump = false;
	private static boolean jumpKeyWasPressed = false;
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

					ClientPlayNetworking.send(new DashPayload(dashVelocity.x, dashVelocity.z));
				}
			}
			dashKeyWasPressed = isDashPressed;

			boolean isJumpPressed = client.options.keyJump.isDown();

			if (isJumpPressed && !jumpKeyWasPressed) {
				if (!client.player.onGround() && canDoubleJump && !client.player.isFallFlying()) {
					Vec3 currentVelocity = client.player.getDeltaMovement();
					double speedMultiplier = client.player.isSprinting() ? 1.4 : 1.1;

					client.player.setDeltaMovement(new Vec3(
							currentVelocity.x * speedMultiplier,
							DOUBLE_JUMP_POWER,
							currentVelocity.z * speedMultiplier
					));

					client.player.hurtMarked = true;
					canDoubleJump = false;

					ClientPlayNetworking.send(new DoubleJumpPayload());
				}
			}
			jumpKeyWasPressed = isJumpPressed;
		});
	}
}
