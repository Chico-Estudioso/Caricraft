package com.chicoestudioso.caricraft.server.caritech;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.CaricraftCore;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.mech.MechData;
import com.chicoestudioso.caricraft.core.mech.MechKind;
import com.chicoestudioso.caricraft.core.mech.MechRules;
import com.chicoestudioso.caricraft.core.mech.MechRunes;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.core.shop.AppCatalog;
import com.chicoestudioso.caricraft.item.CaritechItems;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Infusor mecánico (app de la sección Caritech del CariPhone). El dúo lo paga en Carins en la tienda y lo estrena
 * entregando bloques de diamante y esmeralda. Cada jugador puede tener una herramienta mecanizada de cada tipo; la
 * mecanización va en la propia herramienta. El servidor cobra los orbes, tira las opciones y lo guarda todo.
 * Ver docs/CARITECH.md.
 */
public final class MechInfuser {
    private static final int OFFHAND = Inventory.SLOT_OFFHAND;
    private static final Random RANDOM = new Random();

    private MechInfuser() {
    }

    /** Primer hueco de la armadura puesta en el índice combinado del inventario (36 a 39: botas, grebas, peto y casco). */
    private static final int ARMOR_FIRST = Inventory.INVENTORY_SIZE;
    private static final int ARMOR_SLOTS = 4;

    /** Huecos que mira el Infusor: el inventario, la armadura puesta y la mano izquierda. */
    private static int[] slots() {
        int[] slots = new int[Inventory.INVENTORY_SIZE + ARMOR_SLOTS + 1];
        for (int i = 0; i < Inventory.INVENTORY_SIZE + ARMOR_SLOTS; i++) {
            slots[i] = i;
        }
        slots[Inventory.INVENTORY_SIZE + ARMOR_SLOTS] = OFFHAND;
        return slots;
    }

    private static PlayerProfile profile(CaricraftCore core, ServerPlayer player) {
        return core.onPlayerJoin(player.getUUID(), player.getGameProfile().getName());
    }

    // ------------------------------------------------------------------ vista

    public static PhoneSnapshot.MechView view(CaricraftServer mod, ServerPlayer player, Party party) {
        CaricraftCore core = mod.core();
        CaricraftConfig.CaritechConfig cfg = core.config().caritech;
        if (!cfg.enabled || party == null) {
            return PhoneSnapshot.MechView.closed();
        }
        boolean owned = core.shop().hasApp(party, AppCatalog.MECH_INFUSER);
        boolean ready = owned && ready(party, cfg);
        Inventory inventory = player.getInventory();
        PlayerProfile profile = profile(core, player);
        Map<String, Integer> slotLevels = new LinkedHashMap<>();
        List<PhoneSnapshot.MechItem> items = new ArrayList<>();
        if (ready) {
            profile.mechSlots().forEach((kind, id) -> slotLevels.put(kind, -1));
            for (int slot : slots()) {
                ItemStack stack = inventory.getItem(slot);
                if (stack.is(Items.TOTEM_OF_UNDYING) && stack.getCount() == 1) {
                    int level = MechItems.totemLevel(stack);
                    int cost = level == 0 ? cfg.totemOrbs1 : level == 1 ? cfg.totemOrbs2 : 0;
                    items.add(new PhoneSnapshot.MechItem(slot, MechItems.itemId(stack), "totem", level > 0, false, false, level,
                            List.of(), List.of(), 0, cost, 0, ""));
                    continue;
                }
                MechKind kind = MechItems.kind(stack);
                if (kind == null) {
                    continue;
                }
                MechData mech = MechItems.read(stack);
                String slotId = profile.mechSlots().getOrDefault(kind.id(), "");
                boolean mine = mech != null && mech.id.equals(slotId);
                if (mine) {
                    slotLevels.put(kind.id(), mech.level);
                }
                boolean blocked = !MechRules.slotFree(slotId, mech == null ? "" : mech.id);
                int level = mech == null ? 0 : mech.level;
                items.add(new PhoneSnapshot.MechItem(slot, MechItems.itemId(stack), kind.id(), mech != null, mine, blocked, level,
                        mech == null ? List.of() : List.copyOf(mech.picks), mech == null ? List.of() : List.copyOf(mech.pending),
                        mech == null ? 0 : MechRules.rerollCost(mech.rerolls), level >= MechRules.MAX_LEVEL ? 0 : MechRules.cost(level + 1),
                        mech == null ? 0 : MechRules.refund(mech.spent), MechItems.rune(stack)));
            }
        }
        return new PhoneSnapshot.MechView(true, owned, ready, inventory.countItem(Items.DIAMOND_BLOCK),
                inventory.countItem(Items.EMERALD_BLOCK), cfg.mechDiamondBlocks, cfg.mechEmeraldBlocks,
                inventory.countItem(CaritechItems.MECHANICAL_ORB), cfg.orbPrice, cfg.orbPackPrice, cfg.runePrice, MechRules.MAX_LEVEL,
                slotLevels, items);
    }

    private static boolean ready(Party party, CaricraftConfig.CaritechConfig cfg) {
        return party.caritech().mechReady || (cfg.mechDiamondBlocks == 0 && cfg.mechEmeraldBlocks == 0);
    }

    /** Comprobaciones comunes: Caritech activo, app pagada y materiales entregados. Devuelve el fallo o {@code null}. */
    private static ActionResult check(CaricraftCore core, Party party, boolean needReady) {
        CaricraftConfig.CaritechConfig cfg = core.config().caritech;
        if (!cfg.enabled) {
            return ActionResult.fail("mech_disabled");
        }
        if (!core.shop().hasApp(party, AppCatalog.MECH_INFUSER)) {
            return ActionResult.fail("app_locked", AppCatalog.MECH_INFUSER);
        }
        if (needReady && !ready(party, cfg)) {
            return ActionResult.fail("mech_not_ready", cfg.mechDiamondBlocks, cfg.mechEmeraldBlocks);
        }
        return null;
    }

    // ------------------------------------------------------------------ estreno y orbes

    /** Entrega los bloques de diamante y esmeralda (el pago en Carins ya se hizo al comprar la app). */
    public static ActionResult deliver(CaricraftServer mod, ServerPlayer player) {
        CaricraftCore core = mod.core();
        Party party = core.partyOf(player.getUUID());
        ActionResult check = check(core, party, false);
        if (check != null) {
            return check;
        }
        CaricraftConfig.CaritechConfig cfg = core.config().caritech;
        if (ready(party, cfg)) {
            return ActionResult.fail("mech_already_ready");
        }
        Inventory inventory = player.getInventory();
        int diamond = inventory.countItem(Items.DIAMOND_BLOCK);
        int emerald = inventory.countItem(Items.EMERALD_BLOCK);
        if (!player.isCreative() && (diamond < cfg.mechDiamondBlocks || emerald < cfg.mechEmeraldBlocks)) {
            return ActionResult.fail("mech_missing_blocks", cfg.mechDiamondBlocks, diamond, cfg.mechEmeraldBlocks, emerald);
        }
        if (!player.isCreative()) {
            take(player, Items.DIAMOND_BLOCK, cfg.mechDiamondBlocks);
            take(player, Items.EMERALD_BLOCK, cfg.mechEmeraldBlocks);
        }
        party.caritech().mechReady = true;
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.8F);
        return ActionResult.ok("mech_ready");
    }

    public static ActionResult buyOrbs(CaricraftServer mod, ServerPlayer player, String countArg) {
        CaricraftCore core = mod.core();
        Party party = core.partyOf(player.getUUID());
        ActionResult check = check(core, party, true);
        if (check != null) {
            return check;
        }
        CaricraftConfig.CaritechConfig cfg = core.config().caritech;
        int count = "16".equals(countArg) ? 16 : "1".equals(countArg) ? 1 : 0;
        if (count == 0) {
            return ActionResult.fail("invalid_request");
        }
        long price = count == 16 ? cfg.orbPackPrice : cfg.orbPrice;
        EconomyService.Result paid = core.economy().debit(party.wallet(), price, "caritech_orbs", String.valueOf(count));
        if (paid == EconomyService.Result.INSUFFICIENT_FUNDS) {
            return ActionResult.fail("insufficient_funds", price - party.wallet().balance());
        }
        if (paid != EconomyService.Result.OK) {
            return ActionResult.fail("invalid_amount");
        }
        ItemStack orbs = new ItemStack(CaritechItems.MECHANICAL_ORB, count);
        if (!player.getInventory().add(orbs) && !orbs.isEmpty()) {
            player.drop(orbs, false);
        }
        player.containerMenu.broadcastChanges();
        return ActionResult.ok("mech_orbs_bought", count, price);
    }

    // ------------------------------------------------------------------ infusiones

    /** La herramienta del hueco con su tipo, o el motivo del fallo. */
    private record Target(ItemStack stack, MechKind kind, MechData mech, ActionResult error) {
    }

    private static Target target(ServerPlayer player, String slotArg) {
        int slot;
        try {
            slot = Integer.parseInt(slotArg);
        } catch (NumberFormatException e) {
            return new Target(null, null, null, ActionResult.fail("invalid_request"));
        }
        if (!(slot >= 0 && slot < ARMOR_FIRST + ARMOR_SLOTS) && slot != OFFHAND) {
            return new Target(null, null, null, ActionResult.fail("invalid_request"));
        }
        ItemStack stack = player.getInventory().getItem(slot);
        MechKind kind = MechItems.kind(stack);
        if (kind == null) {
            return new Target(null, null, null, ActionResult.fail("mech_not_tool"));
        }
        return new Target(stack, kind, MechItems.read(stack), null);
    }

    public static ActionResult infuse(CaricraftServer mod, ServerPlayer player, String slotArg) {
        CaricraftCore core = mod.core();
        Party party = core.partyOf(player.getUUID());
        ActionResult check = check(core, party, true);
        if (check != null) {
            return check;
        }
        Target target = target(player, slotArg);
        if (target.error() != null) {
            return target.error();
        }
        PlayerProfile profile = profile(core, player);
        String slotId = profile.mechSlots().getOrDefault(target.kind().id(), "");
        MechData mech = target.mech();
        if (!MechRules.slotFree(slotId, mech == null ? "" : mech.id)) {
            return ActionResult.fail("mech_slot_taken", "caricraft.mech.kind." + target.kind().id());
        }
        if (mech == null) {
            mech = new MechData(UUID.randomUUID().toString(), player.getUUID().toString(), target.kind());
        }
        int orbs = player.isCreative() ? Integer.MAX_VALUE : player.getInventory().countItem(CaritechItems.MECHANICAL_ORB);
        MechRules.Outcome outcome = MechRules.infuse(mech, orbs, RANDOM);
        if (!outcome.result().success()) {
            return outcome.result();
        }
        if (!player.isCreative()) {
            take(player, CaritechItems.MECHANICAL_ORB, outcome.orbs());
        }
        MechItems.write(target.stack(), mech);
        profile.mechSlots().put(target.kind().id(), mech.id);
        if (target.kind().armor()) {
            party.incrementStat("mech_armor_infusions", 1); // libro de misiones v9
        }
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.6F, 1.6F);
        player.containerMenu.broadcastChanges();
        return outcome.result();
    }

    public static ActionResult reroll(CaricraftServer mod, ServerPlayer player, String slotArg) {
        CaricraftCore core = mod.core();
        Party party = core.partyOf(player.getUUID());
        ActionResult check = check(core, party, true);
        if (check != null) {
            return check;
        }
        Target target = target(player, slotArg);
        if (target.error() != null) {
            return target.error();
        }
        if (target.mech() == null) {
            return ActionResult.fail("mech_nothing_to_reroll");
        }
        int orbs = player.isCreative() ? Integer.MAX_VALUE : player.getInventory().countItem(CaritechItems.MECHANICAL_ORB);
        MechRules.Outcome outcome = MechRules.reroll(target.mech(), orbs, RANDOM);
        if (!outcome.result().success()) {
            return outcome.result();
        }
        if (!player.isCreative()) {
            take(player, CaritechItems.MECHANICAL_ORB, outcome.orbs());
        }
        MechItems.write(target.stack(), target.mech());
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.UI_LOOM_SELECT_PATTERN, SoundSource.PLAYERS, 0.8F, 1.2F);
        player.containerMenu.broadcastChanges();
        return outcome.result();
    }

    public static ActionResult choose(CaricraftServer mod, ServerPlayer player, String slotArg, String indexArg) {
        CaricraftCore core = mod.core();
        Party party = core.partyOf(player.getUUID());
        ActionResult check = check(core, party, true);
        if (check != null) {
            return check;
        }
        Target target = target(player, slotArg);
        if (target.error() != null) {
            return target.error();
        }
        if (target.mech() == null) {
            return ActionResult.fail("mech_nothing_to_choose");
        }
        int index;
        try {
            index = Integer.parseInt(indexArg);
        } catch (NumberFormatException e) {
            return ActionResult.fail("invalid_request");
        }
        ActionResult result = MechRules.choose(target.mech(), index);
        if (result.success()) {
            MechItems.write(target.stack(), target.mech());
            MechCombat.syncAttributes(player);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.5F, 1.4F);
            player.containerMenu.broadcastChanges();
        }
        return result;
    }

    /** Quita la mecanización: devuelve la mitad de los orbes y libera el hueco de su tipo. */
    public static ActionResult disassemble(CaricraftServer mod, ServerPlayer player, String slotArg) {
        CaricraftCore core = mod.core();
        Party party = core.partyOf(player.getUUID());
        ActionResult check = check(core, party, true);
        if (check != null) {
            return check;
        }
        Target target = target(player, slotArg);
        if (target.error() != null) {
            return target.error();
        }
        MechData mech = target.mech();
        if (mech == null) {
            return ActionResult.fail("mech_not_mechanized");
        }
        int refund = MechRules.refund(mech.spent);
        MechItems.clear(target.stack());
        PlayerProfile profile = profile(core, player);
        if (mech.id.equals(profile.mechSlots().get(target.kind().id()))) {
            profile.mechSlots().remove(target.kind().id());
        }
        if (refund > 0) {
            ItemStack orbs = new ItemStack(CaritechItems.MECHANICAL_ORB, refund);
            while (!orbs.isEmpty()) {
                ItemStack part = orbs.split(orbs.getMaxStackSize());
                if (!player.getInventory().add(part) && !part.isEmpty()) {
                    player.drop(part, false);
                }
            }
        }
        MechCombat.syncAttributes(player);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.8F, 1.0F);
        player.containerMenu.broadcastChanges();
        return ActionResult.ok("mech_disassembled", refund);
    }

    public static ActionResult rune(CaricraftServer mod, ServerPlayer player, String slotArg, String color) {
        CaricraftCore core = mod.core();
        Party party = core.partyOf(player.getUUID());
        ActionResult check = check(core, party, true);
        if (check != null) {
            return check;
        }
        Target target = target(player, slotArg);
        if (target.error() != null) {
            return target.error();
        }
        if (target.mech() == null) {
            return ActionResult.fail("mech_not_mechanized");
        }
        boolean remove = color == null || color.isEmpty();
        if (!remove && !MechRunes.valid(color)) {
            return ActionResult.fail("invalid_request");
        }
        String current = MechItems.rune(target.stack());
        if (remove ? current.isEmpty() : current.equals(color)) {
            return ActionResult.fail("mech_rune_same");
        }
        long price = remove ? 0 : core.config().caritech.runePrice;
        if (price > 0) {
            EconomyService.Result paid = core.economy().debit(party.wallet(), price, "caritech_rune", color);
            if (paid == EconomyService.Result.INSUFFICIENT_FUNDS) {
                return ActionResult.fail("insufficient_funds", price - party.wallet().balance());
            }
            if (paid != EconomyService.Result.OK) {
                return ActionResult.fail("invalid_amount");
            }
        }
        MechItems.setRune(target.stack(), remove ? "" : color);
        player.containerMenu.broadcastChanges();
        return remove ? ActionResult.ok("mech_rune_removed") : ActionResult.ok("mech_rune_set", "caricraft.mech.rune." + color, price);
    }

    /** Libera el hueco de un tipo cuya herramienta ya no está (se perdió, se rompió o se regaló), sin devolver orbes. */
    public static ActionResult release(CaricraftServer mod, ServerPlayer player, String kindArg) {
        CaricraftCore core = mod.core();
        Party party = core.partyOf(player.getUUID());
        ActionResult check = check(core, party, true);
        if (check != null) {
            return check;
        }
        MechKind kind = MechKind.byId(kindArg);
        PlayerProfile profile = profile(core, player);
        if (kind == null || !profile.mechSlots().containsKey(kind.id())) {
            return ActionResult.fail("invalid_request");
        }
        String id = profile.mechSlots().get(kind.id());
        for (int slot : slots()) {
            MechData mech = MechItems.read(player.getInventory().getItem(slot));
            if (mech != null && mech.id.equals(id)) {
                return ActionResult.fail("mech_release_has_it");
            }
        }
        profile.mechSlots().remove(kind.id());
        return ActionResult.ok("mech_released", "caricraft.mech.kind." + kind.id());
    }

    /** Mecaniza un tótem de inmortalidad: nivel I y luego II (el que revive a los aldeanos de la Compañía). */
    public static ActionResult totem(CaricraftServer mod, ServerPlayer player, String slotArg) {
        CaricraftCore core = mod.core();
        Party party = core.partyOf(player.getUUID());
        ActionResult check = check(core, party, true);
        if (check != null) {
            return check;
        }
        int slot;
        try {
            slot = Integer.parseInt(slotArg);
        } catch (NumberFormatException e) {
            return ActionResult.fail("invalid_request");
        }
        if (!(slot >= 0 && slot < Inventory.INVENTORY_SIZE) && slot != OFFHAND) {
            return ActionResult.fail("invalid_request");
        }
        ItemStack stack = player.getInventory().getItem(slot);
        if (!stack.is(Items.TOTEM_OF_UNDYING) || stack.getCount() != 1) {
            return ActionResult.fail("mech_not_tool");
        }
        int level = MechItems.totemLevel(stack);
        if (level >= 2) {
            return ActionResult.fail("mech_max_level", 2);
        }
        CaricraftConfig.CaritechConfig cfg = core.config().caritech;
        int cost = level == 0 ? cfg.totemOrbs1 : cfg.totemOrbs2;
        int orbs = player.getInventory().countItem(CaritechItems.MECHANICAL_ORB);
        if (!player.isCreative() && orbs < cost) {
            return ActionResult.fail("mech_no_orbs", cost, orbs);
        }
        if (!player.isCreative()) {
            take(player, CaritechItems.MECHANICAL_ORB, cost);
        }
        MechItems.setTotemLevel(stack, level + 1);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.4F, 1.6F);
        player.containerMenu.broadcastChanges();
        return ActionResult.ok("mech_totem", level + 1, cost);
    }

    // ------------------------------------------------------------------ inventario

    private static void take(ServerPlayer player, Item item, int count) {
        Inventory inventory = player.getInventory();
        int left = count;
        for (int slot : slots()) {
            if (left <= 0) {
                break;
            }
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item)) {
                int taken = Math.min(left, stack.getCount());
                stack.shrink(taken);
                left -= taken;
            }
        }
        inventory.setChanged();
    }
}
