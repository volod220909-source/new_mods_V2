package com.legendsofeternity.item;

import com.legendsofeternity.LegendsOfEternity;
import com.legendsofeternity.player.PlayerData;
import com.legendsofeternity.skill.SkillTree;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class LoeItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LegendsOfEternity.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, LegendsOfEternity.MODID);
    public static final List<RegistryObject<Item>> ALL = new ArrayList<>();
    public static final List<RegistryObject<Item>> BOWS = new ArrayList<>();

    static {
        String[] names = {"wooden", "stone", "iron", "golden", "diamond", "netherite"};
        Tiers[] tiers = {Tiers.WOOD, Tiers.STONE, Tiers.IRON, Tiers.GOLD, Tiers.DIAMOND, Tiers.NETHERITE};
        int[] power = {0, 1, 2, 1, 3, 4};
        for (int i = 0; i < names.length; i++) {
            Tiers tier = tiers[i];
            int bonus = power[i];
            add(names[i] + "_greatsword", tier, p -> new SwordItem(tier, 5, -3.0F, p));
            add(names[i] + "_dagger", tier, p -> new SwordItem(tier, 1, -1.6F, p));
            add(names[i] + "_staff", tier, p -> new Staff(tier, 5 + bonus * 1.5F, p));
            BOWS.add(add(names[i] + "_bow", tier, p -> new Bow(bonus * 0.5, p.durability(384 + tier.getUses() / 2))));
        }
        TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.legends_of_eternity"))
            .icon(() -> new ItemStack(starter("warrior")))
            .displayItems((params, out) -> ALL.forEach(item -> out.accept(item.get())))
            .build());
    }

    private static RegistryObject<Item> add(String id, Tiers tier, java.util.function.Function<Item.Properties, Item> make) {
        RegistryObject<Item> item = ITEMS.register(id, () -> {
            Item.Properties p = new Item.Properties();
            if (tier == Tiers.NETHERITE) p.fireResistant();
            return make.apply(p);
        });
        ALL.add(item);
        return item;
    }

    public static Item starter(String cls) {
        String type = switch (cls) {
            case "mage" -> "staff";
            case "archer" -> "bow";
            case "assassin" -> "dagger";
            default -> "greatsword";
        };
        return ALL.stream().filter(i -> i.getId().getPath().equals("wooden_" + type)).findFirst().orElseThrow().get();
    }

    public static class Bow extends BowItem {
        private final double bonus;
        Bow(double bonus, Item.Properties p) { super(p); this.bonus = bonus; }

        @Override
        public AbstractArrow customArrow(AbstractArrow arrow) {
            arrow.setBaseDamage(arrow.getBaseDamage() + bonus);
            if (arrow.getOwner() instanceof ServerPlayer p) {
                PlayerData d = PlayerData.get(p);
                if (d.cls().equals("archer") && p.level().getGameTime() < d.tag.getLong("Buff")) {
                    arrow.setBaseDamage(arrow.getBaseDamage() + 1 + d.rank("a2") * 0.5);
                    arrow.setSecondsOnFire(100);
                }
            }
            return arrow;
        }
    }

    public static class Staff extends SwordItem {
        private final float magic;
        Staff(Tier tier, float magic, Item.Properties p) { super(tier, 1, -2.8F, p); this.magic = magic; }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer p) {
                Vec3 from = p.getEyePosition();
                Vec3 to = p.pick(20, 0, false).getLocation();
                EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, from, to, p.getBoundingBox().inflate(21),
                    (Entity e) -> e instanceof LivingEntity l && SkillTree.isEnemy(p, l), from.distanceToSqr(to));
                if (hit != null) {
                    PlayerData d = PlayerData.get(p);
                    float boost = d.cls().equals("mage") ? 1 + 0.1F * d.rank("passive") : 0.5F;
                    hit.getEntity().hurt(p.damageSources().indirectMagic(p, p), magic * boost);
                    to = hit.getEntity().getBoundingBox().getCenter();
                }
                for (int i = 1; i <= 16; i++) {
                    Vec3 at = from.lerp(to, i / 16.0);
                    p.serverLevel().sendParticles(ParticleTypes.WITCH, at.x, at.y - 0.2, at.z, 1, 0, 0, 0, 0);
                }
                p.getCooldowns().addCooldown(this, 20);
                stack.hurtAndBreak(1, p, e -> e.broadcastBreakEvent(hand));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }
}
