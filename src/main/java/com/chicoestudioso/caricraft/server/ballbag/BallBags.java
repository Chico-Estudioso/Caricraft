package com.chicoestudioso.caricraft.server.ballbag;

import com.chicoestudioso.caricraft.core.ballbag.BallLedger;
import com.chicoestudioso.caricraft.item.BallBagData;
import com.chicoestudioso.caricraft.item.BallBagData.BallKey;
import com.chicoestudioso.caricraft.item.BallBagItem;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;
import java.util.function.Predicate;

/**
 * Lo que hace el servidor con la mochila de Poké Balls fuera de los clics del inventario: lanzar una bola del tipo elegido,
 * cambiar de tipo, guardar las Poké Balls que se recogen del suelo y rellenar la mano cuando se acaban las que llevas en ella.
 * Nunca crea bolas: solo las mueve entre la mochila y el mundo.
 */
public final class BallBags {
    private BallBags() {
    }

    /**
     * Lanza una bola del tipo elegido como si estuviera en la mano: la pone un momento en la mano, la usa (así la lanza el
     * propio mod de las bolas, con todas sus reglas) y descuenta de la mochila la que se haya gastado. En creativo no se gasta.
     */
    public static InteractionResultHolder<ItemStack> throwSelected(ServerLevel level, ServerPlayer player, InteractionHand hand, ItemStack bag) {
        BallLedger<BallKey> ledger = BallBagData.get(bag);
        Optional<BallLedger.Entry<BallKey>> chosen = ledger.selectedEntry();
        if (chosen.isEmpty()) {
            return InteractionResultHolder.fail(bag);
        }
        BallKey key = chosen.get().key();
        ItemStack ball = key.stack(1);
        if (ball.isEmpty() || !BallBagData.accepts(ball)) {
            player.displayClientMessage(Component.translatable("caricraft.ball_bag.unknown", key.id().toString()).withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(bag);
        }
        InteractionResult result;
        ItemStack after;
        player.setItemInHand(hand, ball);
        try {
            result = ball.use(level, player, hand).getResult();
        } finally {
            after = player.getItemInHand(hand);
            player.setItemInHand(hand, bag);
        }
        int used;
        if (after.isEmpty()) {
            used = 1;
        } else if (ItemStack.isSameItemSameComponents(after, ball)) {
            used = Math.max(0, 1 - after.getCount());
        } else {
            // El objeto se ha convertido en otra cosa al usarlo: la bola se ha gastado y lo otro se le da al jugador.
            used = 1;
            give(player, after);
        }
        if (used > 0) {
            BallLedger<BallKey> now = BallBagData.get(bag);
            BallLedger<BallKey> next = now.take(now.indexOf(key, BallBagData.SAME), used).ledger();
            BallBagData.set(bag, next);
            long left = next.count(key, BallBagData.SAME);
            Optional<BallLedger.Entry<BallKey>> nowChosen = next.selectedEntry();
            if (left > 0) {
                player.displayClientMessage(Component.translatable("caricraft.ball_bag.thrown", BallBagItem.ballName(key), BallBagItem.number(left))
                        .withStyle(ChatFormatting.GRAY), true);
            } else if (nowChosen.isPresent()) {
                player.displayClientMessage(Component.translatable("caricraft.ball_bag.ran_out_next", BallBagItem.ballName(key),
                        BallBagItem.ballName(nowChosen.get().key()), BallBagItem.number(nowChosen.get().count())).withStyle(ChatFormatting.GOLD), true);
            } else {
                player.displayClientMessage(Component.translatable("caricraft.ball_bag.ran_out", BallBagItem.ballName(key)).withStyle(ChatFormatting.GOLD), true);
            }
        }
        if (!result.consumesAction()) {
            return result == InteractionResult.FAIL ? InteractionResultHolder.fail(bag) : InteractionResultHolder.pass(bag);
        }
        return InteractionResultHolder.success(bag);
    }

    /** Mayús + clic derecho: pasa a la bola siguiente y dice cuál es. */
    public static void cycle(ServerPlayer player, ItemStack bag) {
        BallLedger<BallKey> ledger = BallBagData.get(bag);
        if (ledger.isEmpty()) {
            player.displayClientMessage(Component.translatable("caricraft.ball_bag.empty").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        BallLedger<BallKey> next = ledger.cycle(1);
        BallBagData.set(bag, next);
        BallLedger.Entry<BallKey> chosen = next.selectedEntry().orElseThrow();
        player.displayClientMessage(Component.translatable("caricraft.ball_bag.selected", BallBagItem.ballName(chosen.key()),
                BallBagItem.number(chosen.count()), next.selected() + 1, next.types()).withStyle(ChatFormatting.YELLOW), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.PLAYERS, 0.5F, 1.4F);
    }

    /**
     * Al recoger un montón del suelo: si es de Poké Balls y el jugador lleva una mochila, entra en ella. Devuelve si se ha
     * guardado entero (el montón se queda vacío, como al meterlo en el inventario).
     */
    public static boolean absorbPickup(Player player, ItemStack stack) {
        if (player.level().isClientSide() || stack.isEmpty() || !BallBagData.accepts(stack) || !autoPickup()) {
            return false;
        }
        ItemStack bag = findBag(player.getInventory(), b -> true);
        if (bag.isEmpty()) {
            return false;
        }
        long moved = BallBagItem.store(bag, stack);
        if (moved <= 0) {
            return false;
        }
        stack.shrink((int) moved);
        player.getInventory().setChanged();
        return stack.isEmpty();
    }

    /**
     * Relleno de la mano: se han acabado las Poké Balls que llevabas en la mano y no hay más en el inventario, así que se saca
     * un montón igual de la mochila. Devuelve el montón (o vacío si ninguna mochila tiene de ese tipo).
     */
    public static ItemStack takeForHand(Player player, ItemStack spent) {
        if (!BallBagData.accepts(spent)) {
            return ItemStack.EMPTY;
        }
        BallKey key = BallKey.of(spent);
        ItemStack bag = findBag(player.getInventory(), b -> BallBagData.get(b).count(key, BallBagData.SAME) > 0);
        if (bag.isEmpty()) {
            return ItemStack.EMPTY;
        }
        BallLedger<BallKey> ledger = BallBagData.get(bag);
        int index = ledger.indexOf(key, BallBagData.SAME);
        ItemStack one = key.stack(1);
        if (one.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int count = BallLedger.stackToTake(ledger.entries().get(index).count(), one.getMaxStackSize());
        BallBagData.set(bag, ledger.take(index, count).ledger());
        return one.copyWithCount(count);
    }

    /** La primera mochila del inventario (mochila, barra rápida y mano secundaria) que cumple la condición, o vacío. */
    public static ItemStack findBag(Inventory inventory, Predicate<ItemStack> condition) {
        for (ItemStack stack : inventory.items) {
            if (stack.getItem() instanceof BallBagItem && condition.test(stack)) {
                return stack;
            }
        }
        for (ItemStack stack : inventory.offhand) {
            if (stack.getItem() instanceof BallBagItem && condition.test(stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean autoPickup() {
        CaricraftServer mod = CaricraftServer.get();
        return mod == null || mod.core().config().ballBag.autoPickup;
    }

    private static void give(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
