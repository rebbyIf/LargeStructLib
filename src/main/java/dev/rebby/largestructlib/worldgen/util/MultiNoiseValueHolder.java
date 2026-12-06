package dev.rebby.largestructlib.worldgen.util;

import dev.rebby.largestructlib.LargeStructureLib;
import dev.rebby.largestructlib.worldgen.density_function.DensityFunctionVisitorWrapper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MultiNoiseValueHolder {

    private static MultiNoiseValueHolder instance = null;

    public static MultiNoiseValueHolder getInstance(){
        if (instance == null) {
            instance = new MultiNoiseValueHolder();
        }
        for (DensityFunctionValueHolder noise : instance.densityFunctions.values()) {
            if (noise.values.size() > 1000000){
                noise.values.clear();
            }
        }
        return instance;
    }

    private final Map<String, DensityFunctionValueHolder> densityFunctions;

    private MultiNoiseValueHolder(){
        densityFunctions = new ConcurrentHashMap<>();
    }

    public void instantiate(Holder<DensityFunction> noise,
                                       Structure.GenerationContext context,
                                       NoiseGeneratorSettings settings){
        ResourceKey<DensityFunction> key = noise.unwrapKey().orElseThrow();
        if (densityFunctions.get(key.location().toString()) == null){
            densityFunctions.put(key.location().toString(), new DensityFunctionValueHolder(noise.value().mapAll(new DensityFunctionVisitorWrapper(context, settings))));
        }
    }

    public void instantiate(Holder<DensityFunction> noise,
                            long seed,
                            boolean useLegacySource,
                            RandomState randomState,
                            PositionalRandomFactory random){
        ResourceKey<DensityFunction> key = noise.unwrapKey().orElseThrow();
        if (densityFunctions.get(key.location().toString()) == null){
            densityFunctions.put(key.location().toString(), new DensityFunctionValueHolder(noise.value().mapAll(new DensityFunctionVisitorWrapper(seed, useLegacySource, randomState, random))));
        }
    }

    public double getValue(Holder<DensityFunction> key, BlockPos pos){
        DensityFunctionValueHolder noise = densityFunctions.get(key.unwrapKey().orElseThrow().location().toString());
        if (noise == null){
            return 0;
        }
        return noise.getValue(pos);
    }

    public double sampleValue(Holder<DensityFunction> key, BlockPos pos){
        DensityFunctionValueHolder noise = densityFunctions.get(key.unwrapKey().orElseThrow().location().toString());
        if (noise == null){
            return 0;
        }
        return noise.sampleValue(pos);
    }

    @EventBusSubscriber(modid = LargeStructureLib.MODID)
    public static class EventHandler{
        @SubscribeEvent
        private static void handleWorldLoad(ServerAboutToStartEvent event){
            instance = new MultiNoiseValueHolder();
            LargeStructureLib.LOGGER.info("Reloading Processor");

        }
    }

    private static class DensityFunctionValueHolder {
        private final DensityFunction densityFunction;
        private final Map<BlockPos, Double> values;

        private DensityFunctionValueHolder(DensityFunction noise){
            this.densityFunction = noise;
            this.values = new ConcurrentHashMap<>();
        }

        private double getValue(BlockPos key){
            Double value = values.get(key);
            if (value == null){
                value = densityFunction.compute(new DensityFunction.SinglePointContext(key.getX(), key.getY(), key.getZ()));
                values.put(key, value);
            }
            return value;
        }

        private double sampleValue(BlockPos key){
            return densityFunction.compute(new DensityFunction.SinglePointContext(key.getX(), key.getY(), key.getZ()));
        }
    }
}
