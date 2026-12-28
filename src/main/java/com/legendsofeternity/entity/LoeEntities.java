package com.legendsofeternity.entity;

import com.legendsofeternity.LegendsOfEternity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class LoeEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
        DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, LegendsOfEternity.MODID);

    public static final RegistryObject<EntityType<DeadSniperEntity>> DEAD_SNIPER = ENTITY_TYPES.register("dead_sniper",
        () -> EntityType.Builder.of(DeadSniperEntity::new, MobCategory.MONSTER)
            .sized(0.6F, 1.99F).clientTrackingRange(8).build("dead_sniper"));

    public static final RegistryObject<EntityType<Zombie>> WINTER_GHOUL = ENTITY_TYPES.register("winter_ghoul",
        () -> EntityType.Builder.<Zombie>of(Zombie::new, MobCategory.MONSTER)
            .sized(0.6F, 1.95F).clientTrackingRange(8).build("winter_ghoul"));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(DEAD_SNIPER.get(), Skeleton.createAttributes().build());
        event.put(WINTER_GHOUL.get(), Zombie.createAttributes().build());
    }

    private LoeEntities() { }
}
