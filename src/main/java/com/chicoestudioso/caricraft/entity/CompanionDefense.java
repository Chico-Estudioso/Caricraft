package com.chicoestudioso.caricraft.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

import java.util.EnumSet;

/**
 * Defensa de los compañeros: huir a casa con un corazón, disparar con arco o ballesta y quedarse quietos donde se les pide.
 * El equipo (armadura, arma y flechas) se lo da el jugador desde su pantalla; ver {@link CompanionEquipment}.
 */
final class CompanionDefense {
    /** Vida a la que huyen: un corazón. */
    static final float FLEE_HEALTH = 2.0F;

    private CompanionDefense() {
    }

    static boolean ranged(ItemStack weapon) {
        return weapon.getItem() instanceof BowItem || weapon.getItem() instanceof CrossbowItem;
    }

    // ------------------------------------------------------------------ huir a casa

    /** Con un corazón o menos corre a casa (su cama o el centro de la aldea) y no vuelve a pelear hasta tener la mitad. */
    static final class Flee extends Goal {
        private final CompanionEntity mob;
        private int repath;

        Flee(CompanionEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            return mob.getHealth() <= FLEE_HEALTH && home() != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.getHealth() < mob.getMaxHealth() / 2 && home() != null;
        }

        private BlockPos home() {
            return mob.home != null ? mob.home : mob.village;
        }

        @Override
        public void start() {
            mob.setTarget(null);
            repath = 0;
        }

        @Override
        public void tick() {
            mob.setTarget(null);
            BlockPos home = home();
            if (home != null && --repath <= 0 && mob.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5) > 4) {
                repath = 20;
                mob.getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.1);
            }
        }
    }

    // ------------------------------------------------------------------ disparar

    /** Defensor con arco o ballesta: se pone a tiro y dispara una flecha cada 1,5 s mientras le queden. */
    static final class Shoot extends Goal {
        private final CompanionEntity mob;
        private int cooldown;

        Shoot(CompanionEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = mob.getTarget();
            return mob.defending() && ranged(mob.getMainHandItem()) && target != null && target.isAlive() && mob.hasAmmo()
                    && mob.getHealth() > FLEE_HEALTH;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null) {
                return;
            }
            double distance = mob.distanceToSqr(target);
            boolean see = mob.getSensing().hasLineOfSight(target);
            mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (distance > 14 * 14 || !see) {
                mob.getNavigation().moveTo(target, 0.9);
            } else if (distance < 6 * 6) {
                mob.getNavigation().stop();
            }
            if (--cooldown <= 0 && see && distance <= 16 * 16) {
                cooldown = 30;
                shoot(target);
            }
        }

        private void shoot(LivingEntity target) {
            ItemStack ammo = mob.takeAmmo();
            if (ammo.isEmpty()) {
                return;
            }
            ItemStack weapon = mob.getMainHandItem();
            AbstractArrow arrow = ProjectileUtil.getMobArrow(mob, ammo, 1.0F, weapon);
            arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            double dx = target.getX() - mob.getX();
            double dy = target.getY(0.33) - arrow.getY();
            double dz = target.getZ() - mob.getZ();
            double flat = Math.sqrt(dx * dx + dz * dz);
            arrow.shoot(dx, dy + flat * 0.2, dz, 1.6F, 6.0F);
            mob.playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F / (mob.getRandom().nextFloat() * 0.4F + 0.8F));
            mob.level().addFreshEntity(arrow);
            weapon.hurtAndBreak(1, mob, EquipmentSlot.MAINHAND);
        }
    }

    // ------------------------------------------------------------------ quedarse quieto

    /** «Quédate aquí»: no se mueve de ese sitio (más prioritario que trabajar o volver a la aldea), aunque sí se defiende. */
    static final class Stay extends Goal {
        private final CompanionEntity mob;

        Stay(CompanionEntity mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.stayAt != null && mob.following == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return false;
        }

        @Override
        public void tick() {
            BlockPos at = mob.stayAt;
            if (at != null && mob.distanceToSqr(at.getX() + 0.5, at.getY(), at.getZ() + 0.5) > 2.5 * 2.5 && mob.getNavigation().isDone()) {
                mob.getNavigation().moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.8);
            }
        }
    }

    /** Si el objeto sirve de munición para el arma (flechas para arco y ballesta). */
    static boolean ammoFor(ItemStack stack) {
        return stack.getItem() instanceof ArrowItem;
    }
}
