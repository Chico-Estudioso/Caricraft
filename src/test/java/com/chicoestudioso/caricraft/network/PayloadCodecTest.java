package com.chicoestudioso.caricraft.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.codec.ByteBufCodecs;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PayloadCodecTest {
    @Test
    void actionRoundTrip() {
        ByteBuf buf = Unpooled.buffer();
        PhoneActionPayload.CODEC.encode(buf, new PhoneActionPayload(PhoneAction.BUY_ITEM, "chronicles", ""));
        PhoneActionPayload decoded = PhoneActionPayload.CODEC.decode(buf);
        assertEquals(PhoneAction.BUY_ITEM, decoded.action());
        assertEquals("chronicles", decoded.arg1());
    }

    @Test
    void unknownActionIndexDecodesAsNull() {
        ByteBuf buf = Unpooled.buffer();
        ByteBufCodecs.VAR_INT.encode(buf, 9999);
        ByteBufCodecs.STRING_UTF8.encode(buf, "x");
        ByteBufCodecs.STRING_UTF8.encode(buf, "");
        assertNull(PhoneActionPayload.CODEC.decode(buf).action());
    }

    @Test
    void oversizedArgumentsAreRejected() {
        ByteBuf buf = Unpooled.buffer();
        ByteBufCodecs.VAR_INT.encode(buf, PhoneAction.ADD_NOTE.ordinal());
        ByteBufCodecs.STRING_UTF8.encode(buf, "x".repeat(PhoneActionPayload.MAX_ARG_LENGTH + 1));
        ByteBufCodecs.STRING_UTF8.encode(buf, "");
        assertThrows(RuntimeException.class, () -> PhoneActionPayload.CODEC.decode(buf));
    }

    @Test
    void notifyRoundTrip() {
        ByteBuf buf = Unpooled.buffer();
        PhoneNotifyPayload.CODEC.encode(buf, new PhoneNotifyPayload(true, "caricraft.result.purchased", List.of("explorer", "400")));
        PhoneNotifyPayload decoded = PhoneNotifyPayload.CODEC.decode(buf);
        assertEquals(List.of("explorer", "400"), decoded.args());
    }

    @Test
    void hudPayloadsRoundTrip() {
        ByteBuf buf = Unpooled.buffer();
        HudInfoPayload info = new HudInfoPayload(new net.minecraft.core.BlockPos(10, -60, 3000000), HudInfoPayload.BATTERY,
                750_000, 1_000_000, 0, 2048, -120, true, 0);
        HudInfoPayload.CODEC.encode(buf, info);
        assertEquals(info, HudInfoPayload.CODEC.decode(buf));

        ByteBuf probe = Unpooled.buffer();
        HudProbePayload.CODEC.encode(probe, new HudProbePayload(new net.minecraft.core.BlockPos(-5, 64, 7), 3));
        HudProbePayload decoded = HudProbePayload.CODEC.decode(probe);
        assertEquals(new net.minecraft.core.BlockPos(-5, 64, 7), decoded.pos());
        assertEquals(3, decoded.face());

        ByteBuf state = Unpooled.buffer();
        HudStatePayload.CODEC.encode(state, new HudStatePayload(true));
        assertEquals(true, HudStatePayload.CODEC.decode(state).enabled());
        assertEquals(HudInfoPayload.NONE, HudInfoPayload.none(net.minecraft.core.BlockPos.ZERO).kind());
        assertEquals(HudInfoPayload.Detail.NONE, info.detail());
    }

    @Test
    void toolBeltPayloadsRoundTrip() {
        ByteBuf buf = Unpooled.buffer();
        ToolBeltPayload.CODEC.encode(buf, new ToolBeltPayload(ToolBeltPayload.SWAP, 8));
        assertEquals(new ToolBeltPayload(ToolBeltPayload.SWAP, 8), ToolBeltPayload.CODEC.decode(buf));

        ByteBuf menu = Unpooled.buffer();
        com.chicoestudioso.caricraft.menu.ToolBeltMenu.Data data = new com.chicoestudioso.caricraft.menu.ToolBeltMenu.Data(-1, 9);
        com.chicoestudioso.caricraft.menu.ToolBeltMenu.Data.STREAM_CODEC.encode(menu, data);
        assertEquals(data, com.chicoestudioso.caricraft.menu.ToolBeltMenu.Data.STREAM_CODEC.decode(menu));
    }

    @Test
    void hudDetailRoundTrip() {
        ByteBuf buf = Unpooled.buffer();
        HudInfoPayload.Detail detail = new HudInfoPayload.Detail("caricraft.caritech.detail.wind", List.of("120", "117", "200", "92"));
        HudInfoPayload info = new HudInfoPayload(new net.minecraft.core.BlockPos(0, 120, 0), HudInfoPayload.GENERATOR,
                5000, 20_000, 23, 0, 23, true, 0, detail);
        HudInfoPayload.CODEC.encode(buf, info);
        HudInfoPayload decoded = HudInfoPayload.CODEC.decode(buf);
        assertEquals(info, decoded);
        assertEquals(List.of("120", "117", "200", "92"), decoded.detail().args());
        // Como mucho 8 argumentos; null es «sin dato».
        List<String> many = java.util.Collections.nCopies(12, "x");
        assertEquals(HudInfoPayload.Detail.MAX_ARGS, new HudInfoPayload.Detail("k", many).args().size());
        assertEquals(HudInfoPayload.Detail.NONE, new HudInfoPayload(net.minecraft.core.BlockPos.ZERO, 0, 0, 0, 0, 0, 0, false, 0, null).detail());
    }

    @Test
    void photoUploadChunksRespectTheLimit() {
        ByteBuf buf = Unpooled.buffer();
        byte[] chunk = new byte[PhotoUploadPayload.MAX_CHUNK];
        PhotoUploadPayload.CODEC.encode(buf, new PhotoUploadPayload(7, 0, 2, "Hola", chunk));
        assertEquals(true, buf.readableBytes() < 32_767, "debe caber en un paquete del cliente");
        PhotoUploadPayload decoded = PhotoUploadPayload.CODEC.decode(buf);
        assertEquals(7, decoded.uploadId());
        assertEquals(PhotoUploadPayload.MAX_CHUNK, decoded.chunk().length);
    }

    @Test
    void snapshotJsonRoundTrip() {
        PhoneSnapshot snapshot = new PhoneSnapshot(1, 123L, "uuid", 500, "classic", List.of("theme_ocean"),
                new PhoneSnapshot.PartyView("p", true, 2, List.of(new PhoneSnapshot.MemberView("u", "Alice", true, true)), 0),
                List.of(new PhoneSnapshot.AppView("explorer", "APP", "PARTY", 400, "AVAILABLE", List.of(), "minecraft:compass", 0xFF3A86FF, 0, 1)),
                List.of(new PhoneSnapshot.MissionView("walk", "INDIVIDUAL", "DAILY", "ACCEPTED", 25, false,
                        List.of(new PhoneSnapshot.ObjectiveView("TRAVEL", "", 1000, 250)), Map.of(), 999L, null, null)),
                List.of(), List.of(), new PhoneSnapshot.ExplorationView(3, 64, List.of("minecraft:plains")), Map.of("distance_m", 250L),
                List.of(), List.of(), false, true, false, true, false,
                new PhoneSnapshot.ChallengeView(true, false, true, false, false, 0, 3, 1, 30, 0, 0, 0, 0, 0, 2, 50, true, List.of(), 0, 1, true,
                        List.of(new PhoneSnapshot.CacheView("minecraft:overworld", 10.5, 64, -3.5, 2, false)), 230, 150, 315,
                        List.of(new PhoneSnapshot.ChestView("minecraft:overworld", 100.5, 70, -40.5, "GUARDIAN", true, 0, 2,
                                "cobblemon:machoke", 18, 3, 99L)),
                        new PhoneSnapshot.BossesView(5, 5, "zombie_king", 10, "spider_queen",
                                List.of(new PhoneSnapshot.BossRecordView(5, "zombie_king", 7L, "Alice & Bob")),
                                new PhoneSnapshot.BossFightView("zombie_king", 5, 80.5f, 144f, 1.5, 64, -2.5), 250),
                        new PhoneSnapshot.TierView(true, "nether", 0, 10, 0, 15, 3.15, 1.6, 1.5),
                        new PhoneSnapshot.PowerView(new PhoneSnapshot.PowerStep(4, 1.48, 1.32, 4, 4, 0, false, 0.08, 0.12, 1, 3),
                                new PhoneSnapshot.PowerStep(5, 1.6, 1.4, 5, 5, 0, false, 0.09, 0.15, 1, 4), 1.34, 1.42, 1, 2, 2, 3, 90,
                                false, 0),
                        new PhoneSnapshot.RatingView(true, -2, -8, 4, "dificil", "Alice", 0.16)),
                new PhoneSnapshot.MarketView(true, 1000L, List.of(new PhoneSnapshot.OfferView("iron", "minecraft:iron_ingot", 8, 30, 3, 3, "vanilla"))),
                new PhoneSnapshot.CobbleverseView(true, 12_300, true, true, 86_400_000L, true,
                        List.of(new PhoneSnapshot.CvOfferView("eevee_extremespeed", "cobblemon:premier_ball", null, 1, List.of("eevee"), 15,
                                false, 2, List.of("extremespeed"), 30_000, 0, 1)), true,
                        List.of(new PhoneSnapshot.SellView("u", "cobblemon:pidgey", "", 20, false, 93, 750, null, List.of("male"), 210)), 1, 10,
                        true, 1, 1, 4, new PhoneSnapshot.WonderView("cobblemon:eevee", List.of("shiny"), 12, true, "Bob", "cobblemon:pidgey", 5L),
                        new PhoneSnapshot.LuckView(
                                List.of(new PhoneSnapshot.CrateView("crate_poke", 8000, "cobblemon:poke_ball", 1, 10,
                                        List.of(new PhoneSnapshot.RewardView("pokemon", "POKEMON", "cobblemon:poke_ball", null, 1, 1,
                                                List.of("eevee"), 15, false, 2, "rare", 0.07)))),
                                new PhoneSnapshot.SlotsView(List.of(1000L, 5000L), 29, 30,
                                        List.of(new PhoneSnapshot.SymbolView("poke", "cobblemon:poke_ball", 4, 0.5)), 0.915),
                                List.of(new PhoneSnapshot.UpgradeView("shiny_charm", "shiny", 25_000, 0, 0.08)),
                                List.of(new PhoneSnapshot.FusionView("master_ball", List.of(new PhoneSnapshot.IngredientView("cobblemon:ultra_ball", 8)),
                                        20_000, "cobblemon:master_ball", 1, 0.1)),
                                new PhoneSnapshot.LuckResultView("spin", "", 9L, 0, null, List.of(), false, 0, List.of(5, 5, 5), 200_000, true)),
                        1, 2, new PhoneSnapshot.HealView(1500, 9L, true, false),
                        new PhoneSnapshot.HuntView(List.of(new PhoneSnapshot.HuntTargetView("TYPE", "water", 4, 2, false, 1000, 12)),
                                java.util.Map.of("Alice", 2, "Bob", 1), 3, true, false, false, 1, 4, false, 1500, 20, 2500, 30, 6000, 80),
                        new PhoneSnapshot.ExpeditionView(List.of(new PhoneSnapshot.DestinationView("cave", "minecraft:iron_pickaxe",
                                List.of("rock"), List.of("minecraft:coal"))),
                                List.of(new PhoneSnapshot.ExpTierView("journey", 4, 30, 3200, 35, 8, 1)), 3, 1,
                                List.of(new PhoneSnapshot.AwayView("cobblemon:geodude", List.of("male"), false, 20, "cave", 2, 4, 7700L, 96_000L,
                                        false)), 2),
                        new PhoneSnapshot.DexView(12, 40, 1, 0, List.of(new PhoneSnapshot.DexEntryView("cobblemon:magikarp", "Bob", 7, true, 255, 3L)),
                                List.of(), List.of(), List.of(new PhoneSnapshot.GoalView("shinies_1", "SHINIES", null, 1, 1, true, 50, 2000)),
                                java.util.Map.of("water", 9)),
                        List.of(new PhoneSnapshot.ShinyAlertView("cobblemon:gible", 22, "minecraft:overworld", 1.5, 70, -8.25, 99L, "Alice")),
                        true, 25, true, 60, new PhoneSnapshot.TrainerView(10, 4, 5, 25, true, 20, 12, 11, 12,
                                List.of(new PhoneSnapshot.TrainerEvView("0000-1", List.of(0, 252, 0, 0, 6, 252)))),
                        new PhoneSnapshot.BannerView("garchomp_extremespeed", "garchomp", "extremespeed", "jolly", List.of("attack", "speed"), 2, 61,
                                0.068, 60, 80, 19, 20, 20_000, 180_000, 0.1,
                                List.of(new PhoneSnapshot.BannerPrizeView("rare_candy", "rare", "cobblemon:rare_candy", 1, "", 0, 0)),
                                new PhoneSnapshot.BannerPullsView(5L, "garchomp_extremespeed",
                                        List.of(new PhoneSnapshot.BannerResultView("epic", "cobblemon:exp_candy_xl", 1, "", false)))),
                        new PhoneSnapshot.LeagueView("silver", 35, "league_level_cap", List.of("35", "30"), 30, false,
                                List.of(new PhoneSnapshot.LeagueTrainerView("silver_lia", "lia", "Lía", List.of("cobblemon:pidgeot"), true)),
                                List.of(new PhoneSnapshot.LeagueStandingView(1, "Alice", 7, 2, true)), 1, 7, 8, 3,
                                List.of(new PhoneSnapshot.LeagueMonView("cobblemon:charizard", 40, 35, 36, false)),
                                new PhoneSnapshot.LeagueRewardView(300, 5000, List.of("cobblemon:rare_candy*2")), 2, 14,
                                List.of(new PhoneSnapshot.LeagueTierView("silver", 35, new PhoneSnapshot.LeagueRewardView(40, 4000, List.of()),
                                        List.of(new PhoneSnapshot.LeagueRewardView(600, 20000, List.of("cobblemon:ability_capsule*1"))),
                                        new PhoneSnapshot.LeagueRewardView(150, 2000, List.of()))),
                                new PhoneSnapshot.LeagueRewardView(8, 1000, List.of()), new PhoneSnapshot.LeagueRewardView(4, 400, List.of()),
                                true, List.of(new PhoneSnapshot.LeagueTrainerView("silver_max", "max", "Max", List.of("cobblemon:onix"), false)),
                                24, 25, new PhoneSnapshot.LeagueRewardView(4, 800, List.of()), new PhoneSnapshot.LeagueRewardView(0, 200, List.of())),
                        new PhoneSnapshot.PcView(2, 30, List.of(new PhoneSnapshot.SellView("p", "cobblemon:geodude", "Roca", 31, false, 120, 2490,
                                "pastured", List.of(), 252))), List.of("u", "p"), 3660L),
                new PhoneSnapshot.CampView(new PhoneSnapshot.PositionView("", "", "minecraft:overworld", "", 1.5, 64, 2.5), 0, 30, false, 0,
                        new PhoneSnapshot.BiomeGpsView(true, new PhoneSnapshot.PositionView("", "", "minecraft:overworld", "minecraft:cherry_grove",
                                300.5, 80, 400.5), false, 1000L, 0, 4000, List.of("minecraft:cherry_grove", "minecraft:plains"))),
                new PhoneSnapshot.DuoTravelView(List.of(new PhoneSnapshot.PositionView("b0b", "Bob", "minecraft:the_nether",
                        "minecraft:crimson_forest", 10, 70, -3)), 0, 50, false,
                        new PhoneSnapshot.TravelView("Bob", "GO", 99L), null, 2, 60, 3),
                new PhoneSnapshot.LensView(true, -1, List.of(new PhoneSnapshot.PhotoView("0123456789abcdef", "Alice", 5L, "Hola", 256, 144)), 30, 1, 3),
                new PhoneSnapshot.BoxView(true, 3, 2),
                new PhoneSnapshot.RoutineView(
                        new PhoneSnapshot.StreakView(4, 9, true, true, false, true, true, false, 30, 15, 5, List.of(15L, 20L, 25L, 30L, 40L, 50L, 100L), 86_400_000L),
                        new PhoneSnapshot.WeeklyView("miners", "minecraft:diamond_pickaxe", "blocks_mined", 1500, 820, 1, 100, 300, 604_800_000L, 1.5, "MISSIONS"),
                        List.of(new PhoneSnapshot.MedalView("miner", "minecraft:iron_pickaxe", 2, 12_000, List.of(1_000L, 10_000L, 50_000L), List.of(25L, 75L, 200L))),
                        List.of(new PhoneSnapshot.BossRecordView(5, "zombie_king", 7L, "Alice & Bob"))),
                new PhoneSnapshot.SavingsView(1_020, 0.02, 40, 20, 30, 20, 100_000),
                new PhoneSnapshot.EliteView(true, true, 604_800_000L, List.of(new PhoneSnapshot.EliteOfferView("espada_netherita", "equipo",
                        "minecraft:netherite_sword", 1, 6500, 1, 1, List.of("minecraft:sharpness=5", "minecraft:mending=1"), "end", true, null),
                        new PhoneSnapshot.EliteOfferView("pocion_fuego", "especiales", "minecraft:potion", 3, 600, 3, 3, List.of(), "nether", false,
                                "minecraft:long_fire_resistance")),
                        new PhoneSnapshot.ExchangeView(true, 15, 8, 1000, 12, 8, 37, 25_000, 600, 120, 86_400_000L), 1),
                new PhoneSnapshot.TrashView(true, "carins", "minecraft:netherrack", 640, 5, 140, 150),
                new PhoneSnapshot.WorkshopView(true, 8, true, 12, false, 23, 40, 3, 1.0, true, false, List.of(
                        new PhoneSnapshot.WorkshopItem(4, "minecraft:diamond_sword", 1, List.of("minecraft:sharpness=3=1"),
                                List.of(), List.of(new PhoneSnapshot.WorkshopOption("minecraft:sharpness", 5, 4, 1, 3, false),
                                        new PhoneSnapshot.WorkshopOption("minecraft:mending", 1, 0, 4, 0, true)))),
                        new PhoneSnapshot.InfuserLock("caricraft.challenge.tier.nether", 10, "caricraft.challenge.tier.overworld", 4), 4.0, 15),
                new PhoneSnapshot.CompanyView(true, new PhoneSnapshot.VillageView("Villa Cari", "minecraft:overworld", 10, 64, -20, 48, true, 12),
                        200, 8, 10, List.of(new PhoneSnapshot.CompanionView("00000000-0000-0000-0000-000000000042", "Lucía", true, 77L, "farmer",
                                25, "acquaintance", false, true, false, 0, 30, 3, "funny", "Alex", true, false, 0, false, List.of(), 12, 7, 0)),
                        new PhoneSnapshot.TownView(true, "Alex", true, 1000L, 2, 4, 3, 5, 10, 15, 120, 4000, 0, 500, true, 8, 60, 3, 50, 0.1,
                                List.of(new PhoneSnapshot.DayLogView(20000, 40, 4, 12, 0)), List.of(new PhoneSnapshot.JobView("farmer", 2, 18)), "Sam",
                                new PhoneSnapshot.StoreView(3, 520, 40, 20000, 48, 72, 10, true)),
                        new PhoneSnapshot.FamilyView("Lucía", true, "00000000-0000-0000-0000-000000000042", 1000L,
                                List.of(new PhoneSnapshot.BabyView("00000000-0000-0000-0000-000000000043", "Leo", false, 5, "Alex & Lucía")),
                                "", "", 0, 1),
                        new PhoneSnapshot.ChatView(List.of(new PhoneSnapshot.ThreadView("village", "Villa Cari", true, 0, false, "", 0,
                                "caricraft.chat.event.payday", true, List.of("4", "40", "12"), "Lucía", 1000L, 2, false)), "village",
                                List.of(new PhoneSnapshot.MessageView("x", "Alex", false, true, "¡Hola!", List.of(), 999L)), List.of("Lucía")),
                        80, 8, true, 6, new PhoneSnapshot.DefenseView(true, 1, false, false, 0, 0, 9, true, false, 20,
                                List.of(new PhoneSnapshot.DefenderView("00000000-0000-0000-0000-000000000042", "Lucía", true, 18, 24, true, true,
                                        false, false, "", false)),
                                List.of(new PhoneSnapshot.BuildingView("graveyard", "minecraft:overworld", 10, 64, -20, true))),
                        new PhoneSnapshot.ManageView(true, List.of(new PhoneSnapshot.ResidentView("00000000-0000-0000-0000-000000000042", "Lucía",
                                true, "farmer", "farm", true, "hoe", "ok", "minecraft:overworld|1|64|2", true, false)),
                                List.of(new PhoneSnapshot.PlaceView("farm|minecraft:overworld|5|64|5", "farm", "minecraft:overworld", 5, 64, 5, true,
                                        2, 8, 40, 1, 300)),
                                List.of(new PhoneSnapshot.BedView("minecraft:overworld|1|64|2", 1, 64, 2, "Lucía")), List.of("farm", "house"),
                                true, List.of(new PhoneSnapshot.CandidateView("00000000-0000-0000-0000-000000000044", "Hugo", false, 5L, "fisher",
                                        "shy", 45, "looking", List.of("home"), 4, 2, 0)), 250, 3),
                        new PhoneSnapshot.CommerceView(false, 100, 200, List.of(new PhoneSnapshot.StallView("00000000-0000-0000-0000-000000000042",
                                "Lucía", true, "farmer", 15, List.of(new PhoneSnapshot.GoodView("minecraft:bread", 6, 10, 12, 2)))), true, 300, 1.2,
                                List.of("minecraft:wheat=3.6"), true, 12000, true,
                                List.of(new PhoneSnapshot.BlackOfferView("book", "minecraft:enchanted_book", 1, 510, 600, "minecraft:sharpness=6", false)), 2)),
                new PhoneSnapshot.MechView(true, true, true, 3, 1, 3, 3, 40, 20, 280, 150, 20, Map.of("sword", 4, "pickaxe", -1),
                        List.of(new PhoneSnapshot.MechItem(0, "minecraft:diamond_sword", "sword", true, true, false, 4,
                                List.of("damage:rare", "crit:epic"), List.of("reach:common", "lifesteal:rare", "damage:legendary"), 2, 8, 9, "red"))),
                new PhoneSnapshot.CaritechView(true, true, List.of(new PhoneSnapshot.MinterView("minecraft:overworld|1|64|2",
                        "minecraft:overworld", 1, 64, 2, "Alice", true, 12, 147, 512, true)), 2),
                new PhoneSnapshot.ClubView("open", 3, 3, 10, 500, 1200, 1500, 4, 6,
                        List.of(new PhoneSnapshot.ClubTrainerView("c1", "Lola", true, 22, List.of(new PhoneSnapshot.ClubMonView("cobblemon:squirtle",
                                22, 60, List.of("water"))), 3, 1, 276, false)),
                        List.of(new PhoneSnapshot.ClubCandidateView("c2", "Pepe", false)),
                        List.of(new PhoneSnapshot.ClubMatchView(0, "c1", "Lola", 22, List.of(new PhoneSnapshot.ClubMonView("cobblemon:squirtle",
                                22, 60, List.of("water"))), "Bruno", 3, List.of(new PhoneSnapshot.ClubMonView("cobblemon:charmander", 21, 55,
                                List.of("fire"))), 21, 180, 200, -1, "", 0, 0)),
                        List.of("cobblemon:squirtle", "cobblemon:pikachu"),
                        new PhoneSnapshot.ClubReplayView(7L, "Lola", "Bruno", 3, List.of(new PhoneSnapshot.ClubMonView("cobblemon:squirtle", 22, 60,
                                List.of("water"))), List.of(new PhoneSnapshot.ClubMonView("cobblemon:charmander", 21, 55, List.of("fire"))),
                                List.of(new PhoneSnapshot.ClubEventView("MOVE", 0, 0, "water_gun", "water", 31, 24, 55, 1, false)), 0, "home", 100,
                                180, true)),
                new PhoneSnapshot.CommunalView("ok", "Villa Cari", 2, 1000, 70, List.of(
                        new PhoneSnapshot.CommunalItemView("minecraft:wheat", "minecraft:wheat", 64, ""),
                        new PhoneSnapshot.CommunalItemView("minecraft:enchanted_book#1a2b", "minecraft:enchanted_book", 6,
                                "{components:{\"minecraft:stored_enchantments\":{levels:{\"minecraft:mending\":1}}},count:1,id:\"minecraft:enchanted_book\"}"))),
                new PhoneSnapshot.ForeignView(true, 10, 0, false, 2500, 2500,
                        List.of(new PhoneSnapshot.ForeignLotView("minecraft:iron_ingot", 8, 27, 21, 24, false),
                                new PhoneSnapshot.ForeignLotView("oritech:raw_platinum", 8, 0, 36, 36, true))),
                new PhoneSnapshot.XpBankView(true, 1395, 30, 12, 312, 2_000_000_000L, 1500, 105),
                new PhoneSnapshot.GravesView(true, false, true, List.of(new PhoneSnapshot.GraveEntryView("Alice", true, "minecraft:the_nether",
                        12, 40, -7, 1_700_000_000_000L, 23))),
                List.of());
        PhoneSnapshot decoded = PhoneSnapshot.fromJson(snapshot.toJson());
        assertEquals(snapshot, decoded);

        // Snapshot por partes: lo que no viene se toma del anterior.
        com.google.gson.JsonObject json = com.google.gson.JsonParser.parseString(snapshot.toJson()).getAsJsonObject();
        json.remove("market");
        json.remove("club");
        com.google.gson.JsonArray partial = new com.google.gson.JsonArray();
        partial.add("market");
        partial.add("club");
        json.add("partial", partial);
        json.addProperty("balance", 900);
        PhoneSnapshot incoming = PhoneSnapshot.fromJson(json.toString());
        assertEquals(List.of("market", "club"), incoming.partial());
        assertEquals(null, incoming.market());
        PhoneSnapshot merged = incoming.withPrevious(snapshot);
        assertEquals(snapshot.market(), merged.market());
        assertEquals(snapshot.club(), merged.club());
        assertEquals(900, merged.balance());
        assertEquals(List.of(), merged.partial());
        // Sin anterior se queda como ha llegado.
        assertEquals(incoming, incoming.withPrevious(null));
        // Una parte que viene vacía de verdad (no está en «partial») no se rellena.
        json.add("partial", new com.google.gson.JsonArray());
        assertEquals(null, PhoneSnapshot.fromJson(json.toString()).withPrevious(snapshot).market());
    }
}
