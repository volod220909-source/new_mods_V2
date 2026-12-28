package com.legendsofeternity.player;

import com.legendsofeternity.network.LoeNetwork;
import com.legendsofeternity.network.SyncPlayerDataPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public class PlayerData {
    private static final String KEY = "LegendsOfEternity";
    private final Player player;
    public final CompoundTag tag;

    private PlayerData(Player player, CompoundTag tag) { this.player = player; this.tag = tag; }

    public static PlayerData get(Player player) {
        CompoundTag root = player.getPersistentData();
        CompoundTag tag = root.getCompound(KEY);
        if (!tag.contains("V")) {
            if (!tag.contains("Class")) tag.putString("Class", "none");
            int level = Math.max(1, tag.getInt("Level"));
            tag.putInt("Level", level);
            tag.putInt("SkillPoints", level - 1);
            tag.putInt("V", 2);
        }
        root.put(KEY, tag);
        return new PlayerData(player, tag);
    }

    public String cls() { return tag.getString("Class"); }
    public int num(String key) { return tag.getInt(key); }
    public int rank(String node) { return tag.getInt("r_" + node); }
    public static int xpNeeded(int level) { return 100 + (level - 1) * 35; }

    public void sync() {
        if (player instanceof ServerPlayer sp) {
            CompoundTag out = tag.copy();
            long now = sp.level().getGameTime();
            out.putInt("Left1", (int) Math.max(0, tag.getLong("Cd1") - now));
            out.putInt("Left2", (int) Math.max(0, tag.getLong("Cd2") - now));
            LoeNetwork.toClient(sp, new SyncPlayerDataPacket(out));
        }
    }

    public void addClassXp(int amount) {
        if (cls().equals("none")) return;
        int xpBonus = (int) Math.round(Math.max(1, amount) * (1.0D + num("Prestige") * 0.10D));
        int xp = num("Xp") + xpBonus;
        int level = num("Level");
        while (level < 50 && xp >= xpNeeded(level)) {
            xp -= xpNeeded(level);
            level++;
            tag.putInt("SkillPoints", num("SkillPoints") + 1);
            player.sendSystemMessage(Component.translatable("msg.loe.level", level));
        }
        tag.putInt("Level", level);
        tag.putInt("Xp", xp);
        sync();
    }

    public void prestige() {
        if (num("Level") < 50 || cls().equals("none")) return;
        tag.putInt("Prestige", num("Prestige") + 1);
        tag.putString("Class", "none");
        tag.putInt("Level", 1);
        tag.putInt("Xp", 0);
        tag.putInt("SkillPoints", 0);
        for (String n : new String[]{"passive", "a1", "a2", "hp", "dmg"}) tag.remove("r_" + n);
        sync();
    }

    public static void copy(Player oldPlayer, Player newPlayer) {
        newPlayer.getPersistentData().put(KEY, oldPlayer.getPersistentData().getCompound(KEY).copy());
    }
}
