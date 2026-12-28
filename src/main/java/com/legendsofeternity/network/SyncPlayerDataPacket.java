package com.legendsofeternity.network;

import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record SyncPlayerDataPacket(CompoundTag tag) {
    public static void encode(SyncPlayerDataPacket msg, FriendlyByteBuf buf) { buf.writeNbt(msg.tag); }
    public static SyncPlayerDataPacket decode(FriendlyByteBuf buf) { return new SyncPlayerDataPacket(buf.readNbt()); }
    public static void handle(SyncPlayerDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ClientData.set(msg.tag);
        ctx.get().setPacketHandled(true);
    }
}
