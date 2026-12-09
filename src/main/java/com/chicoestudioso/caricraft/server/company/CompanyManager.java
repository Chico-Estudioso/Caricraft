package com.chicoestudioso.caricraft.server.company;

import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.company.Baby;
import com.chicoestudioso.caricraft.core.company.ChatLog;
import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.company.CompanyService;
import com.chicoestudioso.caricraft.core.company.CompanyState;
import com.chicoestudioso.caricraft.core.company.Interaction;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.core.company.TownService;
import com.chicoestudioso.caricraft.core.company.Village;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.entity.CompanionEntity;
import com.chicoestudioso.caricraft.entity.ModEntities;
import com.chicoestudioso.caricraft.item.BabyItem;
import com.chicoestudioso.caricraft.item.ModItems;
import com.chicoestudioso.caricraft.item.WeddingRingItem;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Une las entidades de los compañeros con su ficha del dúo y con las reglas: contratar, oficios, interacciones en
 * persona, bodas, bebés, la aldea (alcalde, sueldos, impuestos, comerciante y banco) y CariChat. Prepara la vista de
 * las apps Compañía, Aldea y CariChat.
 */
public final class CompanyManager {
    private static final Random RANDOM = new Random();
    /** Conversación abierta en CariChat por jugador. */
    private static final Map<UUID, String> OPEN_THREAD = new HashMap<>();
    /** Respuestas de CariChat que llegan un poco después («escribiendo…»). */
    private static final List<PendingMessage> PENDING = new ArrayList<>();
    /** Último día en que cada dúo recibió los buenos días. */
    private static final Map<UUID, Long> MORNING = new HashMap<>();

    private record PendingMessage(UUID party, String thread, String from, String fromName, String key, List<String> args, long due,
                                  boolean alert) {
    }

    private CompanyManager() {
    }

    public static void register() {
        com.chicoestudioso.caricraft.block.CommunalChestBlock.setServerOpener(CommunalChests::open);
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof CompanionEntity companion) {
                sync(companion);
            } else if (entity instanceof ItemEntity item && isBaby(item.getItem())) {
                item.setUnlimitedLifetime(); // un bebé en el suelo no desaparece
                item.setInvulnerable(true);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            deliverPending(server);
            if (server.getTickCount() % 200 == 0) {
                respawnRecovered(server);
                daily(server);
                CaricraftServer mod = CaricraftServer.get();
                if (mod != null && mod.core().company().enabled()) {
                    Recruitment.tick(mod, server);
                }
            }
            CaricraftServer mod = CaricraftServer.get();
            if (mod != null && mod.core().company().enabled()) {
                VillageWork.tick(server, mod);
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> morning(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> OPEN_THREAD.remove(handler.getPlayer().getUUID()));
        BabyItem.setPlacer(new BabyItem.Placer() {
            @Override
            public boolean place(ServerPlayer player, ItemStack stack, BlockPos pos) {
                return placeBaby(player, stack, pos);
            }

            @Override
            public void rock(ServerPlayer player, ItemStack stack) {
                rockBaby(player, stack);
            }
        });
    }

    private record Owner(Party party, Companion companion) {
    }

    private static Owner find(UUID id) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return null;
        }
        for (Party party : mod.core().state().parties().values()) {
            Companion companion = party.company().get(id);
            if (companion != null) {
                return new Owner(party, companion);
            }
        }
        return null;
    }

    /** La entidad lee su ficha. Si ya no tiene (lo despidieron), desaparece. */
    static void sync(CompanionEntity entity) {
        Owner owner = find(entity.getUUID());
        if (owner == null) {
            entity.discard();
            return;
        }
        apply(entity, owner.party(), owner.companion());
    }

    private static void apply(CompanionEntity entity, Party party, Companion c) {
        Village v = party.company().village();
        BlockPos center = v == null ? null : new BlockPos(v.x(), v.y(), v.z());
        BlockPos chest = v != null && v.hasChest() ? new BlockPos(v.chestX(), v.chestY(), v.chestZ()) : null;
        entity.apply(c.name(), c.skinSeed(), c.female(), c.child() ? Profession.NONE : c.profession(), center, v == null ? 0 : v.radius(),
                v == null ? "" : v.dimension(), chest, c.following(), c.child(), c.parentSeed());
        // Puesto de trabajo: la construcción de su oficio más cercana a la aldea (sin ella no trabaja).
        com.chicoestudioso.caricraft.core.company.BuildingType place = c.child() ? null
                : com.chicoestudioso.caricraft.core.company.BuildingType.workplaceOf(c.profession());
        var work = place == null || v == null ? null : VillageDefense.nearest(party, place, v.dimension(), v.x(), v.z());
        // Si la construcción pasa de su máximo, trabaja solo en lo más cercano al centro (lo que cuenta).
        entity.setWorkplace(work == null ? null : new BlockPos(work.x(), work.y(), work.z()), work == null ? 0 : work.workRadius(),
                work == null ? 0 : work.radius());
        // Casa: su cama asignada.
        String[] home = c.home().split("\\|");
        BlockPos bed = null;
        if (home.length == 4 && home[0].equals(entity.level().dimension().location().toString())) {
            try {
                bed = new BlockPos(Integer.parseInt(home[1]), Integer.parseInt(home[2]), Integer.parseInt(home[3]));
            } catch (NumberFormatException ignored) {
                bed = null;
            }
        }
        entity.setHome(bed);
    }

    /** Cada 5 s: la ficha apunta dónde está y la entidad recoge cambios (oficio, a quién sigue…). */
    public static void onTick(CompanionEntity entity) {
        Owner owner = find(entity.getUUID());
        if (owner == null) {
            entity.discard();
            return;
        }
        BlockPos pos = entity.blockPosition();
        owner.companion().seenAt(entity.level().dimension().location().toString(), pos.getX(), pos.getY(), pos.getZ());
        apply(entity, owner.party(), owner.companion());
        // Ritmo de trabajo (5 s más observado), para seguir produciendo cuando no esté cargado.
        CaricraftServer self = CaricraftServer.get();
        if (self != null) {
            owner.companion().work().observe(owner.companion().profession().id(), entity.canProduce(), 5_000, self.core().clock().now());
        }
        // Doble trabajo: con equipo, en las noches de desafío defiende la aldea.
        CaricraftServer mod = CaricraftServer.get();
        if (mod != null) {
            MinecraftServer server = mod.server();
            boolean challenge = mod.core().challenge().isChallengeNight(owner.party(),
                    com.chicoestudioso.caricraft.server.challenge.ChallengeManager.day(server),
                    com.chicoestudioso.caricraft.server.challenge.ChallengeManager.night(server));
            entity.setDefending(challenge && !owner.companion().child() && entity.equipped());
        }
    }

    /** Ánimo del compañero de esa entidad (para el molino), o 0. */
    public static int mood(CompanionEntity entity) {
        Owner owner = find(entity.getUUID());
        CaricraftServer mod = CaricraftServer.get();
        return owner == null || mod == null ? 0 : owner.companion().mood(mod.core().clock().now());
    }

    /**
     * Lo que produce un trabajador (cosecha, troncos, pescado…): su parte va al cofre comunitario de la aldea y el resto se
     * lo queda para llevarlo al cofre de la aldea.
     *
     * @param record si cuenta para su ritmo de trabajo fuera de carga (lo que recoge del suelo el recolector, no)
     */
    public static List<ItemStack> onProduce(CompanionEntity entity, List<ItemStack> stacks, boolean record) {
        Owner owner = find(entity.getUUID());
        CaricraftServer mod = CaricraftServer.get();
        if (owner == null || mod == null || stacks.isEmpty()) {
            return stacks;
        }
        return VillageWork.produce(mod, owner.party(), owner.companion(), stacks, record);
    }

    /** Trabajo hecho (cosecha, tronco, pescado, piedra, monstruo…), para el sueldo del día. */
    public static void onWork(CompanionEntity entity, int units) {
        Owner owner = find(entity.getUUID());
        CaricraftServer mod = CaricraftServer.get();
        if (owner == null || mod == null) {
            return;
        }
        owner.companion().work().worked(units);
        TownService.recordWork(owner.companion(), mod.core().day(), units);
        mod.markDirty();
    }

    /** Cae herido: suelta lo que llevaba, pierde corazones y vuelve a la aldea pasado un rato. */
    public static void onDeath(ServerLevel level, CompanionEntity entity) {
        for (ItemStack stack : entity.inventory().removeAllItems()) {
            entity.spawnAtLocation(stack);
        }
        Owner owner = find(entity.getUUID());
        CaricraftServer mod = CaricraftServer.get();
        if (owner == null || mod == null) {
            return;
        }
        if (mod.core().config().company.tombstones) {
            VillageDefense.onDeath(mod, level, entity, owner.party(), owner.companion());
            BlockPos at = entity.blockPosition();
            notifyParty(mod, owner.party(), "caricraft.notify.company_fallen", List.of(owner.companion().name(),
                    at.getX() + ", " + at.getY() + ", " + at.getZ()));
            return;
        }
        mod.core().company().injure(owner.companion(), mod.core().clock().now());
        notifyParty(mod, owner.party(), "caricraft.notify.company_injured", List.of(owner.companion().name(),
                String.valueOf(mod.core().config().company.recoverMinutes)));
        npcSays(mod, owner.party(), owner.companion(), owner.companion().id().toString(), "caricraft.chat.event.injured",
                List.of(String.valueOf(mod.core().config().company.recoverMinutes)), 40, false);
        mod.markDirty();
    }

    private static void respawnRecovered(MinecraftServer server) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            return;
        }
        long now = mod.core().clock().now();
        for (Party party : mod.core().state().parties().values()) {
            Village village = party.company().village();
            if (village == null) {
                continue;
            }
            for (Companion c : party.company().companions()) {
                if (c.recoversAt() <= 0 || c.recoversAt() > now) {
                    continue;
                }
                ServerLevel level = level(server, village.dimension());
                BlockPos center = new BlockPos(village.x(), village.y(), village.z());
                if (level == null || !level.isLoaded(center)) {
                    continue; // vuelve cuando alguien esté cerca de la aldea
                }
                mod.core().company().recovered(c);
                spawn(level, party, c, center.getX() + 0.5, center.getY() + 1, center.getZ() + 0.5);
                notifyParty(mod, party, "caricraft.notify.company_back", List.of(c.name()));
                npcSays(mod, party, c, c.id().toString(), "caricraft.chat.event.back", List.of(), 20, false);
                mod.markDirty();
            }
        }
    }

    /**
     * Cada 10 s: cierra el día de la aldea (sueldos e impuestos), hace mayores a los niños que toca, cuenta las camas y, de
     * vez en cuando, los compañeros charlan en el grupo de la aldea.
     */
    private static void daily(MinecraftServer server) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null || !mod.core().company().enabled()) {
            return;
        }
        long now = mod.core().clock().now();
        long day = mod.core().day();
        for (Party party : mod.core().state().parties().values()) {
            CompanyState state = party.company();
            if (state.village() == null && state.companions().isEmpty()) {
                continue;
            }
            if (state.town().payday() != Long.MIN_VALUE && state.town().payday() < day) {
                VillageWork.closeDay(mod, party, state.town().payday()); // lo de fuera de carga, antes de pagar
            }
            TownService.Payday payday = mod.core().town().payday(party, day, now);
            if (payday.closed()) {
                VillageDefense.recheck(mod, party);
                mod.markDirty();
                if (state.town().inaugurated() && (payday.wages() > 0 || payday.sales() > 0)) {
                    Companion speaker = speaker(state, now);
                    if (speaker != null) {
                        npcSays(mod, party, speaker, ChatLog.VILLAGE, "caricraft.chat.event.payday",
                                List.of(String.valueOf(payday.taxes()), String.valueOf(payday.wages()), String.valueOf(payday.sales())), 20, false);
                    }
                    notifyParty(mod, party, "caricraft.notify.town_payday", List.of(String.valueOf(payday.taxes()), String.valueOf(payday.sales())));
                }
            }
            for (Companion grown : mod.core().family().growUp(party, now)) {
                CompanionEntity entity = loaded(server, grown.id());
                if (entity != null) {
                    apply(entity, party, grown);
                }
                notifyParty(mod, party, "caricraft.notify.company_grown", List.of(grown.name()));
                npcSays(mod, party, grown, ChatLog.VILLAGE, "caricraft.chat.event.grown", List.of(), 20, false);
                mod.markDirty();
            }
            if (server.getTickCount() % 1200 == 0) {
                countBeds(server, state);
            }
            if (anyoneOnline(mod, party) && RANDOM.nextInt(30) == 0) {
                List<String[]> lines = mod.core().chat().banter(party, RANDOM);
                long delay = 0;
                for (String[] line : lines) {
                    Companion c = state.get(UUID.fromString(line[0]));
                    if (c != null) {
                        npcSays(mod, party, c, ChatLog.VILLAGE, line[1], List.of(line[2]), delay, false);
                    }
                    delay += 60 + RANDOM.nextInt(80);
                }
            }
        }
    }

    /** Vuelve a contar las camas al momento (al declarar una construcción, para que el nivel de la aldea se vea ya). */
    static void recountBeds(MinecraftServer server, CompanyState state) {
        countBeds(server, state);
    }

    /** Camas dentro de la aldea (las casas), si su centro está cargado. */
    private static void countBeds(MinecraftServer server, CompanyState state) {
        Village v = state.village();
        ServerLevel level = v == null ? null : level(server, v.dimension());
        BlockPos center = v == null ? null : new BlockPos(v.x(), v.y(), v.z());
        if (level == null || !level.isLoaded(center)) {
            return;
        }
        long beds = level.getPoiManager().getCountInRange(holder -> holder.is(PoiTypes.HOME), center, v.radius(), PoiManager.Occupancy.ANY);
        state.town().setBeds((int) beds);
    }

    /** Quien habla por la aldea en el grupo: el banquero, si hay, o el que más confía en el dúo. */
    private static Companion speaker(CompanyState state, long now) {
        Companion best = null;
        for (Companion c : state.companions()) {
            if (c.child() || c.injured(now)) {
                continue;
            }
            if (c.profession() == Profession.BANKER) {
                return c;
            }
            if (best == null || c.hearts() > best.hearts()) {
                best = c;
            }
        }
        return best;
    }

    private static boolean anyoneOnline(CaricraftServer mod, Party party) {
        for (UUID member : party.members()) {
            if (mod.server().getPlayerList().getPlayer(member) != null) {
                return true;
            }
        }
        return false;
    }

    private static ServerLevel level(MinecraftServer server, String dimension) {
        ResourceLocation id = ResourceLocation.tryParse(dimension);
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    /** Para la defensa de la aldea: hace aparecer a un compañero (al revivirlo). */
    static CompanionEntity spawnAt(ServerLevel level, Party party, Companion c, double x, double y, double z) {
        return spawn(level, party, c, x, y, z);
    }

    static ServerLevel levelOf(MinecraftServer server, String dimension) {
        return level(server, dimension);
    }

    static CompanionEntity spawn(ServerLevel level, Party party, Companion c, double x, double y, double z) {
        CompanionEntity entity = ModEntities.COMPANION.create(level);
        if (entity == null) {
            return null;
        }
        entity.setUUID(c.id());
        entity.markToolGiven();
        entity.moveTo(x, y, z, RANDOM.nextFloat() * 360F, 0);
        apply(entity, party, c);
        level.addFreshEntity(entity);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 1, z, 12, 0.4, 0.6, 0.4, 0.02);
        return entity;
    }

    private static CompanionEntity loaded(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (entity instanceof CompanionEntity companion) {
                return companion;
            }
        }
        return null;
    }

    private static void refresh(MinecraftServer server, Party party) {
        for (Companion c : party.company().companions()) {
            CompanionEntity entity = loaded(server, c.id());
            if (entity != null) {
                apply(entity, party, c);
            }
        }
    }

    // ------------------------------------------------------------------ acciones del móvil

    public static ActionResult foundVillage(CaricraftServer mod, ServerPlayer player, String name) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        String clean = name == null || name.isBlank() ? player.getGameProfile().getName() : name;
        BlockPos pos = player.blockPosition();
        ActionResult result = mod.core().company().foundVillage(party, clean, player.level().dimension().location().toString(),
                pos.getX(), pos.getY(), pos.getZ(), mod.core().clock().now());
        refresh(mod.server(), party);
        countBeds(mod.server(), party.company());
        return result;
    }

    public static ActionResult hire(CaricraftServer mod, ServerPlayer player) {
        if (mod.core().recruit().enabled()) {
            return ActionResult.fail("company_hire_board");
        }
        return hireNow(mod, player);
    }

    /** Contrata ya, pagando (sin reclutamiento, o desde el comando de administración). */
    public static ActionResult hireNow(CaricraftServer mod, ServerPlayer player) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        ActionResult[] result = new ActionResult[1];
        Companion c = mod.core().company().hire(party, RANDOM, result);
        if (c != null) {
            double angle = RANDOM.nextDouble() * Math.PI * 2;
            spawn(player.serverLevel(), party, c, player.getX() + Math.cos(angle) * 1.5, player.getY(), player.getZ() + Math.sin(angle) * 1.5);
            npcSays(mod, party, c, ChatLog.VILLAGE, "caricraft.chat.event.hired." + RANDOM.nextInt(2), List.of(), 40, false);
        }
        return result[0];
    }

    public static ActionResult dismiss(CaricraftServer mod, ServerPlayer player, String id) {
        Party party = mod.core().partyOf(player.getUUID());
        UUID uuid = parse(id);
        if (party == null || uuid == null) {
            return ActionResult.fail("company_unknown");
        }
        ActionResult result = mod.core().company().dismiss(party, uuid);
        CompanionEntity entity = loaded(mod.server(), uuid);
        if (result.success() && entity != null) {
            for (ItemStack stack : entity.inventory().removeAllItems()) {
                entity.spawnAtLocation(stack);
            }
            ((ServerLevel) entity.level()).sendParticles(ParticleTypes.POOF, entity.getX(), entity.getY() + 1, entity.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
            entity.discard();
        }
        return result;
    }

    public static ActionResult job(CaricraftServer mod, ServerPlayer player, String id, String profession) {
        Party party = mod.core().partyOf(player.getUUID());
        UUID uuid = parse(id);
        if (party == null || uuid == null) {
            return ActionResult.fail("company_unknown");
        }
        Profession wanted = Profession.of(profession);
        if (wanted.cobblemon() && !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("cobblemon")) {
            return ActionResult.fail("company_job_cobblemon");
        }
        com.chicoestudioso.caricraft.core.company.BuildingType place = com.chicoestudioso.caricraft.core.company.BuildingType.workplaceOf(wanted);
        Village v = party.company().village();
        if (place != null && v != null && VillageDefense.nearest(party, place, v.dimension(), v.x(), v.z()) == null) {
            return ActionResult.fail("company_no_workplace", "caricraft.building." + place.id());
        }
        ActionResult result = mod.core().company().setProfession(party, uuid, wanted);
        refresh(mod.server(), party);
        return result;
    }

    /** Asigna (o quita, con {@code bedKey} vacío) la cama de una casa declarada a un compañero. */
    public static ActionResult home(CaricraftServer mod, ServerPlayer player, String id, String bedKey) {
        Party party = mod.core().partyOf(player.getUUID());
        UUID uuid = parse(id);
        Companion c = party == null || uuid == null ? null : party.company().get(uuid);
        if (c == null) {
            return ActionResult.fail("company_unknown");
        }
        if (bedKey == null || bedKey.isEmpty()) {
            c.setHome("");
            refresh(mod.server(), party);
            return ActionResult.ok("company_home_removed", c.name());
        }
        if (beds(mod, party).stream().noneMatch(b -> b.key().equals(bedKey))) {
            return ActionResult.fail("company_bed_unknown");
        }
        for (Companion other : party.company().companions()) {
            if (other != c && bedKey.equals(other.home())) {
                return ActionResult.fail("company_bed_taken", other.name());
            }
        }
        c.setHome(bedKey);
        refresh(mod.server(), party);
        return ActionResult.ok("company_home_set", c.name());
    }

    /** Una cama de una casa declarada. */
    public record Bed(String key, String dimension, int x, int y, int z) {
    }

    /** Camas (cabeceras) de las casas declaradas que están en buen estado y cargadas. */
    public static List<Bed> beds(CaricraftServer mod, Party party) {
        List<Bed> beds = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (var b : party.company().town().defense.buildings) {
            if (!b.ok() || !com.chicoestudioso.caricraft.core.company.BuildingType.HOUSE.id().equals(b.type())) {
                continue;
            }
            ServerLevel level = level(mod.server(), b.dimension());
            if (level == null) {
                continue;
            }
            int r = b.radius();
            for (BlockPos pos : BlockPos.betweenClosed(b.x() - r, b.y() - r / 2, b.z() - r, b.x() + r, b.y() + r / 2, b.z() + r)) {
                if (!level.isLoaded(pos)) {
                    continue;
                }
                net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof net.minecraft.world.level.block.BedBlock
                        && state.getValue(net.minecraft.world.level.block.BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD) {
                    String key = b.dimension() + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ();
                    if (seen.add(key)) {
                        beds.add(new Bed(key, b.dimension(), pos.getX(), pos.getY(), pos.getZ()));
                    }
                }
            }
        }
        return beds;
    }

    /** Convoca a un compañero: aparece junto al jugador (si su zona está cargada). */
    public static ActionResult summon(CaricraftServer mod, ServerPlayer player, String id) {
        Party party = mod.core().partyOf(player.getUUID());
        UUID uuid = parse(id);
        Companion c = party == null || uuid == null ? null : party.company().get(uuid);
        if (c == null) {
            return ActionResult.fail("company_unknown");
        }
        if (c.injured(mod.core().clock().now())) {
            return ActionResult.fail("company_summon_injured", c.name());
        }
        CompanionEntity entity = loaded(mod.server(), uuid);
        if (entity == null) {
            return ActionResult.fail("company_summon_far", c.name());
        }
        ServerLevel level = player.serverLevel();
        net.minecraft.world.phys.Vec3 at = player.position().add(player.getLookAngle().multiply(1.5, 0, 1.5));
        ((ServerLevel) entity.level()).sendParticles(ParticleTypes.PORTAL, entity.getX(), entity.getY() + 1, entity.getZ(), 30, 0.3, 0.6, 0.3, 0.2);
        entity.stayAt(null);
        entity.teleportTo(level, at.x, player.getY(), at.z, java.util.Set.of(), player.getYRot() + 180, 0);
        level.sendParticles(ParticleTypes.PORTAL, at.x, player.getY() + 1, at.z, 30, 0.3, 0.6, 0.3, 0.2);
        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.6F, 1.2F);
        return ActionResult.ok("company_summoned", c.name());
    }

    /** Su herramienta se ha roto: aviso al dúo. */
    public static void onToolBroken(CompanionEntity entity) {
        Owner owner = find(entity.getUUID());
        CaricraftServer mod = CaricraftServer.get();
        if (owner != null && mod != null) {
            notifyParty(mod, owner.party(), "caricraft.notify.company_tool_broken", List.of(owner.companion().name()));
        }
    }

    /** Vuelve a leer la ficha en todas las entidades cargadas del dúo (puestos, casas…). */
    static void refreshAll(MinecraftServer server, Party party) {
        refresh(server, party);
    }

    public static ActionResult follow(CaricraftServer mod, ServerPlayer player, String id) {
        Party party = mod.core().partyOf(player.getUUID());
        UUID uuid = parse(id);
        if (party == null || uuid == null) {
            return ActionResult.fail("company_unknown");
        }
        Companion c = party.company().get(uuid);
        if (c != null && c.child() && !c.parents().contains(player.getUUID())) {
            return ActionResult.fail("company_child_follow", c.name());
        }
        ActionResult result = mod.core().company().toggleFollow(party, uuid, player.getUUID());
        refresh(mod.server(), party);
        return result;
    }

    public static ActionResult talk(CaricraftServer mod, ServerPlayer player, String id) {
        Party party = mod.core().partyOf(player.getUUID());
        UUID uuid = parse(id);
        if (party == null || uuid == null) {
            return ActionResult.fail("company_unknown");
        }
        ActionResult result = mod.core().company().talk(party, uuid, player.getUUID(), mod.core().day(), RANDOM);
        CompanionEntity entity = loaded(mod.server(), uuid);
        if (result.success() && entity != null) {
            entity.getLookControl().setLookAt(player);
            entity.level().playSound(null, entity.blockPosition(), SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, 0.6F, 1.2F);
            if (result.key().endsWith("company_talk_hearts")) {
                ((ServerLevel) entity.level()).sendParticles(ParticleTypes.HEART, entity.getX(), entity.getY() + 2.1, entity.getZ(), 3, 0.3, 0.2, 0.3, 0.02);
            }
        }
        return result;
    }

    /** Compañero cargado y cerca del jugador (para lo que se hace en persona), o {@code null}. */
    private static CompanionEntity near(CaricraftServer mod, ServerPlayer player, UUID id) {
        CompanionEntity entity = loaded(mod.server(), id);
        int range = mod.core().config().company.interactRange;
        if (entity == null || entity.level() != player.level() || entity.distanceToSqr(player) > range * range) {
            return null;
        }
        return entity;
    }

    /** Interacción en persona (pantalla de interacción). */
    public static ActionResult interact(CaricraftServer mod, ServerPlayer player, String id, String interactionId) {
        Party party = mod.core().partyOf(player.getUUID());
        UUID uuid = parse(id);
        if (party == null || uuid == null || party.company().get(uuid) == null) {
            return ActionResult.fail("company_unknown");
        }
        CompanionEntity entity = near(mod, player, uuid);
        if (entity == null) {
            return ActionResult.fail("company_too_far", mod.core().config().company.interactRange);
        }
        PlayerProfile profile = mod.core().state().profiles().get(player.getUUID());
        UUID spouseCompanion = profile != null && profile.spouseNpc() ? profile.spouse() : null;
        ActionResult result = mod.core().company().interact(party, uuid, player.getUUID(), Interaction.of(interactionId), spouseCompanion,
                mod.core().clock().now(), mod.core().day(), RANDOM);
        if (result.success()) {
            boolean good = result.key().endsWith("company_interact_good");
            ServerLevel level = (ServerLevel) entity.level();
            entity.getLookControl().setLookAt(player);
            entity.getNavigation().stop();
            level.sendParticles(good ? ParticleTypes.HEART : ParticleTypes.ANGRY_VILLAGER, entity.getX(), entity.getY() + entity.getBbHeight() + 0.2,
                    entity.getZ(), good ? 4 : 2, 0.3, 0.2, 0.3, 0.02);
            level.playSound(null, entity.blockPosition(), good ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.7F,
                    entity.isBaby() ? 1.6F : 1.15F);
            mod.markDirty();
        }
        return result;
    }

    // ------------------------------------------------------------------ bodas y familia

    private static int ringSlot(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModItems.WEDDING_RING) && !WeddingRingItem.engraved(stack)) {
                return i;
            }
        }
        return -1;
    }

    /** Lleva un anillo de boda sin grabar. */
    public static boolean hasRing(ServerPlayer player) {
        return ringSlot(player) >= 0;
    }

    private static String today(CaricraftServer mod) {
        return DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(com.chicoestudioso.caricraft.core.GameCalendar.of(mod.core().config().timeZone).zone())
                .format(Instant.ofEpochMilli(mod.core().clock().now()));
    }

    /** Pedir matrimonio a un compañero (en persona, con el anillo). */
    public static ActionResult propose(CaricraftServer mod, ServerPlayer player, String id) {
        Party party = mod.core().partyOf(player.getUUID());
        UUID uuid = parse(id);
        PlayerProfile profile = mod.core().state().profiles().get(player.getUUID());
        if (party == null || uuid == null || profile == null || party.company().get(uuid) == null) {
            return ActionResult.fail("company_unknown");
        }
        CompanionEntity entity = near(mod, player, uuid);
        if (entity == null) {
            return ActionResult.fail("company_too_far", mod.core().config().company.interactRange);
        }
        int slot = ringSlot(player);
        if (slot < 0) {
            return ActionResult.fail("company_need_ring");
        }
        ActionResult result = mod.core().family().proposeNpc(party, uuid, profile, mod.core().clock().now());
        if (result.success()) {
            Companion c = party.company().get(uuid);
            WeddingRingItem.engrave(player.getInventory().getItem(slot), c.name(), today(mod));
            celebrate((ServerLevel) entity.level(), entity.getX(), entity.getY(), entity.getZ());
            npcSays(mod, party, c, ChatLog.VILLAGE, "caricraft.chat.event.married", List.of(player.getGameProfile().getName()), 40, false);
            Companion other = otherAdult(party.company(), c, mod.core().clock().now());
            if (other != null) {
                npcSays(mod, party, other, ChatLog.VILLAGE, "caricraft.chat.event.cheer", List.of(c.name(), player.getGameProfile().getName()), 120, false);
            }
            mod.core().chronicle().add(party, "wedding", player.getUUID(), player.getGameProfile().getName(), c.name());
            refresh(mod.server(), party);
            mod.markDirty();
        } else if ("caricraft.result.company_marry_low".equals(result.key())) {
            entity.level().playSound(null, entity.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.7F, 1.0F);
        }
        return result;
    }

    private static Companion otherAdult(CompanyState state, Companion not, long now) {
        List<Companion> adults = state.companions().stream().filter(c -> c != not && !c.child() && !c.injured(now)).toList();
        return adults.isEmpty() ? null : adults.get(RANDOM.nextInt(adults.size()));
    }

    /** Fuegos artificiales y corazones en una boda. */
    private static void celebrate(ServerLevel level, double x, double y, double z) {
        level.sendParticles(ParticleTypes.HEART, x, y + 2, z, 20, 0.8, 0.6, 0.8, 0.05);
        level.sendParticles(ParticleTypes.FIREWORK, x, y + 3, z, 80, 1.5, 1.5, 1.5, 0.15);
        level.playSound(null, BlockPos.containing(x, y, z), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 1.0F, 1.0F);
        level.playSound(null, BlockPos.containing(x, y, z), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    /** Bebé: con la pareja compañera (en persona, arg = su id) o se le pide a la pareja jugador (arg vacío). */
    public static ActionResult baby(CaricraftServer mod, ServerPlayer player, String id) {
        PlayerProfile profile = mod.core().state().profiles().get(player.getUUID());
        Party party = mod.core().partyOf(player.getUUID());
        if (profile == null || party == null) {
            return ActionResult.fail("no_profile");
        }
        long now = mod.core().clock().now();
        if (id == null || id.isBlank()) {
            ActionResult result = mod.core().family().requestBaby(profile, now);
            if (result.success()) {
                ServerPlayer spouse = mod.server().getPlayerList().getPlayer(profile.spouse());
                if (spouse == null) {
                    mod.core().family().requests().removeIf(r -> r.from().equals(player.getUUID()));
                    return ActionResult.fail("marry_offline", profile.spouseName());
                }
                askPlayer(spouse, "caricraft.marry.ask_baby", player.getGameProfile().getName());
            }
            return result;
        }
        UUID uuid = parse(id);
        if (uuid == null || party.company().get(uuid) == null) {
            return ActionResult.fail("company_unknown");
        }
        CompanionEntity entity = near(mod, player, uuid);
        if (entity == null) {
            return ActionResult.fail("company_too_far", mod.core().config().company.interactRange);
        }
        Baby[] baby = new Baby[1];
        ActionResult result = mod.core().family().babyWithNpc(party, uuid, profile, now, RANDOM, baby);
        if (result.success()) {
            giveBaby(mod, player, baby[0]);
            ServerLevel level = (ServerLevel) entity.level();
            level.sendParticles(ParticleTypes.HEART, entity.getX(), entity.getY() + 2, entity.getZ(), 16, 0.6, 0.5, 0.6, 0.05);
            level.playSound(null, entity.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
            npcSays(mod, party, party.company().get(uuid), ChatLog.VILLAGE, "caricraft.chat.event.baby", List.of(baby[0].name()), 60, false);
            mod.core().chronicle().add(party, "baby", player.getUUID(), player.getGameProfile().getName(), baby[0].name());
            mod.markDirty();
        }
        return result;
    }

    private static void giveBaby(CaricraftServer mod, ServerPlayer player, Baby baby) {
        ItemStack stack = new ItemStack(baby.female() ? ModItems.BABY_GIRL : ModItems.BABY_BOY);
        String parents = baby.parentAName() + (baby.parentBName() == null ? "" : " & " + baby.parentBName());
        BabyItem.write(stack, baby.id(), baby.name(), parents, baby.readyAt(mod.core().config().company.babyGrowMinutes * 60_000L));
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    public static ActionResult divorce(CaricraftServer mod, ServerPlayer player) {
        PlayerProfile profile = mod.core().state().profiles().get(player.getUUID());
        if (profile == null) {
            return ActionResult.fail("no_profile");
        }
        boolean npc = profile.spouseNpc();
        UUID spouse = profile.spouse();
        ActionResult result = mod.core().family().divorce(profile, mod.core().clock().now());
        if (result.success()) {
            if (npc) {
                Owner owner = find(spouse);
                if (owner != null) {
                    npcSays(mod, owner.party(), owner.companion(), owner.companion().id().toString(), "caricraft.chat.event.divorced",
                            List.of(), 40, false);
                }
            } else {
                ServerPlayer other = spouse == null ? null : mod.server().getPlayerList().getPlayer(spouse);
                if (other != null) {
                    mod.notify(other, true, "caricraft.notify.marry_divorced", List.of(player.getGameProfile().getName()));
                }
            }
            mod.markDirty();
        }
        return result;
    }

    /** Pedir matrimonio a otro jugador (clic derecho con el anillo o /marry). */
    public static ActionResult requestMarriage(CaricraftServer mod, ServerPlayer player, ServerPlayer target) {
        PlayerProfile from = mod.core().state().profiles().get(player.getUUID());
        PlayerProfile to = mod.core().state().profiles().get(target.getUUID());
        if (from == null || to == null) {
            return ActionResult.fail("no_profile");
        }
        if (!hasRing(player)) {
            return ActionResult.fail("company_need_ring");
        }
        ActionResult result = mod.core().family().requestMarriage(from, to, mod.core().clock().now());
        if (result.success()) {
            askPlayer(target, "caricraft.marry.ask", player.getGameProfile().getName());
            target.serverLevel().sendParticles(ParticleTypes.HEART, target.getX(), target.getY() + 2.2, target.getZ(), 6, 0.4, 0.3, 0.4, 0.02);
        }
        return result;
    }

    /** Mensaje en el chat con botones [Aceptar] [Rechazar], como /tpa. */
    private static void askPlayer(ServerPlayer target, String key, String from) {
        net.minecraft.network.chat.MutableComponent accept = net.minecraft.network.chat.Component.translatable("caricraft.marry.accept_button")
                .withStyle(style -> style.withColor(net.minecraft.ChatFormatting.GREEN).withBold(true)
                        .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/marry aceptar")));
        net.minecraft.network.chat.MutableComponent decline = net.minecraft.network.chat.Component.translatable("caricraft.marry.decline_button")
                .withStyle(style -> style.withColor(net.minecraft.ChatFormatting.RED).withBold(true)
                        .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, "/marry rechazar")));
        target.sendSystemMessage(net.minecraft.network.chat.Component.translatable(key, from).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE)
                .append(" ").append(accept).append(" ").append(decline));
        target.level().playSound(null, target.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    public static ActionResult accept(CaricraftServer mod, ServerPlayer player) {
        PlayerProfile to = mod.core().state().profiles().get(player.getUUID());
        if (to == null) {
            return ActionResult.fail("no_profile");
        }
        long now = mod.core().clock().now();
        com.chicoestudioso.caricraft.core.company.MarriageRequest pending = mod.core().family().pendingFor(player.getUUID(), now);
        ServerPlayer from = pending == null ? null : mod.server().getPlayerList().getPlayer(pending.from());
        if (pending != null && from == null) {
            mod.core().family().requests().remove(pending);
            return ActionResult.fail("marry_offline", pending.fromName());
        }
        if (pending != null && com.chicoestudioso.caricraft.core.company.MarriageRequest.MARRY.equals(pending.kind()) && !hasRing(from)) {
            mod.core().family().requests().remove(pending);
            return ActionResult.fail("marry_ring_gone", pending.fromName());
        }
        com.chicoestudioso.caricraft.core.company.MarriageRequest[] accepted = new com.chicoestudioso.caricraft.core.company.MarriageRequest[1];
        Baby[] baby = new Baby[1];
        ActionResult result = mod.core().family().accept(to, now, RANDOM, accepted, baby);
        if (!result.success() || from == null) {
            return result;
        }
        if (baby[0] != null) {
            giveBaby(mod, from, baby[0]);
            from.serverLevel().sendParticles(ParticleTypes.HEART, from.getX(), from.getY() + 2, from.getZ(), 16, 0.6, 0.5, 0.6, 0.05);
            mod.notify(from, true, "caricraft.result.baby_born", List.of(baby[0].name()));
            Party party = mod.core().partyOf(from.getUUID());
            if (party != null) {
                mod.core().chronicle().add(party, "baby", from.getUUID(), from.getGameProfile().getName(), baby[0].name());
            }
        } else {
            // Boda: el anillo de quien lo pidió queda grabado y quien acepta recibe el suyo.
            int slot = ringSlot(from);
            if (slot >= 0) {
                WeddingRingItem.engrave(from.getInventory().getItem(slot), player.getGameProfile().getName(), today(mod));
            }
            ItemStack ring = new ItemStack(ModItems.WEDDING_RING);
            WeddingRingItem.engrave(ring, from.getGameProfile().getName(), today(mod));
            if (!player.getInventory().add(ring)) {
                player.drop(ring, false);
            }
            celebrate(player.serverLevel(), player.getX(), player.getY(), player.getZ());
            if (from.level() == player.level()) {
                celebrate(from.serverLevel(), from.getX(), from.getY(), from.getZ());
            }
            mod.server().getPlayerList().broadcastSystemMessage(net.minecraft.network.chat.Component.translatable("caricraft.marry.broadcast",
                    from.getGameProfile().getName(), player.getGameProfile().getName()).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE), false);
            mod.notify(from, true, "caricraft.result.marry_done", List.of(from.getGameProfile().getName(), player.getGameProfile().getName()));
            Party party = mod.core().partyOf(from.getUUID());
            if (party != null) {
                mod.core().chronicle().add(party, "wedding", from.getUUID(), from.getGameProfile().getName(), player.getGameProfile().getName());
            }
        }
        mod.markDirty();
        mod.sendPartySnapshots(from.getUUID());
        return result;
    }

    public static ActionResult decline(CaricraftServer mod, ServerPlayer player) {
        PlayerProfile to = mod.core().state().profiles().get(player.getUUID());
        if (to == null) {
            return ActionResult.fail("no_profile");
        }
        com.chicoestudioso.caricraft.core.company.MarriageRequest pending = mod.core().family().pendingFor(player.getUUID(), mod.core().clock().now());
        ActionResult result = mod.core().family().decline(to, mod.core().clock().now());
        if (result.success() && pending != null) {
            ServerPlayer from = mod.server().getPlayerList().getPlayer(pending.from());
            if (from != null) {
                mod.notify(from, false, "caricraft.notify.marry_no", List.of(player.getGameProfile().getName()));
            }
        }
        return result;
    }

    // ------------------------------------------------------------------ bebés en el suelo

    private static boolean isBaby(ItemStack stack) {
        return stack.is(ModItems.BABY_BOY) || stack.is(ModItems.BABY_GIRL);
    }

    private static Party babyParty(CaricraftServer mod, UUID babyId) {
        for (Party party : mod.core().state().parties().values()) {
            if (party.company().babies().containsKey(babyId)) {
                return party;
            }
        }
        return null;
    }

    static boolean placeBaby(ServerPlayer player, ItemStack stack, BlockPos pos) {
        CaricraftServer mod = CaricraftServer.get();
        UUID id = BabyItem.id(stack);
        if (mod == null || id == null) {
            return false;
        }
        Party party = babyParty(mod, id);
        Companion[] child = new Companion[1];
        ActionResult result = mod.core().family().placeBaby(party, id, mod.core().clock().now(), child);
        mod.notify(player, result.success(), result.key(), result.args());
        if (result.success()) {
            stack.shrink(1);
            spawn(player.serverLevel(), party, child[0], pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            player.serverLevel().sendParticles(ParticleTypes.HEART, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 10, 0.4, 0.4, 0.4, 0.05);
            npcSays(mod, party, child[0], ChatLog.VILLAGE, "caricraft.chat.event.child", List.of(), 40, false);
            mod.markDirty();
            mod.sendPartySnapshots(player.getUUID());
        } else if ("caricraft.result.baby_unknown".equals(result.key())) {
            stack.shrink(1); // un bebé copiado o ya usado no vale
        }
        return true;
    }

    static void rockBaby(ServerPlayer player, ItemStack stack) {
        CaricraftServer mod = CaricraftServer.get();
        UUID id = BabyItem.id(stack);
        Party party = mod == null || id == null ? null : babyParty(mod, id);
        Baby baby = party == null ? null : party.company().babies().get(id);
        if (baby == null) {
            return;
        }
        long left = mod.core().family().minutesLeft(baby, mod.core().clock().now());
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(left > 0 ? "caricraft.baby.rock" : "caricraft.baby.rock_ready",
                baby.name(), left).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE), true);
        player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.4, player.getZ(), 2, 0.2, 0.1, 0.2, 0.01);
    }

    // ------------------------------------------------------------------ aldea (app Aldea)

    public static ActionResult inaugurate(CaricraftServer mod, ServerPlayer player, String name) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        if (party.company().village() == null) {
            ActionResult founded = foundVillage(mod, player, name);
            if (!founded.success()) {
                return founded;
            }
        }
        ActionResult result = mod.core().town().inaugurate(party, player.getUUID(), player.getGameProfile().getName(), name, mod.core().clock().now());
        if (result.success()) {
            Village v = party.company().village();
            ServerLevel level = level(mod.server(), v.dimension());
            if (level != null) {
                celebrate(level, v.x() + 0.5, v.y(), v.z() + 0.5);
            }
            Companion speaker = speaker(party.company(), mod.core().clock().now());
            if (speaker != null) {
                npcSays(mod, party, speaker, ChatLog.VILLAGE, "caricraft.chat.event.inaugurated", List.of(v.name(), player.getGameProfile().getName()),
                        40, false);
            }
            mod.core().chronicle().add(party, "town", player.getUUID(), player.getGameProfile().getName(), v.name());
            notifyParty(mod, party, "caricraft.notify.town_inaugurated", List.of(v.name(), player.getGameProfile().getName()));
            refresh(mod.server(), party);
        }
        return result;
    }

    public static ActionResult tax(CaricraftServer mod, ServerPlayer player, String rate) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        int old = party.company().town().taxRate();
        int value;
        try {
            value = Integer.parseInt(rate.strip());
        } catch (NumberFormatException e) {
            return ActionResult.fail("invalid_amount");
        }
        ActionResult result = mod.core().town().setTax(party, player.getUUID(), value, mod.core().clock().now());
        if (result.success() && value != old) {
            Companion worker = party.company().companions().stream().filter(c -> !c.child() && c.profession() != Profession.NONE)
                    .findAny().orElse(null);
            if (worker != null) {
                npcSays(mod, party, worker, ChatLog.VILLAGE, value > old ? "caricraft.chat.event.tax_up." + RANDOM.nextInt(2)
                        : "caricraft.chat.event.tax_down", List.of(String.valueOf(value)), 60, false);
            }
        }
        return result;
    }

    /** El alcalde saca de la tesorería al monedero lo que se pueda hoy (tope por nivel, el doble con banquero). */
    public static ActionResult collect(CaricraftServer mod, ServerPlayer player) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        long now = mod.core().clock().now();
        CompanyState state = party.company();
        return mod.core().commerce().withdraw(party, player.getUUID(), TownService.level(state, now), TownService.hasBanker(state, now),
                mod.core().day());
    }

    public static ActionResult loan(CaricraftServer mod, ServerPlayer player, String amount) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        try {
            return mod.core().town().loan(party, player.getUUID(), Long.parseLong(amount.strip()), mod.core().clock().now());
        } catch (NumberFormatException e) {
            return ActionResult.fail("invalid_amount");
        }
    }

    public static ActionResult repay(CaricraftServer mod, ServerPlayer player, String amount) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        try {
            return mod.core().town().repay(party, player.getUUID(), "all".equals(amount) ? -1 : Long.parseLong(amount.strip()));
        } catch (NumberFormatException e) {
            return ActionResult.fail("invalid_amount");
        }
    }

    public static ActionResult transferMayor(CaricraftServer mod, ServerPlayer player) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        UUID partner = party.members().stream().filter(m -> !m.equals(player.getUUID())).findFirst().orElse(null);
        return mod.core().town().transferMayor(party, player.getUUID(), partner, partner == null ? "" : mod.core().state().nameOf(partner));
    }

    /**
     * El comerciante vende lo que sobra del cofre de la aldea: de cada objeto que compra deja 64 y vende el resto de 64 en
     * 64, sin pasarse de lo que puede vender hoy. Devuelve los Carins que van a la tesorería.
     */
    public static long merchantSell(CompanionEntity entity, Container container) {
        Owner owner = find(entity.getUUID());
        CaricraftServer mod = CaricraftServer.get();
        if (owner == null || mod == null || !owner.party().company().town().inaugurated()) {
            return 0;
        }
        TownService town = mod.core().town();
        long day = mod.core().day();
        long now = mod.core().clock().now();
        long room = town.merchantRoom(owner.party(), day, now);
        if (room <= 0) {
            return 0;
        }
        Map<String, Integer> totals = new LinkedHashMap<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty() && stack.getComponentsPatch().isEmpty()) {
                String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                if (town.price(id, 64) > 0) {
                    totals.merge(id, stack.getCount(), Integer::sum);
                }
            }
        }
        double earned = 0;
        int chunks = 0;
        for (Map.Entry<String, Integer> entry : totals.entrySet()) {
            int sellable = (entry.getValue() - 64) / 64;
            double price = town.price(entry.getKey(), 64);
            while (sellable > 0 && earned + price <= room) {
                remove(container, entry.getKey(), 64);
                earned += price;
                sellable--;
                chunks++;
            }
        }
        long carins = (long) Math.floor(earned);
        if (carins <= 0) {
            return 0;
        }
        long kept = town.recordSale(owner.party(), day, carins, now);
        TownService.recordWork(owner.companion(), day, chunks);
        container.setChanged();
        mod.markDirty();
        return kept;
    }

    private static void remove(Container container, String id, int count) {
        for (int i = 0; i < container.getContainerSize() && count > 0; i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(id) && stack.getComponentsPatch().isEmpty()) {
                int take = Math.min(count, stack.getCount());
                stack.shrink(take);
                count -= take;
                if (stack.isEmpty()) {
                    container.setItem(i, ItemStack.EMPTY);
                }
            }
        }
    }

    // ------------------------------------------------------------------ CariChat

    public static ActionResult chatOpen(CaricraftServer mod, ServerPlayer player, String thread) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        if (thread == null || thread.isBlank()) {
            OPEN_THREAD.remove(player.getUUID());
            return ActionResult.ok("chat_closed");
        }
        if (!ChatLog.VILLAGE.equals(thread) && (parse(thread) == null || party.company().get(parse(thread)) == null
                && com.chicoestudioso.caricraft.core.company.RecruitService.find(party.company(), parse(thread)) == null)) {
            return ActionResult.fail("company_unknown");
        }
        OPEN_THREAD.put(player.getUUID(), thread);
        party.company().chat().markRead(player.getUUID(), thread);
        return ActionResult.ok("chat_opened");
    }

    /** Mensaje de un jugador en CariChat: se guarda y los compañeros contestan al poco. */
    public static ActionResult chatSend(CaricraftServer mod, ServerPlayer player, String thread, String text) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        String clean = com.chicoestudioso.caricraft.core.chronicle.ChronicleService.sanitizeNote(text);
        if (clean == null || clean.isBlank()) {
            return ActionResult.fail("chat_empty");
        }
        if (clean.length() > 120) {
            clean = clean.substring(0, 120);
        }
        CompanyState state = party.company();
        boolean group = ChatLog.VILLAGE.equals(thread);
        Companion direct = group ? null : state.get(parse(thread));
        var candidate = group || direct != null || parse(thread) == null ? null
                : com.chicoestudioso.caricraft.core.company.RecruitService.find(state, parse(thread));
        if (!group && direct == null && candidate == null) {
            return ActionResult.fail("company_unknown");
        }
        long now = mod.core().clock().now();
        long day = mod.core().day();
        state.chat().post(thread, player.getUUID().toString(), player.getGameProfile().getName(), false, clean, List.of(), now);
        state.chat().markRead(player.getUUID(), thread);
        if (candidate != null) {
            return Recruitment.pitch(mod, player, party, candidate, clean);
        }
        com.chicoestudioso.caricraft.core.company.ChatIntent intent = com.chicoestudioso.caricraft.core.company.ChatIntent.detect(clean);
        List<Companion> responders = group ? mod.core().chat().groupResponders(party, player.getUUID(), now, RANDOM) : List.of(direct);
        long delay = 30 + RANDOM.nextInt(40);
        for (Companion c : responders) {
            com.chicoestudioso.caricraft.core.company.ChatService.Reply reply = mod.core().chat().reply(c, player.getUUID(), intent,
                    where(mod, player, party, c), now, day, RANDOM);
            npcSays(mod, party, c, thread, reply.key(), reply.args(), delay, false);
            delay += 40 + RANDOM.nextInt(60);
            if (reply.effect() != com.chicoestudioso.caricraft.core.company.ChatService.Effect.NONE) {
                CompanionEntity entity = loaded(mod.server(), c.id());
                if (entity != null) {
                    apply(entity, party, c);
                }
            }
        }
        mod.markDirty();
        return ActionResult.ok("chat_sent");
    }

    private static com.chicoestudioso.caricraft.core.company.ChatService.Where where(CaricraftServer mod, ServerPlayer player, Party party,
                                                                                     Companion c) {
        String dimension = player.level().dimension().location().toString();
        int distance = c.lastDimension().isEmpty() ? -1 : distance(player, dimension, c.lastDimension(), c.lastX(), c.lastY(), c.lastZ());
        Village v = party.company().village();
        boolean inVillage = v != null && v.contains(c.lastDimension(), c.lastX() + 0.5, c.lastZ() + 0.5);
        return new com.chicoestudioso.caricraft.core.company.ChatService.Where(distance, player.getUUID().equals(c.following()), inVillage);
    }

    /** Un compañero escribe en CariChat dentro de {@code delayTicks} (mientras, sale «escribiendo…»). */
    static void npcSays(CaricraftServer mod, Party party, Companion c, String thread, String key, List<String> args, long delayTicks,
                        boolean alert) {
        if (c == null) {
            return;
        }
        npcSaysAs(mod, party, c.id().toString(), c.name(), thread, key, args, delayTicks, alert || !ChatLog.VILLAGE.equals(thread));
    }

    /** Escribe en CariChat alguien que aún no es compañero (un candidato del tablón). */
    static void npcSaysAs(CaricraftServer mod, Party party, String fromId, String fromName, String thread, String key, List<String> args,
                          long delayTicks, boolean alert) {
        PENDING.add(new PendingMessage(party.id(), thread, fromId, fromName, key, List.copyOf(args),
                mod.server().getTickCount() + Math.max(1, delayTicks), alert));
    }

    private static void deliverPending(MinecraftServer server) {
        if (PENDING.isEmpty()) {
            return;
        }
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null) {
            PENDING.clear();
            return;
        }
        long tick = server.getTickCount();
        List<Party> touched = new ArrayList<>();
        for (Iterator<PendingMessage> it = PENDING.iterator(); it.hasNext(); ) {
            PendingMessage message = it.next();
            if (message.due() > tick) {
                continue;
            }
            it.remove();
            Party party = mod.core().state().parties().get(message.party());
            if (party == null) {
                continue;
            }
            party.company().chat().post(message.thread(), message.from(), message.fromName(), true, message.key(), message.args(),
                    mod.core().clock().now());
            if (!touched.contains(party)) {
                touched.add(party);
            }
            for (UUID member : party.members()) {
                ServerPlayer online = server.getPlayerList().getPlayer(member);
                if (online == null) {
                    continue;
                }
                if (message.thread().equals(OPEN_THREAD.get(member))) {
                    party.company().chat().markRead(member, message.thread());
                } else if (message.alert()) {
                    mod.notify(online, true, "caricraft.notify.chat_message", List.of(message.fromName()));
                }
            }
        }
        for (Party party : touched) {
            mod.markDirty();
            for (UUID member : party.members()) {
                ServerPlayer online = server.getPlayerList().getPlayer(member);
                if (online != null) {
                    mod.sendSnapshot(online);
                }
            }
        }
    }

    /** Buenos días: el primer miembro del dúo que entra cada día recibe un mensaje de quien más le aprecia. */
    private static void morning(ServerPlayer player) {
        CaricraftServer mod = CaricraftServer.get();
        Party party = mod == null ? null : mod.core().partyOf(player.getUUID());
        if (party == null || !mod.core().company().enabled()) {
            return;
        }
        long day = mod.core().day();
        if (Long.valueOf(day).equals(MORNING.get(party.id()))) {
            return;
        }
        MORNING.put(party.id(), day);
        Companion best = null;
        long now = mod.core().clock().now();
        for (Companion c : party.company().companions()) {
            if (c.injured(now)) {
                continue;
            }
            boolean spouse = player.getUUID().equals(c.spouse());
            if (spouse || c.hearts() >= 30 && (best == null || c.hearts() > best.hearts()) && !player.getUUID().equals(best == null ? null : best.spouse())) {
                best = c;
                if (spouse) {
                    break;
                }
            }
        }
        if (best != null) {
            String key = player.getUUID().equals(best.spouse()) ? "caricraft.chat.event.morning_spouse" : "caricraft.chat.event.morning." + RANDOM.nextInt(3);
            npcSays(mod, party, best, best.id().toString(), key, List.of(player.getGameProfile().getName()), 200, true);
        }
    }

    // ------------------------------------------------------------------ cofre y regalos

    /** Clic derecho con el CariPhone en un cofre o barril de la aldea: pasa a ser el cofre de la aldea. */
    public static boolean chooseChest(ServerPlayer player, BlockPos pos) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null || !mod.core().company().enabled()) {
            return false;
        }
        Party party = mod.core().partyOf(player.getUUID());
        BlockEntity entity = player.level().getBlockEntity(pos);
        if (party == null || party.company().village() == null || !(entity instanceof Container)) {
            return false;
        }
        ActionResult result = mod.core().company().setChest(party, player.level().dimension().location().toString(), pos.getX(), pos.getY(), pos.getZ());
        mod.notify(player, result.success(), result.key(), result.args());
        if (result.success()) {
            refresh(mod.server(), party);
            mod.markDirty();
            mod.sendPartySnapshots(player.getUUID());
        }
        return true;
    }

    /** Regalo con clic derecho: consume uno y da corazones según lo que vale. */
    public static void gift(ServerPlayer player, CompanionEntity entity, ItemStack stack) {
        CaricraftServer mod = CaricraftServer.get();
        Owner owner = find(entity.getUUID());
        if (mod == null || owner == null || stack.isEmpty()) {
            return;
        }
        if (!owner.party().members().contains(player.getUUID())) {
            mod.notify(player, false, "caricraft.result.company_not_yours", List.of(owner.companion().name()));
            return;
        }
        String item = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        ActionResult result = mod.core().company().gift(owner.party(), owner.companion().id(), player.getUUID(), mod.core().day(), giftValue(stack),
                mod.core().clock().now(), item);
        if (result.success()) {
            if (!player.isCreative()) {
                stack.shrink(1);
            }
            ((ServerLevel) entity.level()).sendParticles(ParticleTypes.HEART, entity.getX(), entity.getY() + 2.1, entity.getZ(), 5, 0.3, 0.2, 0.3, 0.02);
            entity.level().playSound(null, entity.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.6F, 1.2F);
            mod.markDirty();
        }
        mod.notify(player, result.success(), result.key(), result.args());
        mod.sendPartySnapshots(player.getUUID());
    }

    /** Lo que vale un regalo, de 1 a 10: gemas 10, oro 7, tarta 9, flores 5, comida según lo que alimenta. */
    static int giftValue(ItemStack stack) {
        if (stack.is(Items.DIAMOND) || stack.is(Items.EMERALD) || stack.is(Items.AMETHYST_SHARD)) {
            return 10;
        }
        if (stack.is(Items.CAKE)) {
            return 9;
        }
        if (stack.is(Items.GOLD_INGOT) || stack.is(Items.GOLDEN_APPLE)) {
            return 7;
        }
        if (stack.is(ItemTags.FLOWERS)) {
            return 5;
        }
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food != null) {
            return Math.max(1, Math.min(8, food.nutrition()));
        }
        return 2;
    }

    static void notifyParty(CaricraftServer mod, Party party, String key, List<String> args) {
        for (UUID member : party.members()) {
            ServerPlayer online = mod.server().getPlayerList().getPlayer(member);
            if (online != null) {
                mod.notify(online, true, key, args);
            }
        }
    }

    private static UUID parse(String id) {
        try {
            return id == null ? null : UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ vista para el móvil

    public static PhoneSnapshot.CompanyView view(CaricraftServer mod, ServerPlayer player, Party party) {
        CompanyService service = mod.core().company();
        if (!service.enabled() || party == null) {
            return new PhoneSnapshot.CompanyView(false, null, 0, 0, 0, List.of(), null, null, null, 0, 0, false, 0, null, null, null);
        }
        var settings = service.settings();
        long now = mod.core().clock().now();
        long day = mod.core().day();
        UUID me = player.getUUID();
        String dimension = player.level().dimension().location().toString();
        CompanyState state = party.company();
        Village v = state.village();
        PhoneSnapshot.VillageView village = v == null ? null : new PhoneSnapshot.VillageView(v.name(), v.dimension(), v.x(), v.y(), v.z(),
                v.radius(), v.hasChest(), distance(player, dimension, v.dimension(), v.x(), v.y(), v.z()));
        List<PhoneSnapshot.CompanionView> companions = new ArrayList<>();
        for (Companion c : state.companions()) {
            UUID following = c.following();
            companions.add(new PhoneSnapshot.CompanionView(c.id().toString(), c.name(), c.female(), c.skinSeed(), c.profession().id(),
                    c.hearts(), CompanyService.band(c.hearts()), me.equals(following), following != null && !me.equals(following),
                    c.injured(now), c.fallen() ? -1 : c.injured(now) ? c.recoversAt() : 0,
                    c.lastDimension().isEmpty() ? -1 : distance(player, dimension, c.lastDimension(), c.lastX(), c.lastY(), c.lastZ()),
                    c.mood(now), c.personality().id(), c.spouseName(), me.equals(c.spouse()), c.child(), c.adultAt(), c.born(),
                    List.copyOf(c.parentNames()), c.workDay() == day ? c.workUnits() : 0, c.lastWage(), c.parentSeed()));
        }
        return new PhoneSnapshot.CompanyView(true, village, service.hireCost(party), settings.maxCompanions, settings.jobHearts, companions,
                townView(mod, party, me, now, day), familyView(mod, party, me, now), chatView(party, me), settings.marryHearts,
                settings.interactRange, hasRing(player), settings.maxChildren, defenseView(mod, party), manageView(mod, party),
                VillageCommerce.view(mod, player, party));
    }

    private static PhoneSnapshot.ManageView manageView(CaricraftServer mod, Party party) {
        long now = mod.core().clock().now();
        Village v = party.company().village();
        List<PhoneSnapshot.ResidentView> residents = new ArrayList<>();
        java.util.Map<String, Integer> workers = new java.util.HashMap<>();
        for (Companion c : party.company().companions()) {
            if (c.child()) {
                continue;
            }
            var place = com.chicoestudioso.caricraft.core.company.BuildingType.workplaceOf(c.profession());
            var building = place == null || v == null ? null : VillageDefense.nearest(party, place, v.dimension(), v.x(), v.z());
            if (building != null) {
                workers.merge(building.key(), 1, Integer::sum);
            }
            CompanionEntity entity = c.fallen() ? null : loaded(mod.server(), c.id());
            String tool = c.profession().tool();
            String toolState = tool == null || mod.core().config().company.freeTools ? "none" : entity == null ? "unknown"
                    : entity.hasTool() ? "ok" : "missing";
            residents.add(new PhoneSnapshot.ResidentView(c.id().toString(), c.name(), c.female(), c.profession().id(),
                    place == null ? "" : place.id(), building != null, tool == null ? "" : tool, toolState, c.home(), entity != null,
                    c.injured(now)));
        }
        List<PhoneSnapshot.PlaceView> places = party.company().town().defense.buildings.stream()
                .map(b -> new PhoneSnapshot.PlaceView(b.key(), b.type(), b.dimension(), b.x(), b.y(), b.z(), b.ok(), b.size(), b.radius(),
                        b.capacity(), workers.getOrDefault(b.key(), 0), b.expandCost())).toList();
        List<PhoneSnapshot.BedView> beds = new ArrayList<>();
        for (Bed bed : beds(mod, party)) {
            String owner = party.company().companions().stream().filter(c -> bed.key().equals(c.home())).map(Companion::name)
                    .findFirst().orElse("");
            beds.add(new PhoneSnapshot.BedView(bed.key(), bed.x(), bed.y(), bed.z(), owner));
        }
        boolean cobblemon = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("cobblemon");
        List<String> types = java.util.Arrays.stream(com.chicoestudioso.caricraft.core.company.BuildingType.values())
                .filter(t -> cobblemon || !t.cobblemon())
                .filter(t -> t != com.chicoestudioso.caricraft.core.company.BuildingType.CASINO
                        || com.chicoestudioso.caricraft.server.club.ClubManager.available(mod))
                .map(com.chicoestudioso.caricraft.core.company.BuildingType::id).toList();
        var recruit = mod.core().recruit();
        return new PhoneSnapshot.ManageView(cobblemon, residents, places, beds, types, recruit.enabled(), Recruitment.views(mod, party),
                recruit.adCost(party), recruit.room(party.company()));
    }

    private static PhoneSnapshot.DefenseView defenseView(CaricraftServer mod, Party party) {
        var d = party.company().town().defense;
        List<PhoneSnapshot.DefenderView> defenders = new ArrayList<>();
        for (Companion c : party.company().companions()) {
            if (c.child()) {
                continue;
            }
            CompanionEntity entity = c.fallen() ? null : loaded(mod.server(), c.id());
            defenders.add(new PhoneSnapshot.DefenderView(c.id().toString(), c.name(), c.female(), entity == null ? 0 : entity.getHealth(),
                    entity == null ? 0 : entity.getMaxHealth(), entity != null, entity != null && entity.equipped(),
                    entity != null && entity.defending(), c.fallen(), c.fallen() ? c.lastX() + ", " + c.lastY() + ", " + c.lastZ() : "",
                    entity != null && entity.stayPosition() != null));
        }
        List<PhoneSnapshot.BuildingView> buildings = d.buildings.stream()
                .map(b -> new PhoneSnapshot.BuildingView(b.type(), b.dimension(), b.x(), b.y(), b.z(), b.ok())).toList();
        return new PhoneSnapshot.DefenseView(party.company().town().inaugurated(),
                com.chicoestudioso.caricraft.core.company.DefenseRules.nightsUntilRaid(d), d.raidNext, d.raidActive(), d.raidWaves, d.raidDeaths,
                d.lastRaidDay, d.lastRaidWon, d.lastRaidFlawless, VillageDefense.healCost(mod, party), defenders, buildings);
    }

    /** Abre el equipo de un compañero cercano (a 6 bloques o menos). */
    public static ActionResult equip(CaricraftServer mod, ServerPlayer player, String id) {
        Party party = mod.core().partyOf(player.getUUID());
        UUID uuid = parse(id);
        Companion c = party == null || uuid == null ? null : party.company().get(uuid);
        if (c == null) {
            return ActionResult.fail("company_unknown");
        }
        if (c.child()) {
            return ActionResult.fail("company_equip_child", c.name());
        }
        CompanionEntity entity = loaded(mod.server(), uuid);
        if (entity == null || entity.level() != player.level() || entity.distanceToSqr(player) > 6 * 6) {
            return ActionResult.fail("company_equip_far", c.name());
        }
        entity.openEquipment(player);
        return null;
    }

    /** «Quédate aquí» (mode = here) o «vuelve a la aldea» (mode = village). */
    public static ActionResult stay(CaricraftServer mod, ServerPlayer player, String id, String mode) {
        Party party = mod.core().partyOf(player.getUUID());
        UUID uuid = parse(id);
        Companion c = party == null || uuid == null ? null : party.company().get(uuid);
        if (c == null) {
            return ActionResult.fail("company_unknown");
        }
        CompanionEntity entity = loaded(mod.server(), uuid);
        if (entity == null) {
            return ActionResult.fail("company_equip_far", c.name());
        }
        if (c.following() != null) {
            mod.core().company().toggleFollow(party, uuid, c.following());
        }
        if ("here".equals(mode)) {
            entity.stayAt(entity.blockPosition());
            refresh(mod.server(), party);
            return ActionResult.ok("company_stay_here", c.name());
        }
        entity.stayAt(null);
        refresh(mod.server(), party);
        return ActionResult.ok("company_go_village", c.name());
    }

    private static PhoneSnapshot.TownView townView(CaricraftServer mod, Party party, UUID me, long now, long day) {
        TownService town = mod.core().town();
        CompanyState state = party.company();
        var t = state.town();
        int level = TownService.level(state, now);
        long estimate = 0;
        for (Companion c : state.companions()) {
            estimate += town.wage(c, c.workDay() == day ? c.workUnits() : 0) * (long) t.taxRate() / 100;
        }
        List<PhoneSnapshot.DayLogView> log = t.log().stream()
                .map(l -> new PhoneSnapshot.DayLogView(l.day(), l.wages(), l.taxes(), l.sales(), l.repaid())).toList();
        List<PhoneSnapshot.JobView> jobs = TownService.jobs(state, day).stream()
                .map(row -> new PhoneSnapshot.JobView(row[0], Integer.parseInt(row[1]), Integer.parseInt(row[2]))).toList();
        UUID partner = party.members().stream().filter(m -> !m.equals(me)).findFirst().orElse(null);
        return new PhoneSnapshot.TownView(t.inaugurated(), t.mayorName(), me.equals(t.mayor()), t.inauguratedAt(), level, state.companions().size(),
                TownService.adults(state), t.beds(), t.taxRate(), town.maxTax(level), t.treasury(), town.treasuryCap(state, now), t.debt(),
                town.maxLoan(state, now), TownService.hasBanker(state, now), t.salesDay() == day ? t.salesToday() : 0, town.merchantCap(state, now),
                estimate, t.totalTaxes(), mod.core().config().company.loanFee, log, jobs, partner == null ? "" : mod.core().state().nameOf(partner),
                CommunalChests.store(mod, party));
    }

    private static PhoneSnapshot.FamilyView familyView(CaricraftServer mod, Party party, UUID me, long now) {
        PlayerProfile profile = mod.core().state().profiles().get(me);
        List<PhoneSnapshot.BabyView> babies = new ArrayList<>();
        for (Baby baby : party.company().babies().values()) {
            babies.add(new PhoneSnapshot.BabyView(baby.id().toString(), baby.name(), baby.female(), mod.core().family().minutesLeft(baby, now),
                    baby.parentAName() + (baby.parentBName() == null ? "" : " & " + baby.parentBName())));
        }
        var pending = mod.core().family().pendingFor(me, now);
        long wait = 0;
        if (profile != null && profile.lastBabyAt() > 0) {
            long left = profile.lastBabyAt() + mod.core().config().company.babyCooldownMinutes * 60_000L - now;
            wait = left <= 0 ? 0 : (left + 59_999) / 60_000;
        }
        return new PhoneSnapshot.FamilyView(profile == null ? "" : profile.spouseName(), profile != null && profile.spouseNpc(),
                profile == null || profile.spouse() == null ? "" : profile.spouse().toString(), profile == null ? 0 : profile.marriedAt(), babies,
                pending == null ? "" : pending.fromName(), pending == null ? "" : pending.kind(), wait, party.company().family());
    }

    private static PhoneSnapshot.ChatView chatView(Party party, UUID me) {
        ChatLog chat = party.company().chat();
        List<PhoneSnapshot.ThreadView> threads = new ArrayList<>();
        threads.add(threadView(chat, me, ChatLog.VILLAGE, party.company().village() == null ? "" : party.company().village().name(), true, null));
        for (Companion c : party.company().companions()) {
            threads.add(threadView(chat, me, c.id().toString(), c.name(), false, c));
        }
        for (var candidate : party.company().candidates()) {
            if (candidate.state() == com.chicoestudioso.caricraft.core.company.Candidate.State.GONE) {
                continue;
            }
            String id = candidate.id().toString();
            ChatLog.Message last = chat.last(id);
            threads.add(new PhoneSnapshot.ThreadView(id, candidate.name(), false, candidate.seed(), candidate.female(), Profession.NONE.id(), 0,
                    last == null ? "" : last.text(), last != null && last.npc(), last == null ? List.of() : last.args(),
                    last == null ? "" : last.fromName(), last == null ? 0 : last.time(), chat.unread(me, id), true));
        }
        threads.sort((a, b) -> Long.compare(b.time(), a.time()));
        String open = OPEN_THREAD.get(me);
        List<PhoneSnapshot.MessageView> messages = new ArrayList<>();
        List<String> typing = new ArrayList<>();
        if (open != null) {
            List<ChatLog.Message> list = chat.thread(open);
            for (ChatLog.Message m : list.subList(Math.max(0, list.size() - 40), list.size())) {
                messages.add(new PhoneSnapshot.MessageView(m.from(), m.fromName(), m.npc(), m.from().equals(me.toString()), m.text(), m.args(), m.time()));
            }
            for (PendingMessage pending : PENDING) {
                if (pending.party().equals(party.id()) && pending.thread().equals(open) && !typing.contains(pending.fromName())) {
                    typing.add(pending.fromName());
                }
            }
        }
        return new PhoneSnapshot.ChatView(threads, open == null ? "" : open, messages, typing);
    }

    private static PhoneSnapshot.ThreadView threadView(ChatLog chat, UUID me, String id, String title, boolean group, Companion c) {
        ChatLog.Message last = chat.last(id);
        return new PhoneSnapshot.ThreadView(id, title, group, c == null ? 0 : c.skinSeed(), c != null && c.female(),
                c == null ? "" : (c.child() ? Profession.NONE : c.profession()).id(), c == null ? 0 : c.parentSeed(),
                last == null ? "" : last.text(), last != null && last.npc(), last == null ? List.of() : last.args(),
                last == null ? "" : last.fromName(), last == null ? 0 : last.time(), chat.unread(me, id), false);
    }

    private static int distance(ServerPlayer player, String here, String dimension, int x, int y, int z) {
        if (!here.equals(dimension)) {
            return -1;
        }
        return (int) Math.sqrt(player.distanceToSqr(x + 0.5, y, z + 0.5));
    }

    // ------------------------------------------------------------------ administración (/caricraft compania …)

    /** Pone a todos los compañeros del dúo del jugador con esos corazones. */
    public static int adminHearts(CaricraftServer mod, ServerPlayer player, int hearts) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return 0;
        }
        for (Companion c : party.company().companions()) {
            CompanyService.addHearts(c, hearts - c.hearts());
        }
        mod.markDirty();
        mod.sendPartySnapshots(player.getUUID());
        return party.company().companions().size();
    }

    /** Bebés listos para el suelo y niños que se hacen mayores ya. */
    public static int adminGrow(CaricraftServer mod, ServerPlayer player) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return 0;
        }
        long now = mod.core().clock().now();
        mod.core().family().hurry(party, now);
        int grown = 0;
        for (Companion c : mod.core().family().growUp(party, now)) {
            CompanionEntity entity = loaded(mod.server(), c.id());
            if (entity != null) {
                apply(entity, party, c);
            }
            grown++;
        }
        mod.markDirty();
        mod.sendPartySnapshots(player.getUUID());
        return grown;
    }

    /** Cierra ya el día de la aldea (sueldos e impuestos con lo trabajado hoy). */
    public static TownService.Payday adminPayday(CaricraftServer mod, ServerPlayer player) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return null;
        }
        long day = mod.core().day();
        mod.core().town().payday(party, day, mod.core().clock().now()); // por si aún no había día abierto
        VillageWork.closeDay(mod, party, party.company().town().payday());
        TownService.Payday payday = mod.core().town().payday(party, day + 1, mod.core().clock().now());
        mod.markDirty();
        mod.sendPartySnapshots(player.getUUID());
        return payday;
    }

    /** Para el guion de QA y los comandos: el compañero cargado con esa ficha. */
    public static CompanionEntity entity(MinecraftServer server, UUID id) {
        return loaded(server, id);
    }

    /** Usado por el clic derecho para no abrir el cofre al elegirlo. */
    public static boolean isContainer(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Container;
    }
}
