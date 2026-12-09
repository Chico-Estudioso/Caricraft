package com.chicoestudioso.caricraft.network;

import com.chicoestudioso.caricraft.CaricraftConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/**
 * S2C: el planificador de construcciones de la aldea, cada medio segundo mientras está abierto.
 *
 * @param active    si hay plan (si no, el resto no importa y el cliente lo cierra)
 * @param building  tipo de construcción
 * @param dimension dimensión del centro
 * @param center    centro de la zona
 * @param following si el centro va con el jugador (aún sin fijar)
 * @param size      tamaño (1 si es nueva)
 * @param flags     {@link #IN_VILLAGE}, {@link #LOADED}, {@link #REPLACES}, {@link #NO_COBBLEMON}, {@link #READY}
 * @param key       clave de la construcción declarada que se está viendo, o "" si es nueva
 * @param counted   lo que cuenta de la capacidad (como mucho el máximo)
 * @param total     todo lo que hay del grupo de la capacidad en la zona
 * @param cap       el máximo con este tamaño ({@code -1} si no tiene)
 * @param ring      último anillo que cuenta (si pasa del máximo)
 * @param needs     lo que pide, con lo que hay y lo más cercano
 * @param marks     bloques resaltados, cada uno empaquetado con {@link #mark(int, int, int, int, boolean)}
 */
public record TownPlanPayload(boolean active, String building, String dimension, BlockPos center, boolean following, int size, int flags,
                              String key, int counted, int total, int cap, int ring, List<Need> needs, List<Integer> marks)
        implements CustomPacketPayload {
    public static final int IN_VILLAGE = 1;
    public static final int LOADED = 2;
    /** Declararla aquí sustituiría a otra del mismo tipo (la que tiene el centro dentro de la zona). */
    public static final int REPLACES = 4;
    public static final int NO_COBBLEMON = 8;
    /** Cumple todo lo que pide. */
    public static final int READY = 16;
    public static final int MAX_NEEDS = 8;
    public static final int MAX_MARKS = 512;

    public static final Type<TownPlanPayload> TYPE = new Type<>(CaricraftConstants.id("town_plan"));
    public static final TownPlanPayload CLOSED = new TownPlanPayload(false, "", "", BlockPos.ZERO, false, 1, 0, "", 0, 0, -1, 0,
            List.of(), List.of());

    /**
     * Un requisito.
     *
     * @param found si hay alguno en la zona ({@code dx, dy, dz} es el más cercano al centro)
     */
    public record Need(String group, int have, int need, boolean found, int dx, int dy, int dz) {
        public static final StreamCodec<ByteBuf, Need> CODEC = new StreamCodec<>() {
            @Override
            public Need decode(ByteBuf buf) {
                return new Need(ByteBufCodecs.stringUtf8(32).decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                        buf.readBoolean(), buf.readByte(), buf.readByte(), buf.readByte());
            }

            @Override
            public void encode(ByteBuf buf, Need need) {
                ByteBufCodecs.stringUtf8(32).encode(buf, need.group());
                ByteBufCodecs.VAR_INT.encode(buf, need.have());
                ByteBufCodecs.VAR_INT.encode(buf, need.need());
                buf.writeBoolean(need.found());
                buf.writeByte(need.dx());
                buf.writeByte(need.dy());
                buf.writeByte(need.dz());
            }
        };

        public boolean ok() {
            return have >= need;
        }
    }

    public static final StreamCodec<ByteBuf, TownPlanPayload> CODEC = new StreamCodec<>() {
        @Override
        public TownPlanPayload decode(ByteBuf buf) {
            boolean active = buf.readBoolean();
            if (!active) {
                return CLOSED;
            }
            String type = ByteBufCodecs.stringUtf8(32).decode(buf);
            String dimension = ByteBufCodecs.stringUtf8(128).decode(buf);
            BlockPos center = BlockPos.STREAM_CODEC.decode(buf);
            boolean following = buf.readBoolean();
            int size = ByteBufCodecs.VAR_INT.decode(buf);
            int flags = ByteBufCodecs.VAR_INT.decode(buf);
            String key = ByteBufCodecs.stringUtf8(160).decode(buf);
            int counted = ByteBufCodecs.VAR_INT.decode(buf);
            int total = ByteBufCodecs.VAR_INT.decode(buf);
            int cap = ByteBufCodecs.VAR_INT.decode(buf);
            int ring = ByteBufCodecs.VAR_INT.decode(buf);
            int needCount = Math.min(MAX_NEEDS, ByteBufCodecs.VAR_INT.decode(buf));
            List<Need> needs = new ArrayList<>(needCount);
            for (int i = 0; i < needCount; i++) {
                needs.add(Need.CODEC.decode(buf));
            }
            int markCount = Math.min(MAX_MARKS, ByteBufCodecs.VAR_INT.decode(buf));
            List<Integer> marks = new ArrayList<>(markCount);
            for (int i = 0; i < markCount; i++) {
                marks.add(buf.readInt());
            }
            return new TownPlanPayload(true, type, dimension, center, following, size, flags, key, counted, total, cap, ring, needs, marks);
        }

        @Override
        public void encode(ByteBuf buf, TownPlanPayload p) {
            buf.writeBoolean(p.active());
            if (!p.active()) {
                return;
            }
            ByteBufCodecs.stringUtf8(32).encode(buf, p.building());
            ByteBufCodecs.stringUtf8(128).encode(buf, p.dimension());
            BlockPos.STREAM_CODEC.encode(buf, p.center());
            buf.writeBoolean(p.following());
            ByteBufCodecs.VAR_INT.encode(buf, p.size());
            ByteBufCodecs.VAR_INT.encode(buf, p.flags());
            ByteBufCodecs.stringUtf8(160).encode(buf, p.key());
            ByteBufCodecs.VAR_INT.encode(buf, p.counted());
            ByteBufCodecs.VAR_INT.encode(buf, p.total());
            ByteBufCodecs.VAR_INT.encode(buf, p.cap());
            ByteBufCodecs.VAR_INT.encode(buf, p.ring());
            int needCount = Math.min(MAX_NEEDS, p.needs().size());
            ByteBufCodecs.VAR_INT.encode(buf, needCount);
            for (int i = 0; i < needCount; i++) {
                Need.CODEC.encode(buf, p.needs().get(i));
            }
            int markCount = Math.min(MAX_MARKS, p.marks().size());
            ByteBufCodecs.VAR_INT.encode(buf, markCount);
            for (int i = 0; i < markCount; i++) {
                buf.writeInt(p.marks().get(i));
            }
        }
    };

    /** Empaqueta un bloque resaltado: grupo (0 a 15), si sobra del máximo y su posición respecto al centro (±127). */
    public static int mark(int group, int dx, int dy, int dz, boolean excess) {
        return (group & 0xF) | (excess ? 0x10 : 0) | ((dx & 0xFF) << 8) | ((dy & 0xFF) << 16) | ((dz & 0xFF) << 24);
    }

    public static int markGroup(int mark) {
        return mark & 0xF;
    }

    public static boolean markExcess(int mark) {
        return (mark & 0x10) != 0;
    }

    public static int markDx(int mark) {
        return (byte) (mark >> 8);
    }

    public static int markDy(int mark) {
        return (byte) (mark >> 16);
    }

    public static int markDz(int mark) {
        return (byte) (mark >> 24);
    }

    public boolean has(int flag) {
        return (flags & flag) != 0;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
