package io.github.blaublue1303.airshiptimetable.compat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import com.mojang.logging.LogUtils;

import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;

/**
 * Applies the Railways Navigator mixins of one config only if the installed Navigator has the classes they are written
 * for. Version 0.10+ (timetable index) and 0.9.x (route graph) work completely differently, so each has its own mixin
 * config; the one that does not fit is skipped without an error.
 */
public final class CrnMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String CRN_MOD_ID = "createrailwaysnavigator";
    private static final String INDEX_CLASS = "de/mrjulsen/crn/core/navigator/index/TimetableIndex.class";
    private static final String GRAPH_CLASS = "de/mrjulsen/crn/data/navigation/NavigableGraph.class";

    private boolean apply;

    @Override
    public void onLoad(String mixinPackage) {
        boolean legacy = mixinPackage.contains(".crn091.");
        apply = navigatorSupported(legacy ? GRAPH_CLASS : INDEX_CLASS, legacy ? "0.9" : "0.10+");
    }

    private static boolean navigatorSupported(String markerClass, String versionName) {
        try {
            ModFileInfo file = LoadingModList.get().getModFileById(CRN_MOD_ID);
            if (file == null) {
                return false;
            }
            Path marker = file.getFile().findResource(markerClass);
            boolean supported = marker != null && Files.exists(marker);
            if (supported) {
                LOGGER.info("Airship Timetable: Create Railways Navigator {} found, airships are added to its route search",
                        versionName);
            }
            return supported;
        } catch (Throwable t) {
            LOGGER.warn("Airship Timetable: could not check the Create Railways Navigator version, integration off", t);
            return false;
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return apply;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
