package ru.mjkey.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RuOutMixinPlugin implements IMixinConfigPlugin {
    static {
        patchDisallowedMods();
    }

    @Override
    public void onLoad(String mixinPackage) {
        patchDisallowedMods();
    }

    public static void patchDisallowedMods() {
        try {
            Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
            unsafeField.setAccessible(true);
            Unsafe unsafe = (Unsafe) unsafeField.get(null);

            Class<?> checkerClass = Class.forName("com.draftoutmc.draftout.DisallowedModsChecker");
            Field allowedModsField = checkerClass.getDeclaredField("ALLOWED_MODS");

            Object base = unsafe.staticFieldBase(allowedModsField);
            long offset = unsafe.staticFieldOffset(allowedModsField);

            @SuppressWarnings("unchecked")
            Set<String> currentAllowed = (Set<String>) unsafe.getObject(base, offset);
            if (currentAllowed != null) {
                Set<String> updatedAllowed = new HashSet<>(currentAllowed);
                updatedAllowed.add("ruout");

                unsafe.putObject(base, offset, updatedAllowed);
                System.out.println("[RuOutMixinPlugin] Successfully whitelisted 'ruout' in DisallowedModsChecker.ALLOWED_MODS");
            }
        } catch (Throwable t) {
            System.err.println("[RuOutMixinPlugin] Error patching DisallowedModsChecker: " + t);
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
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
