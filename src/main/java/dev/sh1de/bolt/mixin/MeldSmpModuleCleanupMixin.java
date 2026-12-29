package dev.sh1de.bolt.mixin;

import dev.sh1de.bolt.client.MeldArmorHudModule;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.smpessentials.module.Modules;

@Mixin(targets = "pl.smpessentials.module.Modules", remap = false)
abstract class MeldSmpModuleCleanupMixin {
    @Inject(method = "<clinit>", at = @At("TAIL"), remap = false)
    private static void meld$removeReplacedModulesAndRegisterArmorHud(CallbackInfo ci) {
        Modules.INVENTORY_SNEAK.enabled = false;
        Modules.ARMOR_STATUS.enabled = false;
        Modules.BIND_COMMANDS.enabled = false;
        Modules.ALWAYS_SPRINT.enabled = false;

        Modules.ALL.removeIf(module ->
module.id.equals("inventory_sneak")
                        || module.id.equals("armor_status")
                        || module.id.equals("bind_commands")
                        || module.id.equals("always_sprint"));

        Modules.HUD.removeIf(module -> module.id.equals("armor_status"));

        boolean armorHudRegistered = Modules.ALL.stream()
                .anyMatch(module -> module.id.equals("meld_armor_hud"));
        if (!armorHudRegistered) {
            Modules.add(MeldArmorHudModule.INSTANCE, Items.IRON_CHESTPLATE);
        }
    }
}

