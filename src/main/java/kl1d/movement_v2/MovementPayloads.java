package kl1d.movement_v2;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class MovementPayloads {
    private MovementPayloads() {
    }

    public record DashPayload(double x, double z) implements CustomPacketPayload {
        public static final Type<DashPayload> TYPE = new Type<>(MovementPackets.DASH_PACKET_ID);

        public static final StreamCodec<FriendlyByteBuf, DashPayload> CODEC = StreamCodec.of(
                (buf, value) -> {
                    buf.writeDouble(value.x());
                    buf.writeDouble(value.z());
                },
                buf -> new DashPayload(buf.readDouble(), buf.readDouble())
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record DoubleJumpPayload(double x, double z) implements CustomPacketPayload {
        public static final Type<DoubleJumpPayload> TYPE = new Type<>(MovementPackets.DOUBLE_JUMP_PACKET_ID);
        public static final StreamCodec<FriendlyByteBuf, DoubleJumpPayload> CODEC = StreamCodec.of(
                (buf, value) -> {
                    buf.writeDouble(value.x());
                    buf.writeDouble(value.z());
                },
                buf -> new DoubleJumpPayload(buf.readDouble(), buf.readDouble())
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
