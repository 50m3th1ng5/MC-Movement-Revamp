package kl1d.movement_v2.client;

import kl1d.movement_v2.Movement_v2;
import kl1d.movement_v2.MovementPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class Movement_v2Client implements ClientModInitializer {
	private static final double DASH_SPEED = 0.7;
	private static final int DASH_COOLDOWN_TICKS = 25;
	private static int dashCooldown = 0;
	private static final Identifier DASH_COOLDOWN_HUD_ID = Identifier.fromNamespaceAndPath(Movement_v2.MOD_ID, "dash_cooldown_hud");

	private static final double DOUBLE_JUMP_POWER = 0.42;
	private static final int JUMP_LOCKOUT_TICKS = 5;
	private static boolean canDoubleJump = false;
	private static boolean jumpKeyWasPressed = false;
	private static int jumpDelayTicks = 0;

	private static boolean dashKeyWasPressed = false;

	@Override
	public void onInitializeClient() {
		Key_Mappings.registerKeyMappings();
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, DASH_COOLDOWN_HUD_ID, (graphics, deltaTracker) -> renderDashCooldown(graphics));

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
					Vec3 dashVelocity;

					boolean pressingForward = client.options.keyUp.isDown();
					boolean pressingBack    = client.options.keyDown.isDown();
					boolean pressingLeft    = client.options.keyLeft.isDown();
					boolean pressingRight   = client.options.keyRight.isDown();

					float forwardInput = 0.0F;
					if (pressingForward) forwardInput += 1.0F;
					if (pressingBack)    forwardInput -= 1.0F;

					float sidewaysInput = 0.0F;
					if (pressingLeft)  sidewaysInput += 1.0F;
					if (pressingRight) sidewaysInput -= 1.0F;

					if (pressingBack && !pressingForward && !pressingLeft && !pressingRight) {
						Vec3 lookDirection = client.player.getLookAngle();
						dashVelocity = new Vec3(-lookDirection.x, 0.0, -lookDirection.z).normalize().scale(DASH_SPEED);
					}
					else if (forwardInput != 0 || sidewaysInput != 0) {
						float yaw = client.player.getYRot();
						Vec3 inputVector = new Vec3(sidewaysInput, 0.0, forwardInput).yRot(-yaw * ((float)Math.PI / 180F));
						dashVelocity = inputVector.normalize().scale(DASH_SPEED);
					}
					else {
						Vec3 lookDirection = client.player.getLookAngle();
						dashVelocity = new Vec3(lookDirection.x, 0.0, lookDirection.z).normalize().scale(DASH_SPEED);
					}

					client.player.setDeltaMovement(dashVelocity);
					client.player.hurtMarked = true;
					ClientPlayNetworking.send(new MovementPayloads.DashPayload(dashVelocity.x, dashVelocity.z));
					dashCooldown = DASH_COOLDOWN_TICKS;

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
					Vec3 doubleJumpVelocity = new Vec3(
							currentVelocity.x * speedMultiplier,
							DOUBLE_JUMP_POWER,
							currentVelocity.z * speedMultiplier
					);

					client.player.setDeltaMovement(doubleJumpVelocity);

					client.player.hurtMarked = true;
					ClientPlayNetworking.send(new MovementPayloads.DoubleJumpPayload(doubleJumpVelocity.x, doubleJumpVelocity.z));
					canDoubleJump = false;
				}
			}
			jumpKeyWasPressed = isJumpPressed;
		});
	}

	private static void renderDashCooldown(GuiGraphicsExtractor graphics) {
		Minecraft client = Minecraft.getInstance();

		if (client.player == null || !client.options.getCameraType().isFirstPerson() || dashCooldown <= 0) {
			return;
		}

		int barWidth = 28;
		int barHeight = 3;
		int x = (graphics.guiWidth() - barWidth) / 2;
		int y = (graphics.guiHeight() / 2) + 11;
		int readyWidth = Math.round(barWidth * (1.0F - ((float) dashCooldown / DASH_COOLDOWN_TICKS)));

		graphics.fill(x, y, x + barWidth, y + barHeight, 0x66000000);
		graphics.fill(x, y, x + readyWidth, y + barHeight, 0xCC55FFFF);
	}
}
