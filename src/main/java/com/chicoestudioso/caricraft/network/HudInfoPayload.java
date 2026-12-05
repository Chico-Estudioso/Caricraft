package com.chicoestudioso.caricraft.network;

import com.chicoestudioso.caricraft.CaricraftConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/**
 * S2C: la energía del bloque que mira el jugador para el HUD.
 *
 * @param kind     qué es ({@link #NONE}, {@link #GENERATOR}, {@link #BATTERY}, {@link #MACHINE}, {@link #CABLE},
 *                 {@link #OTHER}, {@link #RANCH} o {@link #PASTURE})
 * @param amount   energía guardada (en los cables, la del depósito de la red)
 * @param capacity lo que cabe
 * @param rate     generadores: lo que generan por tick; cables: lo que pasa por tick
 * @param max      cables: lo que aguanta el cable más flojo de la red; baterías: entrada y salida por tick
 * @param net      lo que entra (positivo) o sale (negativo) por tick
 * @param hasNet   si {@code net} ya se sabe (hace falta mirar el bloque dos veces)
 * @param extra    cables: cuántos cables tiene la red
 * @param detail   dato extra (altura del aerogenerador, líneas del horno…) como clave de traducción y sus argumentos
 *
 * <p>En el Recolector del rancho ({@link #RANCH}): {@code amount} huecos ocupados de {@code capacity}, {@code rate} ranchos
 * vinculados de {@code max}, {@code net} 1 si está lleno y {@code extra} sus Pokémon. En un rancho de Cobblemon
 * ({@link #PASTURE}): {@code net} 1 si tiene Recolector, {@code extra} sus Pokémon y el Recolector en {@code detail}.
 */
public record HudInfoPayload(BlockPos pos, int kind, long amount, long capacity, long rate, long max, long net, boolean hasNet,
                             int extra, Detail detail) implements CustomPacketPayload {
    public static final int NONE = 0;
    public static final int GENERATOR = 1;
    public static final int BATTERY = 2;
    public static final int MACHINE = 3;
    public static final int CABLE = 4;
    public static final int OTHER = 5;
    /** Recolector del rancho (no es energía: huecos, ranchos y Pokémon). */
    public static final int RANCH = 6;
    /** Rancho de Cobblemon: a qué Recolector va. */
    public static final int PASTURE = 7;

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
    /**
     * Dato extra del bloque: una clave de traducción del mod y sus argumentos ya como texto (vacío si no hay). Va así y no
     * como {@code Component} para que el paquete sea pequeño y no dependa de los registros.
     */
    public record Detail(String key, List<String> args) {
        public static final Detail NONE = new Detail("", List.of());
        public static final int MAX_ARGS = 8;
        public static final StreamCodec<ByteBuf, Detail> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(256), Detail::key,
                ByteBufCodecs.stringUtf8(256).apply(ByteBufCodecs.list(MAX_ARGS)), Detail::args,
                Detail::new);

        public Detail {
            key = key == null ? "" : key;
            args = args == null ? List.of() : List.copyOf(args.subList(0, Math.min(MAX_ARGS, args.size())));
        }

        public boolean isEmpty() {
            return key.isEmpty();
        }
    }

    public static final StreamCodec<ByteBuf, HudInfoPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, HudInfoPayload::pos,
            ByteBufCodecs.VAR_INT, HudInfoPayload::kind,
            NUMBERS, p -> new long[]{p.amount, p.capacity, p.rate, p.max, p.net},
            ByteBufCodecs.BOOL, HudInfoPayload::hasNet,
            ByteBufCodecs.VAR_INT, HudInfoPayload::extra,
            Detail.CODEC, HudInfoPayload::detail,
            (pos, kind, n, hasNet, extra, detail) -> new HudInfoPayload(pos, kind, n[0], n[1], n[2], n[3], n[4], hasNet, extra, detail));

    public HudInfoPayload {
        detail = detail == null ? Detail.NONE : detail;
    }

    /** Sin dato extra. */
    public HudInfoPayload(BlockPos pos, int kind, long amount, long capacity, long rate, long max, long net, boolean hasNet, int extra) {
        this(pos, kind, amount, capacity, rate, max, net, hasNet, extra, Detail.NONE);
    }

    /** Sin energía (o el bloque no tiene nada que contar). */
    public static HudInfoPayload none(BlockPos pos) {
        return new HudInfoPayload(pos, NONE, 0, 0, 0, 0, 0, false, 0);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
