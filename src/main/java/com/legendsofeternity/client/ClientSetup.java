package com.legendsofeternity.client;

import com.legendsofeternity.LegendsOfEternity;
import com.legendsofeternity.entity.DeadSniperEntity;
import com.legendsofeternity.entity.LoeEntities;
import com.legendsofeternity.item.LoeItems;
import com.legendsofeternity.network.ClientData;
import com.legendsofeternity.network.LoeNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.RegistryObject;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = LegendsOfEternity.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    public static final KeyMapping MENU = new KeyMapping("key.loe.menu", GLFW.GLFW_KEY_K, "key.categories.loe");
    public static final KeyMapping FIRST = new KeyMapping("key.loe.first", GLFW.GLFW_KEY_R, "key.categories.loe");
    public static final KeyMapping SECOND = new KeyMapping("key.loe.second", GLFW.GLFW_KEY_G, "key.categories.loe");

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(MENU); event.register(FIRST); event.register(SECOND);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(LoeEntities.DEAD_SNIPER.get(), SkeletonRenderer::new);
        event.registerEntityRenderer(LoeEntities.WINTER_GHOUL.get(), ZombieRenderer::new);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (RegistryObject<Item> bow : LoeItems.BOWS) {
                ItemProperties.register(bow.get(), new ResourceLocation("pull"), (stack, level, entity, seed) ->
                    entity == null || entity.getUseItem() != stack ? 0.0F
                        : (stack.getUseDuration() - entity.getUseItemRemainingTicks()) / 20.0F);
                ItemProperties.register(bow.get(), new ResourceLocation("pulling"), (stack, level, entity, seed) ->
                    entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
            }
        });
    }

    @SubscribeEvent
    public static void overlay(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("hud", (gui, g, partial, width, height) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.hideGui) return;
            if (ClientData.cls().equals("none")) {
                g.drawString(mc.font, Component.translatable("hud.loe.choose", MENU.getTranslatedKeyMessage()), 6, 6, 0xFFD75E);
                return;
            }
            int level = ClientData.num("Level");
            int need = 100 + (level - 1) * 35;
            g.fill(4, 4, 134, 54, 0x90000000);
            g.drawString(mc.font, Component.translatable("class.loe." + ClientData.cls()).append(" " + level), 8, 8, 0xFFD75E);
            g.fill(8, 19, 128, 22, 0xFF333333);
            g.fill(8, 19, 8 + Math.min(120, 120 * ClientData.num("Xp") / need), 22, 0xFF5EE06A);
            ability(g, mc, 1, FIRST, ClientData.left1, 27);
            ability(g, mc, 2, SECOND, ClientData.left2, 40);
        });
    }

    private static void ability(net.minecraft.client.gui.GuiGraphics g, Minecraft mc, int slot, KeyMapping key, int left, int y) {
        boolean locked = ClientData.num("r_a" + slot) == 0;
        String state = locked ? " —" : left > 0 ? " " + (left / 20 + 1) + "s" : " ✔";
        g.drawString(mc.font, Component.literal("[").append(key.getTranslatedKeyMessage()).append("] ")
            .append(Component.translatable("skill.loe." + ClientData.cls() + ".a" + slot)).append(state),
            8, y, locked ? 0x777777 : left > 0 ? 0xFF8888 : 0xFFFFFF);
    }

    @Mod.EventBusSubscriber(modid = LegendsOfEternity.MODID, value = Dist.CLIENT)
    public static class Inputs {
        @SubscribeEvent
        public static void onKey(InputEvent.Key event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.screen != null) return;
            while (MENU.consumeClick()) mc.setScreen(new LoeScreen());
            while (FIRST.consumeClick()) LoeNetwork.toServer("ability:1");
            while (SECOND.consumeClick()) LoeNetwork.toServer("ability:2");
        }

        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().isPaused()) return;
            if (ClientData.left1 > 0) ClientData.left1--;
            if (ClientData.left2 > 0) ClientData.left2--;
        }
    }
}
