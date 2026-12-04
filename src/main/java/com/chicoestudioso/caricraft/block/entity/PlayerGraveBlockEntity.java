package com.chicoestudioso.caricraft.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Lápida de un jugador: de quién es, cuándo murió y lo que llevaba encima, cada objeto con el hueco del inventario del que
 * salió (para devolverlo a su sitio). No es un contenedor: ni tolvas ni otros mods pueden sacar nada.
 */
public class PlayerGraveBlockEntity extends BlockEntity {
    /** Un objeto guardado y el hueco del inventario de donde salió ({@code -1} si no se sabe). */
    public record Entry(int slot, ItemStack stack) {
    }

    private UUID owner;
    private String ownerName = "";
    private long time;
    private final List<Entry> entries = new ArrayList<>();

    public PlayerGraveBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PLAYER_GRAVE, pos, state);
    }

    public UUID owner() {
        return owner;
    }

    public String ownerName() {
        return ownerName;
    }

    /** Cuándo murió (epoch ms). */
    public long time() {
        return time;
    }

    public int itemCount() {
        return entries.size();
    }

    public void fill(UUID owner, String ownerName, long time, List<Entry> items) {
        this.owner = owner;
        this.ownerName = ownerName == null ? "" : ownerName;
        this.time = time;
        entries.clear();
        items.stream().filter(e -> e.stack() != null && !e.stack().isEmpty()).forEach(entries::add);
        setChanged();
    }

    /** Saca todo lo guardado (la lápida queda vacía y, al quitarla, no suelta nada). */
    public List<Entry> take() {
        List<Entry> out = List.copyOf(entries);
        entries.clear();
        setChanged();
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.putString("OwnerName", ownerName);
        tag.putLong("Time", time);
        ListTag list = new ListTag();
        for (Entry entry : entries) {
            CompoundTag e = new CompoundTag();
            e.putInt("Slot", entry.slot());
            e.put("Item", entry.stack().save(registries));
            list.add(e);
        }
        tag.put("Items", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        time = tag.getLong("Time");
        entries.clear();
        ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            int slot = e.contains("Slot", Tag.TAG_INT) ? e.getInt("Slot") : -1;
            ItemStack.parse(registries, e.get("Item")).filter(stack -> !stack.isEmpty())
                    .ifPresent(stack -> entries.add(new Entry(slot, stack)));
        }
    }
}
