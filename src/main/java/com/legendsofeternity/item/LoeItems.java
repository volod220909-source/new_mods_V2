package com.legendsofeternity.item;

import com.legendsofeternity.LegendsOfEternity;
import com.legendsofeternity.entity.LoeEntities;
import com.legendsofeternity.player.PlayerData;
import com.legendsofeternity.skill.SkillTree;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class LoeItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, LegendsOfEternity.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, LegendsOfEternity.MODID);
    public static final List<RegistryObject<Item>> ALL = new ArrayList<>();
    public static final List<RegistryObject<Item>> BOWS = new ArrayList<>();
    public static final Map<String, RegistryObject<Item>> ARMOR = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Item>> CLASS_WEAPONS = new LinkedHashMap<>();
    public static final RegistryObject<Item> SNIPER_CLOAK = ITEMS.register("sniper_cloak", () -> new ArmorItem(
        new ClassMaterial("sniper_cloak", 7, 0, 0), ArmorItem.Type.CHESTPLATE, new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> DEAD_SNIPER_SPAWN_EGG = ITEMS.register("dead_sniper_spawn_egg",
        () -> new ForgeSpawnEggItem(LoeEntities.DEAD_SNIPER, 0x282C36, 0xAFC9E8, new Item.Properties()));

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
        CLASS_WEAPONS.put("warrior", find("netherite_greatsword"));
        CLASS_WEAPONS.put("mage", find("netherite_staff"));
        CLASS_WEAPONS.put("archer", find("netherite_bow"));
        CLASS_WEAPONS.put("assassin", find("netherite_dagger"));

        String[] armorTiers = {"leather", "iron", "golden", "diamond", "netherite"};
        Item[] repairItems = {Items.LEATHER, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.NETHERITE_INGOT};
        for (String classId : new String[]{"warrior", "mage", "archer", "assassin"}) {
            for (int t = 0; t < armorTiers.length; t++) {
                ClassMaterial material = new ClassMaterial("armor_" + classId, t, repairItems[t]);
                for (ArmorItem.Type type : ArmorItem.Type.values()) {
                    String piece = switch (type) {
                        case HELMET -> "helmet";
                        case CHESTPLATE -> "chestplate";
                        case LEGGINGS -> "leggings";
                        case BOOTS -> "boots";
                    };
                    String id = classId + "_" + armorTiers[t] + "_" + piece;
                    RegistryObject<Item> armorItem = ITEMS.register(id,
                        () -> new ClassArmorItem(material, type, new Item.Properties(), classId));
                    ARMOR.put(id, armorItem);
                    ALL.add(armorItem);
                }
            }
        }
        ALL.add(SNIPER_CLOAK);
        ALL.add(DEAD_SNIPER_SPAWN_EGG);

        TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.legends_of_eternity"))
            .icon(() -> new ItemStack(starter("warrior")))
            .displayItems((params, out) -> ALL.forEach(item -> out.accept(item.get())))
            .build());
    }

    private static RegistryObject<Item> find(String id) {
        return ALL.stream().filter(item -> item.getId().getPath().equals(id)).findFirst().orElseThrow();
    }

    private static RegistryObject<Item> add(String id, Tier tier, Function<Item.Properties, Item> make) {
        RegistryObject<Item> item = ITEMS.register(id, () -> {
            Item.Properties p = new Item.Properties();
            if (tier == Tiers.NETHERITE) p.fireResistant();
            return make.apply(p);
        });
        ALL.add(item);
        return item;
    }

    public static Item armor(String classId, String tier, String piece) {
        return ARMOR.get(classId + "_" + tier + "_" + piece).get();
    }

    public static Item starter(String cls) {
        String type = switch (cls) {
            case "mage" -> "staff";
            case "archer" -> "bow";
            case "assassin" -> "dagger";
            default -> "greatsword";
        };
        return find("wooden_" + type).get();
    }

    public static class ClassArmorItem extends ArmorItem {
        private final String classId;
        public ClassArmorItem(ArmorMaterial material, ArmorItem.Type type, Properties properties, String classId) {
            super(material, type, properties);
            this.classId = classId;
        }
        public String classId() { return classId; }
    }

    private static class ClassMaterial implements ArmorMaterial {
        private final String name;
        private final int tier;
        private final Item repair;
        private final int customChest;
        private final float customToughness;
        private final double customKnockback;

        ClassMaterial(String name, int tier, Item repair) {
            this.name = name; this.tier = tier; this.repair = repair; this.customChest = 0;
            this.customToughness = tier == 4 ? 3.0F : tier == 3 ? 2.0F : 0.0F;
            this.customKnockback = tier == 4 ? 0.1D : 0.0D;
        }
        ClassMaterial(String name, int chest, float toughness, double knockback) {
            this.name = name; this.tier = 0; this.repair = Items.LEATHER; this.customChest = chest;
            this.customToughness = toughness; this.customKnockback = knockback;
        }
        @Override public int getDurabilityForType(ArmorItem.Type type) {
            int[] multiplier = {5, 15, 15, 33, 37};
            int m = tier < multiplier.length ? multiplier[tier] : 5;
            return switch (type) { case HELMET -> 11 * m; case CHESTPLATE -> 16 * m; case LEGGINGS -> 15 * m; case BOOTS -> 13 * m; };
        }
        @Override public int getDefenseForType(ArmorItem.Type type) {
            if (customChest > 0) return type == ArmorItem.Type.CHESTPLATE ? customChest : 0;
            int[][] defense = {{1, 3, 2, 1}, {2, 5, 4, 2}, {2, 5, 3, 1}, {3, 8, 6, 3}, {3, 8, 6, 3}};
            int[] row = defense[Math.min(tier, defense.length - 1)];
            return switch (type) { case HELMET -> row[0]; case CHESTPLATE -> row[1]; case LEGGINGS -> row[2]; case BOOTS -> row[3]; };
        }
        @Override public int getEnchantmentValue() { return tier == 0 ? 15 : tier == 4 ? 15 : 9 + tier * 2; }
        @Override public SoundEvent getEquipSound() {
            return switch (tier) { case 0 -> SoundEvents.ARMOR_EQUIP_LEATHER; case 1 -> SoundEvents.ARMOR_EQUIP_IRON;
                case 2 -> SoundEvents.ARMOR_EQUIP_GOLD; case 3 -> SoundEvents.ARMOR_EQUIP_DIAMOND;
                case 4 -> SoundEvents.ARMOR_EQUIP_NETHERITE; default -> SoundEvents.ARMOR_EQUIP_LEATHER; };
        }
        @Override public net.minecraft.world.item.crafting.Ingredient getRepairIngredient() {
            return net.minecraft.world.item.crafting.Ingredient.of(repair == null ? Items.LEATHER : repair);
        }
        @Override public String getName() { return LegendsOfEternity.MODID + ":" + name; }
        @Override public float getToughness() { return customToughness; }
        @Override public float getKnockbackResistance() { return (float) customKnockback; }
    }

    public static class Bow extends BowItem {
        private final double bonus;
        Bow(double bonus, Item.Properties p) { super(p); this.bonus = bonus; }
        @Override public AbstractArrow customArrow(AbstractArrow arrow) {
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
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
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
