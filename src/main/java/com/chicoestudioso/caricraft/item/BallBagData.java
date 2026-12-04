package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.CaricraftConstants;
import com.chicoestudioso.caricraft.core.ballbag.BallLedger;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.BiPredicate;

/**
 * Lo que guarda la mochila de Poké Balls, como componente de datos del propio objeto ({@code caricraft:ball_bag}): por cada
 * tipo de bola, su id y sus datos, y cuántas hay. Se guarda el id (y no el objeto) para que, si un día falta el mod de las
 * bolas, la mochila no se pierda: esos tipos se quedan guardados y vuelven cuando vuelve el mod.
 */
public final class BallBagData {
    /** Qué cuenta como Poké Ball. Por defecto, las de Cobblemon ({@code #cobblemon:poke_balls}), si está. */
    public static final TagKey<Item> ACCEPTS = TagKey.create(Registries.ITEM, CaricraftConstants.id("ball_bag_accepts"));

    /** Un tipo de bola: el id del objeto y sus datos (normalmente ninguno). */
    public record BallKey(ResourceLocation id, DataComponentPatch components) {
        public static final Codec<BallKey> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("id").forGetter(BallKey::id),
                DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(BallKey::components)
        ).apply(i, BallKey::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, BallKey> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, BallKey::id,
                DataComponentPatch.STREAM_CODEC, BallKey::components,
                BallKey::new);

        public static BallKey of(ItemStack stack) {
            return new BallKey(BuiltInRegistries.ITEM.getKey(stack.getItem()), stack.getComponentsPatch());
        }

        /** Si el objeto existe en esta partida. */
        public boolean known() {
            return BuiltInRegistries.ITEM.containsKey(id);
        }

        /** El montón de bolas de este tipo, o vacío si el objeto no existe en esta partida. */
        public ItemStack stack(int count) {
            if (!known() || count <= 0) {
                return ItemStack.EMPTY;
            }
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item == Items.AIR) {
                return ItemStack.EMPTY;
            }
            return new ItemStack(BuiltInRegistries.ITEM.wrapAsHolder(item), count, components);
        }
    }

    public static final BiPredicate<BallKey, BallKey> SAME = BallKey::equals;

    private record Stored(BallKey ball, long count) {
    }

    private static final Codec<Stored> STORED_CODEC = RecordCodecBuilder.create(i -> i.group(
            BallKey.CODEC.fieldOf("ball").forGetter(Stored::ball),
            Codec.LONG.fieldOf("count").forGetter(Stored::count)
    ).apply(i, Stored::new));

    public static final Codec<BallLedger<BallKey>> CODEC = RecordCodecBuilder.create(i -> i.group(
            STORED_CODEC.listOf().optionalFieldOf("balls", List.of()).forGetter(BallBagData::toStored),
            Codec.INT.optionalFieldOf("selected", 0).forGetter(BallLedger::selected)
    ).apply(i, BallBagData::fromStored));

    private static final StreamCodec<RegistryFriendlyByteBuf, Stored> STORED_STREAM_CODEC = StreamCodec.composite(
            BallKey.STREAM_CODEC, Stored::ball,
            ByteBufCodecs.VAR_LONG, Stored::count,
            Stored::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, BallLedger<BallKey>> STREAM_CODEC = StreamCodec.composite(
            STORED_STREAM_CODEC.apply(ByteBufCodecs.list()), BallBagData::toStored,
            ByteBufCodecs.VAR_INT.<ByteBuf>cast(), BallLedger::selected,
            BallBagData::fromStored);

    /** El componente: lo que hay en la mochila. */
    public static final DataComponentType<BallLedger<BallKey>> CONTENTS = DataComponentType.<BallLedger<BallKey>>builder()
            .persistent(CODEC)
            .networkSynchronized(STREAM_CODEC)
            .cacheEncoding()
            .build();

    private BallBagData() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, CaricraftConstants.id("ball_bag"), CONTENTS);
    }

    /** Si ese montón se puede guardar en la mochila: está en la etiqueta y no es otra mochila. */
    public static boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ACCEPTS) && !(stack.getItem() instanceof BallBagItem) && stack.getItem().canFitInsideContainerItems();
    }

    /** Lo que hay en esa mochila (vacía si no tiene nada o no es una mochila). */
    public static BallLedger<BallKey> get(ItemStack bag) {
        BallLedger<BallKey> ledger = bag.get(CONTENTS);
        return ledger == null ? BallLedger.empty() : ledger;
    }

    /** Guarda el contenido; una mochila vacía no lleva el componente (así se apila igual que una nueva). */
    public static void set(ItemStack bag, BallLedger<BallKey> ledger) {
        if (ledger.isEmpty()) {
            bag.remove(CONTENTS);
        } else {
            bag.set(CONTENTS, ledger);
        }
    }

    private static List<Stored> toStored(BallLedger<BallKey> ledger) {
        return ledger.entries().stream().map(e -> new Stored(e.key(), e.count())).toList();
    }

    private static BallLedger<BallKey> fromStored(List<Stored> stored, int selected) {
        return BallLedger.of(stored.stream().map(s -> new BallLedger.Entry<>(s.ball(), s.count())).toList(), selected);
    }
}
