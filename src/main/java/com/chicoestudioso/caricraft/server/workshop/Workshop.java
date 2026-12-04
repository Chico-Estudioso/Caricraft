package com.chicoestudioso.caricraft.server.workshop;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.enchanting.EnchantingRules;
import com.chicoestudioso.caricraft.core.enchanting.InfuserGate;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Taller del CariPhone: el Infusor de encantamientos (junto a una mesa de encantamientos) y el Desencantador (junto a
 * un afilador). El jugador elige en el móvil; el servidor comprueba la distancia, las estanterías, la experiencia y el
 * lapislázuli, y aplica el cambio. Ver docs/WORKSHOP.md.
 */
public final class Workshop {
    /** Huecos del inventario que se miran: los 36 normales y la mano secundaria. */
    private static final int OFFHAND = Inventory.SLOT_OFFHAND;

    private Workshop() {
    }

    // ------------------------------------------------------------------ estaciones cercanas

    /** La mesa o el afilador más cercano a {@code range} bloques o menos, o {@code null}. */
    static BlockPos nearest(ServerPlayer player, Block block, int range) {
        Level level = player.level();
        BlockPos origin = player.blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -range; dx <= range; dx++) {
            for (int dy = -range; dy <= range; dy++) {
                for (int dz = -range; dz <= range; dz++) {
                    pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!level.isLoaded(pos) || !level.getBlockState(pos).is(block)) {
                        continue;
                    }
                    double distance = player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                    if (distance <= (range + 0.5) * (range + 0.5) && distance < bestDistance) {
                        bestDistance = distance;
                        best = pos.immutable();
                    }
                }
            }
        }
        return best;
    }

    /** Estanterías que cuentan para la mesa, con las mismas reglas que Minecraft. */
    static int shelves(Level level, BlockPos table) {
        int count = 0;
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            if (EnchantingTableBlock.isValidBookShelf(level, table, offset)) {
                count++;
            }
        }
        return count;
    }

    // ------------------------------------------------------------------ vista para el móvil

    /**
     * Requisito del Infusor que el dúo aún no cumple (categoría y nivel del Desafío Dúo), o {@code null} si está abierto.
     */
    public static PhoneSnapshot.InfuserLock infuserLock(com.chicoestudioso.caricraft.core.CaricraftCore core,
                                                        com.chicoestudioso.caricraft.core.party.Party party) {
        CaricraftConfig config = core.config();
        com.chicoestudioso.caricraft.core.challenge.ChallengeTier needed = InfuserGate.tierOf(config.workshop.infuserTier);
        if (party == null) {
            return new PhoneSnapshot.InfuserLock(needed.key(), config.workshop.infuserLevel, "", 0);
        }
        com.chicoestudioso.caricraft.core.challenge.ChallengeTier tier = party.challenge().tier();
        int level = core.challenge().level(party);
        if (InfuserGate.open(config.challenge.enabled, config.challenge.tiers, tier, level, needed, config.workshop.infuserLevel)) {
            return null;
        }
        return new PhoneSnapshot.InfuserLock(config.challenge.tiers ? needed.key() : "", config.workshop.infuserLevel, tier.key(), level);
    }

    public static PhoneSnapshot.WorkshopView view(ServerPlayer player, CaricraftConfig config, PhoneSnapshot.InfuserLock lock) {
        CaricraftConfig.WorkshopConfig cfg = config.workshop;
        if (!cfg.enabled) {
            return PhoneSnapshot.WorkshopView.closed();
        }
        BlockPos table = nearest(player, Blocks.ENCHANTING_TABLE, cfg.range);
        BlockPos grindstone = cfg.disenchant ? nearest(player, Blocks.GRINDSTONE, cfg.range) : null;
        // Más de 15 no sube nada: se muestran como máximo 15.
        int shelves = table == null ? 0 : Math.min(EnchantingRules.MAX_SHELVES, shelves(player.level(), table));
        List<PhoneSnapshot.WorkshopItem> items = new ArrayList<>();
        if (table != null || grindstone != null) {
            Registry<Enchantment> registry = player.server.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
            List<Holder<Enchantment>> tableEnchantments = new ArrayList<>();
            registry.getTagOrEmpty(EnchantmentTags.IN_ENCHANTING_TABLE).forEach(tableEnchantments::add);
            List<Holder<Enchantment>> specialEnchantments = specialEnchantments(registry, cfg);
            Inventory inventory = player.getInventory();
            for (int slot : slots()) {
                ItemStack stack = inventory.getItem(slot);
                if (stack.isEmpty() || isPhone(stack)) {
                    continue;
                }
                ItemEnchantments current = EnchantmentHelper.getEnchantmentsForCrafting(stack);
                List<PhoneSnapshot.WorkshopOption> options = new ArrayList<>();
                if (table != null) {
                    // Primero los especiales (Reparación), que son los que más se buscan.
                    for (Holder<Enchantment> holder : specialEnchantments) {
                        Enchantment enchantment = holder.value();
                        if (!canInfuse(stack, holder, current)) {
                            continue;
                        }
                        options.add(new PhoneSnapshot.WorkshopOption(holder.getRegisteredName(), enchantment.getMaxLevel(),
                                EnchantingRules.specialMaxLevelFor(enchantment.getMaxLevel(), shelves, cfg.specialShelves),
                                enchantment.getAnvilCost(), current.getLevel(holder), true));
                    }
                    for (Holder<Enchantment> holder : tableEnchantments) {
                        Enchantment enchantment = holder.value();
                        if (!canInfuse(stack, holder, current)) {
                            continue;
                        }
                        options.add(new PhoneSnapshot.WorkshopOption(holder.getRegisteredName(), enchantment.getMaxLevel(),
                                EnchantingRules.maxLevelFor(enchantment.getMaxLevel(), shelves), enchantment.getAnvilCost(),
                                current.getLevel(holder), false));
                    }
                }
                List<String> enchantments = new ArrayList<>();
                List<String> curses = new ArrayList<>();
                for (Object2IntMap.Entry<Holder<Enchantment>> entry : current.entrySet()) {
                    String id = entry.getKey().getRegisteredName();
                    enchantments.add(id + "=" + entry.getIntValue() + "=" + entry.getKey().value().getAnvilCost());
                    if (entry.getKey().is(EnchantmentTags.CURSE)) {
                        curses.add(id);
                    }
                }
                if (options.isEmpty() && enchantments.isEmpty()) {
                    continue;
                }
                items.add(new PhoneSnapshot.WorkshopItem(slot, BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),
                        stack.getCount(), enchantments, curses, options));
            }
        }
        return new PhoneSnapshot.WorkshopView(true, cfg.range, table != null, shelves, grindstone != null, player.experienceLevel,
                player.getInventory().countItem(Items.LAPIS_LAZULI), player.getInventory().countItem(Items.BOOK), cfg.costMultiplier,
                cfg.lapis, player.isCreative(), items, lock, Math.max(1, cfg.specialCostMultiplier), specialShelves(cfg));
    }

    /**
     * Encantamientos especiales de la configuración que existen y la mesa no da (los de la mesa ya salen como siempre). Nunca
     * maldiciones.
     */
    static List<Holder<Enchantment>> specialEnchantments(Registry<Enchantment> registry, CaricraftConfig.WorkshopConfig cfg) {
        List<Holder<Enchantment>> out = new ArrayList<>();
        if (cfg.specialEnchantments == null) {
            return out;
        }
        for (String id : cfg.specialEnchantments) {
            ResourceLocation location = id == null ? null : ResourceLocation.tryParse(id.trim());
            if (location == null) {
                continue;
            }
            registry.getHolder(location).ifPresent(holder -> {
                if (isSpecial(holder) && !out.contains(holder)) {
                    out.add(holder);
                }
            });
        }
        return out;
    }

    private static boolean isSpecial(Holder<Enchantment> holder) {
        return !holder.is(EnchantmentTags.IN_ENCHANTING_TABLE) && !holder.is(EnchantmentTags.CURSE);
    }

    private static int specialShelves(CaricraftConfig.WorkshopConfig cfg) {
        return Math.max(0, Math.min(EnchantingRules.MAX_SHELVES, cfg.specialShelves));
    }

    private static int[] slots() {
        int[] slots = new int[Inventory.INVENTORY_SIZE + 1];
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            slots[i] = i;
        }
        slots[Inventory.INVENTORY_SIZE] = OFFHAND;
        return slots;
    }

    private static boolean isPhone(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals("caricraft:cariphone");
    }

    /** Se puede poner ese encantamiento a este objeto (libro sin encantar, o el objeto lo admite y no choca con lo que tiene). */
    static boolean canInfuse(ItemStack stack, Holder<Enchantment> holder, ItemEnchantments current) {
        Enchantment enchantment = holder.value();
        boolean book = stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK);
        if (!book && !enchantment.isSupportedItem(stack)) {
            return false;
        }
        if (current.getLevel(holder) >= enchantment.getMaxLevel()) {
            return false;
        }
        for (Holder<Enchantment> other : current.keySet()) {
            if (!other.equals(holder) && !Enchantment.areCompatible(holder, other)) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ infusor

    /** Pone {@code enchantmentId} a nivel {@code level} al objeto del hueco {@code slot}. */
    public static ActionResult infuse(ServerPlayer player, CaricraftConfig config, PhoneSnapshot.InfuserLock lock, String slotArg,
                                      String enchantArg) {
        CaricraftConfig.WorkshopConfig cfg = config.workshop;
        if (!cfg.enabled) {
            return ActionResult.fail("workshop_closed");
        }
        if (lock != null && !player.isCreative()) {
            return lock.tier().isEmpty() ? ActionResult.fail("workshop_infuser_locked_level", lock.level(), lock.levelNow())
                    : ActionResult.fail("workshop_infuser_locked", lock.tier(), lock.level(), lock.tierNow(), lock.levelNow());
        }
        BlockPos table = nearest(player, Blocks.ENCHANTING_TABLE, cfg.range);
        if (table == null) {
            return ActionResult.fail("workshop_no_table", cfg.range);
        }
        Integer slot = parseSlot(slotArg);
        String[] parts = enchantArg == null ? new String[0] : enchantArg.split("\\|");
        if (slot == null || parts.length != 2) {
            return ActionResult.fail("invalid_amount");
        }
        int level;
        try {
            level = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return ActionResult.fail("invalid_amount");
        }
        Optional<Holder.Reference<Enchantment>> found = enchantment(player, parts[0]);
        ItemStack stack = player.getInventory().getItem(slot);
        if (found.isEmpty() || stack.isEmpty() || isPhone(stack)) {
            return ActionResult.fail("workshop_stale");
        }
        Holder<Enchantment> holder = found.get();
        boolean special = !holder.is(EnchantmentTags.IN_ENCHANTING_TABLE);
        if (special && !specialEnchantments(player.server.registryAccess().registryOrThrow(Registries.ENCHANTMENT), cfg).contains(holder)) {
            return ActionResult.fail("workshop_stale");
        }
        Enchantment enchantment = holder.value();
        ItemEnchantments current = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        if (!canInfuse(stack, holder, current) || level <= current.getLevel(holder) || level > enchantment.getMaxLevel()) {
            return ActionResult.fail("workshop_cannot");
        }
        int shelves = shelves(player.level(), table);
        if (special && level > EnchantingRules.specialMaxLevelFor(enchantment.getMaxLevel(), shelves, specialShelves(cfg))) {
            return ActionResult.fail("workshop_need_shelves_special", specialShelves(cfg));
        }
        if (!special && level > EnchantingRules.maxLevelFor(enchantment.getMaxLevel(), shelves)) {
            return ActionResult.fail("workshop_need_shelves", EnchantingRules.MAX_SHELVES);
        }
        int existing = (int) current.keySet().stream().filter(other -> !other.equals(holder)).count();
        int cost = special
                ? EnchantingRules.specialCost(level, enchantment.getAnvilCost(), existing, cfg.costMultiplier, cfg.specialCostMultiplier)
                : EnchantingRules.infuseCost(level, enchantment.getAnvilCost(), existing, cfg.costMultiplier);
        int lapis = !cfg.lapis ? 0 : special ? EnchantingRules.specialLapis(level, cfg.specialCostMultiplier) : EnchantingRules.lapisCost(level);
        boolean creative = player.isCreative();
        if (!creative && player.experienceLevel < cost) {
            return ActionResult.fail("workshop_need_xp", cost);
        }
        if (!creative && lapis > 0 && player.getInventory().countItem(Items.LAPIS_LAZULI) < lapis) {
            return ActionResult.fail("workshop_need_lapis", lapis);
        }
        if (!creative) {
            if (lapis > 0) {
                player.getInventory().clearOrCountMatchingItems(s -> s.is(Items.LAPIS_LAZULI), lapis, player.inventoryMenu.getCraftSlots());
            }
            player.giveExperienceLevels(-cost);
        }
        if (stack.is(Items.BOOK)) {
            // Un libro normal se convierte en un libro encantado (de uno en uno).
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            EnchantmentHelper.updateEnchantments(book, mutable -> mutable.set(holder, level));
            stack.shrink(1);
            if (!player.getInventory().add(book)) {
                player.drop(book, false);
            }
        } else {
            EnchantmentHelper.updateEnchantments(stack, mutable -> mutable.set(holder, level));
        }
        player.level().playSound(null, table, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        player.containerMenu.broadcastChanges();
        return ActionResult.ok("workshop_infused", nameKey(holder), "enchantment.level." + level, cost);
    }

    // ------------------------------------------------------------------ desencantador

    /** Pasa {@code enchantmentId} del objeto del hueco {@code slot} a un libro nuevo (gasta un libro y experiencia). */
    public static ActionResult disenchant(ServerPlayer player, CaricraftConfig config, String slotArg, String enchantmentId) {
        CaricraftConfig.WorkshopConfig cfg = config.workshop;
        if (!cfg.enabled || !cfg.disenchant) {
            return ActionResult.fail("workshop_closed");
        }
        BlockPos grindstone = nearest(player, Blocks.GRINDSTONE, cfg.range);
        if (grindstone == null) {
            return ActionResult.fail("workshop_no_grindstone", cfg.range);
        }
        Integer slot = parseSlot(slotArg);
        Optional<Holder.Reference<Enchantment>> found = enchantment(player, enchantmentId);
        if (slot == null || found.isEmpty()) {
            return ActionResult.fail("workshop_stale");
        }
        Holder<Enchantment> holder = found.get();
        ItemStack stack = player.getInventory().getItem(slot);
        ItemEnchantments current = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        int level = current.getLevel(holder);
        if (stack.isEmpty() || level <= 0) {
            return ActionResult.fail("workshop_stale");
        }
        if (holder.is(EnchantmentTags.CURSE)) {
            return ActionResult.fail("workshop_curse");
        }
        if (stack.is(Items.ENCHANTED_BOOK) && current.size() <= 1) {
            return ActionResult.fail("workshop_single_book");
        }
        int cost = EnchantingRules.disenchantCost(level, holder.value().getAnvilCost(), cfg.costMultiplier);
        boolean creative = player.isCreative();
        if (!creative && player.experienceLevel < cost) {
            return ActionResult.fail("workshop_need_xp", cost);
        }
        if (!creative && player.getInventory().countItem(Items.BOOK) < 1) {
            return ActionResult.fail("workshop_need_book");
        }
        if (!creative) {
            player.getInventory().clearOrCountMatchingItems(s -> s.is(Items.BOOK), 1, player.inventoryMenu.getCraftSlots());
            player.giveExperienceLevels(-cost);
        }
        // El libro que se coge puede haber sido el del hueco: se vuelve a leer.
        ItemStack target = player.getInventory().getItem(slot);
        EnchantmentHelper.updateEnchantments(target, mutable -> mutable.removeIf(h -> h.equals(holder)));
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        EnchantmentHelper.updateEnchantments(book, mutable -> mutable.set(holder, level));
        if (!player.getInventory().add(book)) {
            player.drop(book, false);
        }
        player.level().playSound(null, grindstone, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        player.containerMenu.broadcastChanges();
        return ActionResult.ok("workshop_disenchanted", nameKey(holder), "enchantment.level." + level, cost);
    }

    /** Clave de traducción del nombre («enchantment.minecraft.sharpness») para el aviso del móvil. */
    private static String nameKey(Holder<Enchantment> holder) {
        return "enchantment." + holder.getRegisteredName().replace(':', '.');
    }

    private static Optional<Holder.Reference<Enchantment>> enchantment(ServerPlayer player, String id) {
        ResourceLocation location = id == null ? null : ResourceLocation.tryParse(id);
        if (location == null) {
            return Optional.empty();
        }
        return player.server.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(location);
    }

    private static Integer parseSlot(String arg) {
        try {
            int slot = Integer.parseInt(arg);
            return slot >= 0 && slot < Inventory.INVENTORY_SIZE || slot == OFFHAND ? slot : null;
        } catch (NumberFormatException | NullPointerException e) {
            return null;
        }
    }
}
