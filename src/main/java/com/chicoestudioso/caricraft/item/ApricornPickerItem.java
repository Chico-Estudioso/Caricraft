package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.core.apricorn.PickArea;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayList;
import java.util.List;

/**
 * Recogebonguris: clic derecho en un bonguri o en las hojas de su árbol y recoge todos los bonguris maduros de alrededor
 * (hasta {@link PickArea#RADIUS} bloques) directamente al inventario; agachado, solo el que se toca. Cada bonguri gasta un
 * uso. La recogida la hace el servidor ({@code ApricornPicking}); el cliente marca antes los que va a coger.
 *
 * <p>Los bonguris se reconocen por su id ({@code cobblemon:*_apricorn} con la edad al máximo), sin clases de Cobblemon,
 * para que el cliente y el servidor decidan igual.</p>
 */
public final class ApricornPickerItem extends Item {
    public ApricornPickerItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("caricraft.apricorn_picker.tooltip", PickArea.RADIUS).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("caricraft.apricorn_picker.tooltip_sneak").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(Items.IRON_INGOT);
    }

    /** Bloque de bonguri de Cobblemon (con cualquier edad). */
    public static boolean isApricorn(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return "cobblemon".equals(id.getNamespace()) && id.getPath().endsWith("_apricorn");
    }

    /** Lo que se puede tocar con la herramienta: un bonguri o las hojas de un árbol de bonguri. */
    public static boolean isApricornTree(BlockState state) {
        if (isApricorn(state)) {
            return true;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return "cobblemon".equals(id.getNamespace()) && "apricorn_leaves".equals(id.getPath());
    }

    /** Bonguri maduro: su edad está al máximo. */
    public static boolean ripe(BlockState state) {
        if (!isApricorn(state)) {
            return false;
        }
        IntegerProperty age = age(state);
        return age != null && state.getValue(age) >= max(age);
    }

    /** El mismo bonguri con la edad a cero (vuelve a crecer), o {@code null} si no tiene edad. */
    public static BlockState picked(BlockState state) {
        IntegerProperty age = age(state);
        return age == null ? null : state.setValue(age, age.getPossibleValues().stream().mapToInt(Integer::intValue).min().orElse(0));
    }

    /**
     * Bonguris maduros que recogería un clic en {@code clicked}: solo ese si {@code single}; si no, los de la zona, del más
     * cercano al más lejano, hasta {@code limit}.
     */
    public static List<BlockPos> targets(BlockGetter level, BlockPos clicked, boolean single, int limit) {
        List<BlockPos> out = new ArrayList<>();
        if (limit <= 0) {
            return out;
        }
        if (single) {
            if (ripe(level.getBlockState(clicked))) {
                out.add(clicked.immutable());
            }
            return out;
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int[] o : PickArea.offsets()) {
            cursor.set(clicked.getX() + o[0], clicked.getY() + o[1], clicked.getZ() + o[2]);
            if (ripe(level.getBlockState(cursor))) {
                out.add(cursor.immutable());
                if (out.size() >= limit) {
                    break;
                }
            }
        }
        return out;
    }

    private static IntegerProperty age(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if ("age".equals(property.getName()) && property instanceof IntegerProperty age) {
                return age;
            }
        }
        return null;
    }

    private static int max(IntegerProperty age) {
        return age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(3);
    }
}
