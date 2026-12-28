package com.legendsofeternity.skill;

import com.legendsofeternity.item.LoeItems;
import com.legendsofeternity.player.PlayerData;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

public class SkillTree {
    public static final int MAX_RANK = 5;
    private static final UUID ARMOR = UUID.fromString("7c1f1b0a-1111-4a10-9c01-000000000001");
    private static final UUID HEALTH = UUID.fromString("7c1f1b0a-1111-4a10-9c01-000000000002");
    private static final UUID DAMAGE = UUID.fromString("7c1f1b0a-1111-4a10-9c01-000000000003");
    private static final UUID PRESTIGE_DAMAGE = UUID.fromString("7c1f1b0a-1111-4a10-9c01-000000000004");
    private static final UUID PRESTIGE_SPEED = UUID.fromString("7c1f1b0a-1111-4a10-9c01-000000000005");

    public static void choose(ServerPlayer p, String cls) {
        PlayerData d = PlayerData.get(p);
        if (!d.cls().equals("none") || !List.of("warrior", "mage", "archer", "assassin").contains(cls)) return;
        d.tag.putString("Class", cls);
        ItemStack weapon = new ItemStack(LoeItems.starter(cls));
        if (!p.getInventory().add(weapon)) p.drop(weapon, false);
        d.sync();
    }

    public static void buy(ServerPlayer p, String node) {
        PlayerData d = PlayerData.get(p);
        if (d.cls().equals("none") || !List.of("passive", "a1", "a2", "hp", "dmg").contains(node)) return;
        if (d.num("SkillPoints") <= 0 || d.rank(node) >= MAX_RANK) return;
        if (node.equals("a1") && d.rank("passive") == 0) return;
        if (node.equals("a2") && d.rank("a1") == 0) return;
        d.tag.putInt("r_" + node, d.rank(node) + 1);
        d.tag.putInt("SkillPoints", d.num("SkillPoints") - 1);
        d.sync();
    }

    private static void modifier(ServerPlayer p, Attribute attr, UUID id, double value) {
        AttributeInstance a = p.getAttribute(attr);
        if (a == null) return;
        AttributeModifier old = a.getModifier(id);
        if (old != null && old.getAmount() == value) return;
        a.removeModifier(id);
        if (value != 0) a.addTransientModifier(new AttributeModifier(id, "loe", value, AttributeModifier.Operation.ADDITION));
    }

    private static void effect(LivingEntity e, MobEffect type, int ticks, int amp) {
        e.addEffect(new MobEffectInstance(type, ticks, amp, false, false));
    }

    public static void passives(ServerPlayer p) {
        PlayerData d = PlayerData.get(p);
        int r = d.rank("passive");
        boolean warrior = d.cls().equals("warrior") && r > 0;
        modifier(p, Attributes.ARMOR, ARMOR, warrior ? 4 : 0);
        modifier(p, Attributes.MAX_HEALTH, HEALTH, d.rank("hp") * 2);
        modifier(p, Attributes.ATTACK_DAMAGE, DAMAGE, d.rank("dmg") * 0.5);
        modifierPercent(p, Attributes.ATTACK_DAMAGE, PRESTIGE_DAMAGE, d.num("Prestige") * 0.05D);
        modifierPercent(p, Attributes.MOVEMENT_SPEED, PRESTIGE_SPEED, d.num("Prestige") * 0.02D);
        if (r == 0) return;
        long now = p.level().getGameTime();
        // absorption refills once per 30 seconds, not every tick
        if (warrior && now >= d.tag.getLong("Shield")) {
            effect(p, MobEffects.ABSORPTION, 620, (r - 1) / 2);
            d.tag.putLong("Shield", now + 600);
        }
        if (d.cls().equals("mage")) effect(p, MobEffects.FIRE_RESISTANCE, 60, 0);
        if (d.cls().equals("archer")) effect(p, MobEffects.MOVEMENT_SPEED, 60, r >= 4 ? 1 : 0);
    }

    private static void modifierPercent(ServerPlayer p, Attribute attr, UUID id, double value) {
        AttributeInstance a = p.getAttribute(attr);
        if (a == null) return;
        AttributeModifier old = a.getModifier(id);
        if (old != null && old.getAmount() == value) return;
        a.removeModifier(id);
        if (value != 0.0D)
            a.addTransientModifier(new AttributeModifier(id, "loe_prestige", value, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    public static void melee(ServerPlayer p, LivingHurtEvent e) {
        PlayerData d = PlayerData.get(p);
        if (!d.cls().equals("assassin")) return;
        LivingEntity t = e.getEntity();
        int back = d.rank("passive");
        if (back > 0 && t.getLookAngle().dot(p.getLookAngle()) > 0.4)
            e.setAmount(e.getAmount() * (1 + 0.15F * back));
        if (p.level().getGameTime() < d.tag.getLong("Buff"))
            effect(t, t.getMobType() == MobType.UNDEAD ? MobEffects.WITHER : MobEffects.POISON, 60 + d.rank("a2") * 20, 1);
    }

    public static boolean isEnemy(ServerPlayer p, LivingEntity e) {
        if (e == p || !e.isAlive() || e instanceof ArmorStand || p.isAlliedTo(e)) return false;
        if (e instanceof TamableAnimal pet && pet.isOwnedBy(p)) return false;
        return !(e instanceof Player other) || p.canHarmPlayer(other);
    }

    private static List<LivingEntity> around(ServerPlayer p, Vec3 c, double radius) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(c, c).inflate(radius),
            e -> isEnemy(p, e));
    }

    private static void burst(ServerPlayer p, ParticleOptions type, Vec3 c, int count, double spread) {
        p.serverLevel().sendParticles(type, c.x, c.y + 0.5, c.z, count, spread, 0.4, spread, 0.02);
    }

    public static void ability(ServerPlayer p, int slot) {
        PlayerData d = PlayerData.get(p);
        String node = "a" + slot;
        int r = d.rank(node);
        if (r == 0 || p.isSpectator()) {
            p.displayClientMessage(Component.translatable("msg.loe.locked"), true);
            return;
        }
        long now = p.level().getGameTime();
        if (now < d.tag.getLong("Cd" + slot)) return;
        int time = 100 + r * 20;
        float power = 4 + r * 2 + d.rank("dmg");
        switch (d.cls() + node) {
            case "warriora1" -> {
                effect(p, MobEffects.DAMAGE_BOOST, time, r >= 4 ? 1 : 0);
                effect(p, MobEffects.DAMAGE_RESISTANCE, time, 0);
                burst(p, ParticleTypes.ANGRY_VILLAGER, p.position(), 15, 0.6);
            }
            case "warriora2" -> {
                for (LivingEntity t : around(p, p.position(), 5)) {
                    t.hurt(p.damageSources().indirectMagic(p, p), power + 2);
                    t.knockback(1.2, p.getX() - t.getX(), p.getZ() - t.getZ());
                }
                burst(p, ParticleTypes.EXPLOSION, p.position(), 12, 2.5);
            }
            case "magea1" -> {
                Vec3 spot = p.pick(20, 0, false).getLocation();
                for (LivingEntity t : around(p, spot, 4)) {
                    t.hurt(p.damageSources().indirectMagic(p, p), power + 2);
                    t.setSecondsOnFire(3 + r);
                }
                burst(p, ParticleTypes.FLAME, spot, 80, 2);
            }
            case "magea2" -> {
                for (LivingEntity t : around(p, p.position(), 6)) {
                    t.hurt(p.damageSources().indirectMagic(p, p), power);
                    effect(t, MobEffects.MOVEMENT_SLOWDOWN, time, 3);
                }
                p.heal(2 + r);
                burst(p, ParticleTypes.SNOWFLAKE, p.position(), 120, 3);
            }
            case "archera1" -> {
                for (int i = -2; i <= 2; i++) {
                    Arrow arrow = new Arrow(p.level(), p);
                    arrow.shootFromRotation(p, p.getXRot(), p.getYRot() + i * 8, 0, 2.5F, 0.5F);
                    arrow.setBaseDamage(2 + r * 0.4);
                    arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
                    p.level().addFreshEntity(arrow);
                }
            }
            case "archera2" -> {
                d.tag.putLong("Buff", now + time + 100);
                burst(p, ParticleTypes.ENCHANTED_HIT, p.position(), 30, 0.6);
            }
            case "assassina1" -> {
                effect(p, MobEffects.INVISIBILITY, time, 0);
                effect(p, MobEffects.MOVEMENT_SPEED, time, 1);
                burst(p, ParticleTypes.LARGE_SMOKE, p.position(), 30, 0.5);
            }
            case "assassina2" -> {
                d.tag.putLong("Buff", now + time + 100);
                burst(p, ParticleTypes.WITCH, p.position(), 30, 0.5);
            }
            default -> { return; }
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 0.8F, 1.2F);
        d.tag.putLong("Cd" + slot, now + (slot == 1 ? 500 : 600) - r * 40);
        d.sync();
    }
}
