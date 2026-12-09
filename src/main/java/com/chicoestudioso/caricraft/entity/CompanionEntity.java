package com.chicoestudioso.caricraft.entity;

import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Compañero de Caricraft & Compañía: un personaje propio (no sustituye a ningún aldeano) con nombre, aspecto, oficio y
 * corazones con el dúo. Su ficha está en el estado del dúo ({@code Companion}); la entidad la lee al cargarse y trabaja
 * en la aldea: cultiva, tala, recoge, pesca o defiende, y lleva lo que consigue al cofre de la aldea.
 */
public class CompanionEntity extends PathfinderMob {
    private static final EntityDataAccessor<Long> DATA_SEED = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> DATA_FEMALE = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> DATA_JOB = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> DATA_CHILD = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.BOOLEAN);
    /** Semilla del padre o madre compañero de un hijo (para que se le parezca), o 0. */
    private static final EntityDataAccessor<Long> DATA_PARENT = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.LONG);

    /** Lo asigna el cliente: abre el CariPhone en la ficha de este compañero. */
    private static Consumer<UUID> clientOpener = id -> {
    };

    final SimpleContainer inventory = new SimpleContainer(9);
    /** Equipo que le da el jugador: arma (0), herramienta del oficio (1) y flechas (2 a 4). La armadura la lleva puesta. */
    final SimpleContainer kit = new SimpleContainer(5);
    public static final int KIT_WEAPON = 0;
    public static final int KIT_TOOL = 1;
    /** Puesto de trabajo (centro de su construcción) y su radio; {@code null} si no tiene (no trabaja). */
    BlockPos workplace;
    int workRadius;
    /** Hasta cuánto más arriba o abajo del centro de su puesto trabaja. */
    int workHeight = 4;
    /** Ya recibió (una vez) la herramienta de su oficio al pasar al sistema de herramientas. */
    private boolean toolGiven;
    /** Noche de desafío con equipo: defiende la aldea (lo decide el servidor). */
    private boolean defending;
    /** El arma del equipo está en la mano (y la herramienta del oficio, fuera). */
    private boolean weaponOut;
    /** «Quédate aquí»: sitio donde se queda quieto, o {@code null}. */
    BlockPos stayAt;
    /** Su casa (cama asignada), si tiene; si no, el centro de la aldea. */
    BlockPos home;
    /** Quién tiene abierto su equipo (solo uno a la vez). */
    UUID equipViewer;
    /** Aldea y cofre (los pone el servidor desde la ficha del dúo; no se guardan en la entidad). */
    BlockPos village;
    int villageRadius;
    String villageDimension = "";
    BlockPos chest;
    /** Jugador al que sigue (o {@code null}). */
    UUID following;
    /** Último tick en que trabajó (para ir a guardar cuando no hay nada que hacer). */
    int lastWork;

    public CompanionEntity(EntityType<? extends CompanionEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setCanPickUpLoot(false);
        if (getNavigation() instanceof GroundPathNavigation ground) {
            ground.setCanOpenDoors(true);
            ground.setCanPassDoors(true);
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setDropChance(slot, 0.0F);
        }
    }

    public static void setClientOpener(Consumer<UUID> opener) {
        clientOpener = opener;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.5)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        GroundPathNavigation navigation = new GroundPathNavigation(this, level);
        navigation.setCanOpenDoors(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SEED, 0L);
        builder.define(DATA_FEMALE, false);
        builder.define(DATA_JOB, Profession.NONE.id());
        builder.define(DATA_CHILD, false);
        builder.define(DATA_PARENT, 0L);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_CHILD.equals(key)) {
            refreshDimensions();
        }
    }

    /** Los hijos pequeños se dibujan y ocupan como un niño (cabeza grande, cuerpo pequeño). */
    @Override
    public boolean isBaby() {
        return entityData.get(DATA_CHILD);
    }

    public long parentSeed() {
        return entityData.get(DATA_PARENT);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        goalSelector.addGoal(1, new CompanionDefense.Flee(this));
        goalSelector.addGoal(2, new CompanionDefense.Shoot(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true) {
            @Override
            public boolean canUse() {
                return fighter() && !CompanionDefense.ranged(getMainHandItem()) && getHealth() > CompanionDefense.FLEE_HEALTH && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return getHealth() > CompanionDefense.FLEE_HEALTH && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(2, new PanicGoal(this, 0.9) {
            @Override
            public boolean canUse() {
                return !isGuard() && super.canUse();
            }
        });
        goalSelector.addGoal(3, new CompanionGoals.Follow(this));
        goalSelector.addGoal(3, new CompanionDefense.Stay(this));
        goalSelector.addGoal(4, new CompanionGoals.Deposit(this));
        goalSelector.addGoal(4, new CompanionGoals.Sell(this));
        goalSelector.addGoal(4, new CompanionGoals.GoHome(this));
        goalSelector.addGoal(5, new CompanionGoals.Work(this));
        goalSelector.addGoal(5, new CompanionGoals.Station(this));
        goalSelector.addGoal(5, new CompanionGoals.Post(this));
        goalSelector.addGoal(5, new CompanionGoals.Mill(this));
        goalSelector.addGoal(6, new CompanionGoals.ReturnHome(this));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.55));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return fighter() && getHealth() > CompanionDefense.FLEE_HEALTH && super.canUse();
            }
        });
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, net.minecraft.world.entity.Mob.class, 10, true, false,
                target -> target instanceof net.minecraft.world.entity.monster.Enemy && fighter()
                        && getHealth() > CompanionDefense.FLEE_HEALTH && (village == null || nearVillage(target.blockPosition()))));
    }

    // ------------------------------------------------------------------ datos

    public long skinSeed() {
        return entityData.get(DATA_SEED);
    }

    public boolean female() {
        return entityData.get(DATA_FEMALE);
    }

    public Profession profession() {
        return Profession.of(entityData.get(DATA_JOB));
    }

    public boolean isGuard() {
        return profession() == Profession.GUARD;
    }

    /** Pelea: el guardia (con su arma y su cuartel) siempre; los demás, si defienden esta noche. */
    boolean fighter() {
        return (isGuard() && hasTool() && workplace != null) || defending;
    }

    public boolean defending() {
        return defending;
    }

    /** Tiene armadura (al menos una pieza), arma y, si es arco o ballesta, flechas. */
    public boolean equipped() {
        boolean armor = false;
        for (EquipmentSlot slot : CompanionEquipment.ARMOR) {
            ItemStack worn = getItemBySlot(slot);
            armor |= !worn.isEmpty() && !issued(worn);
        }
        ItemStack weapon = weaponOut ? getMainHandItem() : kit.getItem(0);
        return armor && !weapon.isEmpty() && (!CompanionDefense.ranged(weapon) || hasAmmo());
    }

    /** Empieza o deja de defender: saca el arma del equipo o vuelve a la herramienta del oficio. */
    public void setDefending(boolean value) {
        if (value && !equipped()) {
            value = false;
        }
        if (value == defending) {
            return;
        }
        defending = value;
        if (value && !weaponOut && !kit.getItem(0).isEmpty()) {
            setItemSlot(EquipmentSlot.MAINHAND, kit.removeItemNoUpdate(0));
            weaponOut = true;
        } else if (!value) {
            putWeaponAway();
            setTarget(null);
        }
    }

    private void putWeaponAway() {
        if (weaponOut) {
            ItemStack weapon = getMainHandItem();
            if (!weapon.isEmpty()) {
                kit.setItem(0, weapon);
            }
            setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            weaponOut = false;
            refreshTool();
        }
    }

    boolean hasAmmo() {
        for (int i = 2; i < kit.getContainerSize(); i++) {
            if (CompanionDefense.ammoFor(kit.getItem(i))) {
                return true;
            }
        }
        return false;
    }

    /** Saca una flecha del equipo (vacío si no quedan). */
    ItemStack takeAmmo() {
        for (int i = 2; i < kit.getContainerSize(); i++) {
            ItemStack stack = kit.getItem(i);
            if (CompanionDefense.ammoFor(stack)) {
                return stack.split(1);
            }
        }
        return ItemStack.EMPTY;
    }

    /** Si ese objeto es el casco que se da gratis al guardia (no es suyo: no cuenta como armadura ni se devuelve). */
    static boolean issued(ItemStack stack) {
        net.minecraft.world.item.component.CustomData data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        return data != null && data.contains("caricraft_issued");
    }

    /** Abre su equipo a un jugador (cofre de una fila). */
    public void openEquipment(net.minecraft.server.level.ServerPlayer player) {
        if (equipViewer != null && !equipViewer.equals(player.getUUID())) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("caricraft.company.equip_busy"), true);
            return;
        }
        equipViewer = player.getUUID();
        CompanionEquipment container = new CompanionEquipment(this);
        player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, p) -> new net.minecraft.world.inventory.ChestMenu(
                net.minecraft.world.inventory.MenuType.GENERIC_9x1, id, inventory, container, 1),
                net.minecraft.network.chat.Component.translatable("caricraft.company.equip_title", getName())));
    }

    /** «Quédate aquí» (pos) o deja de quedarse ({@code null}). */
    public void stayAt(BlockPos pos) {
        this.stayAt = pos;
        if (pos != null) {
            this.following = null;
            getNavigation().stop();
        }
    }

    public BlockPos stayPosition() {
        return stayAt;
    }

    public void setHome(BlockPos home) {
        this.home = home;
    }

    /** Dentro de la aldea o a 16 bloques de su borde (para defenderla de lo que llega de fuera). */
    public boolean nearVillage(BlockPos pos) {
        if (village == null || !level().dimension().location().toString().equals(villageDimension)) {
            return false;
        }
        double dx = pos.getX() - village.getX();
        double dz = pos.getZ() - village.getZ();
        double r = villageRadius + 16.0;
        return dx * dx + dz * dz <= r * r;
    }

    /** Vuelve a poner la herramienta del oficio (si no tiene el arma en la mano). */
    void refreshTool() {
        if (weaponOut) {
            return;
        }
        equip(EquipmentSlot.MAINHAND, handTool(profession()));
    }

    /** Lo que lleva en la mano para trabajar: la herramienta de su equipo (o la de la aldea con {@code freeTools}). */
    private ItemStack handTool(Profession profession) {
        if (freeTools()) {
            return toolFor(profession);
        }
        String kind = profession.tool();
        if (kind == null) {
            return toolFor(profession).is(Items.IRON_PICKAXE) ? ItemStack.EMPTY : decorative(profession);
        }
        ItemStack stack = "weapon".equals(kind) ? kit.getItem(KIT_WEAPON) : kit.getItem(KIT_TOOL);
        return toolMatches(kind, stack) ? stack.copy() : ItemStack.EMPTY;
    }

    /** Objeto de adorno de los oficios sin herramienta (esmeralda del comerciante, libro del banquero…). */
    private static ItemStack decorative(Profession profession) {
        return switch (profession) {
            case MERCHANT -> new ItemStack(Items.EMERALD);
            case BANKER -> new ItemStack(Items.BOOK);
            case MILLER -> new ItemStack(Items.LEVER);
            case CROUPIER -> new ItemStack(Items.PAPER);
            default -> ItemStack.EMPTY;
        };
    }

    private static boolean freeTools() {
        com.chicoestudioso.caricraft.server.CaricraftServer mod = com.chicoestudioso.caricraft.server.CaricraftServer.get();
        return mod != null && mod.core().config().company.freeTools;
    }

    static boolean toolMatches(String kind, ItemStack stack) {
        if (stack.isEmpty() || kind == null) {
            return false;
        }
        return switch (kind) {
            case "hoe" -> stack.getItem() instanceof net.minecraft.world.item.HoeItem;
            case "axe" -> stack.getItem() instanceof net.minecraft.world.item.AxeItem;
            case "pickaxe" -> stack.getItem() instanceof net.minecraft.world.item.PickaxeItem;
            case "rod" -> stack.getItem() instanceof net.minecraft.world.item.FishingRodItem;
            case "weapon" -> CompanionEquipment.weapon(stack);
            default -> false;
        };
    }

    /** Está en condiciones de producir: oficio que produce, puesto, herramienta y en la aldea (no sigue a nadie ni defiende). */
    public boolean canProduce() {
        return com.chicoestudioso.caricraft.server.company.VillageWork.PRODUCERS.contains(profession()) && following == null
                && stayAt == null && village != null && !isBaby() && !defending && workplace != null && hasTool();
    }

    /** Tiene la herramienta que pide su oficio (o no la necesita). */
    public boolean hasTool() {
        String kind = profession().tool();
        if (kind == null || freeTools()) {
            return true;
        }
        return toolMatches(kind, "weapon".equals(kind) ? (weaponOut ? getMainHandItem() : kit.getItem(KIT_WEAPON)) : kit.getItem(KIT_TOOL));
    }

    /** Gasta la herramienta del oficio con el trabajo hecho; si se rompe, avisa. */
    void useTool(int units) {
        String kind = profession().tool();
        if (kind == null || freeTools() || units <= 0 || "weapon".equals(kind)) {
            return;
        }
        ItemStack tool = kit.getItem(KIT_TOOL);
        if (tool.isEmpty() || !tool.isDamageableItem()) {
            return;
        }
        tool.setDamageValue(tool.getDamageValue() + units);
        if (tool.getDamageValue() >= tool.getMaxDamage()) {
            kit.setItem(KIT_TOOL, ItemStack.EMPTY);
            playSound(net.minecraft.sounds.SoundEvents.ITEM_BREAK, 0.8F, 1.0F);
            com.chicoestudioso.caricraft.server.company.CompanyManager.onToolBroken(this);
        }
        refreshTool();
    }

    /** El servidor le dice dónde está su puesto (o {@code null} si no tiene). */
    public void setWorkplace(BlockPos center, int radius) {
        setWorkplace(center, radius, radius);
    }

    /**
     * Su puesto con el alcance recortado por el máximo de la construcción: trabaja hasta {@code reach} bloques del centro
     * en horizontal y, en vertical, lo de toda la zona ({@code radius}).
     */
    public void setWorkplace(BlockPos center, int reach, int radius) {
        this.workplace = center;
        this.workRadius = Math.min(reach, radius);
        this.workHeight = Math.max(4, radius);
    }

    public BlockPos workplace() {
        return workplace;
    }

    /** Dentro de su zona de trabajo (si no tiene puesto, dentro de la aldea). */
    public boolean atWork(BlockPos pos) {
        if (workplace == null) {
            return inVillage(pos);
        }
        return Math.abs(pos.getX() - workplace.getX()) <= workRadius && Math.abs(pos.getZ() - workplace.getZ()) <= workRadius
                && Math.abs(pos.getY() - workplace.getY()) <= workHeight;
    }

    /** Desde dónde busca trabajo: su puesto o donde está. */
    public BlockPos workCenter() {
        return workplace != null ? workplace : blockPosition();
    }

    /** Cama asignada (su casa), o {@code null}. */
    public BlockPos home() {
        return home;
    }

    /** Ya es un aldeano del sistema de herramientas: no se le regala la del oficio. */
    public void markToolGiven() {
        toolGiven = true;
    }

    private static ItemStack toolFor(Profession profession) {
        return switch (profession) {
            case FARMER -> new ItemStack(Items.IRON_HOE);
            case LUMBERJACK -> new ItemStack(Items.IRON_AXE);
            case FISHER -> new ItemStack(Items.FISHING_ROD);
            case GUARD -> new ItemStack(Items.IRON_SWORD);
            case MINER -> new ItemStack(Items.IRON_PICKAXE);
            case MERCHANT -> new ItemStack(Items.EMERALD);
            case BANKER -> new ItemStack(Items.BOOK);
            case MILLER -> new ItemStack(Items.LEVER);
            case QUARRYMAN -> new ItemStack(Items.IRON_PICKAXE);
            case HUNTER -> new ItemStack(Items.BOW);
            case CROUPIER -> new ItemStack(Items.PAPER);
            case GATHERER, NONE, NURSERY, APRICORN -> ItemStack.EMPTY;
        };
    }

    /** Aplica la ficha del dúo: nombre, aspecto, oficio (con su herramienta), aldea, a quién sigue y si es un niño. */
    public void apply(String name, long seed, boolean female, Profession profession, BlockPos village, int radius, String dimension,
                      BlockPos chest, UUID following, boolean child, long parentSeed) {
        setCustomName(net.minecraft.network.chat.Component.literal(name));
        entityData.set(DATA_SEED, seed);
        entityData.set(DATA_FEMALE, female);
        if (isBaby() != child) {
            entityData.set(DATA_CHILD, child);
            refreshDimensions();
        }
        if (parentSeed() != parentSeed) {
            entityData.set(DATA_PARENT, parentSeed);
        }
        if (profession() != profession) {
            entityData.set(DATA_JOB, profession.id());
            setTarget(null);
        }
        // Una vez: a los aldeanos de antes de las herramientas se les da la de su oficio para que no dejen de trabajar.
        if (!toolGiven && !level().isClientSide()) {
            toolGiven = true;
            String kind = profession.tool();
            if (kind != null && !"weapon".equals(kind) && kit.getItem(KIT_TOOL).isEmpty()) {
                kit.setItem(KIT_TOOL, toolFor(profession));
            } else if ("weapon".equals(kind) && kit.getItem(KIT_WEAPON).isEmpty() && !weaponOut) {
                kit.setItem(KIT_WEAPON, toolFor(profession));
            }
        }
        if (!weaponOut) {
            equip(EquipmentSlot.MAINHAND, handTool(profession));
        }
        // El guardia lleva un casco de hierro de la aldea si no tiene uno propio; se le quita si deja de ser guardia.
        ItemStack head = getItemBySlot(EquipmentSlot.HEAD);
        if (profession == Profession.GUARD && head.isEmpty()) {
            ItemStack helmet = new ItemStack(Items.IRON_HELMET);
            net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, helmet,
                    tag -> tag.putBoolean("caricraft_issued", true));
            setItemSlot(EquipmentSlot.HEAD, helmet);
        } else if (profession != Profession.GUARD && issued(head)) {
            setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        }
        this.village = village;
        this.villageRadius = radius;
        this.villageDimension = dimension == null ? "" : dimension;
        this.chest = chest;
        this.following = following;
        if (following != null) {
            this.stayAt = null;
        }
        if (village != null && following == null && stayAt == null) {
            restrictTo(village, radius);
        } else {
            clearRestriction();
        }
    }

    /** Pone la herramienta del oficio solo si cambia (cada cambio se manda a los clientes). */
    private void equip(EquipmentSlot slot, ItemStack stack) {
        if (getItemBySlot(slot).getItem() != stack.getItem()) {
            setItemSlot(slot, stack);
        }
    }

    /** Dentro de la aldea (misma dimensión y dentro del radio, en horizontal). */
    public boolean inVillage(BlockPos pos) {
        if (village == null || !level().dimension().location().toString().equals(villageDimension)) {
            return false;
        }
        double dx = pos.getX() - village.getX();
        double dz = pos.getZ() - village.getZ();
        return dx * dx + dz * dz <= (double) villageRadius * villageRadius;
    }

    public SimpleContainer inventory() {
        return inventory;
    }

    // ------------------------------------------------------------------ comportamiento

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Los jugadores no les hacen daño (ni sin querer).
        if (source.getEntity() instanceof Player) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel server) {
            com.chicoestudioso.caricraft.server.company.CompanyManager.onDeath(server, this);
        }
        super.die(source);
    }

    @Override
    public boolean killedEntity(ServerLevel level, net.minecraft.world.entity.LivingEntity victim) {
        if (isGuard() && victim instanceof Monster) {
            CompanionGoals.worked(this, 1);
        }
        return super.killedEntity(level, victim);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(ModItems.BABY_BOY) || stack.is(ModItems.BABY_GIRL)) {
            return InteractionResult.PASS;
        }
        boolean talk = stack.isEmpty() || stack.is(ModItems.CARIPHONE) || stack.is(ModItems.WEDDING_RING);
        if (level().isClientSide()) {
            if (talk && hand == InteractionHand.MAIN_HAND) {
                clientOpener.accept(getUUID());
            }
            return InteractionResult.SUCCESS;
        }
        if (!talk && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            com.chicoestudioso.caricraft.server.company.CompanyManager.gift(serverPlayer, this, stack);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && tickCount % 100 == 0) {
            com.chicoestudioso.caricraft.server.company.CompanyManager.onTick(this);
        }
        // Recupera medio corazón cada 10 s si no le han pegado en ese tiempo.
        if (!level().isClientSide() && tickCount % 200 == 0 && isAlive() && getHealth() < getMaxHealth()
                && tickCount - getLastHurtByMobTimestamp() > 200 && hurtTime == 0) {
            heal(1.0F);
        }
    }

    /** Al morir suelta su equipo (armadura propia, arma y flechas). */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        for (EquipmentSlot slot : CompanionEquipment.ARMOR) {
            ItemStack worn = getItemBySlot(slot);
            if (!worn.isEmpty() && !issued(worn)) {
                spawnAtLocation(worn);
                setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        if (weaponOut) {
            spawnAtLocation(getMainHandItem());
            setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
        for (ItemStack stack : kit.removeAllItems()) {
            spawnAtLocation(stack);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("CaricraftSeed", skinSeed());
        tag.putBoolean("CaricraftFemale", female());
        tag.putString("CaricraftJob", profession().id());
        tag.putBoolean("CaricraftChild", isBaby());
        tag.putLong("CaricraftParent", parentSeed());
        tag.put("CaricraftInventory", inventory.createTag(registryAccess()));
        tag.put("CaricraftKit", kit.createTag(registryAccess()));
        tag.putBoolean("CaricraftWeaponOut", weaponOut);
        tag.putBoolean("CaricraftToolGiven", toolGiven);
        tag.putBoolean("CaricraftDefending", defending);
        if (stayAt != null) {
            tag.putIntArray("CaricraftStay", new int[]{stayAt.getX(), stayAt.getY(), stayAt.getZ()});
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_SEED, tag.getLong("CaricraftSeed"));
        entityData.set(DATA_FEMALE, tag.getBoolean("CaricraftFemale"));
        entityData.set(DATA_JOB, tag.getString("CaricraftJob").isEmpty() ? Profession.NONE.id() : tag.getString("CaricraftJob"));
        inventory.fromTag(tag.getList("CaricraftInventory", Tag.TAG_COMPOUND), registryAccess());
        kit.fromTag(tag.getList("CaricraftKit", Tag.TAG_COMPOUND), registryAccess());
        weaponOut = tag.getBoolean("CaricraftWeaponOut");
        toolGiven = tag.getBoolean("CaricraftToolGiven");
        // Equipo de la versión anterior (flechas en el hueco 1): se pasan a los huecos de flechas.
        if (CompanionDefense.ammoFor(kit.getItem(KIT_TOOL))) {
            ItemStack arrows = kit.removeItemNoUpdate(KIT_TOOL);
            for (int i = 2; i < kit.getContainerSize() && !arrows.isEmpty(); i++) {
                if (kit.getItem(i).isEmpty()) {
                    kit.setItem(i, arrows);
                    arrows = ItemStack.EMPTY;
                }
            }
            if (!arrows.isEmpty()) {
                inventory.addItem(arrows);
            }
        }
        defending = tag.getBoolean("CaricraftDefending");
        int[] stay = tag.getIntArray("CaricraftStay");
        stayAt = stay.length == 3 ? new BlockPos(stay[0], stay[1], stay[2]) : null;
        entityData.set(DATA_CHILD, tag.getBoolean("CaricraftChild"));
        entityData.set(DATA_PARENT, tag.getLong("CaricraftParent"));
    }
}
