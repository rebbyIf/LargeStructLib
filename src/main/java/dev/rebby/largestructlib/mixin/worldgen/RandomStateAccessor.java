package dev.rebby.largestructlib.mixin.worldgen;


import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(RandomState.class)
public interface RandomStateAccessor {
    @Accessor("random")
    @Mutable
    PositionalRandomFactory getRandom();

    @Accessor("noiseIntances")
    @Mutable
    Map<ResourceKey<NormalNoise.NoiseParameters>, NormalNoise> getNoiseInstances();

    @Accessor("noises")
    @Mutable
    HolderGetter<NormalNoise.NoiseParameters> getNoises();
}
