package com.legendsofeternity;

import com.legendsofeternity.command.LoeCommands;
import com.legendsofeternity.entity.DeadSniperEntity;
import com.legendsofeternity.entity.LoeEntities;
import com.legendsofeternity.item.LoeArmorLogic;
import com.legendsofeternity.item.LoeItems;
import com.legendsofeternity.network.LoeNetwork;
import com.legendsofeternity.player.PlayerData;
import com.legendsofeternity.skill.SkillTree;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(LegendsOfEternity.MODID)
public class LegendsOfEternity {
    public static final String MODID = "legends_of_eternity";

    public LegendsOfEternity() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        LoeEntities.ENTITY_TYPES.register(modBus);
        modBus.addListener(LoeEntities::registerAttributes);
        LoeItems.ITEMS.register(modBus);
        LoeItems.TABS.register(modBus);
        LoeNetwork.register();
        MinecraftForge.EVENT_BUS.addListener(this::registerCommands);
        MinecraftForge.EVENT_BUS.addListener(this::onJoin);
        MinecraftForge.EVENT_BUS.addListener(this::onRespawn);
        MinecraftForge.EVENT_BUS.addListener(this::onDimension);
        MinecraftForge.EVENT_BUS.addListener(this::onClone);
        MinecraftForge.EVENT_BUS.addListener(this::onTick);
        MinecraftForge.EVENT_BUS.addListener(this::onHurt);
        MinecraftForge.EVENT_BUS.addListener(this::onKill);
        MinecraftForge.EVENT_BUS.addListener(this::onBossDrops);
        MinecraftForge.EVENT_BUS.addListener(this::onBossExperience);
    }

    private void registerCommands(RegisterCommandsEvent e) { LoeCommands.register(e.getDispatcher()); }
    private void sync(Player p) { if (p instanceof ServerPlayer sp) PlayerData.get(sp).sync(); }
    private void onJoin(PlayerEvent.PlayerLoggedInEvent e) { sync(e.getEntity()); }
    private void onRespawn(PlayerEvent.PlayerRespawnEvent e) { sync(e.getEntity()); }
    private void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) { sync(e.getEntity()); }
    private void onClone(PlayerEvent.Clone e) { PlayerData.copy(e.getOriginal(), e.getEntity()); }

    private void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p && p.tickCount % 20 == 0) {
            SkillTree.passives(p);
            LoeArmorLogic.tick(p);
            if (p.tickCount % 200 == 0) trySpawnDeadSniper(p);
        }
    }

    private void trySpawnDeadSniper(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        long dayTime = Math.floorMod(level.getDayTime(), 24000L);
        if (dayTime < 13000L || dayTime > 23000L || player.getRandom().nextInt(4) != 0) return;

        AABB area = player.getBoundingBox().inflate(200.0D);
        boolean bossNearby = !level.getEntitiesOfClass(DeadSniperEntity.class, area,
            boss -> boss.isAlive() && boss.distanceToSqr(player) <= 40000.0D).isEmpty();
        if (bossNearby) return;

        double angle = player.getRandom().nextDouble() * Math.PI * 2.0D;
        double distance = 32.0D + player.getRandom().nextDouble() * 32.0D;
        int x = player.blockPosition().getX() + (int) Math.round(Math.cos(angle) * distance);
        int z = player.blockPosition().getZ() + (int) Math.round(Math.sin(angle) * distance);
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            new BlockPos(x, player.blockPosition().getY(), z));
        if (!level.getBlockState(pos.below()).blocksMotion() || !level.getBlockState(pos).isAir()
            || !level.getBlockState(pos.above()).isAir() || !level.getFluidState(pos).isEmpty()
            || !level.canSeeSky(pos)) return;

        DeadSniperEntity boss = new DeadSniperEntity(LoeEntities.DEAD_SNIPER.get(), level);
        boss.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, player.getYRot(), 0.0F);
        level.addFreshEntity(boss);
    }

    private void onHurt(LivingHurtEvent e) {
        if (e.getSource().getDirectEntity() instanceof ServerPlayer p) SkillTree.melee(p, e);
        if (e.getEntity() instanceof Player p && LoeArmorLogic.wearingCloak(p)) e.setAmount(e.getAmount() * 0.90F);
    }

    private void onKill(LivingDeathEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer p && !(e.getEntity() instanceof Player)) {
            int xp = e.getEntity() instanceof DeadSniperEntity ? 2000
                : (int) Math.max(5, e.getEntity().getMaxHealth() * 2);
            PlayerData.get(p).addClassXp(xp);
        }
    }

    private void onBossExperience(LivingExperienceDropEvent e) {
        if (e.getEntity() instanceof DeadSniperEntity) e.setDroppedExperience(500);
    }

    private void onBossDrops(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof DeadSniperEntity boss) || boss.level().isClientSide) return;
        Level level = boss.level();
        ItemStack warrior = namedWeapon(LoeItems.CLASS_WEAPONS.get("warrior").get(), "item.legends_of_eternity.dead_sniper_blade");
        warrior.enchant(Enchantments.SHARPNESS, 4);
        warrior.enchant(Enchantments.KNOCKBACK, 1);
        dropIfRoll(e, level, boss, warrior, 0.20F);

        ItemStack mage = namedWeapon(LoeItems.CLASS_WEAPONS.get("mage").get(), "item.legends_of_eternity.dead_sniper_staff");
        mage.enchant(Enchantments.KNOCKBACK, 2);
        mage.enchant(Enchantments.FIRE_ASPECT, 1);
        dropIfRoll(e, level, boss, mage, 0.20F);

        ItemStack archer = namedWeapon(LoeItems.CLASS_WEAPONS.get("archer").get(), "item.legends_of_eternity.dead_sniper_bow");
        archer.enchant(Enchantments.POWER_ARROWS, 4);
        archer.enchant(Enchantments.PUNCH_ARROWS, 1);
        archer.enchant(Enchantments.FLAMING_ARROWS, 1);
        dropIfRoll(e, level, boss, archer, 0.20F);

        ItemStack assassin = namedWeapon(LoeItems.CLASS_WEAPONS.get("assassin").get(), "item.legends_of_eternity.dead_sniper_dagger");
        assassin.enchant(Enchantments.SHARPNESS, 3);
        assassin.enchant(Enchantments.FIRE_ASPECT, 1);
        dropIfRoll(e, level, boss, assassin, 0.20F);
        dropIfRoll(e, level, boss, new ItemStack(LoeItems.SNIPER_CLOAK.get()), 0.10F);
    }

    private static ItemStack namedWeapon(Item item, String translationKey) {
        ItemStack stack = new ItemStack(item);
        stack.setHoverName(Component.translatable(translationKey));
        return stack;
    }

    private static void dropIfRoll(LivingDropsEvent event, Level level, DeadSniperEntity boss, ItemStack stack, float chance) {
        if (boss.getRandom().nextFloat() < chance) {
            event.getDrops().add(new ItemEntity(level, boss.getX(), boss.getY(), boss.getZ(), stack));
        }
    }
}
