package com.chicoestudioso.caricraft.block.entity;

import com.chicoestudioso.caricraft.block.CaritechFurnaceBlock;
import com.chicoestudioso.caricraft.core.caritech.FurnaceFunction;
import com.chicoestudioso.caricraft.core.caritech.FurnaceRules;
import com.chicoestudioso.caricraft.core.caritech.FurnaceTier;
import com.chicoestudioso.caricraft.core.energy.UpgradeKind;
import com.chicoestudioso.caricraft.item.CaritechItems;
import com.chicoestudioso.caricraft.item.FurnaceKitItem;
import com.chicoestudioso.caricraft.item.FurnaceModuleItem;
import com.chicoestudioso.caricraft.item.UpgradeItem;
import com.chicoestudioso.caricraft.item.WrenchItem;
import com.chicoestudioso.caricraft.menu.CaritechFurnaceMenu;
import com.chicoestudioso.caricraft.server.caritech.CaritechText;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.LimitingEnergyStorage;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Horno de Caritech (estilo Iron Furnaces, con arte y reglas propias). Sin módulo de función funde un objeto cada vez con
 * combustible, más rápido según el nivel; con el <b>módulo de fábrica</b> funde en varias líneas a la vez con energía (sin
 * combustible) y reparte solo la entrada entre las líneas; con el <b>módulo generador</b> quema el combustible y da energía.
 * Admite módulos de velocidad, eficiencia y capacidad. Huecos: 0 combustible, 1-8 entradas y 9-16 salidas; funciona con
 * tolvas (arriba las entradas, los lados el combustible o, en fábrica, las entradas; abajo las salidas).
 */
public class CaritechFurnaceBlockEntity extends WorkerBlockEntity implements WorldlyContainer, MenuProvider {
    public static final int FUEL = 0;
    public static final int INPUT = 1;
    public static final int OUTPUT = INPUT + FurnaceTier.MAX_LANES;
    public static final int SIZE = OUTPUT + FurnaceTier.MAX_LANES;
    public static final long BASE_CAPACITY = 50_000;
    public static final long MAX_INSERT = 8192;
    public static final long MAX_OUTPUT = GeneratorBlockEntity.OUTPUT;
    /** Datos que se mandan a la pantalla (ver {@link CaritechFurnaceMenu}). */
    public static final int DATA_COUNT = 21;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final double[] progress = new double[FurnaceTier.MAX_LANES];
    @SuppressWarnings("unchecked")
    private final RecipeHolder<SmeltingRecipe>[] recipes = new RecipeHolder[FurnaceTier.MAX_LANES];
    private final Map<Item, Boolean> smeltable = new HashMap<>();
    private final EnergyStorage output = new LimitingEnergyStorage(energy, 0, MAX_OUTPUT);
    private final int offset;
    private FurnaceFunction function = FurnaceFunction.FUEL;
    /** Ticks de combustible que quedan y los del último combustible (para la llama). */
    private double burnLeft;
    private int burnTotal;
    private float experience;
    /** Lo del último tick: E usada (fábrica) o generada (generador) y líneas que fundieron. */
    private long lastRate;
    private int working;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return dataValue(index);
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public CaritechFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CARITECH_FURNACE, pos, state, BASE_CAPACITY, MAX_INSERT);
        this.offset = Math.floorMod(pos.hashCode(), 10);
        applyRates();
    }

    public FurnaceTier tier() {
        return getBlockState().getBlock() instanceof CaritechFurnaceBlock furnace ? furnace.tier() : FurnaceTier.COPPER;
    }

    public FurnaceFunction function() {
        return function;
    }

    public long lastRate() {
        return lastRate;
    }

    private static FurnaceRules furnaceRules() {
        return new FurnaceRules(rules());
    }

    /** Líneas que funden ahora (según el módulo de función). */
    public int activeLanes() {
        return FurnaceRules.lanes(tier(), function);
    }

    // ------------------------------------------------------------------ módulos

    @Override
    public boolean accepts(UpgradeKind kind) {
        return kind != UpgradeKind.RANGE;
    }

    /** Pone el módulo de fábrica o el generador. Devuelve si cabía (solo cabe uno). */
    public boolean setFunction(FurnaceFunction next) {
        if (function != FurnaceFunction.FUEL || next == FurnaceFunction.FUEL) {
            return false;
        }
        function = next;
        java.util.Arrays.fill(progress, 0);
        applyRates();
        setChanged();
        return true;
    }

    @Override
    public List<ItemStack> takeUpgrades() {
        List<ItemStack> taken = new java.util.ArrayList<>(super.takeUpgrades());
        if (function != FurnaceFunction.FUEL) {
            taken.add(new ItemStack(function == FurnaceFunction.FACTORY ? CaritechItems.FACTORY_MODULE : CaritechItems.GENERATOR_MODULE));
            function = FurnaceFunction.FUEL;
            java.util.Arrays.fill(progress, 0);
            applyRates();
            setChanged();
        }
        return taken;
    }

    /** La energía entra (fábrica), sale (generador) o nada (con combustible). */
    private void applyRates() {
        switch (function) {
            case FACTORY -> energy.setRates(MAX_INSERT, 0);
            case GENERATOR -> energy.setRates(0, MAX_OUTPUT);
            case FUEL -> energy.setRates(0, 0);
        }
    }

    @Override
    public EnergyStorage sideStorage(Direction side) {
        return switch (function) {
            case FACTORY -> super.sideStorage(side);
            case GENERATOR -> output;
            case FUEL -> null;
        };
    }

    // ------------------------------------------------------------------ trabajo

    @Override
    protected void work(ServerLevel level) {
        FurnaceTier tier = tier();
        FurnaceRules rules = furnaceRules();
        boolean lit = switch (function) {
            case FUEL -> tickFuel(level, tier, rules);
            case FACTORY -> tickFactory(level, tier, rules);
            case GENERATOR -> tickGenerator(level, tier, rules);
        };
        BlockState state = getBlockState();
        if (state.hasProperty(CaritechFurnaceBlock.LIT) && state.getValue(CaritechFurnaceBlock.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(CaritechFurnaceBlock.LIT, lit), Block.UPDATE_ALL);
        }
    }

    private boolean tickFuel(ServerLevel level, FurnaceTier tier, FurnaceRules rules) {
        working = 0;
        lastRate = 0;
        RecipeHolder<SmeltingRecipe> recipe = recipe(level, 0);
        boolean can = recipe != null && fits(level, 0, recipe);
        if (burnLeft <= 0 && can && burnFuel()) {
            setChanged();
        }
        if (burnLeft <= 0) {
            if (progress[0] > 0) {
                progress[0] = Math.max(0, progress[0] - 2);
            }
            return false;
        }
        burnLeft = Math.max(0, burnLeft - rules.fuelPerTick(tier, speedUpgrades, efficiencyUpgrades));
        if (can) {
            advance(level, 0, recipe, rules.speed(tier, speedUpgrades));
            working = 1;
        }
        setChanged();
        return true;
    }

    private boolean tickFactory(ServerLevel level, FurnaceTier tier, FurnaceRules rules) {
        working = 0;
        long used = 0;
        int lanes = tier.lanes();
        if (level.getGameTime() % 10 == offset) {
            balance(lanes);
        }
        double speed = rules.speed(tier, speedUpgrades);
        for (int lane = 0; lane < lanes; lane++) {
            RecipeHolder<SmeltingRecipe> recipe = recipe(level, lane);
            if (recipe == null || !fits(level, lane, recipe)) {
                progress[lane] = 0;
                continue;
            }
            int cook = Math.max(1, recipe.value().getCookingTime());
            double step = Math.min(speed, cook - progress[lane]);
            long need = rules.energyForStep(step, efficiencyUpgrades);
            if (energy.amount < need) {
                continue;
            }
            energy.set(energy.amount - need);
            used += need;
            advance(level, lane, recipe, step);
            working++;
        }
        lastRate = used;
        if (used > 0) {
            setChanged();
        }
        return working > 0;
    }

    private boolean tickGenerator(ServerLevel level, FurnaceTier tier, FurnaceRules rules) {
        working = 0;
        lastRate = 0;
        boolean room = energy.amount < energy.capacity;
        if (burnLeft <= 0 && room && burnFuel()) {
            setChanged();
        }
        boolean burning = burnLeft > 0 && room;
        if (burning) {
            burnLeft = Math.max(0, burnLeft - rules.fuelPerTick(tier, speedUpgrades, efficiencyUpgrades));
            lastRate = rules.generatorRate(tier, speedUpgrades);
            energy.add(lastRate);
            setChanged();
        }
        if (energy.amount > 0) {
            for (Direction side : Direction.values()) {
                if (energy.amount <= 0) {
                    break;
                }
                pushTo(level, side, output, MAX_OUTPUT);
            }
        }
        return burning;
    }

    /** Enciende el siguiente combustible del hueco. Devuelve si había. */
    private boolean burnFuel() {
        ItemStack fuel = items.get(FUEL);
        int burn = burnTime(fuel);
        if (burn <= 0) {
            return false;
        }
        burnLeft += burn;
        burnTotal = burn;
        Item item = fuel.getItem();
        fuel.shrink(1);
        if (fuel.isEmpty()) {
            Item remainder = item.getCraftingRemainingItem();
            items.set(FUEL, remainder == null ? ItemStack.EMPTY : new ItemStack(remainder));
        }
        return true;
    }

    /** Ticks que quema un combustible (0 si no lo es). Usa el registro de Fabric: vale para los combustibles de otros mods. */
    public static int burnTime(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        Integer time = FuelRegistry.INSTANCE.get(stack.getItem());
        return time == null ? 0 : Math.max(0, time);
    }

    public static boolean isFuel(ItemStack stack) {
        return burnTime(stack) > 0;
    }

    /** La receta de horno de lo que hay en la entrada de la línea, o {@code null}. */
    private RecipeHolder<SmeltingRecipe> recipe(Level level, int lane) {
        ItemStack input = items.get(INPUT + lane);
        if (input.isEmpty()) {
            recipes[lane] = null;
            return null;
        }
        RecipeHolder<SmeltingRecipe> found = level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(input), level, recipes[lane]).orElse(null);
        recipes[lane] = found;
        return found;
    }

    /** Si el resultado cabe en la salida de la línea. */
    private boolean fits(Level level, int lane, RecipeHolder<SmeltingRecipe> recipe) {
        ItemStack result = recipe.value().getResultItem(level.registryAccess());
        if (result.isEmpty()) {
            return false;
        }
        ItemStack out = items.get(OUTPUT + lane);
        return out.isEmpty() || ItemStack.isSameItemSameComponents(out, result) && out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    private void advance(Level level, int lane, RecipeHolder<SmeltingRecipe> recipe, double step) {
        int cook = Math.max(1, recipe.value().getCookingTime());
        progress[lane] += step;
        if (progress[lane] + 1e-9 < cook) {
            return;
        }
        progress[lane] = 0;
        ItemStack input = items.get(INPUT + lane);
        ItemStack result = recipe.value().assemble(new SingleRecipeInput(input), level.registryAccess());
        ItemStack out = items.get(OUTPUT + lane);
        if (out.isEmpty()) {
            items.set(OUTPUT + lane, result.copy());
        } else {
            out.grow(result.getCount());
        }
        input.shrink(1);
        experience += recipe.value().getExperience();
        setChanged();
    }

    /** Reparte la entrada entre las líneas vacías (módulo de fábrica). */
    private void balance(int lanes) {
        Object[] kinds = new Object[lanes];
        int[] counts = new int[lanes];
        for (int lane = 0; lane < lanes; lane++) {
            ItemStack stack = items.get(INPUT + lane);
            kinds[lane] = stack.isEmpty() ? null : stack.getItem();
            counts[lane] = stack.getCount();
        }
        for (FurnaceRules.Move move : FurnaceRules.balance(kinds, counts)) {
            items.set(INPUT + move.to(), items.get(INPUT + move.from()).split(move.amount()));
        }
    }

    // ------------------------------------------------------------------ experiencia

    /** Da la experiencia guardada (al sacar lo fundido desde la pantalla). */
    public void popExperience(ServerPlayer player) {
        dropExperience(player.serverLevel(), player.position());
    }

    private void dropExperience(ServerLevel level, Vec3 at) {
        int amount = Mth.floor(experience);
        float fraction = Mth.frac(experience);
        if (fraction > 0 && level.random.nextFloat() < fraction) {
            amount++;
        }
        experience = 0;
        if (amount > 0) {
            ExperienceOrb.award(level, at, amount);
        }
        setChanged();
    }

    /**
     * Antes de cambiarlo por el horno del nivel siguiente: guarda todo y lo vacía (para que al quitarlo no suelte ni los
     * objetos ni la experiencia, que pasan al nuevo).
     */
    public CompoundTag detachForUpgrade(HolderLookup.Provider registries) {
        CompoundTag saved = saveWithoutMetadata(registries);
        items.clear();
        experience = 0;
        return saved;
    }

    @Override
    public void onRemoved(ServerLevel level) {
        dropExperience(level, Vec3.atCenterOf(worldPosition));
    }

    // ------------------------------------------------------------------ jugador

    /** Lo que se pone con clic derecho en vez de abrir la pantalla. */
    private static boolean tool(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof UpgradeItem || item instanceof FurnaceModuleItem || item instanceof FurnaceKitItem || item instanceof WrenchItem;
    }

    @Override
    public boolean acceptsOnClient(ItemStack stack) {
        return !tool(stack);
    }

    @Override
    public boolean useHeld(ServerPlayer player, ItemStack stack) {
        if (tool(stack)) {
            return false;
        }
        player.openMenu(this);
        return true;
    }

    @Override
    public void useEmpty(ServerPlayer player) {
        player.openMenu(this);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CaritechFurnaceMenu(id, inventory, this, data);
    }

    /** Lo que enseña la pantalla: con combustible, los ticks por objeto; si no, la E/t que gasta o genera. */
    private long screenRate() {
        return function == FurnaceFunction.FUEL ? furnaceRules().realTicks(tier(), speedUpgrades, FurnaceTier.VANILLA_TICKS) : lastRate;
    }

    /** Datos para la pantalla; los números grandes van en dos mitades de 16 bits. */
    private int dataValue(int index) {
        return switch (index) {
            case 0 -> (int) (energy.amount & 0xFFFF);
            case 1 -> (int) ((energy.amount >> 16) & 0xFFFF);
            case 2 -> (int) (energy.capacity & 0xFFFF);
            case 3 -> (int) ((energy.capacity >> 16) & 0xFFFF);
            case 4 -> burnTotal <= 0 || burnLeft <= 0 ? 0 : (int) Math.min(1000, Math.ceil(burnLeft * 1000 / burnTotal));
            case 5 -> function.ordinal();
            case 6 -> activeLanes();
            case 7 -> tier().ordinal();
            case 8 -> speedUpgrades;
            case 9 -> efficiencyUpgrades;
            case 10 -> capacityUpgrades;
            case 19 -> (int) (screenRate() & 0xFFFF);
            case 20 -> (int) ((screenRate() >> 16) & 0xFFFF);
            default -> {
                int lane = index - 11;
                if (lane < 0 || lane >= FurnaceTier.MAX_LANES) {
                    yield 0;
                }
                RecipeHolder<SmeltingRecipe> recipe = recipes[lane];
                int cook = recipe == null ? FurnaceTier.VANILLA_TICKS : Math.max(1, recipe.value().getCookingTime());
                yield (int) Math.min(1000, progress[lane] * 1000 / cook);
            }
        };
    }

    // ------------------------------------------------------------------ información

    @Override
    public Component info() {
        return CaritechText.machine(this, getBlockState().getBlock().getName(), hudDetail());
    }

    @Override
    public Component hudDetail() {
        return switch (function) {
            case FUEL -> Component.translatable(working > 0 ? "caricraft.caritech.detail.furnace_fuel_on" : "caricraft.caritech.detail.furnace_fuel_off");
            case FACTORY -> Component.translatable("caricraft.caritech.detail.furnace_factory", working, tier().lanes());
            case GENERATOR -> Component.translatable("caricraft.caritech.detail.furnace_generator", lastRate);
        };
    }

    // ------------------------------------------------------------------ inventario (tolvas y tuberías)

    private static final int[] ALL_OUTPUTS = range(OUTPUT, FurnaceTier.MAX_LANES, true);
    private static final int[] FUEL_ONLY = {FUEL};

    private static int[] range(int start, int count, boolean withFuel) {
        int[] slots = new int[count + (withFuel ? 1 : 0)];
        for (int i = 0; i < count; i++) {
            slots[i] = start + i;
        }
        if (withFuel) {
            slots[count] = FUEL;
        }
        return slots;
    }

    private int[] inputs() {
        return range(INPUT, Math.max(1, activeLanes()), false);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (side == Direction.DOWN) {
            return ALL_OUTPUTS;
        }
        if (function == FurnaceFunction.GENERATOR) {
            return FUEL_ONLY;
        }
        if (side == Direction.UP || function == FurnaceFunction.FACTORY) {
            return inputs();
        }
        return FUEL_ONLY;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN && (slot >= OUTPUT || slot == FUEL && stack.is(Items.BUCKET));
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == FUEL) {
            return isFuel(stack);
        }
        if (slot >= INPUT && slot < OUTPUT) {
            return slot - INPUT < activeLanes() && smeltable(stack);
        }
        return false;
    }

    /** Si se puede fundir (se recuerda por objeto para no buscar la receta cada vez que pregunta una tolva). */
    public boolean smeltable(ItemStack stack) {
        if (stack.isEmpty() || level == null) {
            return false;
        }
        return smeltable.computeIfAbsent(stack.getItem(), item -> level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level).isPresent());
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack taken = ContainerHelper.removeItem(items, slot, amount);
        if (!taken.isEmpty()) {
            setChanged();
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    // ------------------------------------------------------------------ guardado

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putString("Function", function.id());
        tag.putDouble("BurnLeft", burnLeft);
        tag.putInt("BurnTotal", burnTotal);
        tag.putFloat("Experience", experience);
        for (int lane = 0; lane < progress.length; lane++) {
            tag.putDouble("Progress" + lane, progress[lane]);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        function = FurnaceFunction.of(tag.getString("Function"));
        burnLeft = Math.max(0, tag.getDouble("BurnLeft"));
        burnTotal = Math.max(0, tag.getInt("BurnTotal"));
        experience = Math.max(0, tag.getFloat("Experience"));
        for (int lane = 0; lane < progress.length; lane++) {
            progress[lane] = Math.max(0, tag.getDouble("Progress" + lane));
        }
        smeltable.clear();
        applyRates();
    }

    /** Para el HUD y la pantalla en el cliente no hace falta mandar lo que hay dentro. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.remove("Items");
        return tag;
    }

    /** Texto de un módulo de función para los avisos. */
    public static Component functionName(FurnaceFunction function) {
        return Component.translatable("caricraft.caritech.function." + function.id()).withStyle(ChatFormatting.AQUA);
    }
}
