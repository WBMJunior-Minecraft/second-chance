package io.github.wbmjunior.secondchance;

import io.github.wbmjunior.secondchance.grave.GraveBlock;
import io.github.wbmjunior.secondchance.grave.GraveBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.PushReaction;

import java.util.Set;

/** Builds the mod's block and block entity type. Loaders register them under {@link #GRAVE_ID}. */
public final class ModContent {
    public static final Identifier GRAVE_ID = SecondChance.id("grave");

    private ModContent() {}

    public static GraveBlock makeGrave() {
        GraveBlock block = new GraveBlock(BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, GRAVE_ID))
                .instrument(NoteBlockInstrument.CUSTOM_HEAD)
                .strength(-1.0F, 3600000.0F)
                .noLootTable()
                .pushReaction(PushReaction.IMMOVEABLE)
                .sound(BlockSoundSets.STONE)
                .noOcclusion());
        SecondChance.GRAVE = block;
        return block;
    }

    public static BlockEntityType<GraveBlockEntity> makeGraveEntity() {
        BlockEntityType<GraveBlockEntity> type = new BlockEntityType<>(GraveBlockEntity::new, Set.of(SecondChance.GRAVE));
        SecondChance.GRAVE_ENTITY = type;
        return type;
    }
}
