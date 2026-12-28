package com.legendsofeternity.network;

import net.minecraft.nbt.CompoundTag;

public class ClientData {
    public static CompoundTag tag = new CompoundTag();
    public static int left1, left2;
    public static void set(CompoundTag t) {
        tag = t; left1 = t.getInt("Left1"); left2 = t.getInt("Left2");
    }
    public static String cls() { return tag.getString("Class").isEmpty() ? "none" : tag.getString("Class"); }
    public static int num(String key) { return tag.getInt(key); }
}
