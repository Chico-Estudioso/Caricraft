package com.chicoestudioso.caricraft.server.company;

import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.company.BuildingType;
import com.chicoestudioso.caricraft.core.company.CommerceService;
import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.company.CompanyState;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.core.company.Town;
import com.chicoestudioso.caricraft.core.company.TownMarket;
import com.chicoestudioso.caricraft.core.company.TownService;
import com.chicoestudioso.caricraft.core.company.Village;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.item.CaritechItems;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import com.chicoestudioso.caricraft.server.PhoneActionHandler;
import com.chicoestudioso.caricraft.integration.cobblemon.CobblemonCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Servidor del comercio de la aldea: puestos de los vecinos, comprador de mercancías (día sí, día no) y mercado negro tras
 * un asedio ganado. Las reglas están en {@link CommerceService}.
 */
public final class VillageCommerce {
    private static final Random RANDOM = new Random();
    /** El mercado negro abre un día de juego entero. */
    private static final long BLACK_TICKS = 24000L;
    /** Libros de nivel superior al normal del mercado negro. */
    private static final List<String> BOOKS = List.of("minecraft:sharpness=6", "minecraft:efficiency=6", "minecraft:protection=5",
            "minecraft:unbreaking=4", "minecraft:fortune=4", "minecraft:looting=4", "minecraft:power=6", "minecraft:feather_falling=5");
    /** Pokémon peculiares: especie y su forma regional. */
    private static final List<String[]> PECULIAR = List.of(new String[]{"vulpix", "alolan"}, new String[]{"sandshrew", "alolan"},
            new String[]{"meowth", "galarian"}, new String[]{"ponyta", "galarian"}, new String[]{"growlithe", "hisuian"},
            new String[]{"zorua", "hisuian"}, new String[]{"wooper", "paldean"}, new String[]{"slowpoke", "galarian"},
            new String[]{"diglett", "alolan"}, new String[]{"geodude", "alolan"}, new String[]{"voltorb", "hisuian"},
            new String[]{"sneasel", "hisuian"}, new String[]{"corsola", "galarian"}, new String[]{"grimer", "alolan"},
            new String[]{"qwilfish", "hisuian"}, new String[]{"zigzagoon", "galarian"});

    private VillageCommerce() {
    }

    private static boolean hasBuilding(CompanyState state, BuildingType type) {
        return state.town().defense.buildings.stream().anyMatch(b -> b.ok() && b.type().equals(type.id()));
    }

    private static boolean hasMerchant(CompanyState state) {
        return state.companions().stream().anyMatch(c -> !c.child() && c.profession() == Profession.MERCHANT);
    }

    /** La aldea tiene su mercado declarado y un comerciante: el mercader extranjero deja de cobrar de más. */
    static boolean villageMerchant(CompanyState state) {
        return hasBuilding(state, BuildingType.MARKET) && hasMerchant(state);
    }

    private static double bonus(CompanyState state) {
        return CommerceService.buyerBonus(hasBuilding(state, BuildingType.MARKET), hasMerchant(state));
    }

    // ------------------------------------------------------------------ vista

    static PhoneSnapshot.CommerceView view(CaricraftServer mod, ServerPlayer player, Party party) {
        CommerceService commerce = mod.core().commerce();
        CompanyState state = party.company();
        Town town = state.town();
        long now = mod.core().clock().now();
        long day = mod.core().day();
        int level = TownService.level(state, now);
        boolean banker = TownService.hasBanker(state, now);
        List<PhoneSnapshot.StallView> stalls = new ArrayList<>();
        for (Companion c : state.companions()) {
            List<CommerceService.Good> goods = commerce.goods(c, day);
            if (goods.isEmpty()) {
                continue;
            }
            int discount = CommerceService.discount(level, c.hearts());
            List<PhoneSnapshot.GoodView> views = new ArrayList<>();
            for (int i = 0; i < goods.size(); i++) {
                CommerceService.Good g = goods.get(i);
                views.add(new PhoneSnapshot.GoodView(g.item(), g.count(), CommerceService.price(g, discount), g.price(),
                        CommerceService.left(town, c.id(), i, day)));
            }
            stalls.add(new PhoneSnapshot.StallView(c.id().toString(), c.name(), c.female(), c.profession().id(), discount, views));
        }
        double bonus = bonus(state);
        List<String> prices = new ArrayList<>();
        mod.core().config().company.merchantPrices.forEach((item, per64) -> prices.add(item + "="
                + Math.round(commerce.buyerPrice(item, 64, bonus) * 100) / 100.0));
        // Y los minerales de otros mods (el teléfono solo enseña los que llevas encima).
        commerce.moddedVillagePrices().forEach((item, per64) -> prices.add(item + "="
                + Math.round(commerce.buyerPrice(item, 64, bonus) * 100) / 100.0));
        long gameTime = mod.server().overworld().getGameTime();
        boolean open = CommerceService.blackOpen(town, gameTime);
        List<PhoneSnapshot.BlackOfferView> black = new ArrayList<>();
        if (open) {
            for (TownMarket.BlackOffer o : town.market.black()) {
                black.add(new PhoneSnapshot.BlackOfferView(o.kind(), o.item(), o.count(), CommerceService.blackPrice(o, town.market.blackFlawless()),
                        o.price(), o.extra(), o.sold()));
            }
        }
        return new PhoneSnapshot.CommerceView(mod.core().town().wagesEnabled(), commerce.withdrawRoom(town, level, banker, day),
                commerce.withdrawLimit(level, banker), stalls, town.inaugurated() && CommerceService.buyerHere(town, day),
                commerce.buyerRoom(town, level, day), bonus, prices, open, open ? town.market.blackUntil() - gameTime : 0,
                town.market.blackFlawless(), black,
                TownService.bankOpen(state, now) ? (int) Math.round(mod.core().config().company.bankerIncomeBonus * 100) : 0);
    }

    // ------------------------------------------------------------------ puestos

    public static ActionResult buyGood(CaricraftServer mod, ServerPlayer player, String companionId, String index) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        Companion c;
        int slot;
        try {
            c = party.company().get(UUID.fromString(companionId));
            slot = Integer.parseInt(index);
        } catch (IllegalArgumentException e) {
            return ActionResult.fail("invalid_request");
        }
        if (c == null) {
            return ActionResult.fail("company_unknown");
        }
        if (!party.company().town().inaugurated()) {
            return ActionResult.fail("town_not_inaugurated");
        }
        CommerceService.Good[] bought = new CommerceService.Good[1];
        ActionResult result = mod.core().commerce().buyGood(party, c, slot, TownService.level(party.company(), mod.core().clock().now()),
                mod.core().day(), bought);
        if (result.success()) {
            PhoneActionHandler.giveItemTo(player, bought[0].item(), bought[0].count());
            mod.markDirty();
        }
        return result;
    }

    // ------------------------------------------------------------------ comprador de mercancías

    /** Vende al comprador lo que quiere de ese objeto (o todo lo que compra, con «*») del inventario o del cofre de la aldea. */
    public static ActionResult sell(CaricraftServer mod, ServerPlayer player, String item, String source) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        CompanyState state = party.company();
        Town town = state.town();
        long now = mod.core().clock().now();
        long day = mod.core().day();
        CommerceService commerce = mod.core().commerce();
        if (!town.inaugurated()) {
            return ActionResult.fail("town_not_inaugurated");
        }
        if (!CommerceService.buyerHere(town, day)) {
            return ActionResult.fail("buyer_not_today");
        }
        if (!"*".equals(item) && !commerce.buys(item)) {
            return ActionResult.fail("buyer_not_buying");
        }
        int level = TownService.level(state, now);
        long room = Math.min(commerce.buyerRoom(town, level, day), Math.max(0, mod.core().town().treasuryCap(state, now) - town.treasury()));
        if (room <= 0) {
            return ActionResult.fail("buyer_full");
        }
        Container container;
        if ("chest".equals(source)) {
            container = villageChest(mod, state.village());
            if (container == null) {
                return ActionResult.fail("buyer_no_chest");
            }
        } else {
            container = player.getInventory();
        }
        double bonus = bonus(state);
        double value = 0;
        int units = 0;
        int limit = "chest".equals(source) ? container.getContainerSize() : player.getInventory().items.size();
        for (int i = 0; i < limit && value < room; i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty() || stack.isEnchanted() || stack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) {
                continue;
            }
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if (!"*".equals(item) && !id.equals(item) || !commerce.buys(id)) {
                continue;
            }
            double each = commerce.buyerPrice(id, 1, bonus);
            if (each <= 0) {
                continue;
            }
            int take = (int) Math.min(stack.getCount(), Math.floor((room - value) / each));
            if (take <= 0) {
                break;
            }
            stack.shrink(take);
            container.setItem(i, stack.isEmpty() ? ItemStack.EMPTY : stack);
            value += each * take;
            units += take;
        }
        if (units == 0) {
            return ActionResult.fail("buyer_nothing");
        }
        container.setChanged();
        player.containerMenu.broadcastChanges();
        long paid = commerce.sellToBuyer(party, (long) Math.floor(value), level, day, mod.core().town().treasuryCap(state, now));
        mod.markDirty();
        return ActionResult.ok("buyer_sold", units, paid);
    }

    private static Container villageChest(CaricraftServer mod, Village village) {
        if (village == null || !village.hasChest()) {
            return null;
        }
        ServerLevel level = CompanyManager.levelOf(mod.server(), village.dimension());
        BlockPos pos = new BlockPos(village.chestX(), village.chestY(), village.chestZ());
        if (level == null || !level.isLoaded(pos)) {
            return null;
        }
        return level.getBlockEntity(pos) instanceof Container container ? container : null;
    }

    // ------------------------------------------------------------------ mercado negro

    /** Tras ganar un asedio: abre el mercado negro un día de juego, con 6 rarezas. */
    public static void openBlackMarket(CaricraftServer mod, Party party, boolean flawless) {
        List<TownMarket.BlackOffer> offers = new ArrayList<>();
        offers.add(new TownMarket.BlackOffer("totem", "minecraft:totem_of_undying", 1, 400, "", false));
        offers.add(new TownMarket.BlackOffer("book", "minecraft:enchanted_book", 1, 600, BOOKS.get(RANDOM.nextInt(BOOKS.size())), false));
        offers.add(new TownMarket.BlackOffer("scrap", "minecraft:netherite_scrap", 2, 500, "", false));
        if (mod.core().config().caritech.enabled) {
            offers.add(new TownMarket.BlackOffer("orbs", BuiltInRegistries.ITEM.getKey(CaritechItems.MECHANICAL_ORB).toString(), 12, 150, "", false));
            var souls = com.chicoestudioso.caricraft.core.caritech.SoulType.values();
            var soul = souls[RANDOM.nextInt(souls.length)];
            offers.add(new TownMarket.BlackOffer("souls", BuiltInRegistries.ITEM.getKey(CaritechItems.SOULS.get(soul)).toString(), 6, 120,
                    soul.id(), false));
        } else {
            offers.add(new TownMarket.BlackOffer("scrap", "minecraft:ancient_debris", 1, 350, "", false));
            offers.add(new TownMarket.BlackOffer("totem", "minecraft:enchanted_golden_apple", 1, 300, "", false));
        }
        if (CobblemonCompat.backend() != null) {
            String[] mon = PECULIAR.get(RANDOM.nextInt(PECULIAR.size()));
            offers.add(new TownMarket.BlackOffer("pokemon", mon[0], 1, 1200, mon[1], false));
        } else {
            offers.add(new TownMarket.BlackOffer("book", "minecraft:enchanted_book", 1, 600, BOOKS.get(RANDOM.nextInt(BOOKS.size())), false));
        }
        long until = mod.server().overworld().getGameTime() + BLACK_TICKS;
        CommerceService.openBlack(party.company().town(), offers, flawless, until);
        CompanyManager.notifyParty(mod, party, flawless ? "caricraft.notify.black_open_flawless" : "caricraft.notify.black_open", List.of());
        mod.markDirty();
    }

    public static ActionResult buyBlack(CaricraftServer mod, ServerPlayer player, String index) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        int slot;
        try {
            slot = Integer.parseInt(index);
        } catch (NumberFormatException e) {
            return ActionResult.fail("invalid_request");
        }
        TownMarket.BlackOffer[] bought = new TownMarket.BlackOffer[1];
        ActionResult result = mod.core().commerce().buyBlack(party, slot, mod.server().overworld().getGameTime(), bought);
        if (!result.success()) {
            return result;
        }
        TownMarket.BlackOffer offer = bought[0];
        switch (offer.kind()) {
            case "book" -> {
                String[] parts = offer.extra().split("=");
                var holder = player.server.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                        .getHolder(net.minecraft.resources.ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.parse(parts[0])));
                ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
                int lvl = Integer.parseInt(parts[1]);
                holder.ifPresent(h -> EnchantmentHelper.updateEnchantments(book, mutable -> mutable.set(h, lvl)));
                if (!player.getInventory().add(book) && !book.isEmpty()) {
                    player.drop(book, false);
                }
            }
            case "pokemon" -> {
                String given = CobblemonCompat.backend() == null ? ""
                        : CobblemonCompat.backend().givePeculiar(player, offer.item(), offer.extra(), 20, RANDOM);
                if (given.isEmpty()) {
                    // Si Cobblemon no la pudo crear, se devuelve el dinero.
                    long refund = CommerceService.blackPrice(offer, party.company().town().market.blackFlawless());
                    mod.core().economy().credit(party.wallet(), refund, "black_market_refund", offer.item(), null);
                    return ActionResult.fail("black_pokemon_failed");
                }
                String[] parts = given.split(" ");
                mod.markDirty();
                return ActionResult.ok("black_bought_pokemon", parts[0], parts.length > 1 ? "caricraft.commerce.form." + parts[1]
                        : "caricraft.commerce.form.none");
            }
            default -> PhoneActionHandler.giveItemTo(player, offer.item(), offer.count());
        }
        mod.markDirty();
        return result;
    }
}
