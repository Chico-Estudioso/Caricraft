package com.chicoestudioso.caricraft.network;

import com.chicoestudioso.caricraft.CaricraftConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: si el HUD de bloques está encendido para este jugador (al entrar y al cambiarlo desde el CariPhone). */
public record HudStatePayload(boolean enabled) implements CustomPacketPayload {
    public static final Type<HudStatePayload> TYPE = new Type<>(CaricraftConstants.id("hud_state"));
    public static final StreamCodec<ByteBuf, HudStatePayload> CODEC = ByteBufCodecs.BOOL.map(HudStatePayload::new, HudStatePayload::enabled);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
