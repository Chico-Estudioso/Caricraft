package com.chicoestudioso.caricraft.network;

import com.chicoestudioso.caricraft.CaricraftConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S: el jugador ha saltado ({@code up}) o se ha agachado encima de un ascensor. El servidor comprueba que de verdad está
 * encima de uno, busca el destino y lo mueve; si no, no hace nada.
 */
public record ElevatorPayload(boolean up) implements CustomPacketPayload {
    public static final Type<ElevatorPayload> TYPE = new Type<>(CaricraftConstants.id("elevator"));
    public static final StreamCodec<ByteBuf, ElevatorPayload> CODEC = ByteBufCodecs.BOOL.map(ElevatorPayload::new, ElevatorPayload::up);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
