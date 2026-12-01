package net.bogdanastro.hollowbeta;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import java.util.EnumMap;
import java.util.Map;

import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModEntities {
    /** Отсутствующий — главная сущность (лицо-текстура-«пропуск»). */
    public static final EntityType<MissingEntity> MISSING = Registry.register(Registries.ENTITY_TYPE, HollowBeta.id("missing"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, MissingEntity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 2.4f)).fireImmune().trackRangeChunks(10).build());

    /** Искажённый тестировщик. */
    public static final EntityType<TesterEntity> TESTER = Registry.register(Registries.ENTITY_TYPE, HollowBeta.id("tester"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, TesterEntity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 1.95f)).fireImmune().trackRangeChunks(10).build());

    /** Притаившийся — тварь тьмы. */
    public static final EntityType<LurkerEntity> LURKER = Registry.register(Registries.ENTITY_TYPE, HollowBeta.id("lurker"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, LurkerEntity::new)
                    .dimensions(EntityDimensions.fixed(1.2f, 0.8f)).fireImmune().trackRangeChunks(8).build());

    /** 14 видов аномалий (см. AnomalyEntity.Kind). */
    public static final Map<AnomalyEntity.Kind, EntityType<AnomalyEntity>> ANOMALY = new EnumMap<>(AnomalyEntity.Kind.class);

    static {
        for (AnomalyEntity.Kind k : AnomalyEntity.Kind.values()) {
            ANOMALY.put(k, Registry.register(Registries.ENTITY_TYPE, HollowBeta.id(k.id),
                    FabricEntityTypeBuilder.<AnomalyEntity>create(SpawnGroup.MONSTER, (type, world) -> new AnomalyEntity(type, world, k))
                            .dimensions(EntityDimensions.fixed(k.w, k.h)).fireImmune().trackRangeChunks(10).build()));
        }
    }

    public static void register() {
        for (AnomalyEntity.Kind k : AnomalyEntity.Kind.values()) {
            FabricDefaultAttributeRegistry.register(ANOMALY.get(k), AnomalyEntity.createAttributes(k));
        }
        FabricDefaultAttributeRegistry.register(MISSING, MissingEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(TESTER, TesterEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(LURKER, LurkerEntity.createAttributes());
    }

    private ModEntities() {}
}
