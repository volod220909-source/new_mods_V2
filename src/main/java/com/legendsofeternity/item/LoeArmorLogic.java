package com.legendsofeternity.item;

import java.util.UUID;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class LoeArmorLogic {
    private static final UUID SET_ARMOR = UUID.fromString("a13dcb15-1000-43e2-8d91-170000000001");
    private static final UUID SET_SPEED = UUID.fromString("a13dcb15-1000-43e2-8d91-170000000002");
    private static final UUID SET_ATTACK = UUID.fromString("a13dcb15-1000-43e2-8d91-170000000003");
    private static final UUID CLOAK_SPEED = UUID.fromString("a13dcb15-1000-43e2-8d91-170000000004");
    private static final UUID CLOAK_ATTACK = UUID.fromString("a13dcb15-1000-43e2-8d91-170000000005");

    public static void tick(Player player) {
        if (player.level().isClientSide) return;
        String fullSet = fullSetClass(player);
        modifier(player, Attributes.ARMOR, SET_ARMOR, "loe_class_set_armor", fullSet.equals("warrior") ? 2.0D : 0.0D, AttributeModifier.Operation.ADDITION);
        modifier(player, Attributes.MOVEMENT_SPEED, SET_SPEED, "loe_class_set_speed",
            fullSet.equals("archer") ? 0.10D : fullSet.equals("assassin") ? 0.15D : 0.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        modifier(player, Attributes.ATTACK_SPEED, SET_ATTACK, "loe_class_set_attack",
            fullSet.equals("assassin") ? 0.10D : 0.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);

        boolean cloak = player.getItemBySlot(EquipmentSlot.CHEST).is(LoeItems.SNIPER_CLOAK.get());
        modifier(player, Attributes.MOVEMENT_SPEED, CLOAK_SPEED, "loe_sniper_cloak_speed", cloak ? 0.10D : 0.0D,
            AttributeModifier.Operation.MULTIPLY_TOTAL);
        modifier(player, Attributes.ATTACK_SPEED, CLOAK_ATTACK, "loe_sniper_cloak_attack", cloak ? 0.05D : 0.0D,
            AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    public static boolean wearingCloak(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).is(LoeItems.SNIPER_CLOAK.get());
    }

    private static String fullSetClass(Player player) {
        String classId = null;
        int pieces = 0;
        for (ItemStack stack : player.getArmorSlots()) {
            if (!(stack.getItem() instanceof LoeItems.ClassArmorItem armor)) return "";
            if (classId == null) classId = armor.classId();
            else if (!classId.equals(armor.classId())) return "";
            pieces++;
        }
        return pieces == 4 && classId != null ? classId : "";
    }

    private static void modifier(Player player, Attribute attribute, UUID id, String name, double amount,
                                 AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        AttributeModifier existing = instance.getModifier(id);
        if (existing != null && existing.getAmount() == amount) return;
        instance.removeModifier(id);
        if (amount != 0.0D) instance.addTransientModifier(new AttributeModifier(id, name, amount, operation));
    }

    private LoeArmorLogic() { }
}
