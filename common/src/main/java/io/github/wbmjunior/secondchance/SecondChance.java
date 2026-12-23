package io.github.wbmjunior.secondchance;

import io.github.wbmjunior.secondchance.grave.GraveBlock;
import io.github.wbmjunior.secondchance.grave.GraveBlockEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.function.Predicate;

/** Shared entry point for both loaders. Each loader calls {@link #init} and registers {@link #GRAVE} and {@link #GRAVE_ENTITY}. */
public final class SecondChance {
    public static final String MOD_ID = "second_chance";
    public static final Logger LOG = LoggerFactory.getLogger("Second Chance");

    public static GraveBlock GRAVE;
    public static BlockEntityType<GraveBlockEntity> GRAVE_ENTITY;

    private static Predicate<String> modLoaded = id -> false;

    private SecondChance() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init(Path configDir, Predicate<String> isModLoaded) {
        modLoaded = isModLoaded;
        Config.load(configDir.resolve("second-chance.properties"));
    }

    public static boolean isModLoaded(String id) {
        return modLoaded.test(id);
    }
}
