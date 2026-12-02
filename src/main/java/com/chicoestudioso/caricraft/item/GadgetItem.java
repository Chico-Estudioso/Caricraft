package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.core.gadget.GadgetKind;
import com.chicoestudioso.caricraft.core.gadget.GadgetMode;
import com.chicoestudioso.caricraft.core.gadget.GadgetRules;
import com.chicoestudioso.caricraft.core.gadget.GadgetSettings;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import team.reborn.energy.api.base.SimpleEnergyItem;

import java.util.List;
import java.util.function.Consumer;

/**
 * Gadget de construcción de Caritech (de nivel único). Clic derecho en un bloque actúa; Mayús + clic derecho en un bloque
 * elige el material (construcción e intercambio) o marca la segunda esquina (copiar); Mayús + clic derecho al aire abre sus
 * ajustes. Gasta la energía que lleva dentro y, si no le llega, la de los portabaterías del inventario. Lo que hace lo decide
 * el servidor ({@code server.gadget.GadgetService}).
 */
public class GadgetItem extends Item implements SimpleEnergyItem {
    /** Lo pone el cliente: abre la pantalla de ajustes del gadget que se lleva en la mano. */
    public static Consumer<InteractionHand> openSettings = hand -> {
    };
    /** Lo pone el servidor: qué hacer al usar el gadget en un bloque. */
    public static UseHandler onUse = (player, stack, kind, context) -> InteractionResult.PASS;
    /** Lo pone el servidor: usar el gadget sobre un bloque lejano (más allá del alcance normal, hasta {@link GadgetRules#RANGE}). */
    public static FarHandler onFar = (player, stack, kind, hand) -> {
    };

    /** Lógica del servidor al usar un gadget mirando a un bloque lejano. */
    public interface FarHandler {
        void use(ServerPlayer player, ItemStack stack, GadgetKind kind, InteractionHand hand);
    }

    /** Lógica del servidor al usar un gadget sobre un bloque. */
    public interface UseHandler {
        InteractionResult use(ServerPlayer player, ItemStack stack, GadgetKind kind, UseOnContext context);
    }

    private final GadgetKind kind;

    public GadgetItem(GadgetKind kind, Properties properties) {
        super(properties.stacksTo(1));
        this.kind = kind;
    }

    public GadgetKind kind() {
        return kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (context.getPlayer() instanceof ServerPlayer player) {
            return onUse.use(player, context.getItemInHand(), kind, context);
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (level.isClientSide()) {
                openSettings.accept(hand);
            }
            return InteractionResultHolder.success(stack);
        }
        // Sin bloque al alcance de la mano: el servidor busca el bloque al que se mira, hasta 32 bloques.
        if (!level.isClientSide() && player instanceof ServerPlayer server) {
            onFar.use(server, stack, kind, hand);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public long getEnergyCapacity(ItemStack stack) {
        return GadgetRules.CAPACITY;
    }

    @Override
    public long getEnergyMaxInput(ItemStack stack) {
        return GadgetRules.TRANSFER;
    }

    @Override
    public long getEnergyMaxOutput(ItemStack stack) {
        return GadgetRules.TRANSFER;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.round(13.0 * getStoredEnergy(stack) / GadgetRules.CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x2EC4B6;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        GadgetSettings s = GadgetData.settings(stack, kind);
        lines.add(Component.translatable("caricraft.caritech.tooltip.stored", EnergyText.format(getStoredEnergy(stack)),
                EnergyText.format(GadgetRules.CAPACITY)).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("caricraft.gadget.tooltip.mode", Component.translatable("caricraft.gadget.mode." + s.mode().id()))
                .withStyle(ChatFormatting.GRAY));
        switch (kind) {
            case BUILDING, EXCHANGING -> {
                lines.add(Component.translatable("caricraft.gadget.tooltip.range", s.range()).withStyle(ChatFormatting.GRAY));
                String material = GadgetData.material(stack);
                lines.add(material.isEmpty() ? Component.translatable("caricraft.gadget.tooltip.no_material").withStyle(ChatFormatting.RED)
                        : Component.translatable("caricraft.gadget.tooltip.material", materialName(material)).withStyle(ChatFormatting.GRAY));
            }
            case DESTRUCTION -> lines.add(Component.translatable("caricraft.gadget.tooltip.box", s.width(), s.height(), s.depth())
                    .withStyle(ChatFormatting.GRAY));
            case COPY_PASTE -> {
                int[] info = GadgetData.templateInfo(stack);
                lines.add(info.length == 0 ? Component.translatable("caricraft.gadget.tooltip.no_template").withStyle(ChatFormatting.GRAY)
                        : Component.translatable("caricraft.gadget.tooltip.template", info[0], info[1], info[2], info[3])
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        lines.add(Component.translatable("caricraft.gadget.tooltip.help." + kind.id()).withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Nombre del bloque de un estado en texto ({@code minecraft:stone_bricks[...]} → «Ladrillos de piedra»). */
    public static Component materialName(String state) {
        String id = state.contains("[") ? state.substring(0, state.indexOf('[')) : state;
        net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.tryParse(id);
        if (rl == null) {
            return Component.literal(id);
        }
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(rl).getName();
    }

    /** El modo por defecto de cada gadget, para la pantalla. */
    public GadgetMode defaultMode() {
        return kind.defaultMode();
    }
}
