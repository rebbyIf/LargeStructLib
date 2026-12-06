package dev.rebby.largestructlib.worldgen.density_function;

import dev.rebby.largestructlib.mixin.worldgen.RandomStateAccessor;
import dev.rebby.largestructlib.worldgen.noise.NormalNoiseWrapper;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Copied from Minecraft's Source Code & ApolloUnknownDev's Lithostiched!
 */
public class DensityFunctionVisitorWrapper implements DensityFunction.Visitor {
    private final Map<DensityFunction, DensityFunction> wrapped = new ConcurrentHashMap<>();
    private final boolean useLegacySource;
    private final long seed;
    final RandomState randomState;
    final PositionalRandomFactory random;

    public DensityFunctionVisitorWrapper(Structure.GenerationContext context, NoiseGeneratorSettings settings){
        this(context.seed(), settings.useLegacyRandomSource(), context.randomState(), ((RandomStateAccessor)(Object)context.randomState()).getRandom());
    }

    public DensityFunctionVisitorWrapper(long seed, boolean useLegacySource, RandomState randomState, PositionalRandomFactory random) {
        this.seed = seed;
        this.useLegacySource = useLegacySource;
        this.randomState = randomState;
        this.random = random;
    }


    private RandomSource newLegacyInstance(long seed) {
        return new LegacyRandomSource(this.seed + seed);
    }

    @SuppressWarnings("deprecation")
    public DensityFunction.@NotNull NoiseHolder visitNoise(DensityFunction.NoiseHolder noiseHolder) {
        Holder<NormalNoise.NoiseParameters> holder = noiseHolder.noiseData();
        if (this.useLegacySource) {
            if (holder.is(Noises.TEMPERATURE)) {
                NormalNoise normalnoise3 = NormalNoise.createLegacyNetherBiome(this.newLegacyInstance(0L), new NormalNoise.NoiseParameters(-7, (double)1.0F, new double[]{(double)1.0F}));
                //NormalNoise normalnoise3 = new NormalNoiseWrapper(this.newLegacyInstance(0L), new NormalNoise.NoiseParameters(-7, (double)1.0F, new double[]{(double)1.0F}), holder.unwrapKey().orElseThrow(), false);
                return new DensityFunction.NoiseHolder(holder, normalnoise3);
            }

            if (holder.is(Noises.VEGETATION)) {
                NormalNoise normalnoise2 = NormalNoise.createLegacyNetherBiome(this.newLegacyInstance(1L), new NormalNoise.NoiseParameters(-7, (double)1.0F, new double[]{(double)1.0F}));
                //NormalNoise normalnoise2 = new NormalNoiseWrapper(this.newLegacyInstance(1L), new NormalNoise.NoiseParameters(-7, (double)1.0F, new double[]{(double)1.0F}), holder.unwrapKey().orElseThrow(), false);
                return new DensityFunction.NoiseHolder(holder, normalnoise2);
            }

            if (holder.is(Noises.SHIFT)) {
                NormalNoise normalnoise1 = NormalNoise.create(this.random.fromHashOf(Noises.SHIFT.location()), new NormalNoise.NoiseParameters(0, (double)0.0F, new double[0]));
                //NormalNoise normalnoise1 = new NormalNoiseWrapper(this.random.fromHashOf(Noises.SHIFT.location()), new NormalNoise.NoiseParameters(0, (double)0.0F, new double[0]), holder.unwrapKey().orElseThrow(), true);
                return new DensityFunction.NoiseHolder(holder, normalnoise1);
            }
        }

        //NormalNoise normalnoise = getOrCreateNoise(holder.unwrapKey().orElseThrow());
        NormalNoise normalnoise = randomState.getOrCreateNoise(holder.unwrapKey().orElseThrow());
        return new DensityFunction.NoiseHolder(holder, normalnoise);
    }

    private NormalNoise getOrCreateNoise(ResourceKey<NormalNoise.NoiseParameters> key){
        RandomStateAccessor randomStateAccessor = ((RandomStateAccessor)(Object)randomState);
        assert randomStateAccessor != null;
        NormalNoise noise = randomStateAccessor.getNoiseInstances().computeIfAbsent(key, k -> instantiate(randomStateAccessor.getNoises(), randomStateAccessor.getRandom(), key));
        if (!(noise instanceof NormalNoiseWrapper)) {
            noise = instantiate(randomStateAccessor.getNoises(), randomStateAccessor.getRandom(), key);
            randomStateAccessor.getNoiseInstances().put(key, noise);
        }
        return noise;
    }

    public static NormalNoiseWrapper instantiate(
            HolderGetter<NormalNoise.NoiseParameters> noises, PositionalRandomFactory random, ResourceKey<NormalNoise.NoiseParameters> resourceKey
    ) {
        Holder<NormalNoise.NoiseParameters> holder = noises.getOrThrow(resourceKey);
        return new NormalNoiseWrapper(random.fromHashOf(holder.unwrapKey().orElseThrow().location()), holder.value(), resourceKey, true);
    }

    private DensityFunction wrapNew(DensityFunction densityFunction) {
        if (densityFunction instanceof BlendedNoise blendednoise) {
            RandomSource randomsource = this.useLegacySource ? this.newLegacyInstance(0L) : this.random.fromHashOf(ResourceLocation.withDefaultNamespace("terrain"));
            return blendednoise.withNewRandom(randomsource);
        } else {
            return densityFunction instanceof DensityFunctions.EndIslandDensityFunction ? new DensityFunctions.EndIslandDensityFunction(this.seed) : densityFunction;
        }
    }

    public @NotNull DensityFunction apply(@NotNull DensityFunction densityFunction) {
        return this.wrapped.computeIfAbsent(densityFunction, this::wrapNew);
    }
}
