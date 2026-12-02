package dev.rebby.largestructlib.worldgen.noise;

import dev.rebby.largestructlib.LargeStructureLib;
import dev.rebby.largestructlib.worldgen.structure.LargeJigsawStructure;
import dev.rebby.largestructlib.worldgen.structure.util.MultiNoiseValueHolder;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import org.checkerframework.checker.units.qual.C;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class NormalNoiseWrapper extends NormalNoise {

    private static final Map<String, Map<Vec3, Double>> cache = new ConcurrentHashMap<>();

    private final String key;

    public NormalNoiseWrapper(RandomSource random, NoiseParameters parameters,
                              ResourceKey<NoiseParameters> key, boolean useLegacyNetherBiome) {
        super(random, parameters, useLegacyNetherBiome);
        this.key = key.location().toString();
    }

    @Override
    public double getValue(double x, double y, double z) {
        Vec3 pos = new Vec3(x, y, z);

        if (!cache.containsKey(key)) {
            cache.put(key, new ConcurrentHashMap<>());
        }
        if (cache.get(key).size() > 1000000) {
            cache.get(key).clear();
        }
        double value;
        if (!cache.get(key).containsKey(pos)) {
            value = super.getValue(x, y, z);
            cache.get(key).put(pos, value);
            return value;
        }
        return cache.get(key).get(pos);
    }

    @EventBusSubscriber(modid = LargeStructureLib.MODID)
    public static class EventHandler{
        @SubscribeEvent
        private static void handleWorldLoad(ServerAboutToStartEvent event){
            cache.clear();
            LargeStructureLib.LOGGER.info("Reloading Noise Cache!");

        }
    }
}
