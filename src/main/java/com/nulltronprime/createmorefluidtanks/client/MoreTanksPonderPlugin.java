package com.nulltronprime.createmorefluidtanks.client;

import com.nulltronprime.createmorefluidtanks.CreateMoreFluidTanks;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import com.simibubi.create.infrastructure.ponder.scenes.fluid.PipeScenes;
import com.simibubi.create.infrastructure.ponder.scenes.fluid.FluidTankScenes;

import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class MoreTanksPonderPlugin implements PonderPlugin {

    private static final ResourceLocation[] TANKS = {
            CreateMoreFluidTanks.id("brass_fluid_tank"),
            CreateMoreFluidTanks.id("sturdy_fluid_tank"),
            CreateMoreFluidTanks.id("rose_gold_fluid_tank"),
            CreateMoreFluidTanks.id("silver_fluid_tank"),
            CreateMoreFluidTanks.id("amethyst_fluid_tank")
    };

    private static final ResourceLocation[] PIPES = {
            CreateMoreFluidTanks.id("brass_fluid_pipe"),
            CreateMoreFluidTanks.id("sturdy_fluid_pipe"),
            CreateMoreFluidTanks.id("rose_gold_fluid_pipe"),
            CreateMoreFluidTanks.id("silver_fluid_pipe"),
            CreateMoreFluidTanks.id("amethyst_fluid_pipe")
    };

    @Override
    public String getModId() {
        return CreateMoreFluidTanks.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(TANKS)
                .addStoryBoard(ResourceLocation.fromNamespaceAndPath("create", "fluid_tank/storage"),
                        FluidTankScenes::storage, AllCreatePonderTags.FLUIDS)
                .addStoryBoard(ResourceLocation.fromNamespaceAndPath("create", "fluid_tank/sizes"),
                        FluidTankScenes::sizes);
        helper.forComponents(PIPES)
                .addStoryBoard(ResourceLocation.fromNamespaceAndPath("create", "fluid_pipe/flow"),
                        PipeScenes::flow, AllCreatePonderTags.FLUIDS)
                .addStoryBoard(ResourceLocation.fromNamespaceAndPath("create", "fluid_pipe/interaction"),
                        PipeScenes::interaction)
                .addStoryBoard(ResourceLocation.fromNamespaceAndPath("create", "fluid_pipe/encasing"),
                        PipeScenes::encasing);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        for (ResourceLocation tank : TANKS)
            helper.addTagToComponent(tank, AllCreatePonderTags.FLUIDS);
        for (ResourceLocation pipe : PIPES)
            helper.addTagToComponent(pipe, AllCreatePonderTags.FLUIDS);
    }
}
