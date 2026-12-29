package dev.sh1de.bolt.mixin;

import java.lang.reflect.Constructor;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.smpessentials.gui.Theme;
import pl.smpessentials.module.Module;

/** Renders real 3D module item icons even on the TitleScreen before item data components are bound. */
@Mixin(Theme.class)
abstract class SmpThemeIconMixin {
    @Unique
    private static final Map<Item, ItemStack> meld$previewCache = new IdentityHashMap<>();
    @Unique
    private static final Set<ItemStack> meld$syntheticStacks = Collections.newSetFromMap(new IdentityHashMap<>());
    @Unique
    private static final Set<String> meld$loggedIconErrors = ConcurrentHashMap.newKeySet();
    @Unique
    private static Constructor<ItemStack> meld$rawItemStackCtor;
    @Unique
    private static boolean meld$ctorLookupAttempted;

    @Redirect(
            method = "icon",
            at = @At(value = "NEW", target = "net.minecraft.world.item.ItemStack")
    )
    private static ItemStack meld$createSafeModuleIcon(ItemLike itemLike) {
        Item item = itemLike.asItem();
        Holder.Reference<Item> holder = item.builtInRegistryHolder();
        if (holder.areComponentsBound()) {
            return new ItemStack(item);
        }
        ItemStack cached = meld$previewCache.get(item);
        if (cached != null) {
            return cached;
        }
        try {
            Constructor<ItemStack> ctor = meld$getRawCtor();
            if (ctor == null) {
                return ItemStack.EMPTY;
            }
            Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
            DataComponentMap baseComponents = DataComponentMap.builder()
                    .set(DataComponents.ITEM_MODEL, itemId)
                    .build();
            ItemStack preview = ctor.newInstance(holder, 1, new PatchedDataComponentMap(baseComponents));
            meld$previewCache.put(item, preview);
            meld$syntheticStacks.add(preview);
            return preview;
        } catch (Throwable error) {
            meld$logIconErrorOnce(item, error);
            return ItemStack.EMPTY;
        }
    }

    @Inject(method = "icon", at = @At("RETURN"))
    private static void meld$retryDeferredModuleIcon(GuiGraphicsExtractor graphics, Module module, int x, int y, CallbackInfo ci) {
        if (module.iconItem != null && (module.icon == ItemStack.EMPTY || meld$syntheticStacks.contains(module.icon))) {
            module.icon = null;
        }
    }

    @Unique
    private static Constructor<ItemStack> meld$getRawCtor() {
        if (meld$ctorLookupAttempted) {
            return meld$rawItemStackCtor;
        }
        meld$ctorLookupAttempted = true;
        try {
            Constructor<ItemStack> ctor = ItemStack.class.getDeclaredConstructor(
                    Holder.class, int.class, PatchedDataComponentMap.class);
            ctor.setAccessible(true);
            meld$rawItemStackCtor = ctor;
        } catch (Throwable error) {
            meld$logIconErrorOnce(null, error);
        }
        return meld$rawItemStackCtor;
    }

    @Unique
    private static void meld$logIconErrorOnce(Item item, Throwable error) {
        String key = String.valueOf(item) + ":" + error.getClass().getSimpleName();
        if (meld$loggedIconErrors.add(key)) {
            System.err.println("[Shade] Failed to build preview module icon for " + item + ": " + error);
        }
    }
}
