package com.legendsofeternity.network;

import com.legendsofeternity.LegendsOfEternity;
import com.legendsofeternity.player.PlayerData;
import com.legendsofeternity.skill.SkillTree;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class LoeNetwork {
    private static final String VERSION = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(LegendsOfEternity.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record Action(String name) {
        static void encode(Action a, FriendlyByteBuf buf) { buf.writeUtf(a.name, 32); }
        static Action decode(FriendlyByteBuf buf) { return new Action(buf.readUtf(32)); }
        static void handle(Action a, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer p = ctx.get().getSender();
            ctx.get().setPacketHandled(true);
            if (p == null || !p.isAlive()) return;
            String[] s = a.name.split(":");
            if (s.length != 2) return;
            switch (s[0]) {
                case "choose" -> SkillTree.choose(p, s[1]);
                case "buy" -> SkillTree.buy(p, s[1]);
                case "ability" -> SkillTree.ability(p, s[1].equals("1") ? 1 : 2);
                case "prestige" -> PlayerData.get(p).prestige();
                default -> { }
            }
        }
    }

    public static void register() {
        CHANNEL.messageBuilder(SyncPlayerDataPacket.class, 0)
            .encoder(SyncPlayerDataPacket::encode).decoder(SyncPlayerDataPacket::decode)
            .consumerMainThread(SyncPlayerDataPacket::handle).add();
        CHANNEL.messageBuilder(Action.class, 1)
            .encoder(Action::encode).decoder(Action::decode)
            .consumerMainThread(Action::handle).add();
    }

    public static void toClient(ServerPlayer p, SyncPlayerDataPacket msg) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), msg);
    }
    public static void toServer(String action) { CHANNEL.sendToServer(new Action(action)); }
}
