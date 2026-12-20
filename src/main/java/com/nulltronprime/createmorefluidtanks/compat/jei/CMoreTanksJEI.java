package com.nulltronprime.createmorefluidtanks.compat.jei;

import java.util.ArrayList;
import java.util.List;

import com.nulltronprime.createmorefluidtanks.CreateMoreFluidTanks;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.runtime.IJeiRuntime;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.common.NeoForge;

@JeiPlugin
public class CMoreTanksJEI implements IModPlugin {

    private IJeiRuntime runtime;
    private boolean hidden;

    public CMoreTanksJEI() {
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
        NeoForge.EVENT_BUS.addListener(this::onRecipesUpdated);
    }

    @Override
    public net.minecraft.resources.ResourceLocation getPluginUid() {
        return CreateMoreFluidTanks.id("jei_plugin");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null)
            tryHideRecipes(mc.level.getRecipeManager());
    }

    private void onClientTick(ClientTickEvent.Post event) {
        if (hidden || runtime == null)
            return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null)
            tryHideRecipes(mc.level.getRecipeManager());
    }

    private void onRecipesUpdated(RecipesUpdatedEvent event) {
        hidden = false;
        tryHideRecipes(event.getRecipeManager());
    }

    private void tryHideRecipes(RecipeManager vanilla) {
        if (hidden || runtime == null || vanilla == null)
            return;
        IRecipeManager recipeManager = runtime.getRecipeManager();
        List<RecipeHolder<CraftingRecipe>> toHide = new ArrayList<>();

        addIfCrafting(vanilla, CreateMoreFluidTanks.id("amethyst_fluid_tank"), toHide);
        addIfCrafting(vanilla, CreateMoreFluidTanks.id("amethyst_fluid_pipe"), toHide);

        if (!toHide.isEmpty()) {
            CreateMoreFluidTanks.LOGGER.info("Hiding {} amethyst recipes from JEI", toHide.size());
            recipeManager.hideRecipes(RecipeTypes.CRAFTING, toHide);
            hidden = true;
        }
    }

    @SuppressWarnings("unchecked")
    private static void addIfCrafting(RecipeManager vanilla, net.minecraft.resources.ResourceLocation id,
                                      List<RecipeHolder<CraftingRecipe>> out) {
        vanilla.byKey(id).ifPresent(holder -> {
            if (holder.value() instanceof CraftingRecipe)
                out.add((RecipeHolder<CraftingRecipe>) holder);
        });
    }
}
