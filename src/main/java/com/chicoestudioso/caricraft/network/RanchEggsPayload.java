package com.chicoestudioso.caricraft.network;

import com.chicoestudioso.caricraft.CaricraftConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

/**
 * S2C: los ranchos que el jugador ha vinculado en el CobbleCentro, con su crianza de Cobbreeding. Se manda al pedirlo la
 * pestaña Ranchos (cada dos segundos mientras está abierta) y después de cada acción.
 *
 * @param available si Cobbreeding está instalado (sin él solo se ven los Pokémon de cada rancho)
 * @param encrypted si los huevos van cifrados (entonces solo se enseña la especie)
 * @param max       cuántos ranchos se pueden vincular
 * @param ranches   los vinculados, en el orden en que se vincularon
 */
public record RanchEggsPayload(boolean available, boolean encrypted, int max, List<Ranch> ranches) implements CustomPacketPayload {
    /** Cargado y funcionando: los datos son los de ahora mismo. */
    public static final int LIVE = 0;
    /** Descargado (o sin funcionar), pero visto en esta sesión: el reloj sigue contando y se pone al día al cargarse. */
    public static final int PAUSED = 1;
    /** Descargado y sin ver desde que arrancó el servidor: solo se saben los huevos guardados. */
    public static final int SAVED = 2;
    /** Sin datos todavía (leyendo el guardado). */
    public static final int UNKNOWN = 3;
    /** Ya no hay un rancho ahí. */
    public static final int GONE = 4;

    /** Cobbreeding lo tiene activado (el botón de crianza del redil). */
    public static final int BREEDING = 1;
    /** Hay al menos una pareja que puede criar. */
    public static final int PAIR = 2;
    /** El jugador puede sacar o tirar sus huevos (es suyo, de su dúo o tiene un Pokémon dentro). */
    public static final int EDIT = 4;

    public static final int MAX_MONS = 16;
    public static final int MAX_EGGS = 27;

    public static final Type<RanchEggsPayload> TYPE = new Type<>(CaricraftConstants.id("ranch_eggs"));

    /**
     * Un Pokémon del rancho.
     *
     * @param species id de la especie («cobblemon:ditto»)
     * @param gender  male, female, genderless o ""
     */
    public record Mon(String species, boolean shiny, String gender, int level) {
        static final StreamCodec<ByteBuf, Mon> CODEC = new StreamCodec<>() {
            @Override
            public Mon decode(ByteBuf buf) {
                return new Mon(ByteBufCodecs.stringUtf8(96).decode(buf), buf.readBoolean(), ByteBufCodecs.stringUtf8(16).decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf));
            }

            @Override
            public void encode(ByteBuf buf, Mon mon) {
                ByteBufCodecs.stringUtf8(96).encode(buf, mon.species());
                buf.writeBoolean(mon.shiny());
                ByteBufCodecs.stringUtf8(16).encode(buf, mon.gender());
                ByteBufCodecs.VAR_INT.encode(buf, mon.level());
            }
        };
    }

    /**
     * Un huevo de Cobbreeding.
     *
     * @param slot    hueco del rancho
     * @param item    id del objeto huevo (para su icono)
     * @param species id de la especie que saldrá, o "" si no se sabe
     * @param form    forma o aspectos («alolan»…), o ""
     * @param gender  male, female, genderless o ""
     * @param nature  id de la naturaleza («cobblemon:modest»), o ""
     * @param ability nombre de la habilidad («overgrow»), o ""
     * @param ivs     PS, Ataque, Defensa, At. Esp., Def. Esp. y Velocidad; -1 si no se sabe
     * @param hatch   ticks que le faltan para eclosionar en el inventario, o -1
     * @param hidden  va cifrado: solo se enseña la especie
     */
    public record Egg(int slot, String item, String species, String form, boolean shiny, String gender, String nature, String ability,
                      int[] ivs, int hatch, boolean hidden) {
        static final StreamCodec<ByteBuf, Egg> CODEC = new StreamCodec<>() {
            @Override
            public Egg decode(ByteBuf buf) {
                int slot = ByteBufCodecs.VAR_INT.decode(buf);
                String item = ByteBufCodecs.stringUtf8(96).decode(buf);
                String species = ByteBufCodecs.stringUtf8(96).decode(buf);
                String form = ByteBufCodecs.stringUtf8(64).decode(buf);
                boolean shiny = buf.readBoolean();
                String gender = ByteBufCodecs.stringUtf8(16).decode(buf);
                String nature = ByteBufCodecs.stringUtf8(96).decode(buf);
                String ability = ByteBufCodecs.stringUtf8(96).decode(buf);
                int[] ivs = new int[6];
                for (int i = 0; i < 6; i++) {
                    ivs[i] = buf.readByte();
                }
                int hatch = ByteBufCodecs.VAR_INT.decode(buf);
                boolean hidden = buf.readBoolean();
                return new Egg(slot, item, species, form, shiny, gender, nature, ability, ivs, hatch, hidden);
            }

            @Override
            public void encode(ByteBuf buf, Egg egg) {
                ByteBufCodecs.VAR_INT.encode(buf, egg.slot());
                ByteBufCodecs.stringUtf8(96).encode(buf, egg.item());
                ByteBufCodecs.stringUtf8(96).encode(buf, egg.species());
                ByteBufCodecs.stringUtf8(64).encode(buf, egg.form());
                buf.writeBoolean(egg.shiny());
                ByteBufCodecs.stringUtf8(16).encode(buf, egg.gender());
                ByteBufCodecs.stringUtf8(96).encode(buf, egg.nature());
                ByteBufCodecs.stringUtf8(96).encode(buf, egg.ability());
                for (int i = 0; i < 6; i++) {
                    buf.writeByte(i < egg.ivs().length ? Math.max(-1, Math.min(127, egg.ivs()[i])) : -1);
                }
                ByteBufCodecs.VAR_INT.encode(buf, egg.hatch());
                buf.writeBoolean(egg.hidden());
            }
        };
    }

    /**
     * Un rancho vinculado.
     *
     * @param key      clave del vínculo («dimensión|x|y|z»)
     * @param distance bloques hasta el jugador, o -1 en otra dimensión
     * @param source   de dónde salen los datos: {@link #LIVE}, {@link #PAUSED}, {@link #SAVED}, {@link #UNKNOWN} o {@link #GONE}
     * @param flags    {@link #BREEDING}, {@link #PAIR}, {@link #EDIT}
     * @param owner    nombre de quien lo puso, o ""
     * @param capacity huecos para huevos
     * @param next     ticks para el próximo huevo, o {@code BreedingClock.STOPPED}/{@code FULL}
     * @param caughtUp huevos que tendrá al ponerse al día si está parado (si no, los que tiene)
     */
    public record Ranch(String key, String dimension, int x, int y, int z, int distance, int source, int flags, String owner, int capacity,
                        long next, int caughtUp, List<Mon> mons, List<Egg> eggs) {
        public boolean has(int flag) {
            return (flags & flag) != 0;
        }

        static final StreamCodec<ByteBuf, Ranch> CODEC = new StreamCodec<>() {
            @Override
            public Ranch decode(ByteBuf buf) {
                String key = ByteBufCodecs.stringUtf8(192).decode(buf);
                String dimension = ByteBufCodecs.stringUtf8(128).decode(buf);
                int x = ByteBufCodecs.VAR_INT.decode(buf);
                int y = ByteBufCodecs.VAR_INT.decode(buf);
                int z = ByteBufCodecs.VAR_INT.decode(buf);
                int distance = ByteBufCodecs.VAR_INT.decode(buf);
                int source = buf.readByte();
                int flags = ByteBufCodecs.VAR_INT.decode(buf);
                String owner = ByteBufCodecs.stringUtf8(64).decode(buf);
                int capacity = ByteBufCodecs.VAR_INT.decode(buf);
                long next = ByteBufCodecs.VAR_LONG.decode(buf);
                int caughtUp = ByteBufCodecs.VAR_INT.decode(buf);
                int monCount = Math.min(MAX_MONS, ByteBufCodecs.VAR_INT.decode(buf));
                List<Mon> mons = new ArrayList<>(monCount);
                for (int i = 0; i < monCount; i++) {
                    mons.add(Mon.CODEC.decode(buf));
                }
                int eggCount = Math.min(MAX_EGGS, ByteBufCodecs.VAR_INT.decode(buf));
                List<Egg> eggs = new ArrayList<>(eggCount);
                for (int i = 0; i < eggCount; i++) {
                    eggs.add(Egg.CODEC.decode(buf));
                }
                return new Ranch(key, dimension, x, y, z, distance, source, flags, owner, capacity, next, caughtUp, mons, eggs);
            }

            @Override
            public void encode(ByteBuf buf, Ranch r) {
                ByteBufCodecs.stringUtf8(192).encode(buf, r.key());
                ByteBufCodecs.stringUtf8(128).encode(buf, r.dimension());
                ByteBufCodecs.VAR_INT.encode(buf, r.x());
                ByteBufCodecs.VAR_INT.encode(buf, r.y());
                ByteBufCodecs.VAR_INT.encode(buf, r.z());
                ByteBufCodecs.VAR_INT.encode(buf, r.distance());
                buf.writeByte(r.source());
                ByteBufCodecs.VAR_INT.encode(buf, r.flags());
                ByteBufCodecs.stringUtf8(64).encode(buf, r.owner());
                ByteBufCodecs.VAR_INT.encode(buf, r.capacity());
                ByteBufCodecs.VAR_LONG.encode(buf, r.next());
                ByteBufCodecs.VAR_INT.encode(buf, r.caughtUp());
                int monCount = Math.min(MAX_MONS, r.mons().size());
                ByteBufCodecs.VAR_INT.encode(buf, monCount);
                for (int i = 0; i < monCount; i++) {
                    Mon.CODEC.encode(buf, r.mons().get(i));
                }
                int eggCount = Math.min(MAX_EGGS, r.eggs().size());
                ByteBufCodecs.VAR_INT.encode(buf, eggCount);
                for (int i = 0; i < eggCount; i++) {
                    Egg.CODEC.encode(buf, r.eggs().get(i));
                }
            }
        };
    }

    public static final StreamCodec<ByteBuf, RanchEggsPayload> CODEC = new StreamCodec<>() {
        @Override
        public RanchEggsPayload decode(ByteBuf buf) {
            boolean available = buf.readBoolean();
            boolean encrypted = buf.readBoolean();
            int max = ByteBufCodecs.VAR_INT.decode(buf);
            int count = Math.min(32, ByteBufCodecs.VAR_INT.decode(buf));
            List<Ranch> ranches = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                ranches.add(Ranch.CODEC.decode(buf));
            }
            return new RanchEggsPayload(available, encrypted, max, ranches);
        }

        @Override
        public void encode(ByteBuf buf, RanchEggsPayload p) {
            buf.writeBoolean(p.available());
            buf.writeBoolean(p.encrypted());
            ByteBufCodecs.VAR_INT.encode(buf, p.max());
            int count = Math.min(32, p.ranches().size());
            ByteBufCodecs.VAR_INT.encode(buf, count);
            for (int i = 0; i < count; i++) {
                Ranch.CODEC.encode(buf, p.ranches().get(i));
            }
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
