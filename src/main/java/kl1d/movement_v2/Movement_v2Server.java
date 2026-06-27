package kl1d.movement_v2;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public class Movement_v2Server implements ModInitializer {

    public record DashPayload(double x, double z) implements CustomPacketPayload {
        public static final Type<DashPayload> TYPE = new Type<>(MovementPackets.DASH_PACKET_ID);

        public static final StreamCodec<FriendlyByteBuf, DashPayload> CODEC = StreamCodec.of(
                (buf, value) -> { buf.writeDouble(value.x()); buf.writeDouble(value.z()); },
                buf -> new DashPayload(buf.readDouble(), buf.readDouble())
        );

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record DoubleJumpPayload() implements CustomPacketPayload {
        public static final Type<DoubleJumpPayload> TYPE = new Type<>(MovementPackets.DOUBLE_JUMP_PACKET_ID);
        public static final StreamCodec<FriendlyByteBuf, DoubleJumpPayload> CODEC = StreamCodec.unit(new DoubleJumpPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(DashPayload.TYPE, DashPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(DoubleJumpPayload.TYPE, DoubleJumpPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(DashPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();

            if (player.level() instanceof ServerLevel level) {
                context.server().execute(() -> {
                    Vec3 serverDashVel = new Vec3(payload.x(), 0.0, payload.z());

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

        ServerPlayNetworking.registerGlobalReceiver(DoubleJumpPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();

            if (player.level() instanceof ServerLevel level) {
                context.server().execute(() -> {
                    Vec3 currentVelocity = player.getDeltaMovement();
                    double speedMultiplier = player.isSprinting() ? 1.4 : 1.1;
                    double doubleJumpPower = 0.5;

                    player.setDeltaMovement(new Vec3(
                            currentVelocity.x * speedMultiplier,
                            doubleJumpPower,
                            currentVelocity.z * speedMultiplier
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
}
