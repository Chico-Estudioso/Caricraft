package com.chicoestudioso.caricraft.network;

import com.chicoestudioso.caricraft.CaricraftConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S: el HUD de bloques pregunta por la energía del bloque que mira el jugador ({@code face}: la cara que mira, 0-5). El
 * servidor comprueba la distancia, que esté cargado y cuántas preguntas hace; nunca responde con el contenido de cofres.
 */
public record HudProbePayload(BlockPos pos, int face) implements CustomPacketPayload {
    public static final Type<HudProbePayload> TYPE = new Type<>(CaricraftConstants.id("hud_probe"));
    public static final StreamCodec<ByteBuf, HudProbePayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, HudProbePayload::pos,
            ByteBufCodecs.VAR_INT, HudProbePayload::face,
            HudProbePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
