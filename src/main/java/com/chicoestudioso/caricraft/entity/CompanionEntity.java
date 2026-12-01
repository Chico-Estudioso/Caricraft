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
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true) {
            @Override
            public boolean canUse() {
                return isGuard() && super.canUse();
            }
        });
        goalSelector.addGoal(2, new PanicGoal(this, 0.9) {
            @Override
            public boolean canUse() {
                return !isGuard() && super.canUse();
            }
        });
        goalSelector.addGoal(3, new CompanionGoals.Follow(this));
        goalSelector.addGoal(4, new CompanionGoals.Deposit(this));
        goalSelector.addGoal(4, new CompanionGoals.Sell(this));
        goalSelector.addGoal(5, new CompanionGoals.Work(this));
        goalSelector.addGoal(5, new CompanionGoals.Post(this));
        goalSelector.addGoal(5, new CompanionGoals.Mill(this));
        goalSelector.addGoal(6, new CompanionGoals.ReturnHome(this));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.55));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return isGuard() && super.canUse();
            }
        });
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, true,
                target -> isGuard() && (village == null || inVillage(target.blockPosition()))));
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
        equip(EquipmentSlot.MAINHAND, switch (profession) {
            case FARMER -> new ItemStack(Items.IRON_HOE);
            case LUMBERJACK -> new ItemStack(Items.IRON_AXE);
            case FISHER -> new ItemStack(Items.FISHING_ROD);
            case GUARD -> new ItemStack(Items.IRON_SWORD);
            case MINER -> new ItemStack(Items.IRON_PICKAXE);
            case MERCHANT -> new ItemStack(Items.EMERALD);
            case BANKER -> new ItemStack(Items.BOOK);
            case MILLER -> new ItemStack(Items.LEVER);
            case GATHERER, NONE -> ItemStack.EMPTY;
        });
        equip(EquipmentSlot.HEAD, profession == Profession.GUARD ? new ItemStack(Items.IRON_HELMET) : ItemStack.EMPTY);
        this.village = village;
        this.villageRadius = radius;
        this.villageDimension = dimension == null ? "" : dimension;
        this.chest = chest;
        this.following = following;
        if (village != null && following == null) {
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
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_SEED, tag.getLong("CaricraftSeed"));
        entityData.set(DATA_FEMALE, tag.getBoolean("CaricraftFemale"));
        entityData.set(DATA_JOB, tag.getString("CaricraftJob").isEmpty() ? Profession.NONE.id() : tag.getString("CaricraftJob"));
        inventory.fromTag(tag.getList("CaricraftInventory", Tag.TAG_COMPOUND), registryAccess());
        entityData.set(DATA_CHILD, tag.getBoolean("CaricraftChild"));
        entityData.set(DATA_PARENT, tag.getLong("CaricraftParent"));
    }
}
