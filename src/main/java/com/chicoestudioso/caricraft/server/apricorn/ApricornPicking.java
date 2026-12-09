package com.chicoestudioso.caricraft.server.apricorn;

import com.chicoestudioso.caricraft.CaricraftMod;
import com.chicoestudioso.caricraft.core.apricorn.PickArea;
import com.chicoestudioso.caricraft.item.ApricornPickerItem;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Recogida con el Recogebonguris. Va antes de que el bonguri haga lo suyo (soltarlo al suelo al tocarlo con la mano): con
 * la herramienta en la mano, el servidor coge los bonguris maduros de la zona, los mete en el inventario (lo que no cabe cae
 * a los pies), los deja a edad cero para que vuelvan a crecer y gasta un uso por cada uno.
 */
public final class ApricornPicking {
    /** Lo que pone el adaptador de Cobblemon: el evento de bonguri recogido de Cobblemon y su sonido. */
    public interface Hook {
        void harvested(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState before);

        SoundEvent sound();
    }

    private static volatile Hook hook;
    private static boolean hookFailed;

    private ApricornPicking() {
    }

    public static void set(Hook value) {
        hook = value;
    }

    public static void register() {
        UseBlockCallback.EVENT.register(ApricornPicking::onUseBlock);
    }

    static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        ItemStack tool = player.getItemInHand(hand);
        if (!(tool.getItem() instanceof ApricornPickerItem) || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        BlockPos clicked = hit.getBlockPos();
        if (!ApricornPickerItem.isApricornTree(level.getBlockState(clicked))) {
            return InteractionResult.PASS;
        }
        boolean single = player.isSecondaryUseActive();
        int limit = PickArea.limit(tool.getMaxDamage() - tool.getDamageValue(), player.hasInfiniteMaterials());
        // El cliente calcula lo mismo para saber si el clic es suyo (y mover el brazo); el servidor es el que recoge.
        List<BlockPos> targets = ApricornPickerItem.targets(level, clicked, single, limit);
        if (targets.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!single && player.getCooldowns().isOnCooldown(tool.getItem())) {
            return InteractionResult.FAIL;
        }
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        pick(serverPlayer, serverLevel, hand, tool, clicked, targets, single);
        return InteractionResult.SUCCESS;
    }

    private static void pick(ServerPlayer player, ServerLevel level, InteractionHand hand, ItemStack tool, BlockPos clicked,
                             List<BlockPos> targets, boolean single) {
        Item item = tool.getItem();
        List<ItemStack> loot = new ArrayList<>();
        int picked = 0;
        for (BlockPos pos : targets) {
            if (tool.isEmpty() || !(tool.getItem() instanceof ApricornPickerItem)) {
                break; // se ha roto
            }
            BlockState state = level.getBlockState(pos);
            BlockState after = ApricornPickerItem.picked(state);
            if (!ApricornPickerItem.ripe(state) || after == null || !level.mayInteract(player, pos)) {
                continue;
            }
            // Su propio botín (el bonguri y, a veces, una semilla), como si se cogiera a mano.
            loot.addAll(Block.getDrops(state, level, pos, null, player, tool));
            level.setBlock(pos, after, Block.UPDATE_CLIENTS);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, after));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0);
            notifyHook(player, level, pos, state);
            picked++;
            tool.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        if (picked == 0) {
            player.displayClientMessage(Component.translatable("caricraft.apricorn_picker.blocked"), true);
            return;
        }
        int fruits = 0;
        for (ItemStack stack : loot) {
            fruits += stack.getCount();
            player.getInventory().placeItemBackInInventory(stack);
        }
        Hook current = hook;
        level.playSound(null, clicked, current != null ? current.sound() : SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS,
                1.0F, 1.0F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3F,
                1.4F + level.random.nextFloat() * 0.3F);
        player.awardStat(Stats.ITEM_USED.get(item));
        player.displayClientMessage(Component.translatable("caricraft.apricorn_picker.picked", picked, fruits), true);
        if (!single) {
            player.getCooldowns().addCooldown(item, PickArea.COOLDOWN_TICKS);
        }
    }

    private static void notifyHook(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState before) {
        Hook current = hook;
        if (current == null || hookFailed) {
            return;
        }
        try {
            current.harvested(player, level, pos, before);
        } catch (Throwable t) {
            // Si cambia la API de Cobblemon, se sigue recogiendo sin su evento.
            hookFailed = true;
            CaricraftMod.LOGGER.warn("No se pudo avisar a Cobblemon de un bonguri recogido; se deja de avisar.", t);
        }
    }
}
