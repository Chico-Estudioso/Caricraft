package com.chicoestudioso.caricraft.item;

import com.chicoestudioso.caricraft.core.ballbag.BallLedger;
import com.chicoestudioso.caricraft.item.BallBagData.BallKey;
import com.chicoestudioso.caricraft.server.ballbag.BallBags;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

/**
 * Mochila de Poké Balls: un cofre portátil que guarda todas las Poké Balls que quieras, sin límite, y solo Poké Balls. Clic
 * derecho (en la mano o sobre ella en el inventario) abre su ventana de cofre, con un hueco por tipo de bola; ahí Mayús + clic
 * saca montones de 64 y Mayús + clic en el inventario las guarda. También se guardan soltándolas encima de la mochila y
 * solas al recogerlas del suelo.
 */
public class BallBagItem extends Item {
    /** Tipos que se enseñan en la descripción antes de resumir el resto. */
    private static final int TOOLTIP_TYPES = 8;

    public BallBagItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack bag = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            BallBags.open(serverPlayer, hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : serverPlayer.getInventory().selected);
        }
        return InteractionResultHolder.sidedSuccess(bag, level.isClientSide());
    }

    /**
     * Clic sobre la mochila en el inventario: con Poké Balls en el ratón, se guardan; con el ratón vacío y clic derecho (en
     * la ventana del inventario), se abre la mochila.
     */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack bag, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (bag.getCount() != 1) {
            return false;
        }
        boolean inInventory = slot.container == player.getInventory();
        if (other.isEmpty()) {
            if (action != ClickAction.SECONDARY || !inInventory || player.containerMenu != player.inventoryMenu) {
                return false;
            }
            if (player instanceof ServerPlayer serverPlayer) {
                BallBags.openLater(serverPlayer, slot.getContainerSlot());
            }
            return true;
        }
        if (!BallBagData.accepts(other) || !(inInventory || slot.allowModification(player))) {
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
        if (bag.isEmpty() || !BallBagData.accepts(balls)) {
            return 0;
        }
        BallLedger.Change<BallKey> change = BallBagData.get(bag).insert(BallKey.of(balls), balls.getCount(), BallBagData.SAME);
        if (change.moved() > 0) {
            BallBagData.set(bag, change.ledger());
        }
        return change.moved();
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
                lines.add(Component.translatable("caricraft.ball_bag.tooltip.entry", ballName(e.key()), number(e.count())).withStyle(ChatFormatting.WHITE));
            }
            if (entries.size() > TOOLTIP_TYPES) {
                lines.add(Component.translatable("caricraft.ball_bag.tooltip.more", entries.size() - TOOLTIP_TYPES).withStyle(ChatFormatting.GRAY));
            }
        }
        lines.add(Component.translatable("caricraft.ball_bag.tooltip.open").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.translatable("caricraft.ball_bag.tooltip.store").withStyle(ChatFormatting.DARK_GRAY));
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
