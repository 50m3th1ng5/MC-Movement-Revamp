package kl1d.movement_v2;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Movement_v2Server implements ModInitializer {
    private static final double DASH_SPEED = 0.7;
    private static final int DASH_COOLDOWN_TICKS = 25;
    private static final double DOUBLE_JUMP_POWER = 0.42;
    private static final double MAX_DASH_SPEED_ERROR = 0.05;
    private static final double MAX_DOUBLE_JUMP_HORIZONTAL_SPEED = 1.25;

    private final Map<UUID, Integer> lastDashTick = new HashMap<>();
    private final Map<UUID, Boolean> canDoubleJump = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(MovementPayloads.DashPayload.TYPE, MovementPayloads.DashPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(MovementPayloads.DoubleJumpPayload.TYPE, MovementPayloads.DoubleJumpPayload.CODEC);

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (player.onGround()) {
                    canDoubleJump.put(player.getUUID(), true);
                }
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID playerId = handler.player.getUUID();
            lastDashTick.remove(playerId);
            canDoubleJump.remove(playerId);
        });

        ServerPlayNetworking.registerGlobalReceiver(MovementPayloads.DashPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();

            if (player.level() instanceof ServerLevel level) {
                context.server().execute(() -> {
                    if (!canDash(player, payload)) {
                        return;
                    }

                    Vec3 serverDashVel = new Vec3(payload.x(), 0.0, payload.z());
                    lastDashTick.put(player.getUUID(), player.tickCount);

                    player.setDeltaMovement(serverDashVel);
                    player.hurtMarked = true;

                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.SPEAR_WOOD_USE.value(), SoundSource.PLAYERS, 0.6F, 1.5F);

                    for (int i = 0; i < 10; i++) {
                        double offsetX = (level.getRandom().nextDouble() - 0.5) * 0.5;
                        double offsetY = level.getRandom().nextDouble() * 0.5;
                        double offsetZ = (level.getRandom().nextDouble() - 0.5) * 0.5;

                        level.sendParticles(ParticleTypes.CLOUD,
                                player.getX() + offsetX, player.getY() + offsetY, player.getZ() + offsetZ,
                                1, -serverDashVel.x * 0.2, 0.0, -serverDashVel.z * 0.2, 0.0);
                    }
                });
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(MovementPayloads.DoubleJumpPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();

            if (player.level() instanceof ServerLevel level) {
                context.server().execute(() -> {
                    if (!canDoubleJump(player)) {
                        return;
                    }

                    if (!hasValidDoubleJumpVelocity(payload)) {
                        return;
                    }

                    canDoubleJump.put(player.getUUID(), false);

                    player.setDeltaMovement(new Vec3(
                            payload.x(),
                            DOUBLE_JUMP_POWER,
                            payload.z()
                    ));
                    player.hurtMarked = true;

                    level.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.5F, 1.8F);

                    for (int i = 0; i < 6; i++) {
                        level.sendParticles(ParticleTypes.CLOUD,
                                player.getX(), player.getY(), player.getZ(),
                                1, (level.getRandom().nextDouble() - 0.5) * 0.3, 0.1, (level.getRandom().nextDouble() - 0.5) * 0.3, 0.01);
                    }
                });
            }
        });
    }

    private boolean canDash(ServerPlayer player, MovementPayloads.DashPayload payload) {
        int lastDash = lastDashTick.getOrDefault(player.getUUID(), -DASH_COOLDOWN_TICKS);
        if (player.tickCount - lastDash < DASH_COOLDOWN_TICKS) {
            return false;
        }

        Vec3 dashVelocity = new Vec3(payload.x(), 0.0, payload.z());
        double speed = dashVelocity.length();
        return Double.isFinite(payload.x())
                && Double.isFinite(payload.z())
                && Math.abs(speed - DASH_SPEED) <= MAX_DASH_SPEED_ERROR;
    }

    private boolean canDoubleJump(ServerPlayer player) {
        return !player.onGround()
                && !player.isFallFlying()
                && canDoubleJump.getOrDefault(player.getUUID(), false);
    }

    private boolean hasValidDoubleJumpVelocity(MovementPayloads.DoubleJumpPayload payload) {
        if (!Double.isFinite(payload.x()) || !Double.isFinite(payload.z())) {
            return false;
        }

        return new Vec3(payload.x(), 0.0, payload.z()).length() <= MAX_DOUBLE_JUMP_HORIZONTAL_SPEED;
    }
}
