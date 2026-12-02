package com.chicoestudioso.caricraft.server.gadget;

import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.CaricraftCore;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.shop.AppCatalog;
import com.chicoestudioso.caricraft.menu.BatteryPackMenu;
import com.chicoestudioso.caricraft.menu.GigaconstructorMenu;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;

/** Abre el Gigaconstructor (desde el CariPhone, con una mesa de crafteo cerca) y el portabaterías. */
public final class Gigaconstructor {
    private Gigaconstructor() {
    }

    public static ActionResult open(CaricraftServer mod, ServerPlayer player) {
        CaricraftCore core = mod.core();
        if (!core.config().caritech.enabled) {
            return ActionResult.fail("mech_disabled");
        }
        Party party = core.partyOf(player.getUUID());
        if (!core.shop().hasApp(party, AppCatalog.GIGACONSTRUCTOR)) {
            return ActionResult.fail("app_locked", AppCatalog.GIGACONSTRUCTOR);
        }
        int range = core.config().caritech.gigaconstructorTableRange;
        BlockPos table = findTable(player, range);
        if (table == null) {
            return ActionResult.fail("giga_no_table", range);
        }
        var profile = core.onPlayerJoin(player.getUUID(), player.getGameProfile().getName());
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new GigaconstructorMenu(id, inventory, profile, mod::markDirty, table, range),
                Component.translatable("caricraft.gigaconstructor.title")));
        return null;
    }

    /** La mesa de crafteo más cercana a {@code range} bloques o menos. */
    static BlockPos findTable(ServerPlayer player, int range) {
        BlockPos center = player.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-range, -range, -range), center.offset(range, range, range))) {
            if (player.level().getBlockState(p).is(Blocks.CRAFTING_TABLE)) {
                double d = p.distToCenterSqr(player.position());
                if (d < bestDist && d <= (range + 0.5) * (range + 0.5)) {
                    bestDist = d;
                    best = p.immutable();
                }
            }
        }
        return best;
    }

    /** Abre el portabaterías que el jugador lleva en esa mano. */
    static void openPack(Player who, InteractionHand hand) {
        if (!(who instanceof ServerPlayer player)) {
            return;
        }
        int slot = hand == InteractionHand.OFF_HAND ? 40 : player.getInventory().selected;
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BatteryPackMenu(id, inventory, slot),
                Component.translatable("item.caricraft.battery_pack")));
    }
}
