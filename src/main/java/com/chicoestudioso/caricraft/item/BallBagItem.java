package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.core.ballbag.BallLedger;
import com.chicoestudioso.caricraft.item.BallBagData.BallKey;
import com.chicoestudioso.caricraft.server.ballbag.BallBags;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Mochila de Poké Balls: guarda todas las Poké Balls que quieras, sin límite, y solo Poké Balls. En el inventario se le
 * sueltan encima (o se pasa por encima de ellas) para guardarlas y con clic derecho se saca un montón; en la mano, clic
 * derecho lanza una del tipo elegido y Mayús + clic derecho cambia de tipo. Como un saco de Minecraft, los clics del
 * inventario los decide el servidor y el cliente solo los adelanta.
 */
public class BallBagItem extends Item {
    /** Tipos que se enseñan en la descripción antes de resumir el resto. */
    private static final int TOOLTIP_TYPES = 12;

    public BallBagItem(Properties properties) {
        super(properties);
    }

    // ------------------------------------------------------------------ inventario

    /** Con la mochila cogida con el ratón, clic en un hueco: guarda las Poké Balls de ese hueco o, con clic derecho en un hueco vacío, deja un montón. */
    @Override
    public boolean overrideStackedOnOther(ItemStack bag, Slot slot, ClickAction action, Player player) {
        if (bag.getCount() != 1) {
            return false;
        }
        ItemStack there = slot.getItem();
        if (there.isEmpty()) {
            if (action != ClickAction.SECONDARY) {
                return false;
            }
            BallLedger<BallKey> ledger = BallBagData.get(bag);
            Optional<BallLedger.Entry<BallKey>> chosen = ledger.selectedEntry();
            if (chosen.isEmpty()) {
                return false;
            }
            ItemStack out = stackOf(chosen.get());
            if (out.isEmpty() || !slot.mayPlace(out)) {
                return false;
            }
            int wanted = out.getCount();
            ItemStack rest = slot.safeInsert(out);
            int placed = wanted - rest.getCount();
            if (placed > 0) {
                BallBagData.set(bag, ledger.takeSelected(placed).ledger());
                player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
            }
            return true;
        }
        if (!BallBagData.accepts(there)) {
            return false;
        }
        ItemStack taken = slot.safeTake(there.getCount(), Integer.MAX_VALUE, player);
        if (taken.isEmpty()) {
            return false;
        }
        long moved = store(bag, taken);
        if (moved < taken.getCount()) {
            // Solo pasaría con más de 9 trillones de un tipo: lo que no cabe vuelve a su hueco.
            taken.shrink((int) moved);
            slot.safeInsert(taken);
        }
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
        return true;
    }

    /** Clic sobre la mochila con algo en el ratón: guarda las Poké Balls o, con clic derecho y el ratón vacío, saca un montón. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack bag, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (bag.getCount() != 1 || !slot.allowModification(player)) {
            return false;
        }
        if (other.isEmpty()) {
            if (action != ClickAction.SECONDARY) {
                return false;
            }
            BallLedger<BallKey> ledger = BallBagData.get(bag);
            Optional<BallLedger.Entry<BallKey>> chosen = ledger.selectedEntry();
            if (chosen.isEmpty()) {
                return false;
            }
            ItemStack out = stackOf(chosen.get());
            if (out.isEmpty()) {
                return false;
            }
            BallBagData.set(bag, ledger.takeSelected(out.getCount()).ledger());
            access.set(out);
            player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
            return true;
        }
        if (!BallBagData.accepts(other)) {
            return false;
        }
        long moved = store(bag, other);
        if (moved <= 0) {
            return false;
        }
        other.shrink((int) moved);
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
        return true;
    }

    /** Guarda en la mochila todas las bolas de ese montón (sin tocar el montón) y dice cuántas han entrado. */
    public static long store(ItemStack bag, ItemStack balls) {
        if (!BallBagData.accepts(balls)) {
            return 0;
        }
        BallLedger.Change<BallKey> change = BallBagData.get(bag).insert(BallKey.of(balls), balls.getCount(), BallBagData.SAME);
        if (change.moved() > 0) {
            BallBagData.set(bag, change.ledger());
        }
        return change.moved();
    }

    /** Un montón (o lo que quede) de ese tipo, o vacío si el objeto ya no existe. */
    private static ItemStack stackOf(BallLedger.Entry<BallKey> entry) {
        ItemStack one = entry.key().stack(1);
        if (one.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return one.copyWithCount(BallLedger.stackToTake(entry.count(), one.getMaxStackSize()));
    }

    // ------------------------------------------------------------------ en la mano

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack bag = player.getItemInHand(hand);
        BallLedger<BallKey> ledger = BallBagData.get(bag);
        if (player.isShiftKeyDown()) {
            if (level instanceof ServerLevel && player instanceof ServerPlayer serverPlayer) {
                BallBags.cycle(serverPlayer, bag);
            }
            return InteractionResultHolder.consume(bag);
        }
        if (ledger.isEmpty()) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(Component.translatable("caricraft.ball_bag.empty").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.fail(bag);
        }
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            return BallBags.throwSelected(serverLevel, serverPlayer, hand, bag);
        }
        return InteractionResultHolder.sidedSuccess(bag, true);
    }

    // ------------------------------------------------------------------ textos

    /** En la barra rápida se ve también la bola elegida y cuántas quedan. */
    @Override
    public Component getName(ItemStack stack) {
        Component base = super.getName(stack);
        Optional<BallLedger.Entry<BallKey>> chosen = BallBagData.get(stack).selectedEntry();
        if (chosen.isEmpty()) {
            return base;
        }
        return Component.translatable("item.caricraft.poke_ball_bag.with", base, ballName(chosen.get().key()), number(chosen.get().count()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        BallLedger<BallKey> ledger = BallBagData.get(stack);
        if (ledger.isEmpty()) {
            lines.add(Component.translatable("caricraft.ball_bag.tooltip.empty").withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("caricraft.ball_bag.tooltip.total", number(ledger.total()), ledger.types()).withStyle(ChatFormatting.GRAY));
            List<BallLedger.Entry<BallKey>> entries = ledger.entries();
            for (int i = 0; i < entries.size() && i < TOOLTIP_TYPES; i++) {
                BallLedger.Entry<BallKey> e = entries.get(i);
                boolean chosen = i == ledger.selected();
                MutableComponent line = Component.literal(chosen ? "▶ " : "  ")
                        .append(Component.translatable("caricraft.ball_bag.tooltip.entry", ballName(e.key()), number(e.count())));
                lines.add(line.withStyle(chosen ? ChatFormatting.YELLOW : ChatFormatting.WHITE));
            }
            if (entries.size() > TOOLTIP_TYPES) {
                lines.add(Component.translatable("caricraft.ball_bag.tooltip.more", entries.size() - TOOLTIP_TYPES).withStyle(ChatFormatting.GRAY));
            }
        }
        lines.add(Component.translatable("caricraft.ball_bag.tooltip.store").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.translatable("caricraft.ball_bag.tooltip.take").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.translatable("caricraft.ball_bag.tooltip.hand").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Nombre de ese tipo de bola, o su id si el objeto ya no existe. */
    public static Component ballName(BallKey key) {
        ItemStack one = key.stack(1);
        return one.isEmpty() ? Component.literal(key.id().toString()) : one.getHoverName();
    }

    public static String number(long value) {
        return String.format(Locale.ROOT, "%,d", value).replace(',', '.');
    }
}
