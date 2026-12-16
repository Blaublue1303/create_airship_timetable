package io.github.blaublue1303.airshiptimetable.compat.crn;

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
 * Applies the Railways Navigator mixins only if the Navigator is installed and has the timetable index of version 0.10
 * or newer. Older versions (0.9.x) work completely differently and are skipped without an error.
 */
public final class CrnMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String CRN_MOD_ID = "createrailwaysnavigator";
    private static final String INDEX_CLASS = "de/mrjulsen/crn/core/navigator/index/TimetableIndex.class";

    private boolean apply;

    @Override
    public void onLoad(String mixinPackage) {
        apply = navigatorSupported();
    }

    private static boolean navigatorSupported() {
        try {
            ModFileInfo file = LoadingModList.get().getModFileById(CRN_MOD_ID);
            if (file == null) {
                return false;
            }
            Path index = file.getFile().findResource(INDEX_CLASS);
            boolean supported = index != null && Files.exists(index);
            if (supported) {
                LOGGER.info("Airship Timetable: Create Railways Navigator found, airships are added to its route search");
            } else {
                LOGGER.info("Airship Timetable: this Create Railways Navigator version is not supported (0.10 or newer needed), "
                        + "airships are not added to its route search");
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
