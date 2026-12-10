package com.habitrain.vanillaoverride.compat;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Set;

/** Optional Port adaptation fails visibly and atomically instead of crashing on dependency drift. */
public final class VanillaMixinPlugin implements IMixinConfigPlugin {
    @Override public boolean shouldApplyMixin(String target, String mixin) {
        if (!mixin.endsWith(".PortModifierDelayMixin")) return true;
        try {
            var resolver = FabricLoader.getInstance().getMappingResolver();
            ClassNode node = MixinService.getService().getBytecodeProvider().getClassNode(target);
            String problem = com.habitrain.vanillaoverride.compat.PortCompatibility.incompatibility(node,
                    resolver.mapClassName("intermediary", "net.minecraft.class_1657").replace('.', '/'),
                    resolver.mapClassName("intermediary", "net.minecraft.class_3222").replace('.', '/'),
                    resolver.mapClassName("intermediary", "net.minecraft.class_3738").replace('.', '/'));
            if (problem == null) {
                LoggerFactory.getLogger("vanilla_override/port").info("Port delayed-callback compatibility verified");
                return true;
            }
            LoggerFactory.getLogger("vanilla_override/port").warn("Port adaptation disabled: {}", problem);
        } catch (Exception error) {
            LoggerFactory.getLogger("vanilla_override/port").warn("Port adaptation disabled: cannot inspect dependency", error);
        }
        return false;
    }
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
