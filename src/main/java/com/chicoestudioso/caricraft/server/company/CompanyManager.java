package com.chicoestudioso.caricraft.server.company;

import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.company.CompanyService;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.core.company.Village;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.entity.CompanionEntity;
import com.chicoestudioso.caricraft.entity.ModEntities;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.core.component.DataComponents;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Une las entidades de los compañeros con su ficha del dúo: las crea al contratar, les pasa el oficio y la aldea, las
 * quita al despedir, gestiona los regalos y las heridas, y prepara la vista de la app Compañía.
 */
public final class CompanyManager {
    private static final Random RANDOM = new Random();

    private CompanyManager() {
    }

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof CompanionEntity companion) {
                sync(companion);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 200 == 0) {
                respawnRecovered(server);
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
        entity.apply(c.name(), c.skinSeed(), c.female(), c.profession(), center, v == null ? 0 : v.radius(), v == null ? "" : v.dimension(),
                chest, c.following());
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
        mod.core().company().injure(owner.companion(), mod.core().clock().now());
        notifyParty(mod, owner.party(), "caricraft.notify.company_injured", List.of(owner.companion().name(),
                String.valueOf(mod.core().config().company.recoverMinutes)));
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
                mod.markDirty();
            }
        }
    }

    private static ServerLevel level(MinecraftServer server, String dimension) {
        ResourceLocation id = ResourceLocation.tryParse(dimension);
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    private static CompanionEntity spawn(ServerLevel level, Party party, Companion c, double x, double y, double z) {
        CompanionEntity entity = ModEntities.COMPANION.create(level);
        if (entity == null) {
            return null;
        }
        entity.setUUID(c.id());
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
        return result;
    }

    public static ActionResult hire(CaricraftServer mod, ServerPlayer player) {
        Party party = mod.core().partyOf(player.getUUID());
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        ActionResult[] result = new ActionResult[1];
        Companion c = mod.core().company().hire(party, RANDOM, result);
        if (c != null) {
            double angle = RANDOM.nextDouble() * Math.PI * 2;
            spawn(player.serverLevel(), party, c, player.getX() + Math.cos(angle) * 1.5, player.getY(), player.getZ() + Math.sin(angle) * 1.5);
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
        ActionResult result = mod.core().company().setProfession(party, uuid, Profession.of(profession));
        refresh(mod.server(), party);
        return result;
    }

    public static ActionResult follow(CaricraftServer mod, ServerPlayer player, String id) {
        Party party = mod.core().partyOf(player.getUUID());
        UUID uuid = parse(id);
        if (party == null || uuid == null) {
            return ActionResult.fail("company_unknown");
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
        ActionResult result = mod.core().company().gift(owner.party(), owner.companion().id(), player.getUUID(), mod.core().day(), giftValue(stack));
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

    private static void notifyParty(CaricraftServer mod, Party party, String key, List<String> args) {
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
            return new PhoneSnapshot.CompanyView(false, null, 0, 0, 0, List.of());
        }
        String dimension = player.level().dimension().location().toString();
        Village v = party.company().village();
        PhoneSnapshot.VillageView village = v == null ? null : new PhoneSnapshot.VillageView(v.name(), v.dimension(), v.x(), v.y(), v.z(),
                v.radius(), v.hasChest(), distance(player, dimension, v.dimension(), v.x(), v.y(), v.z()));
        long now = mod.core().clock().now();
        List<PhoneSnapshot.CompanionView> companions = new ArrayList<>();
        for (Companion c : party.company().companions()) {
            UUID following = c.following();
            companions.add(new PhoneSnapshot.CompanionView(c.id().toString(), c.name(), c.female(), c.skinSeed(), c.profession().id(),
                    c.hearts(), CompanyService.band(c.hearts()), player.getUUID().equals(following), following != null && !player.getUUID().equals(following),
                    c.injured(now), c.injured(now) ? c.recoversAt() : 0,
                    c.lastDimension().isEmpty() ? -1 : distance(player, dimension, c.lastDimension(), c.lastX(), c.lastY(), c.lastZ())));
        }
        return new PhoneSnapshot.CompanyView(true, village, service.hireCost(party), service.settings().maxCompanions,
                service.settings().jobHearts, companions);
    }

    private static int distance(ServerPlayer player, String here, String dimension, int x, int y, int z) {
        if (!here.equals(dimension)) {
            return -1;
        }
        return (int) Math.sqrt(player.distanceToSqr(x + 0.5, y, z + 0.5));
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
