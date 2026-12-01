package com.chicoestudioso.caricraft.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

/**
 * Bebé de Caricraft & Compañía. Se lleva en el inventario hasta que tiene edad para dejarlo en el suelo (clic derecho en
 * un bloque): entonces se convierte en un niño de la aldea. Clic derecho al aire lo acuna. El objeto solo guarda el id
 * del bebé; el servidor tiene sus datos y no deja usar un bebé duplicado.
 */
public class BabyItem extends Item {
    private static final String ID = "CaricraftBaby";
    private static final String PARENTS = "CaricraftParents";
    private static final String READY = "CaricraftReady";

    /** Lo asigna el servidor: deja al bebé en el suelo (true si lo gestiona). */
    public interface Placer {
        boolean place(ServerPlayer player, ItemStack stack, net.minecraft.core.BlockPos pos);

        void rock(ServerPlayer player, ItemStack stack);
    }

    private static Placer placer;

    public BabyItem(Properties properties) {
        super(properties);
    }

    public static void setPlacer(Placer value) {
        placer = value;
    }

    public static void write(ItemStack stack, UUID id, String name, String parents, long readyAt) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID(ID, id);
        tag.putString(PARENTS, parents);
        tag.putLong(READY, readyAt);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(style -> style.withItalic(false)));
    }

    public static UUID id(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        CompoundTag tag = data.copyTag();
        return tag.hasUUID(ID) ? tag.getUUID(ID) : null;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() instanceof ServerPlayer player && placer != null) {
            placer.place(player, context.getItemInHand(), context.getClickedPos().relative(context.getClickedFace()));
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer && placer != null) {
            placer.rock(serverPlayer, stack);
        }
        player.getCooldowns().addCooldown(this, 30);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** No cabe en sacos ni cajas de shulker. */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return;
        }
        CompoundTag tag = data.copyTag();
        lines.add(Component.translatable("item.caricraft.baby.parents", tag.getString(PARENTS)).withStyle(ChatFormatting.GRAY));
        long left = tag.getLong(READY) - System.currentTimeMillis();
        lines.add(left <= 0 ? Component.translatable("item.caricraft.baby.ready").withStyle(ChatFormatting.GREEN)
                : Component.translatable("item.caricraft.baby.growing", (left + 59_999) / 60_000).withStyle(ChatFormatting.GOLD));
    }
}
