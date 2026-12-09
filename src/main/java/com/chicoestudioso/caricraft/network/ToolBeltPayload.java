package com.chicoestudioso.caricraft.network;

import com.chicoestudioso.caricraft.CaricraftConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S: lo que pide el cliente al cinturón de herramientas. El servidor lo comprueba todo (que haya cinturón, que el hueco
 * exista, que el objeto quepa y que la ventana abierta sea la que dice el cliente).
 *
 * @param op    {@link #SWAP}, {@link #CURSOR} o {@link #OPEN_WORN}
 * @param value el hueco del cinturón ({@link #SWAP}) o la ventana abierta ({@link #CURSOR})
 */
public record ToolBeltPayload(int op, int value) implements CustomPacketPayload {
    /** Cambiar lo de la mano por el hueco {@code value} del cinturón (menú radial). */
    public static final int SWAP = 0;
    /** Hueco del cinturón puesto (junto al inventario): cambiar lo del ratón por el cinturón puesto. */
    public static final int CURSOR = 1;
    /** Abrir los huecos del cinturón puesto. */
    public static final int OPEN_WORN = 2;

    public static final Type<ToolBeltPayload> TYPE = new Type<>(CaricraftConstants.id("tool_belt"));
    public static final StreamCodec<ByteBuf, ToolBeltPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ToolBeltPayload::op,
            ByteBufCodecs.VAR_INT, ToolBeltPayload::value,
            ToolBeltPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
