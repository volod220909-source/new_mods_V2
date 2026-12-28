package com.legendsofeternity.client;

import com.legendsofeternity.network.ClientData;
import com.legendsofeternity.network.LoeNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.nbt.CompoundTag;

public class LoeScreen extends Screen {
    private CompoundTag seen;

    public LoeScreen() { super(Component.translatable("screen.loe.title")); }

    @Override
    protected void init() {
        seen = ClientData.tag;
        int cx = width / 2;
        if (ClientData.cls().equals("none")) {
            String[] classes = {"warrior", "mage", "archer", "assassin"};
            for (int i = 0; i < 4; i++) {
                String c = classes[i];
                addRenderableWidget(Button.builder(Component.translatable("class.loe." + c),
                        b -> LoeNetwork.toServer("choose:" + c))
                    .bounds(cx - 90, 60 + i * 28, 180, 22)
                    .tooltip(Tooltip.create(Component.translatable("class.loe." + c + ".desc"))).build());
            }
            return;
        }
        String cls = ClientData.cls();
        node("passive", cls + ".passive", cx - 75, 56, true);
        node("a1", cls + ".a1", cx - 75, 96, ClientData.num("r_passive") > 0);
        node("a2", cls + ".a2", cx - 75, 136, ClientData.num("r_a1") > 0);
        node("hp", "hp", cx - 160, 176, true);
        node("dmg", "dmg", cx + 10, 176, true);
        if (ClientData.num("Level") >= 50)
            addRenderableWidget(Button.builder(Component.translatable("screen.loe.prestige"),
                b -> LoeNetwork.toServer("prestige:now")).bounds(cx - 75, 204, 150, 20)
                .tooltip(Tooltip.create(Component.translatable("screen.loe.prestige.desc"))).build());
    }

    private void node(String id, String key, int x, int y, boolean open) {
        int rank = ClientData.num("r_" + id);
        MutableComponent label = Component.translatable("skill.loe." + key).append(" " + rank + "/5");
        Button b = Button.builder(label, btn -> LoeNetwork.toServer("buy:" + id)).bounds(x, y, 150, 22)
            .tooltip(Tooltip.create(Component.translatable("skill.loe." + key + ".desc"))).build();
        b.active = open && rank < 5 && ClientData.num("SkillPoints") > 0;
        addRenderableWidget(b);
    }

    @Override
    public void tick() {
        if (seen != ClientData.tag) rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        int cx = width / 2;
        g.drawCenteredString(font, title, cx, 14, 0xFFD75E);
        if (ClientData.cls().equals("none")) {
            g.drawCenteredString(font, Component.translatable("screen.loe.choose"), cx, 36, 0xFFFFFF);
        } else {
            g.drawCenteredString(font, Component.translatable("screen.loe.info", ClientData.num("Level"),
                ClientData.num("SkillPoints"), ClientData.num("Prestige")), cx, 32, 0xFFFFFF);
            g.fill(cx - 1, 78, cx + 1, 96, ClientData.num("r_passive") > 0 ? 0xFFFFD75E : 0xFF555555);
            g.fill(cx - 1, 118, cx + 1, 136, ClientData.num("r_a1") > 0 ? 0xFFFFD75E : 0xFF555555);
        }
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
