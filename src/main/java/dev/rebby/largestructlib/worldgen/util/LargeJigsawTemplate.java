package dev.rebby.largestructlib.worldgen.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import org.apache.commons.compress.utils.Lists;
import org.jetbrains.annotations.NotNull;
import telepathicgrunt.structure_layout_optimizer.utils.BoxOctree;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class LargeJigsawTemplate {

    private final Map<ChunkPos, List<StructurePiece>> pieces;
    private final BlockPos center;
    private final AtomicBoolean isntSetUp;



    public LargeJigsawTemplate(BlockPos center) {
        this.center = center;
        this.isntSetUp = new AtomicBoolean(true);
        pieces = new ConcurrentHashMap<>();
        //pieces = Collections.synchronizedList(new ArrayList<>());
    }

    public @NotNull Optional<Structure.GenerationStub> generate(
            Structure.GenerationContext context,
            Holder<StructureTemplatePool> startPool,
            Optional<ResourceLocation> startJigsawName,
            int maxDepth,
            BlockPos pos,
            boolean useExpansionHack,
            Optional<Heightmap.Types> projectStartToHeightmap,
            int maxDistanceFromCenter,
            PoolAliasLookup aliasLookup,
            DimensionPadding dimensionPadding,
            LiquidSettings liquidSettings,
            float frequency,
            int salt){

        if (isntSetUp.get()) {
            LegacyRandomSource r = new LegacyRandomSource(context.seed());
            LegacyRandomSource r1 = new LegacyRandomSource(center.asLong());
            LegacyRandomSource r2 = new LegacyRandomSource(salt);
            LegacyRandomSource r3 = new LegacyRandomSource(r.nextLong() + r1.nextLong() + r2.nextLong());
            if (r3.nextFloat() <= frequency) {
                List<StructurePiece> pieces1 = Collections.synchronizedList(setUp(
                        context,
                        startPool,
                        startJigsawName,
                        maxDepth,
                        pos,
                        useExpansionHack,
                        projectStartToHeightmap,
                        maxDistanceFromCenter,
                        aliasLookup,
                        dimensionPadding,
                        liquidSettings,
                        new LegacyRandomSource(r.nextLong() + r1.nextLong() + r2.nextLong())));


                for (StructurePiece piece : pieces1){
                    ChunkPos chunkPos = new ChunkPos(piece.getLocatorPosition());
                    List<StructurePiece> chunkPieces = pieces.computeIfAbsent(chunkPos, k -> Collections.synchronizedList(new ArrayList<>()));
                    chunkPieces.add(piece);
                }
            }


            isntSetUp.set(false);
        }

        ChunkPos key = new ChunkPos(pos);
        List<StructurePiece> pieces2 = pieces.get(key);

        if (pieces2 == null || pieces2.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new Structure.GenerationStub(pieces2.getFirst().getLocatorPosition(), (builder) -> {
            pieces2.forEach(builder::addPiece);
        }));
    }

    private List<StructurePiece> setUp(
            Structure.GenerationContext context,
            Holder<StructureTemplatePool> startPool,
            Optional<ResourceLocation> startJigsawName,
            int maxDepth,
            BlockPos pos,
            boolean useExpansionHack,
            Optional<Heightmap.Types> projectStartToHeightmap,
            int maxDistanceFromCenter,
            PoolAliasLookup aliasLookup,
            DimensionPadding dimensionPadding,
            LiquidSettings liquidSettings,
            RandomSource random){



        Optional<Structure.GenerationStub> stub = LargeJigsawPlacement.addPieces(context,
                startPool,
                startJigsawName,
                maxDepth,
                center,
                useExpansionHack,
                projectStartToHeightmap,
                maxDistanceFromCenter,
                aliasLookup,
                dimensionPadding,
                liquidSettings,
                random);
        if (stub.isPresent()) {
            StructurePiecesBuilder builder = new StructurePiecesBuilder();
            stub.get().generator().ifLeft(consumer ->
                    consumer.accept(builder));
            return builder.build().pieces();
        }

        return Lists.newArrayList();

    }

    public static class Empty extends LargeJigsawTemplate {
        public Empty(BlockPos center) {
            super(center);
        }

        @Override
        public @NotNull Optional<Structure.GenerationStub> generate(Structure.GenerationContext context, Holder<StructureTemplatePool> startPool, Optional<ResourceLocation> startJigsawName, int maxDepth, BlockPos pos, boolean useExpansionHack, Optional<Heightmap.Types> projectStartToHeightmap, int maxDistanceFromCenter, PoolAliasLookup aliasLookup, DimensionPadding dimensionPadding, LiquidSettings liquidSettings, float frequency, int salt) {
            return Optional.empty();
        }
    }


}
