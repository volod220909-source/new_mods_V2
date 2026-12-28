package com.legendsofeternity;

import com.legendsofeternity.command.LoeCommands;
import com.legendsofeternity.item.LoeItems;
import com.legendsofeternity.network.LoeNetwork;
import com.legendsofeternity.player.PlayerData;
import com.legendsofeternity.skill.SkillTree;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(LegendsOfEternity.MODID)
public class LegendsOfEternity {
    public static final String MODID = "legends_of_eternity";

    public LegendsOfEternity() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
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
    }

    private void registerCommands(RegisterCommandsEvent e) { LoeCommands.register(e.getDispatcher()); }
    private void sync(Player p) { if (p instanceof ServerPlayer sp) PlayerData.get(sp).sync(); }
    private void onJoin(PlayerEvent.PlayerLoggedInEvent e) { sync(e.getEntity()); }
    private void onRespawn(PlayerEvent.PlayerRespawnEvent e) { sync(e.getEntity()); }
    private void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) { sync(e.getEntity()); }
    private void onClone(PlayerEvent.Clone e) { PlayerData.copy(e.getOriginal(), e.getEntity()); }

    private void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p && p.tickCount % 20 == 0) SkillTree.passives(p);
    }

    private void onHurt(LivingHurtEvent e) {
        if (e.getSource().getDirectEntity() instanceof ServerPlayer p) SkillTree.melee(p, e);
    }

    private void onKill(LivingDeathEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer p && !(e.getEntity() instanceof Player))
            PlayerData.get(p).addClassXp((int) Math.max(5, e.getEntity().getMaxHealth() * 2));
    }
}
