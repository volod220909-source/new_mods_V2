package com.legendsofeternity.entity;

import com.legendsofeternity.item.LoeItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraft.server.level.ServerBossEvent;

public class DeadSniperEntity extends Skeleton {
    private final ServerBossEvent bossBar = new ServerBossEvent(
        Component.translatable("entity.legends_of_eternity.dead_sniper"), BossEvent.BossBarColor.RED,
        BossEvent.BossBarOverlay.PROGRESS);
    private int phase = 1;
    private int volleyCooldown = 300;
    private int summonCooldown = 800;

    public DeadSniperEntity(EntityType<? extends Skeleton> type, Level level) {
        super(type, level);
        setCustomName(Component.translatable("entity.legends_of_eternity.dead_sniper"));
        setCustomNameVisible(true);
        if (getAttribute(Attributes.MAX_HEALTH) != null) getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0D);
        if (getAttribute(Attributes.ARMOR) != null) getAttribute(Attributes.ARMOR).setBaseValue(5.0D);
        if (getAttribute(Attributes.MOVEMENT_SPEED) != null) getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.25D);
        if (getAttribute(Attributes.ATTACK_DAMAGE) != null) getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(6.0D);
        setHealth(400.0F);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        setItemSlot(EquipmentSlot.HEAD, new ItemStack(LoeItems.armor("archer", "netherite", "helmet")));
        setItemSlot(EquipmentSlot.CHEST, new ItemStack(LoeItems.armor("archer", "netherite", "chestplate")));
        setItemSlot(EquipmentSlot.LEGS, new ItemStack(LoeItems.armor("archer", "netherite", "leggings")));
        setItemSlot(EquipmentSlot.FEET, new ItemStack(LoeItems.armor("archer", "netherite", "boots")));
        for (EquipmentSlot slot : EquipmentSlot.values()) setDropChance(slot, 0.0F);
    }

    @Override
    public void tick() {
        super.tick();
        int newPhase = getHealth() < 150.0F ? 3 : getHealth() < 300.0F ? 2 : 1;
        if (newPhase != phase) {
            phase = newPhase;
            if (phase == 3) summonCooldown = 800;
            if (!level().isClientSide) level().broadcastEntityEvent(this, (byte) (phase + 10));
        }
        if (getTarget() instanceof Player target && target.isInvisible()) setTarget(null);

        if (level() instanceof ServerLevel server) {
            bossBar.setProgress(Math.max(0.0F, getHealth() / getMaxHealth()));
            if (getTarget() != null && phase >= 2) {
                if (--volleyCooldown <= 0) {
                    shootVolley(getTarget(), server);
                    volleyCooldown = phase == 3 ? 160 : 300;
                }
            }
            if (phase == 3) {
                if (getAttribute(Attributes.MOVEMENT_SPEED) != null) getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.32D);
                if (--summonCooldown <= 0) {
                    summonGhouls(server);
                    summonCooldown = 800;
                }
            } else if (getAttribute(Attributes.MOVEMENT_SPEED) != null) {
                getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.25D);
            }
        }
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        boolean accurateShot = phase >= 2 && random.nextFloat() < 0.9F;
        shootArrow(target, phase >= 2 ? (accurateShot ? 0.4F : 18.0F) : 10.0F, phase >= 2);
    }

    private void shootVolley(LivingEntity target, ServerLevel server) {
        for (int angle = -2; angle <= 2; angle++) {
            Arrow arrow = new Arrow(server, this);
            Vec3 aim = target.getBoundingBox().getCenter().subtract(position());
            double radians = Math.toRadians(angle * 7.0D);
            double dx = aim.x * Math.cos(radians) - aim.z * Math.sin(radians);
            double dz = aim.x * Math.sin(radians) + aim.z * Math.cos(radians);
            arrow.shoot(dx, aim.y + Math.sqrt(dx * dx + dz * dz) * 0.2D, dz, 1.65F, 0.5F);
            arrow.setBaseDamage(phase == 3 ? 5.5D : 4.5D);
            arrow.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
            server.addFreshEntity(arrow);
        }
    }

    private void shootArrow(LivingEntity target, float inaccuracy, boolean poison) {
        Arrow arrow = new Arrow(level(), this);
        Vec3 aim = target.getBoundingBox().getCenter().subtract(getEyePosition());
        double horizontal = Math.sqrt(aim.x * aim.x + aim.z * aim.z);
        arrow.shoot(aim.x, aim.y + horizontal * 0.2D, aim.z, 1.6F, inaccuracy);
        arrow.setBaseDamage(phase == 3 ? 5.5D : 4.5D);
        if (poison) arrow.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
        level().addFreshEntity(arrow);
    }

    private void summonGhouls(ServerLevel server) {
        for (int i = 0; i < 2; i++) {
            Zombie ghoul = LoeEntities.WINTER_GHOUL.get().create(server);
            if (ghoul == null) continue;
            ghoul.moveTo(getX() + (i == 0 ? 2.0D : -2.0D), getY(), getZ() + 1.0D, getYRot(), 0.0F);
            ghoul.setCustomName(Component.translatable("entity.legends_of_eternity.winter_ghoul"));
            ghoul.setCustomNameVisible(true);
            if (ghoul.getAttribute(Attributes.MAX_HEALTH) != null) ghoul.getAttribute(Attributes.MAX_HEALTH).setBaseValue(45.0D);
            if (ghoul.getAttribute(Attributes.ATTACK_DAMAGE) != null) ghoul.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(15.0D);
            if (ghoul.getAttribute(Attributes.ATTACK_SPEED) != null) ghoul.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(0.55D);
            if (ghoul.getAttribute(Attributes.MOVEMENT_SPEED) != null) ghoul.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.20D);
            ghoul.setHealth(45.0F);
            server.addFreshEntity(ghoul);
        }
    }

    @Override public void startSeenByPlayer(ServerPlayer player) { super.startSeenByPlayer(player); bossBar.addPlayer(player); }
    @Override public void stopSeenByPlayer(ServerPlayer player) { super.stopSeenByPlayer(player); bossBar.removePlayer(player); }
    @Override public boolean hurt(DamageSource source, float amount) { return super.hurt(source, amount); }
}
