package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.caritech.MinterRules;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.server.CaricraftServer;
import com.chicoestudioso.caricraft.server.caritech.CaritechText;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/**
 * Acuñadora de Caritech: gasta mucha energía y la convierte en Carins poco a poco. Lo acuñado se queda dentro (hasta
 * {@code minterMaxDays} días) y solo se recoge de noche, con clic derecho o desde la app Acuñadoras. Es del dúo de quien la
 * pone; cada dúo puede tener {@code mintersPerParty}. Ver docs/CARITECH.md.
 */
public class MinterBlockEntity extends WorkerBlockEntity {
    private UUID placer;
    private long progress;
    private long minted;
    private boolean working;
    /** Día de Minecraft del tope diario y Carins acuñados ese día. */
    private long capDay = Long.MIN_VALUE;
    private long mintedToday;

    public MinterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MINTER, pos, state, 200_000, 8_192);
    }

    private static CaricraftConfig.CaritechConfig cfg() {
        return rules().config();
    }

    public long minted() {
        return minted;
    }

    public UUID placer() {
        return placer;
    }

    /** E por tick que gasta ahora (con las mejoras de velocidad). */
    public long rate() {
        return rules().boosted(cfg().minterRate, speedUpgrades);
    }

    /** Carins que caben dentro. */
    public long cap() {
        return MinterRules.cap(rate(), cfg().minterEnergyPerCarin, cfg().minterMaxDays);
    }

    public boolean working() {
        return working;
    }

    /** Clave de posición para el tope por dúo. */
    public String key() {
        return level == null ? "" : level.dimension().location() + "|" + worldPosition.getX() + "|" + worldPosition.getY() + "|" + worldPosition.getZ();
    }

    /** Carins acuñados hoy (para el tope diario). */
    public long mintedToday() {
        return level != null && capDay == MinterRules.day(level.getDayTime()) ? mintedToday : 0;
    }

    @Override
    protected void work(ServerLevel level) {
        long day = MinterRules.day(level.getDayTime());
        if (day != capDay) {
            capDay = day;
            mintedToday = 0;
            setChanged();
        }
        long cap = cap();
        // Con el tope diario lleno no gasta energía: sigue al día siguiente.
        if (minted >= cap || MinterRules.dailyRoom(cfg().minterDailyCap, mintedToday) <= 0) {
            working = false;
            return;
        }
        long use = draw(rate());
        working = use > 0;
        if (use > 0) {
            long[] result = MinterRules.mint(progress, use, MinterRules.moonFactor(level.getMoonPhase()), cfg().minterEnergyPerCarin);
            progress = result[0];
            long gained = Math.min(result[1], MinterRules.dailyRoom(cfg().minterDailyCap, mintedToday));
            gained = Math.min(gained, cap - minted);
            minted += gained;
            mintedToday += gained;
        }
    }

    @Override
    public boolean onPlaced(ServerPlayer player) {
        CaricraftServer mod = CaricraftServer.get();
        placer = player.getUUID();
        setChanged();
        if (mod == null) {
            return true;
        }
        Party party = mod.core().partyOf(player.getUUID());
        int count = 0;
        for (UUID member : party.members()) {
            PlayerProfile profile = mod.core().state().profiles().get(member);
            if (profile != null) {
                count += profile.minters().size();
            }
        }
        int max = cfg().mintersPerParty;
        if (count >= max) {
            player.displayClientMessage(Component.translatable("caricraft.caritech.minter.too_many", max).withStyle(ChatFormatting.RED), true);
            return false;
        }
        mod.core().onPlayerJoin(player.getUUID(), player.getGameProfile().getName()).minters().add(key());
        mod.markDirty();
        return true;
    }

    @Override
    public void onRemoved(ServerLevel level) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod != null && placer != null) {
            PlayerProfile profile = mod.core().state().profiles().get(placer);
            if (profile != null && profile.minters().remove(key())) {
                mod.markDirty();
            }
        }
    }

    /** Si el jugador es del dúo de quien la puso. */
    public boolean ownedBy(CaricraftServer mod, UUID player) {
        if (placer == null) {
            return true;
        }
        Party party = mod.core().partyOf(player);
        return party != null && party.members().contains(placer);
    }

    /** Resultado de recoger: lo recogido (mayor que 0), vacía (0), de día (-1) o de otro dúo (-2). */
    public static final long NOT_YOURS = -2;
    public static final long DAYTIME = -1;

    /** Recoge lo acuñado (solo de noche y solo el dúo dueño) al monedero del dúo. */
    public long collect(CaricraftServer mod, ServerPlayer player) {
        if (!ownedBy(mod, player.getUUID())) {
            return NOT_YOURS;
        }
        if (!MinterRules.night(level.getDayTime())) {
            return DAYTIME;
        }
        if (minted <= 0) {
            return 0;
        }
        long amount = minted;
        Party party = mod.core().partyOf(player.getUUID());
        if (mod.core().economy().credit(party.wallet(), amount, "caritech_minter", key(), null) != EconomyService.Result.OK) {
            return 0;
        }
        minted = 0;
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.2F);
        mod.markDirty();
        return amount;
    }

    @Override
    public void useEmpty(ServerPlayer player) {
        CaricraftServer mod = CaricraftServer.get();
        if (mod == null || minted <= 0) {
            player.displayClientMessage(info(), true);
            return;
        }
        long result = collect(mod, player);
        if (result > 0) {
            player.displayClientMessage(Component.translatable("caricraft.caritech.minter.collected", result).withStyle(ChatFormatting.GOLD), true);
            mod.sendPartySnapshots(player.getUUID());
        } else if (result == NOT_YOURS) {
            player.displayClientMessage(Component.translatable("caricraft.caritech.minter.not_yours").withStyle(ChatFormatting.RED), true);
        } else {
            player.displayClientMessage(info(), true);
        }
    }

    @Override
    public Component info() {
        double moon = level == null ? 1.0 : MinterRules.moonFactor(level.getMoonPhase());
        MutableComponent text = Component.translatable("block.caricraft.minter").withStyle(ChatFormatting.GOLD)
                .append(Component.translatable("caricraft.caritech.info.minter", CaritechText.number(minted), CaritechText.number(cap()),
                        CaritechText.number(working ? rate() : 0), CaritechText.number(energy.amount), CaritechText.number(energy.capacity),
                        moon == 1.0 ? "1" : moon > 1 ? "1,5" : "0,5", speedUpgrades, rules().config().upgradeMax).withStyle(ChatFormatting.WHITE));
        if (cfg().minterDailyCap > 0) {
            text.append(Component.literal(" · ").withStyle(ChatFormatting.GRAY)).append(Component.translatable("caricraft.caritech.minter.today",
                    mintedToday(), cfg().minterDailyCap).withStyle(ChatFormatting.YELLOW));
        }
        boolean night = level != null && MinterRules.night(level.getDayTime());
        text.append(Component.literal(" · ").withStyle(ChatFormatting.GRAY)).append(Component.translatable(night
                ? "caricraft.caritech.minter.night" : "caricraft.caritech.minter.wait").withStyle(ChatFormatting.AQUA));
        return text;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (placer != null) {
            tag.putUUID("Placer", placer);
        }
        tag.putLong("Progress", progress);
        tag.putLong("Minted", minted);
        tag.putLong("CapDay", capDay);
        tag.putLong("MintedToday", mintedToday);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        placer = tag.hasUUID("Placer") ? tag.getUUID("Placer") : null;
        progress = tag.getLong("Progress");
        minted = tag.getLong("Minted");
        capDay = tag.contains("CapDay") ? tag.getLong("CapDay") : Long.MIN_VALUE;
        mintedToday = tag.getLong("MintedToday");
    }
}
