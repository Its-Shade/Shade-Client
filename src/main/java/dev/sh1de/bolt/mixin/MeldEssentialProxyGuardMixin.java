package dev.sh1de.bolt.mixin;

import java.lang.reflect.Method;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Guards EssentialProxyElement.positionState(...) against SpacedArrangement IllegalStateException
 * when PauseScreen/TitleScreen renders before Elementa has laid out an arranged child component.
 */
@Pseudo
@Mixin(targets = "gg.essential.gui.proxies.EssentialProxyElement", remap = false)
abstract class MeldEssentialProxyGuardMixin {
    @Unique private static Method meld$getLeft;
    @Unique private static Method meld$getTop;
    @Unique private static Method meld$getWidth;
    @Unique private static Method meld$getHeight;
    @Unique private static boolean meld$methodsResolved;

    @Unique
    private static void meld$resolveMethods() {
        if (meld$methodsResolved) return;
        meld$methodsResolved = true;
        try {
            Class<?> uiClass = Class.forName("gg.essential.elementa.UIComponent");
            meld$getLeft = uiClass.getMethod("getLeft");
            meld$getTop = uiClass.getMethod("getTop");
            meld$getWidth = uiClass.getMethod("getWidth");
            meld$getHeight = uiClass.getMethod("getHeight");
        } catch (Throwable ignored) {
        }
    }

    @Unique
    private static float meld$safeCall(Method method, Object component) {
        if (method == null || component == null) return 0.0f;
        try {
            return ((Number) method.invoke(component)).floatValue();
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }

    @Redirect(
            method = "positionState",
            at = @At(value = "INVOKE", target = "Lgg/essential/elementa/UIComponent;getLeft()F"),
            require = 0
    )
    private float meld$safeGetLeft(@Coerce Object component) {
        meld$resolveMethods();
        return meld$safeCall(meld$getLeft, component);
    }

    @Redirect(
            method = "positionState",
            at = @At(value = "INVOKE", target = "Lgg/essential/elementa/UIComponent;getTop()F"),
            require = 0
    )
    private float meld$safeGetTop(@Coerce Object component) {
        meld$resolveMethods();
        return meld$safeCall(meld$getTop, component);
    }

    @Redirect(
            method = "positionState",
            at = @At(value = "INVOKE", target = "Lgg/essential/elementa/UIComponent;getWidth()F"),
            require = 0
    )
    private float meld$safeGetWidth(@Coerce Object component) {
        meld$resolveMethods();
        return meld$safeCall(meld$getWidth, component);
    }

    @Redirect(
            method = "positionState",
            at = @At(value = "INVOKE", target = "Lgg/essential/elementa/UIComponent;getHeight()F"),
            require = 0
    )
    private float meld$safeGetHeight(@Coerce Object component) {
        meld$resolveMethods();
        return meld$safeCall(meld$getHeight, component);
    }
}
