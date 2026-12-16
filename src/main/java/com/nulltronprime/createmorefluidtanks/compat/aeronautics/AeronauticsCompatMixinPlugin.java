package com.nulltronprime.createmorefluidtanks.compat.aeronautics;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;


public class AeronauticsCompatMixinPlugin implements IMixinConfigPlugin {
    private static final boolean AERONAUTICS_PRESENT;

    static {
        AERONAUTICS_PRESENT = classExists(
                "dev.eriksonn.aeronautics.content.blocks.hot_air.steam_vent.SteamVentBlockEntity");
    }

    private static boolean classExists(String className) {
        return AeronauticsCompatMixinPlugin.class.getClassLoader()
                .getResource(className.replace('.', '/') + ".class") != null;
    }

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() { return null; }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return AERONAUTICS_PRESENT;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() { return null; }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
