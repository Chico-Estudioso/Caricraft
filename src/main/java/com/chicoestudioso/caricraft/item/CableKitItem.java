package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.block.CableBlock;
import com.chicoestudioso.caricraft.block.ModBlocks;
import com.chicoestudioso.caricraft.core.energy.EnergyTier;
import com.chicoestudioso.caricraft.server.caritech.CableNetworks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Kit de mejora de cable: clic derecho sobre un cable de nivel inferior lo cambia, con hasta 16 cables unidos del mismo
 * nivel, al nivel del kit (hierro, oro o diamante). Gasta un kit.
 */
public class CableKitItem extends Item {
    /** Cables que mejora un kit. */
    public static final int CABLES_PER_KIT = 16;
    private final EnergyTier tier;

    public CableKitItem(EnergyTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    private CableBlock target() {
        return switch (tier) {
            case IRON -> ModBlocks.CABLE_IRON;
            case GOLD -> ModBlocks.CABLE_GOLD;
            case DIAMOND -> ModBlocks.CABLE_DIAMOND;
            case COPPER -> ModBlocks.CABLE_COPPER;
        };
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockState clicked = context.getLevel().getBlockState(context.getClickedPos());
        if (!(clicked.getBlock() instanceof CableBlock cable)) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        if (cable.tier().ordinal() >= tier.ordinal()) {
            player.displayClientMessage(Component.translatable("caricraft.caritech.kit_wrong").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        // Cambia los cables unidos de ese mismo nivel, empezando por el que se toca.
        Deque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        queue.add(context.getClickedPos());
        seen.add(context.getClickedPos());
        int changed = 0;
        while (!queue.isEmpty() && changed < CABLES_PER_KIT) {
            BlockPos pos = queue.poll();
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof CableBlock other) || other.tier() != cable.tier()) {
                continue;
            }
            BlockState upgraded = target().defaultBlockState();
            for (Map.Entry<Direction, BooleanProperty> side : CableBlock.SIDES.entrySet()) {
                upgraded = upgraded.setValue(side.getValue(), state.getValue(side.getValue()));
            }
            level.setBlock(pos, upgraded, Block.UPDATE_CLIENTS);
            changed++;
            for (Direction side : Direction.values()) {
                BlockPos next = pos.relative(side);
                if (seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        CableNetworks.invalidate(level);
        if (!player.isCreative()) {
            context.getItemInHand().shrink(1);
        }
        level.playSound(null, context.getClickedPos(), SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.6F, 1.2F);
        player.displayClientMessage(Component.translatable("caricraft.caritech.kit_applied", changed, Component.translatable(target().getDescriptionId()))
                .withStyle(ChatFormatting.GREEN), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("caricraft.caritech.tooltip.cable_kit", CABLES_PER_KIT).withStyle(ChatFormatting.GRAY));
    }
}
