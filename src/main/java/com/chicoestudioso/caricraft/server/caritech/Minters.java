package com.chicoestudioso.caricraft.server.caritech;

import com.chicoestudioso.caricraft.block.entity.MinterBlockEntity;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.caritech.MinterRules;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.network.PhoneSnapshot;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** App Acuñadoras: las del dúo, lo que tienen dentro y recogerlo de noche desde el CariPhone. */
public final class Minters {
    private Minters() {
    }

    private record Where(ServerLevel level, BlockPos pos, String dimension) {
    }

    private static Where parse(CaricraftServer mod, String key) {
        String[] parts = key.split("\\|");
        if (parts.length != 4) {
            return null;
        }
        ResourceLocation dimension = ResourceLocation.tryParse(parts[0]);
        if (dimension == null) {
            return null;
        }
        try {
            BlockPos pos = new BlockPos(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
            return new Where(mod.server().getLevel(ResourceKey.create(Registries.DIMENSION, dimension)), pos, parts[0]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static MinterBlockEntity find(Where where) {
        if (where == null || where.level() == null || !where.level().isLoaded(where.pos())) {
            return null;
        }
        return where.level().getBlockEntity(where.pos()) instanceof MinterBlockEntity minter ? minter : null;
    }

    public static PhoneSnapshot.CaritechView view(CaricraftServer mod, ServerPlayer player, Party party) {
        var cfg = mod.core().config().caritech;
        if (!cfg.enabled || party == null) {
            return new PhoneSnapshot.CaritechView(false, false, List.of(), 0);
        }
        List<PhoneSnapshot.MinterView> minters = new ArrayList<>();
        for (UUID member : party.members()) {
            PlayerProfile profile = mod.core().state().profiles().get(member);
            if (profile == null) {
                continue;
            }
            for (String key : profile.minters()) {
                Where where = parse(mod, key);
                if (where == null) {
                    continue;
                }
                MinterBlockEntity minter = find(where);
                minters.add(new PhoneSnapshot.MinterView(key, where.dimension(), where.pos().getX(), where.pos().getY(), where.pos().getZ(),
                        profile.name(), minter != null, minter == null ? 0 : minter.minted(), minter == null ? 0 : minter.cap(),
                        minter == null ? 0 : minter.rate(), minter != null && minter.working()));
            }
        }
        return new PhoneSnapshot.CaritechView(true, MinterRules.night(player.serverLevel().getDayTime()), minters, cfg.mintersPerParty);
    }

    public static ActionResult collect(CaricraftServer mod, ServerPlayer player, String key) {
        Party party = mod.core().partyOf(player.getUUID());
        boolean ours = party.members().stream().map(m -> mod.core().state().profiles().get(m))
                .anyMatch(p -> p != null && p.minters().contains(key));
        if (!ours) {
            return ActionResult.fail("invalid_request");
        }
        MinterBlockEntity minter = find(parse(mod, key));
        if (minter == null) {
            return ActionResult.fail("minter_unloaded");
        }
        long result = minter.collect(mod, player);
        if (result == MinterBlockEntity.DAYTIME) {
            return ActionResult.fail("minter_daytime");
        }
        if (result <= 0) {
            return ActionResult.fail("minter_empty");
        }
        return ActionResult.ok("minter_collected", result);
    }
}
