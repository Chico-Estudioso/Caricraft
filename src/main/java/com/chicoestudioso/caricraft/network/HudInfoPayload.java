package com.chicoestudioso.caricraft.network;

import com.chicoestudioso.caricraft.CaricraftConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: la energía del bloque que mira el jugador para el HUD.
 *
 * @param kind     qué es ({@link #NONE}, {@link #GENERATOR}, {@link #BATTERY}, {@link #MACHINE}, {@link #CABLE} u
 *                 {@link #OTHER})
 * @param amount   energía guardada (en los cables, la del depósito de la red)
 * @param capacity lo que cabe
 * @param rate     generadores: lo que generan por tick; cables: lo que pasa por tick
 * @param max      cables: lo que aguanta el cable más flojo de la red; baterías: entrada y salida por tick
 * @param net      lo que entra (positivo) o sale (negativo) por tick
 * @param hasNet   si {@code net} ya se sabe (hace falta mirar el bloque dos veces)
 * @param extra    cables: cuántos cables tiene la red
 */
public record HudInfoPayload(BlockPos pos, int kind, long amount, long capacity, long rate, long max, long net, boolean hasNet,
                             int extra) implements CustomPacketPayload {
    public static final int NONE = 0;
    public static final int GENERATOR = 1;
    public static final int BATTERY = 2;
    public static final int MACHINE = 3;
    public static final int CABLE = 4;
    public static final int OTHER = 5;

    public static final Type<HudInfoPayload> TYPE = new Type<>(CaricraftConstants.id("hud_info"));
    private static final StreamCodec<ByteBuf, long[]> NUMBERS = new StreamCodec<>() {
        @Override
        public long[] decode(ByteBuf buf) {
            long[] values = new long[5];
            for (int i = 0; i < values.length; i++) {
                values[i] = ByteBufCodecs.VAR_LONG.decode(buf);
            }
            return values;
        }

        @Override
        public void encode(ByteBuf buf, long[] values) {
            for (long value : values) {
                ByteBufCodecs.VAR_LONG.encode(buf, value);
            }
        }
    };
    public static final StreamCodec<ByteBuf, HudInfoPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, HudInfoPayload::pos,
            ByteBufCodecs.VAR_INT, HudInfoPayload::kind,
            NUMBERS, p -> new long[]{p.amount, p.capacity, p.rate, p.max, p.net},
            ByteBufCodecs.BOOL, HudInfoPayload::hasNet,
            ByteBufCodecs.VAR_INT, HudInfoPayload::extra,
            (pos, kind, n, hasNet, extra) -> new HudInfoPayload(pos, kind, n[0], n[1], n[2], n[3], n[4], hasNet, extra));

    /** Sin energía (o el bloque no tiene nada que contar). */
    public static HudInfoPayload none(BlockPos pos) {
        return new HudInfoPayload(pos, NONE, 0, 0, 0, 0, 0, false, 0);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
