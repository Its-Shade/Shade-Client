package dev.sh1de.bolt.mixin;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import dev.sh1de.bolt.client.BOLTClient;
import dev.sh1de.bolt.client.MeldEssentialCompat;
import dev.sh1de.bolt.client.MeldKeybinds;
import dev.sh1de.bolt.gui.MeldFreshArmorConfigScreen;
import dev.sh1de.bolt.gui.MeldGlowConfigScreen;
import dev.sh1de.bolt.gui.MeldModulePreviews;
import dev.sh1de.bolt.gui.MeldMouseTweaksConfigScreen;
import dev.sh1de.bolt.gui.MeldOthersTab;
import dev.sh1de.bolt.gui.MeldProfiles;
import dev.sh1de.bolt.gui.MeldProfilesScreen;
import dev.sh1de.bolt.gui.MeldRoundedGui;
import dev.sh1de.bolt.gui.MeldShadeProfiles;
import dev.sh1de.bolt.gui.MeldUkulibConfigScreen;
import dev.sh1de.bolt.waypoints.ShadeWaypoint;
import dev.sh1de.bolt.waypoints.ShadeWaypointEditScreen;
import dev.sh1de.bolt.waypoints.ShadeWaypoints;
import dev.sh1de.bolt.waypoints.ShadeWaypointsScreen;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.component.ResolvableProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.smpessentials.Config;
import pl.smpessentials.gui.ModulesScreen;
import pl.smpessentials.gui.Sounds;
import pl.smpessentials.gui.Theme;
import pl.smpessentials.module.HudModule;
import pl.smpessentials.module.Module;
import pl.smpessentials.module.Modules;

/**
 * Phase 4 Shade Mod Menu redesign (Dark Glass UI, Image 3 layout):
 *  - Left sidebar: Shade logo + title, Mods, Profiles, Phone Gallery, bottom-left Edit HUD + Accounts.
 *  - Top horizontal filter pills + clean search bar + X close button.
 *  - Crisp 4-column scrollable Dark Glass mod grid (star favorite, pill toggle, icon, title, subtitle).
 *  - Profiles tab with List View backed by config/shade_profiles/ (Create/Save/Switch/Rename/Delete).
 */
@Mixin(ModulesScreen.class)
abstract class MeldModulesScreenMixin extends Screen {
    @Unique private static final Identifier SHADE_LOGO =
            Identifier.fromNamespaceAndPath("dev_sh1de", "textures/gui/title/shade_logo.png");
    @Unique private static final String[] NAV_TABS = {"Modules", "Profiles", "Phone Gallery"};
    @Unique private static final String[] NAV_SUBS = {"Shade Mods", "Custom Profiles", "Coming Soon"};
    @Unique private static final String[] CATEGORIES = {
            "All", "Favorites", "Visuals", "HUD", "Utility", "Combat", "Waypoints", "Disabled", "Mod Menu"
    };
    @Unique private static final int SIDEBAR_W = 118;
    @Unique private static final int CARD_H = 54;
    @Unique private static final int CARD_GAP = 6;
    @Unique private static final int ROW_STEP = CARD_H + CARD_GAP;
    @Unique private static final int ACTION_BTN_W = 112;
    @Unique private static final int ACTION_BTN_H = 18;
    @Unique private static final int KEYBIND_BTN_W = 136;
    @Unique private static final int KEYBIND_BTN_H = 18;

    @Unique private String activeTab = "Modules";
    @Unique private String selectedCategory = "All";
    @Unique private String listeningKeybindModuleId;
    @Unique private long openedAtNanos;
    @Unique private int lastMouseX;
    @Unique private int lastMouseY;
    @Unique private final MeldOthersTab othersTab = new MeldOthersTab();

    @Unique private EditBox profileInput;
    @Unique private String profileInputMode; // "create" or "rename"
    @Unique private String renamingSlug;
    @Unique private double profilesScroll;
    @Unique private String profileStatus = "";
    @Unique private long profileStatusUntil;
    @Unique private ResolvableProfile cachedAccountProfile;
    @Unique private boolean wpShowAllDims;
    @Unique private double wpScroll;

    protected MeldModulesScreenMixin(Component title) {
        super(title);
    }

    @Unique
    private int meld$cols(ModulesScreen screen) {
        return screen.contentWidth() >= 340 ? 4 : (screen.contentWidth() >= 250 ? 3 : 2);
    }

    @Inject(method = "filtered", at = @At("RETURN"), cancellable = true)
    private void meld$filterAndSortModules(CallbackInfoReturnable<List<Module>> cir) {
        if ("Waypoints".equals(selectedCategory)) {
            cir.setReturnValue(List.of());
            return;
        }
        List<Module> sorted = new ArrayList<>(cir.getReturnValue());
        sorted.removeIf(MeldModulesScreenMixin::isGroupedOrHidden);

        if ("Favorites".equals(selectedCategory)) {
            sorted.removeIf(module -> !BOLTClient.isFavoriteModule(module.id));
        } else if ("Disabled".equals(selectedCategory)) {
            sorted.removeIf(module -> module.enabled);
        } else if (!"All".equals(selectedCategory)) {
            sorted.removeIf(module -> !categorize(module).equals(selectedCategory));
        }

        sorted.sort(Comparator.comparing((Module module) -> !BOLTClient.isFavoriteModule(module.id))
                .thenComparing(module -> module.name, String.CASE_INSENSITIVE_ORDER));
        cir.setReturnValue(sorted);
    }

    @Unique
    private static boolean isGroupedOrHidden(Module module) {
        return module.id.equals("obvious_string")
                || module.id.equals("meld_fast_xp")
                || module.id.equals("meld_mend_iq")
                || module.id.equals("copy_chat")
                || module.id.equals("stack_chat")
                || module == Modules.SHIELD_RAISE || module == Modules.SIDE_SHIELD
                || module == Modules.SHIELD_FIXES || module == Modules.SHIELD_STATUS
                || module == Modules.SMALL_TOTEM || module == Modules.ELYTRA_PITCH;
    }

    @Unique
    private static String categorize(Module module) {
        if (module instanceof HudModule) return "HUD";
        String id = module.id.toLowerCase(Locale.ROOT);
        String name = module.name.toLowerCase(Locale.ROOT);
        if (id.contains("shield") || id.contains("attack") || id.contains("freelook")
                || id.contains("hitbox") || id.contains("reach") || id.contains("combo")
                || id.contains("jump_reset") || id.contains("armor_status") || id.contains("mend_iq")
                || id.contains("spear_damage") || id.equals("meld_spear_effects")
                || id.equals("meld_xp") || name.contains("combat") || name.contains("pvp")) {
            return "Combat";
        }
        if (id.contains("fire") || id.contains("fog") || id.contains("water")
                || id.contains("lava") || id.contains("bright") || id.contains("blur")
                || id.contains("bobber") || id.contains("snow") || id.contains("debris")
                || id.contains("totem") || id.contains("crosshair") || id.contains("outline")
                || id.contains("string") || id.contains("particle") || id.contains("cape")
                || id.contains("skin") || id.contains("elytra") || id.contains("visual")
                || id.contains("mas_effects") || id.contains("spear_effects")
                || id.contains("explosive") || id.contains("glass_ui")
                || id.contains("title_screen") || id.contains("smooth_font")
                || id.contains("menu_scale") || id.contains("nametag") || name.contains("glow")) {
            return "Visuals";
        }
        return "Utility";
    }

    @Inject(method = "columns", at = @At("HEAD"), cancellable = true)
    private void meld$fourColumns(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(meld$cols((ModulesScreen) (Object) this));
    }

    @Inject(method = "previewWidth", at = @At("HEAD"), cancellable = true)
    private void meld$previewWidth(CallbackInfoReturnable<Integer> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        if (screen.selected != null && MeldModulePreviews.hasPreview(screen.selected)) {
            cir.setReturnValue(Mth.clamp(screen.width / 4, 128, 200));
        } else {
            cir.setReturnValue(0);
        }
    }

    @Inject(method = "previewHeight", at = @At("HEAD"), cancellable = true)
    private void meld$previewHeight(CallbackInfoReturnable<Integer> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        int pw = screen.previewWidth();
        if (pw <= 0) {
            cir.setReturnValue(0);
            return;
        }
        int aspect = pw * screen.height / Math.max(1, screen.width);
        int target = MeldModulePreviews.usesSmpWorldPreview(screen.selected) ? aspect + 32 : Math.max(aspect, 168);
        cir.setReturnValue(Math.min(screen.panelHeight(), Math.max(140, target)));
    }

    @Inject(method = "panelWidth", at = @At("HEAD"), cancellable = true)
    private void meld$panelWidth(CallbackInfoReturnable<Integer> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        int previewSpace = screen.previewSpace();
        int available = screen.width - 20 - previewSpace;
        int maxW = previewSpace > 0 ? Math.min(620, available) : Math.min(720, available);
        cir.setReturnValue(Math.max(280, maxW));
    }

    @Inject(method = "panelX", at = @At("HEAD"), cancellable = true)
    private void meld$panelX(CallbackInfoReturnable<Integer> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        cir.setReturnValue((screen.width - (screen.panelWidth() + screen.previewSpace())) / 2);
    }

    @Inject(method = "panelHeight", at = @At("HEAD"), cancellable = true)
    private void meld$panelHeight(CallbackInfoReturnable<Integer> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        cir.setReturnValue(Math.max(180, Math.min(340, screen.height - 20)));
    }

    @Inject(method = "contentX", at = @At("HEAD"), cancellable = true)
    private void meld$contentX(CallbackInfoReturnable<Integer> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        cir.setReturnValue(screen.panelX() + (screen.selected != null ? 12 : SIDEBAR_W + 10));
    }

    @Inject(method = "contentWidth", at = @At("HEAD"), cancellable = true)
    private void meld$contentWidth(CallbackInfoReturnable<Integer> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        cir.setReturnValue(screen.panelWidth() - (screen.selected != null ? 24 : SIDEBAR_W + 20));
    }

    @Inject(method = "contentY", at = @At("HEAD"), cancellable = true)
    private void meld$contentY(CallbackInfoReturnable<Integer> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        cir.setReturnValue(screen.panelY() + (screen.selected != null ? 34 : 52));
    }

    @Inject(method = "contentHeight", at = @At("HEAD"), cancellable = true)
    private void meld$contentHeight(CallbackInfoReturnable<Integer> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        int reserve = screen.selected != null ? 64 : 62;
        cir.setReturnValue(Math.max(60, screen.panelHeight() - reserve));
    }

    @Inject(method = "cardWidth", at = @At("HEAD"), cancellable = true)
    private void meld$cardWidth(CallbackInfoReturnable<Integer> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        int cols = meld$cols(screen);
        cir.setReturnValue(Math.max(54, (screen.contentWidth() - CARD_GAP * (cols - 1)) / cols));
    }

    @Inject(method = "cardX", at = @At("HEAD"), cancellable = true)
    private void meld$cardX(int index, CallbackInfoReturnable<Integer> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        int cols = meld$cols(screen);
        cir.setReturnValue(screen.contentX() + (index % cols) * (screen.cardWidth() + CARD_GAP));
    }

    @Inject(method = "cardY", at = @At("HEAD"), cancellable = true)
    private void meld$cardY(int index, CallbackInfoReturnable<Integer> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        int cols = meld$cols(screen);
        cir.setReturnValue(screen.contentY() + (index / cols) * ROW_STEP - (int) screen.scroll);
    }

    @Inject(method = "contentTotalHeight", at = @At("HEAD"), cancellable = true)
    private void meld$contentTotalHeight(CallbackInfoReturnable<Integer> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        if (screen.selected != null) return;
        if (!"Modules".equals(activeTab) || "Mod Menu".equals(selectedCategory) || "Waypoints".equals(selectedCategory)) {
            cir.setReturnValue(0);
            return;
        }
        int count = screen.filtered().size();
        int cols = meld$cols(screen);
        int rows = (count + cols - 1) / cols;
        cir.setReturnValue(Math.max(0, rows * ROW_STEP - CARD_GAP));
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void meld$startOpenAnimation(CallbackInfo ci) {
        openedAtNanos = System.nanoTime();
        MeldShadeProfiles.ensureInitialized();
        othersTab.resetPage();
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void meld$initWidgets(CallbackInfo ci) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        if (screen.search != null) {
            int sw = Math.min(168, Math.max(80, screen.panelWidth() - SIDEBAR_W - 120));
            screen.search.setWidth(sw);
            screen.search.setHeight(16);
            screen.search.setBordered(true);
        }
        if (profileInput == null) {
            profileInput = new EditBox(this.font, 0, 0, 140, 16, Component.literal("Profile name"));
            profileInput.setMaxLength(28);
            profileInput.setHint(Component.literal("Profile name..."));
        }
        profileInput.visible = (profileInputMode != null);
        this.addRenderableWidget(profileInput);
    }

    @Inject(method = "panelY", at = @At("RETURN"), cancellable = true)
    private void meld$animatePanelY(CallbackInfoReturnable<Integer> cir) {
        if (openedAtNanos == 0L) return;
        double progress = Math.min(1.0, Math.max(0.0, (System.nanoTime() - openedAtNanos) / 220_000_000.0));
        double eased = 1.0 - Math.pow(1.0 - progress, 3.0);
        cir.setReturnValue(cir.getReturnValue() + (int) Math.round(12.0 * (1.0 - eased)));
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void meld$captureMouse(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        ModulesScreen screen = (ModulesScreen) (Object) this;
        if (profileInput != null) {
            boolean showInput = screen.selected == null && "Profiles".equals(activeTab) && profileInputMode != null;
            profileInput.visible = showInput;
            if (showInput) {
                int cx = screen.panelX() + SIDEBAR_W + 10;
                int cw = screen.panelWidth() - SIDEBAR_W - 20;
                profileInput.setX(cx);
                profileInput.setY(screen.panelY() + 34);
                profileInput.setWidth(Math.max(80, cw - 114));
            }
        }
    }

    @Redirect(
            method = "extractRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lpl/smpessentials/gui/Theme;button(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIIILjava/lang/String;Z)V",
                    ordinal = 1))
    private void meld$suppressDefaultEditHud(GuiGraphicsExtractor graphics, Font font, int x, int y,
                                             int width, int height, String label, boolean hovered) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        if (screen.selected != null) {
            int bx = screen.panelX() + screen.panelWidth() - 70;
            int by = screen.panelY() + 4;
            int bw = 64;
            int bh = 16;
            boolean isHovered = Theme.inside(lastMouseX, lastMouseY, bx, by, bw, bh);
            MeldRoundedGui.roundedPanel(graphics, bx, by, bw, bh, 5,
                    isHovered ? 0xBB27272A : 0x88141417,
                    isHovered ? 0xEEF4F4F5 : 0x6652525B);
            graphics.centeredText(font, label, bx + bw / 2, by + (bh - font.lineHeight) / 2 + 1,
                    isHovered ? 0xFFFFFFFF : 0xFFF4F4F5);
        }
    }

    @Redirect(
            method = "extractRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/EditBox;setX(I)V"))
    private void meld$searchX(EditBox search, int originalX) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        int sw = Math.min(168, Math.max(80, screen.panelWidth() - SIDEBAR_W - 120));
        search.setWidth(sw);
        search.setX(screen.panelX() + screen.panelWidth() - sw - 28);
    }

    @Redirect(
            method = "extractRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/EditBox;setY(I)V"))
    private void meld$searchY(EditBox search, int originalY) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        search.setY(screen.panelY() + 5);
    }

    @Redirect(
            method = "extractRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V", ordinal = 0))
    private void meld$roundHeader(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color) {
        MeldRoundedGui.roundedFill(graphics, x1, y1, x2 - x1, y2 - y1, 13, (color & 0x00FFFFFF) | 0x88000000);
    }

    @Redirect(
            method = "extractRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lpl/smpessentials/feature/FramePreview;draw(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V"))
    private void meld$gateWorldFramePreview(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        if (MeldModulePreviews.usesSmpWorldPreview(screen.selected)) {
            MeldModulePreviews.drawLivePreviewFrame(graphics, Minecraft.getInstance().font,
                    x - 2, y - 2, width + 4, height + 4, "Live Preview");
            int vx = x + 6;
            int vy = y + 25;
            int vw = Math.max(16, width - 12);
            int vh = Math.max(16, height - 31);
            pl.smpessentials.feature.FramePreview.draw(graphics, vx, vy, vw, vh);
        }
    }

    /** Custom 4-column Dark Glass UI card renderer (Image 3 style). */
    @Inject(method = "extractModules", at = @At("HEAD"), cancellable = true)
    private void meld$renderFourColGrid(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                        boolean hovered, CallbackInfo ci) {
        ci.cancel();
        ModulesScreen screen = (ModulesScreen) (Object) this;
        if (!"Modules".equals(activeTab) || "Mod Menu".equals(selectedCategory)) return;

        Font font = this.font;
        int cx = screen.contentX();
        int cy = screen.contentY();
        int cw = screen.contentWidth();
        int ch = screen.contentHeight();

        if ("Waypoints".equals(selectedCategory)) {
            meld$renderWaypointsTab(graphics, cx, cy, cw, ch, mouseX, mouseY);
            return;
        }

        List<Module> list = screen.filtered();
        if (list.isEmpty()) {
            String msg = "Favorites".equals(selectedCategory)
                    ? "No favorites yet \u2014 click the star on any module"
                    : "No modules match your filter";
            graphics.centeredText(font, msg, cx + cw / 2, cy + ch / 2 - 4, 0xFF9EA7B8);
            return;
        }

        int cardW = screen.cardWidth();
        graphics.enableScissor(cx, cy, cx + cw, cy + ch);
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int cardX = screen.cardX(i);
            int cardY = screen.cardY(i);
            if (cardY + CARD_H < cy || cardY > cy + ch) continue;

            boolean cardHover = hovered && Theme.inside(mouseX, mouseY, cardX, cardY, cardW, CARD_H);
            boolean on = m.enabled;
            int fill = cardHover ? 0x9927272A : (on ? 0x8818181B : 0x66121215);
            int border = cardHover ? 0xFFF4F4F5 : (on ? 0xBBF4F4F5 : 0x5552525B);
            MeldRoundedGui.roundedPanel(graphics, cardX, cardY, cardW, CARD_H, 7, fill, border);

            int starX = cardX + 5;
            int starY = cardY + 5;
            boolean fav = BOLTClient.isFavoriteModule(m.id);
            boolean starHover = hovered && Theme.inside(mouseX, mouseY, starX - 1, starY - 1, 11, 11);
            drawHeart(graphics, starX, starY, fav, fav ? 0xFFFF5C77 : (starHover ? 0xFFFF99AA : 0x668C96AC));

            if (m.menu) {
                graphics.text(font, "Open >", cardX + cardW - font.width("Open >") - 6, cardY + 6,
                        cardHover ? 0xFFF4F4F5 : 0xFFA1A1AA, false);
            } else {
                int sw = 20;
                int sh = 10;
                int sx = cardX + cardW - sw - 5;
                int sy = cardY + 5;
                boolean togHover = hovered && Theme.inside(mouseX, mouseY, sx - 2, sy - 2, sw + 4, sh + 4);
                int trackColor = on
                        ? (togHover ? 0xFFFFFFFF : 0xFFF4F4F5)
                        : (togHover ? 0xFF3F3F46 : 0xFF27272A);
                int knobColor = on ? 0xFF18181B : (togHover ? 0xFFD4D4D8 : 0xFFA1A1AA);
                MeldRoundedGui.roundedFill(graphics, sx, sy, sw, sh, 5, trackColor);
                int knobX = on ? sx + sw - 8 : sx + 2;
                MeldRoundedGui.roundedFill(graphics, knobX, sy + 2, 6, 6, 3, knobColor);
            }

            Theme.icon(graphics, m, cardX + cardW / 2 - 8, cardY + 8);

            String name = Theme.trim(font, m.name, Math.max(24, cardW - 10));
            graphics.centeredText(font, name, cardX + cardW / 2, cardY + 28,
                    cardHover ? 0xFFFFFFFF : (on ? 0xFFF4F4F5 : 0xFFD4D4D8));

            String desc = Theme.trim(font, m.description == null ? "" : m.description, Math.max(24, cardW - 10));
            graphics.centeredText(font, desc, cardX + cardW / 2, cardY + 39, 0xFFA1A1AA);

            String badge = MeldKeybinds.shortLabel(m.id);
            if (badge != null && cardW >= 80) {
                int bw = font.width(badge) + 4;
                int bx = cardX + 16;
                int by = cardY + 5;
                boolean conflict = MeldKeybinds.findConflict(m.id) != null;
                MeldRoundedGui.roundedPanel(graphics, bx, by, bw, 9, 2,
                        conflict ? 0xCC33260F : 0xCC18181B, conflict ? 0xCCFFAA33 : 0xAAF4F4F5);
                graphics.centeredText(font, badge, bx + bw / 2, by + 1, conflict ? 0xFFFFC866 : 0xFFF4F4F5);
            }
        }
        graphics.disableScissor();
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void meld$drawSidebarTabsAndOverlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                                float delta, CallbackInfo ci) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        Font font = this.font;

        if (screen.selected != null) {
            int favX = screen.panelX() + screen.panelWidth() - 128;
            int favY = screen.panelY() + 4;
            int favW = 54;
            int favH = 16;
            boolean fav = BOLTClient.isFavoriteModule(screen.selected.id);
            boolean favHover = Theme.inside(mouseX, mouseY, favX, favY, favW, favH);
            MeldRoundedGui.roundedPanel(graphics, favX, favY, favW, favH, 5,
                    fav ? 0xBB3B1C26 : (favHover ? 0xBB27272A : 0x88141417),
                    fav ? 0xEEFF5C77 : (favHover ? 0xEEF4F4F5 : 0x6652525B));
            drawHeart(graphics, favX + 7, favY + 4, fav, fav ? 0xFFFF5C77 : (favHover ? 0xFFFF99AA : 0xFFA1A1AA));
            graphics.text(font, fav ? "Saved" : "Fav", favX + 20, favY + 4,
                    fav ? 0xFFFFB3C0 : (favHover ? 0xFFFFFFFF : 0xFFF4F4F5), false);

            MeldModulePreviews.setHoveredSetting(findHoveredSettingId(screen, mouseX, mouseY));
            int pw = screen.previewWidth();
            if (pw > 0 && MeldModulePreviews.hasPreview(screen.selected)) {
                int px = screen.previewX();
                int py = screen.previewY();
                int ph = screen.previewHeight();
                if (MeldModulePreviews.usesSmpWorldPreview(screen.selected)) {
                    MeldModulePreviews.renderWorldOverlay(graphics, font, screen.selected, px, py, pw, ph);
                } else {
                    MeldModulePreviews.renderCard(graphics, font, screen.selected, px, py, pw, ph);
                }
            }

            if (!screen.selected.menu) {
                int kbX = screen.panelX() + 10;
                int kbY = screen.panelY() + screen.panelHeight() - KEYBIND_BTN_H - 10;
                boolean listening = screen.selected.id.equals(listeningKeybindModuleId);
                boolean kbHover = Theme.inside(mouseX, mouseY, kbX, kbY, KEYBIND_BTN_W, KEYBIND_BTN_H);
                String boundLabel = MeldKeybinds.label(screen.selected.id);
                boolean bound = !"None".equals(boundLabel);
                String conflict = bound ? MeldKeybinds.findConflict(screen.selected.id) : null;
                boolean hasConflict = conflict != null;
                String kbText = listening ? "Press key (Esc: None)" : ("Key: " + boundLabel + (hasConflict ? " (!)" : ""));
                int bg = listening ? 0xCC27272A : (hasConflict ? 0xCC33260F : (kbHover ? 0xCC27272A : 0xAA18181B));
                int border = listening ? 0xFFF4F4F5 : (hasConflict ? 0xEEFFAA33 : (bound || kbHover ? 0xEEF4F4F5 : 0x8852525B));
                int fg = listening ? 0xFFFFFFFF : (hasConflict ? 0xFFFFC866 : (bound ? 0xFFF4F4F5 : 0xFFA1A1AA));
                MeldRoundedGui.roundedPanel(graphics, kbX, kbY, KEYBIND_BTN_W, KEYBIND_BTN_H, 6, bg, border);
                graphics.centeredText(font, Theme.trim(font, kbText, KEYBIND_BTN_W - 10),
                        kbX + KEYBIND_BTN_W / 2, kbY + 5, fg);
                if (hasConflict && kbHover && !listening) {
                    String tip = "Conflicts with: " + conflict;
                    int tipW = font.width(tip) + 12;
                    MeldRoundedGui.roundedPanel(graphics, kbX, kbY - 20, tipW, 16, 4, 0xEE18140C, 0xDDFFAA33);
                    graphics.text(font, tip, kbX + 6, kbY - 16, 0xFFFFD07A, false);
                }
            }

            String actionLabel = configButtonLabel(screen.selected.id);
            if (actionLabel != null) {
                int btnX = screen.panelX() + screen.panelWidth() - ACTION_BTN_W - 10;
                int btnY = screen.panelY() + screen.panelHeight() - ACTION_BTN_H - 10;
                boolean hovered = Theme.inside(mouseX, mouseY, btnX, btnY, ACTION_BTN_W, ACTION_BTN_H);
                MeldRoundedGui.roundedPanel(graphics, btnX, btnY, ACTION_BTN_W, ACTION_BTN_H, 6,
                        hovered ? 0xCC27272A : 0xAA18181B,
                        hovered ? 0xFFF4F4F5 : 0x8871717A);
                graphics.centeredText(font, actionLabel, btnX + ACTION_BTN_W / 2, btnY + 5,
                        hovered ? 0xFFFFFFFF : 0xFFF4F4F5);
            }
            return;
        }

        listeningKeybindModuleId = null;
        MeldModulePreviews.setHoveredSetting(null);

        if (screen.search != null) {
            screen.search.visible = "Modules".equals(activeTab);
        }

        int px = screen.panelX();
        int py = screen.panelY();
        int pw = screen.panelWidth();
        int ph = screen.panelHeight();

        graphics.fill(px + SIDEBAR_W, py + 1, px + SIDEBAR_W + 1, py + ph - 1, 0x555E6778);

        graphics.blit(RenderPipelines.GUI_TEXTURED, SHADE_LOGO, px + 10, py + 5, 0.0f, 0.0f, 15, 15, 15, 15,
                ARGB.white(1.0f));
        graphics.text(font, "SHADE", px + 30, py + 9, 0xFFFFFFFF, true);

        graphics.text(font, activeTab, px + SIDEBAR_W + 12, py + 9, 0xFFF2F5FA, true);
        int closeX = px + pw - 22;
        int closeY = py + 4;
        boolean closeHover = Theme.inside(mouseX, mouseY, closeX, closeY, 17, 17);
        MeldRoundedGui.roundedPanel(graphics, closeX, closeY, 17, 17, 4,
                closeHover ? 0xAAD94343 : 0x55222834,
                closeHover ? 0xEEFF6B6B : 0x555E6778);
        graphics.centeredText(font, "\u00d7", closeX + 8, closeY + 4, 0xFFFFFFFF);

        int navX = px + 8;
        int navW = SIDEBAR_W - 16;
        int navY = py + 34;
        for (int i = 0; i < NAV_TABS.length; i++) {
            int iy = navY + i * 32;
            boolean sel = activeTab.equals(NAV_TABS[i]);
            boolean hov = Theme.inside(mouseX, mouseY, navX, iy, navW, 28);
            if (sel) {
                MeldRoundedGui.roundedPanel(graphics, navX, iy, navW, 28, 6, 0xBB27272A, 0xEEF4F4F5);
            } else if (hov) {
                MeldRoundedGui.roundedPanel(graphics, navX, iy, navW, 28, 6, 0x771E1E22, 0x88A1A1AA);
            }
            graphics.text(font, NAV_TABS[i], navX + 9, iy + 5, sel ? 0xFFFFFFFF : 0xFFF4F4F5, sel);
            graphics.text(font, NAV_SUBS[i], navX + 9, iy + 16, sel ? 0xFFD4D4D8 : 0xFFA1A1AA, false);
        }

        int editY = py + ph - 54;
        boolean editHov = Theme.inside(mouseX, mouseY, navX, editY, navW, 20);
        MeldRoundedGui.roundedPanel(graphics, navX, editY, navW, 20, 5,
                editHov ? 0xAA27272A : 0x7718181B,
                editHov ? 0xEEF4F4F5 : 0x6652525B);
        graphics.centeredText(font, "Edit HUD", navX + navW / 2, editY + 6, editHov ? 0xFFFFFFFF : 0xFFF4F4F5);

        int accY = py + ph - 30;
        boolean accHov = Theme.inside(mouseX, mouseY, navX, accY, navW, 23);
        MeldRoundedGui.roundedPanel(graphics, navX, accY, navW, 23, 5,
                accHov ? 0xAA27272A : 0x77141417,
                accHov ? 0xEEF4F4F5 : 0x6652525B);
        String user = this.minecraft.getUser() != null ? this.minecraft.getUser().getName() : "Player";
        PlayerFaceExtractor.extractRenderState(graphics, getAccountProfile(user), navX + 5, accY + 4, 15);
        graphics.text(font, Theme.trim(font, user, navW - 26), navX + 24, accY + 4, 0xFFFFFFFF, false);
        graphics.text(font, "Accounts", navX + 24, accY + 13, accHov ? 0xFFF4F4F5 : 0xFFA1A1AA, false);

        if ("Modules".equals(activeTab)) {
            int barX = px + SIDEBAR_W + 10;
            int barY = py + 30;
            int pillX = barX;
            int pillGap = 3;
            for (String cat : CATEGORIES) {
                int pillW = font.width(cat) + 10;
                if (pillX + pillW > px + pw - 8) break;
                boolean sel = selectedCategory.equals(cat);
                boolean hov = Theme.inside(mouseX, mouseY, pillX, barY, pillW, 17);
                MeldRoundedGui.roundedPanel(graphics, pillX, barY, pillW, 17, 5,
                        sel ? 0xCC27272A : (hov ? 0x88202024 : 0x66141417),
                        sel ? 0xEEF4F4F5 : (hov ? 0xAAA1A1AA : 0x5552525B));
                graphics.centeredText(font, cat, pillX + pillW / 2, barY + 5,
                        sel ? 0xFFFFFFFF : (hov ? 0xFFF4F4F5 : 0xFFD4D4D8));
                pillX += pillW + pillGap;
            }
            if ("Mod Menu".equals(selectedCategory)) {
                othersTab.render(screen, graphics, font, mouseX, mouseY);
            }
        } else if ("Profiles".equals(activeTab)) {
            meld$renderProfilesTab(screen, graphics, font, mouseX, mouseY);
        } else if ("Phone Gallery".equals(activeTab)) {
            meld$renderPhoneGalleryPlaceholder(screen, graphics, font);
        }
    }

    @Unique
    private void meld$renderProfilesTab(ModulesScreen screen, GuiGraphicsExtractor g, Font font, int mouseX, int mouseY) {
        int x = screen.panelX() + SIDEBAR_W + 10;
        int w = screen.panelWidth() - SIDEBAR_W - 20;
        int topY = screen.panelY() + 33;

        if (profileInputMode != null) {
            int okX = x + w - 108;
            int cancelX = x + w - 52;
            boolean okHov = Theme.inside(mouseX, mouseY, okX, topY, 52, 18);
            boolean canHov = Theme.inside(mouseX, mouseY, cancelX, topY, 52, 18);
            MeldRoundedGui.roundedPanel(g, okX, topY, 52, 18, 5,
                    okHov ? 0xCC27272A : 0xAA18181B, 0xEEF4F4F5);
            g.centeredText(font, "rename".equals(profileInputMode) ? "Rename" : "Create", okX + 26, topY + 5, 0xFFFFFFFF);
            MeldRoundedGui.roundedPanel(g, cancelX, topY, 52, 18, 5,
                    canHov ? 0xAA27272A : 0x6618181B, 0x6652525B);
            g.centeredText(font, "Cancel", cancelX + 26, topY + 5, 0xFFF4F4F5);
        } else {
            boolean newHov = Theme.inside(mouseX, mouseY, x, topY, 86, 18);
            MeldRoundedGui.roundedPanel(g, x, topY, 86, 18, 5,
                    newHov ? 0xCC27272A : 0xAA18181B, newHov ? 0xFFF4F4F5 : 0xCCF4F4F5);
            g.centeredText(font, "+ New Profile", x + 43, topY + 5, 0xFFFFFFFF);
            if (!profileStatus.isEmpty() && System.nanoTime() < profileStatusUntil) {
                g.text(font, profileStatus, x + 94, topY + 5, 0xFFF4F4F5, false);
            } else {
                g.text(font, "Stored in config/shade_profiles/", x + 94, topY + 5, 0xFFA1A1AA, false);
            }
        }

        int listY = topY + 25;
        int listH = Math.max(40, screen.panelY() + screen.panelHeight() - listY - 34);
        List<MeldShadeProfiles.ProfileInfo> list = MeldShadeProfiles.listProfiles();
        String activeSlug = MeldShadeProfiles.activeSlug();
        int rowH = 30;
        int rowGap = 4;
        int totalH = list.size() * (rowH + rowGap);
        double maxSc = Math.max(0, totalH - listH);
        profilesScroll = Mth.clamp(profilesScroll, 0.0, maxSc);

        g.enableScissor(x, listY, x + w, listY + listH);
        for (int i = 0; i < list.size(); i++) {
            MeldShadeProfiles.ProfileInfo info = list.get(i);
            int ry = listY + i * (rowH + rowGap) - (int) profilesScroll;
            if (ry + rowH < listY || ry > listY + listH) continue;

            boolean isActive = info.slug().equals(activeSlug);
            boolean rowHov = Theme.inside(mouseX, mouseY, x, ry, w, rowH);
            MeldRoundedGui.roundedPanel(g, x, ry, w, rowH, 6,
                    isActive ? 0xAA27272A : (rowHov ? 0x88202024 : 0x66141417),
                    isActive ? 0xEEF4F4F5 : (rowHov ? 0xAAA1A1AA : 0x5552525B));

            if (isActive) {
                MeldRoundedGui.roundedFill(g, x + 8, ry + 12, 6, 6, 3, 0xFFF4F4F5);
            }
            int tx = x + (isActive ? 19 : 10);
            g.text(font, info.name(), tx, ry + 6, 0xFFFFFFFF, isActive);
            String sub = info.enabledCount() + " enabled  \u00b7  " + info.favoriteCount() + " favs"
                    + (isActive ? "  \u00b7  Active" : "");
            g.text(font, sub, tx, ry + 17, isActive ? 0xFFD4D4D8 : 0xFFA1A1AA, false);

            int delW = 42;
            int renW = 46;
            int saveW = 36;
            int delX = x + w - delW - 6;
            int renX = delX - renW - 4;
            int saveX = renX - saveW - 4;
            int by = ry + 6;
            boolean canDelete = !MeldShadeProfiles.DEFAULT_SLUG.equals(info.slug()) && list.size() > 1;

            drawSmallAction(g, font, saveX, by, saveW, 18, "Save", mouseX, mouseY, true, false);
            drawSmallAction(g, font, renX, by, renW, 18, "Rename", mouseX, mouseY, true, false);
            drawSmallAction(g, font, delX, by, delW, 18, "Delete", mouseX, mouseY, canDelete, true);
        }
        g.disableScissor();

        MeldProfiles.Preset[] presets = MeldProfiles.Preset.values();
        int presetY = screen.panelY() + screen.panelHeight() - 26;
        int gap = 4;
        int pw = (w - gap * (presets.length - 1)) / presets.length;
        for (int i = 0; i < presets.length; i++) {
            int ppx = x + i * (pw + gap);
            boolean hov = Theme.inside(mouseX, mouseY, ppx, presetY, pw, 18);
            MeldRoundedGui.roundedPanel(g, ppx, presetY, pw, 18, 5,
                    hov ? 0x8827272A : 0x66141417, hov ? 0xEEF4F4F5 : 0x5552525B);
            g.centeredText(font, presets[i].title, ppx + pw / 2, presetY + 5, hov ? 0xFFFFFFFF : 0xFFD4D4D8);
        }
    }

    @Unique
    private static void drawSmallAction(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h,
                                        String label, int mx, int my, boolean enabled, boolean danger) {
        boolean hov = enabled && Theme.inside(mx, my, x, y, w, h);
        int fill = !enabled ? 0x33141417 : (danger && hov ? 0xAAD94343 : (hov ? 0x9927272A : 0x6618181B));
        int border = !enabled ? 0x333F3F46 : (danger && hov ? 0xEEFF6B6B : (hov ? 0xEEF4F4F5 : 0x6652525B));
        int fg = !enabled ? 0xFF52525B : (hov ? 0xFFFFFFFF : 0xFFF4F4F5);
        MeldRoundedGui.roundedPanel(g, x, y, w, h, 4, fill, border);
        g.centeredText(font, label, x + w / 2, y + 5, fg);
    }

    @Unique
    private static void meld$renderPhoneGalleryPlaceholder(ModulesScreen screen, GuiGraphicsExtractor g, Font font) {
        int x = screen.panelX() + SIDEBAR_W + 10;
        int y = screen.panelY() + 34;
        int w = screen.panelWidth() - SIDEBAR_W - 20;
        int h = screen.panelHeight() - 44;
        int bw = Math.min(w - 16, 280);
        int bh = 96;
        int bx = x + (w - bw) / 2;
        int by = y + Math.max(4, (h - bh) / 2);
        MeldRoundedGui.roundedPanel(g, bx, by, bw, bh, 9, 0x88141417, 0x8852525B);
        int icx = bx + bw / 2;
        int icy = by + 16;
        MeldRoundedGui.roundedPanel(g, icx - 8, icy, 16, 26, 3, 0xFF18181B, 0xFFF4F4F5);
        g.fill(icx - 2, icy + 22, icx + 2, icy + 23, 0xFFF4F4F5);
        g.centeredText(font, "Shade Phone Gallery \u2014 Coming Soon", icx, by + 52, 0xFFFFFFFF);
        g.centeredText(font, "Off-hand camera & gallery arriving in Phase 3.", icx, by + 66, 0xFF9EA8BC);
    }

    @Unique
    private ResolvableProfile getAccountProfile(String username) {
        if (cachedAccountProfile == null) {
            GameProfile gp = this.minecraft.getGameProfile();
            cachedAccountProfile = gp != null
                    ? ResolvableProfile.createResolved(gp)
                    : ResolvableProfile.createUnresolved(username);
        }
        return cachedAccountProfile;
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void meld$scrollTabs(double mouseX, double mouseY, double scrollX, double scrollY,
                                 CallbackInfoReturnable<Boolean> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        if (screen.selected != null) return;
        if ("Modules".equals(activeTab) && "Mod Menu".equals(selectedCategory)
                && othersTab.handleScroll(screen, mouseX, mouseY, scrollY)) {
            cir.setReturnValue(true);
            return;
        }
        if ("Profiles".equals(activeTab)) {
            profilesScroll = Math.max(0, profilesScroll - scrollY * 20.0);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void meld$handleClicks(MouseButtonEvent event, boolean doubleClick,
                                   CallbackInfoReturnable<Boolean> cir) {
        ModulesScreen screen = (ModulesScreen) (Object) this;
        double mx = event.x();
        double my = event.y();

        if (screen.selected != null) {
            if (Theme.inside(mx, my, screen.panelX() + screen.panelWidth() - 128, screen.panelY() + 4, 54, 16)) {
                BOLTClient.toggleFavoriteModule(screen.selected.id);
                Sounds.click();
                cir.setReturnValue(true);
                return;
            }
            if (Theme.inside(mx, my, screen.panelX() + screen.panelWidth() - 70, screen.panelY() + 4, 64, 16)) {
                listeningKeybindModuleId = null;
                MeldModulePreviews.setHoveredSetting(null);
                screen.openEditor();
                cir.setReturnValue(true);
                return;
            }
            if (!screen.selected.menu) {
                int kbX = screen.panelX() + 10;
                int kbY = screen.panelY() + screen.panelHeight() - KEYBIND_BTN_H - 10;
                if (Theme.inside(mx, my, kbX, kbY, KEYBIND_BTN_W, KEYBIND_BTN_H)) {
                    if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                        MeldKeybinds.set(screen.selected.id, null);
                        listeningKeybindModuleId = null;
                    } else {
                        listeningKeybindModuleId = screen.selected.id.equals(listeningKeybindModuleId)
                                ? null : screen.selected.id;
                    }
                    cir.setReturnValue(true);
                    return;
                }
            }
            listeningKeybindModuleId = null;
            MeldModulePreviews.setHoveredSetting(null);
            if (configButtonLabel(screen.selected.id) != null) {
                int btnX = screen.panelX() + screen.panelWidth() - ACTION_BTN_W - 10;
                int btnY = screen.panelY() + screen.panelHeight() - ACTION_BTN_H - 10;
                if (Theme.inside(mx, my, btnX, btnY, ACTION_BTN_W, ACTION_BTN_H)) {
                    openModuleConfigScreen(screen.selected.id, screen);
                    cir.setReturnValue(true);
                }
            }
            return;
        }

        listeningKeybindModuleId = null;
        MeldModulePreviews.setHoveredSetting(null);

        int px = screen.panelX();
        int py = screen.panelY();
        int pw = screen.panelWidth();
        int ph = screen.panelHeight();

        if (Theme.inside(mx, my, px + pw - 22, py + 4, 17, 17)) {
            Sounds.click();
            Config.save();
            this.minecraft.gui.setScreen(screen.parent);
            cir.setReturnValue(true);
            return;
        }

        int navX = px + 8;
        int navW = SIDEBAR_W - 16;
        int navY = py + 34;
        for (int i = 0; i < NAV_TABS.length; i++) {
            int iy = navY + i * 32;
            if (Theme.inside(mx, my, navX, iy, navW, 28)) {
                activeTab = NAV_TABS[i];
                profileInputMode = null;
                renamingSlug = null;
                screen.scroll = 0;
                Sounds.click();
                cir.setReturnValue(true);
                return;
            }
        }

        if (Theme.inside(mx, my, navX, py + ph - 54, navW, 20)) {
            Sounds.click();
            screen.openEditor();
            cir.setReturnValue(true);
            return;
        }
        if (Theme.inside(mx, my, navX, py + ph - 30, navW, 23)) {
            Sounds.click();
            if (!MeldEssentialCompat.openAccount(screen.parent != null ? screen.parent : screen)) {
                this.minecraft.gui.setScreen(new MeldProfilesScreen(screen));
            }
            cir.setReturnValue(true);
            return;
        }

        if ("Profiles".equals(activeTab)) {
            if (meld$clickProfilesTab(screen, mx, my)) {
                cir.setReturnValue(true);
            }
            return;
        }
        if ("Phone Gallery".equals(activeTab)) {
            return;
        }

        Font font = this.font;
        int barX = px + SIDEBAR_W + 10;
        int barY = py + 30;
        int pillX = barX;
        for (String cat : CATEGORIES) {
            int pillW = font.width(cat) + 10;
            if (pillX + pillW > px + pw - 8) break;
            if (Theme.inside(mx, my, pillX, barY, pillW, 17)) {
                selectedCategory = cat;
                screen.scroll = 0;
                othersTab.resetPage();
                Sounds.click();
                cir.setReturnValue(true);
                return;
            }
            pillX += pillW + 3;
        }

        if ("Mod Menu".equals(selectedCategory)) {
            if (othersTab.handleClick(screen, mx, my)) cir.setReturnValue(true);
            return;
        }
        if ("Waypoints".equals(selectedCategory)) {
            if (meld$clickWaypointsTab(screen, mx, my)) {
                cir.setReturnValue(true);
            }
            return;
        }

        // 4-column mod grid clicks (matching meld$renderFourColGrid coordinates)
        if (Theme.inside(mx, my, screen.contentX(), screen.contentY(), screen.contentWidth(), screen.contentHeight())) {
            List<Module> list = screen.filtered();
            int cardW = screen.cardWidth();
            for (int i = 0; i < list.size(); i++) {
                Module m = list.get(i);
                int cardX = screen.cardX(i);
                int cardY = screen.cardY(i);
                if (!Theme.inside(mx, my, cardX, cardY, cardW, CARD_H)) continue;

                // Top-left star
                if (Theme.inside(mx, my, cardX + 3, cardY + 3, 13, 13)) {
                    BOLTClient.toggleFavoriteModule(m.id);
                    Sounds.click();
                    if ("Favorites".equals(selectedCategory)) screen.scroll = 0;
                    cir.setReturnValue(true);
                    return;
                }
                // Top-right pill toggle
                if (!m.menu && Theme.inside(mx, my, cardX + cardW - 27, cardY + 3, 24, 14)) {
                    m.enabled = !m.enabled;
                    Sounds.toggle(m.enabled);
                    Config.save();
                    cir.setReturnValue(true);
                    return;
                }
                // Card body opens settings or menu
                Sounds.click();
                if (m.menu) {
                    if (m == Modules.SETTING_TWEAKS) {
                        this.minecraft.gui.setScreen(new pl.smpessentials.gui.SettingTweaksScreen(screen));
                    } else if (m == Modules.BIND_COMMANDS) {
                        this.minecraft.gui.setScreen(new pl.smpessentials.gui.BindCommandsScreen(screen));
                    }
                } else {
                    screen.selected = m;
                    screen.scroll = 0;
                }
                cir.setReturnValue(true);
                return;
            }
        }
    }

    @Unique
    private boolean meld$clickProfilesTab(ModulesScreen screen, double mx, double my) {
        int x = screen.panelX() + SIDEBAR_W + 10;
        int w = screen.panelWidth() - SIDEBAR_W - 20;
        int topY = screen.panelY() + 33;

        if (profileInputMode != null) {
            int okX = x + w - 108;
            int cancelX = x + w - 52;
            if (Theme.inside(mx, my, okX, topY, 52, 18)) {
                meld$confirmProfileInput();
                return true;
            }
            if (Theme.inside(mx, my, cancelX, topY, 52, 18)) {
                profileInputMode = null;
                renamingSlug = null;
                if (profileInput != null) profileInput.visible = false;
                return true;
            }
            if (profileInput != null && profileInput.isMouseOver(mx, my)) {
                profileInput.setFocused(true);
                return false;
            }
        } else if (Theme.inside(mx, my, x, topY, 86, 18)) {
            profileInputMode = "create";
            renamingSlug = null;
            if (profileInput != null) {
                profileInput.setValue("");
                profileInput.visible = true;
                profileInput.setFocused(true);
            }
            Sounds.click();
            return true;
        }

        int listY = topY + 25;
        int listH = Math.max(40, screen.panelY() + screen.panelHeight() - listY - 34);
        List<MeldShadeProfiles.ProfileInfo> list = MeldShadeProfiles.listProfiles();
        int rowH = 30;
        int rowGap = 4;
        if (Theme.inside(mx, my, x, listY, w, listH)) {
            for (int i = 0; i < list.size(); i++) {
                MeldShadeProfiles.ProfileInfo info = list.get(i);
                int ry = listY + i * (rowH + rowGap) - (int) profilesScroll;
                if (!Theme.inside(mx, my, x, ry, w, rowH)) continue;

                int delW = 42, renW = 46, saveW = 36;
                int delX = x + w - delW - 6;
                int renX = delX - renW - 4;
                int saveX = renX - saveW - 4;
                int by = ry + 6;
                boolean canDelete = !MeldShadeProfiles.DEFAULT_SLUG.equals(info.slug()) && list.size() > 1;

                if (Theme.inside(mx, my, saveX, by, saveW, 18)) {
                    boolean ok = MeldShadeProfiles.saveProfile(info.slug());
                    meld$showProfileStatus(ok ? "Saved " + info.name() : "Save failed");
                    Sounds.click();
                    return true;
                }
                if (Theme.inside(mx, my, renX, by, renW, 18)) {
                    profileInputMode = "rename";
                    renamingSlug = info.slug();
                    if (profileInput != null) {
                        profileInput.setValue(info.name());
                        profileInput.visible = true;
                        profileInput.setFocused(true);
                    }
                    Sounds.click();
                    return true;
                }
                if (canDelete && Theme.inside(mx, my, delX, by, delW, 18)) {
                    if (MeldShadeProfiles.deleteProfile(info.slug())) {
                        meld$showProfileStatus("Deleted " + info.name());
                    }
                    Sounds.click();
                    return true;
                }
                if (MeldShadeProfiles.switchProfile(info.slug())) {
                    meld$showProfileStatus("Switched to " + info.name());
                    Sounds.toggle(true);
                }
                return true;
            }
        }

        // Preset pills at bottom
        MeldProfiles.Preset[] presets = MeldProfiles.Preset.values();
        int presetY = screen.panelY() + screen.panelHeight() - 26;
        int gap = 4;
        int pw = (w - gap * (presets.length - 1)) / presets.length;
        for (int i = 0; i < presets.length; i++) {
            int ppx = x + i * (pw + gap);
            if (Theme.inside(mx, my, ppx, presetY, pw, 18)) {
                int on = MeldProfiles.applyPreset(presets[i]);
                meld$showProfileStatus("Applied " + presets[i].title + " (" + on + " on)");
                Sounds.toggle(true);
                return true;
            }
        }
        return false;
    }

    @Unique
    private void meld$confirmProfileInput() {
        if (profileInput == null || profileInputMode == null) return;
        String val = profileInput.getValue().trim();
        if ("create".equals(profileInputMode)) {
            if (MeldShadeProfiles.createProfile(val) != null) {
                meld$showProfileStatus("Created " + val);
            }
        } else if ("rename".equals(profileInputMode) && renamingSlug != null) {
            if (MeldShadeProfiles.renameProfile(renamingSlug, val)) {
                meld$showProfileStatus("Renamed to " + val);
            }
        }
        profileInputMode = null;
        renamingSlug = null;
        profileInput.visible = false;
        Sounds.click();
    }

    @Unique
    private void meld$showProfileStatus(String msg) {
        this.profileStatus = msg;
        this.profileStatusUntil = System.nanoTime() + 3_000_000_000L;
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void meld$captureKeys(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (profileInputMode != null && profileInput != null && profileInput.visible) {
            if (event.isEscape()) {
                profileInputMode = null;
                renamingSlug = null;
                profileInput.visible = false;
                cir.setReturnValue(true);
                return;
            }
            if (event.input() == InputConstants.KEY_RETURN || event.input() == InputConstants.KEY_NUMPADENTER) {
                meld$confirmProfileInput();
                cir.setReturnValue(true);
                return;
            }
            if (profileInput.keyPressed(event)) {
                cir.setReturnValue(true);
                return;
            }
        }
        if (listeningKeybindModuleId != null) {
            if (event.isEscape()) {
                MeldKeybinds.set(listeningKeybindModuleId, null);
                listeningKeybindModuleId = null;
                MeldModulePreviews.setHoveredSetting(null);
                cir.setReturnValue(true);
                return;
            }
            int input = event.input();
            if (input == InputConstants.KEY_BACKSPACE || input == InputConstants.KEY_DELETE) {
                MeldKeybinds.set(listeningKeybindModuleId, null);
                listeningKeybindModuleId = null;
                MeldModulePreviews.setHoveredSetting(null);
                cir.setReturnValue(true);
                return;
            }
            InputConstants.Key key = InputConstants.getKey(event);
            if (key != null && key != InputConstants.UNKNOWN && key.getType() == InputConstants.Type.KEYBOARD) {
                MeldKeybinds.set(listeningKeybindModuleId, key);
                listeningKeybindModuleId = null;
                MeldModulePreviews.setHoveredSetting(null);
            }
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void meld$clearOnRemove(CallbackInfo ci) {
        listeningKeybindModuleId = null;
        profileInputMode = null;
        renamingSlug = null;
        MeldModulePreviews.setHoveredSetting(null);
    }

    @Redirect(
            method = "*",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Minecraft;setScreenAndShow(Lnet/minecraft/client/gui/screens/Screen;)V"
            ),
            require = 0
    )
    private void meld$safeSetScreen(Minecraft mc, Screen next) {
        if (mc != null && mc.gui != null) {
            mc.gui.setScreen(next);
        }
    }

    @Unique
    private static void drawHeart(GuiGraphicsExtractor g, int ox, int oy, boolean filled, int color) {
        if (filled) {
            g.fill(ox + 1, oy, ox + 4, oy + 1, color);
            g.fill(ox + 5, oy, ox + 8, oy + 1, color);
            g.fill(ox, oy + 1, ox + 9, oy + 4, color);
            g.fill(ox + 1, oy + 4, ox + 8, oy + 5, color);
            g.fill(ox + 2, oy + 5, ox + 7, oy + 6, color);
            g.fill(ox + 3, oy + 6, ox + 6, oy + 7, color);
            g.fill(ox + 4, oy + 7, ox + 5, oy + 8, color);
        } else {
            g.fill(ox + 1, oy, ox + 4, oy + 1, color);
            g.fill(ox + 5, oy, ox + 8, oy + 1, color);
            g.fill(ox, oy + 1, ox + 1, oy + 4, color);
            g.fill(ox + 4, oy + 1, ox + 5, oy + 2, color);
            g.fill(ox + 8, oy + 1, ox + 9, oy + 4, color);
            g.fill(ox + 1, oy + 4, ox + 2, oy + 5, color);
            g.fill(ox + 7, oy + 4, ox + 8, oy + 5, color);
            g.fill(ox + 2, oy + 5, ox + 3, oy + 6, color);
            g.fill(ox + 6, oy + 5, ox + 7, oy + 6, color);
            g.fill(ox + 3, oy + 6, ox + 4, oy + 7, color);
            g.fill(ox + 5, oy + 6, ox + 6, oy + 7, color);
            g.fill(ox + 4, oy + 7, ox + 5, oy + 8, color);
        }
    }

    @Unique
    private List<ShadeWaypoint> meld$filteredWaypoints() {
        String dim = ShadeWaypoints.currentDimension(Minecraft.getInstance());
        List<ShadeWaypoint> out = new ArrayList<>();
        for (ShadeWaypoint wp : ShadeWaypoints.all()) {
            if (wpShowAllDims || dim.equals(wp.dimension)) {
                out.add(wp);
            }
        }
        return out;
    }

    @Unique
    private void meld$renderWaypointsTab(GuiGraphicsExtractor g, int cx, int cy, int cw, int ch,
                                         int mouseX, int mouseY) {
        Font font = this.font;
        boolean masterOn = ShadeWaypoints.isEnabled();

        // Top toolbar: Master ON/OFF, + NEW, Dim filter, Full Settings
        int masterW = 74;
        meld$wpBtn(g, font, cx, cy, masterW, 18, masterOn ? "Waypoints: ON" : "Waypoints: OFF",
                Theme.inside(mouseX, mouseY, cx, cy, masterW, 18), masterOn);
        int addX = cx + masterW + 5;
        meld$wpBtn(g, font, addX, cy, 48, 18, "+ NEW", Theme.inside(mouseX, mouseY, addX, cy, 48, 18), true);
        int dimX = addX + 53;
        String dimLabel = wpShowAllDims ? "Dim: All" : "Dim: Current";
        meld$wpBtn(g, font, dimX, cy, 78, 18, dimLabel, Theme.inside(mouseX, mouseY, dimX, cy, 78, 18), false);
        int setW = 58;
        int setX = cx + cw - setW;
        meld$wpBtn(g, font, setX, cy, setW, 18, "Settings", Theme.inside(mouseX, mouseY, setX, cy, setW, 18), false);

        // 4 Deathpoint toggles right inside Waypoints tab (2x2 compact checkboxes matching Image 1)
        int chkY = cy + 23;
        int chkH = 15;
        int chkGap = 6;
        int colW = (cw - chkGap) / 2;
        String[] labels = {
                "Switch to Auto on Death", "Deathpoints",
                "Old Deathpoints", "Delete Reached Deathpoints"
        };
        boolean[] values = {
                ShadeWaypoints.switchToAutoOnDeath != null && ShadeWaypoints.switchToAutoOnDeath.value,
                ShadeWaypoints.autoDeath != null && ShadeWaypoints.autoDeath.value,
                ShadeWaypoints.oldDeathpoints != null && ShadeWaypoints.oldDeathpoints.value,
                ShadeWaypoints.deleteReachedDeathpoints != null && ShadeWaypoints.deleteReachedDeathpoints.value
        };
        for (int i = 0; i < 4; i++) {
            int tx = cx + (i % 2) * (colW + chkGap);
            int ty = chkY + (i / 2) * (chkH + 3);
            boolean hov = Theme.inside(mouseX, mouseY, tx, ty, colW, chkH);
            MeldRoundedGui.roundedPanel(g, tx, ty, colW, chkH, 4,
                    hov ? 0x8827272A : 0x66141417, values[i] ? 0xAAF4F4F5 : 0x4452525B);
            g.text(font, Theme.trim(font, labels[i], colW - 22), tx + 6, ty + 4,
                    values[i] ? 0xFFF4F4F5 : 0xFFA1A1AA, false);
            int boxX = tx + colW - 14;
            int boxY = ty + 3;
            MeldRoundedGui.roundedPanel(g, boxX, boxY, 10, 10, 2,
                    values[i] ? 0xFFF4F4F5 : 0x6627272A, values[i] ? 0xFFFFFFFF : 0xAA71717A);
            if (values[i]) {
                g.centeredText(font, "\u2713", boxX + 5, boxY + 1, 0xFF18181B);
            }
        }

        int listY = chkY + (chkH + 3) * 2 + 5;
        int listH = Math.max(40, ch - (listY - cy));
        List<ShadeWaypoint> list = meld$filteredWaypoints();
        if (list.isEmpty()) {
            g.centeredText(font, "No waypoints yet \u2014 click + NEW or press B",
                    cx + cw / 2, listY + listH / 2 - 4, 0xFF9EA8BC);
            return;
        }

        int rowH = 30;
        int gap = 4;
        int totalH = list.size() * (rowH + gap) - gap;
        wpScroll = Mth.clamp(wpScroll, 0, Math.max(0, totalH - listH));

        Minecraft mc = Minecraft.getInstance();
        g.enableScissor(cx, listY, cx + cw, listY + listH);
        for (int i = 0; i < list.size(); i++) {
            ShadeWaypoint wp = list.get(i);
            int ry = listY + i * (rowH + gap) - (int) wpScroll;
            if (ry + rowH < listY || ry > listY + listH) continue;

            MeldRoundedGui.roundedPanel(g, cx, ry, cw, rowH, 6,
                    wp.enabled ? 0x881A2230 : 0x55141820,
                    wp.enabled ? 0x775E6E8A : 0x44454E5E);

            MeldRoundedGui.roundedPanel(g, cx + 6, ry + 6, 18, 18, 4,
                    wp.enabled ? wp.color : 0xFF3E4656, 0x88000000);
            g.centeredText(font, wp.symbol, cx + 15, ry + 11, 0xFFFFFFFF);

            String distStr = "";
            if (mc.player != null && ShadeWaypoints.currentDimension(mc).equals(wp.dimension)) {
                double d = Math.sqrt(mc.player.distanceToSqr(wp.x + 0.5, wp.y + 0.5, wp.z + 0.5));
                distStr = "  " + Math.round(d) + "m";
            }
            g.text(font, Theme.trim(font, wp.name, Math.max(40, cw - 190)), cx + 30, ry + 6,
                    wp.enabled ? 0xFFFFFFFF : 0xFF8C96AA, false);
            String sub = wp.x + ", " + wp.y + ", " + wp.z + " (" + ShadeWaypoint.shortDimension(wp.dimension) + ")" + distStr;
            g.text(font, Theme.trim(font, sub, Math.max(40, cw - 190)), cx + 30, ry + 17, 0xFF9EA8BC, false);

            int by = ry + 6;
            int delX = cx + cw - 24;
            int togX = delX - 22;
            int editX = togX - 22;
            int tpX = editX - 30;
            meld$wpBtn(g, font, tpX, by, 26, 18, "TP", Theme.inside(mouseX, mouseY, tpX, by, 26, 18), false);
            meld$wpBtn(g, font, editX, by, 18, 18, "\u270e", Theme.inside(mouseX, mouseY, editX, by, 18, 18), false);
            meld$wpBtn(g, font, togX, by, 18, 18, wp.enabled ? "\u25a0" : "\u25a1",
                    Theme.inside(mouseX, mouseY, togX, by, 18, 18), wp.enabled);
            meld$wpBtn(g, font, delX, by, 18, 18, "\u00d7", Theme.inside(mouseX, mouseY, delX, by, 18, 18), false);
        }
        g.disableScissor();
    }

    @Unique
    private void meld$wpBtn(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h,
                            String label, boolean hov, boolean accent) {
        int bg = accent ? (hov ? 0xFFFFFFFF : 0xFFF4F4F5) : (hov ? 0xAA27272A : 0x7718181B);
        int bd = accent ? 0xFFFFFFFF : (hov ? 0xEEF4F4F5 : 0x5552525B);
        int fg = accent ? 0xFF18181B : 0xFFF4F4F5;
        MeldRoundedGui.roundedPanel(g, x, y, w, h, 4, bg, bd);
        g.centeredText(font, label, x + w / 2, y + 5, fg);
    }

    @Unique
    private boolean meld$clickWaypointsTab(ModulesScreen screen, double mx, double my) {
        int cx = screen.contentX();
        int cy = screen.contentY();
        int cw = screen.contentWidth();
        int ch = screen.contentHeight();
        int masterW = 74;
        if (Theme.inside(mx, my, cx, cy, masterW, 18) && ShadeWaypoints.module != null) {
            ShadeWaypoints.module.enabled = !ShadeWaypoints.module.enabled;
            Config.save();
            Sounds.toggle(ShadeWaypoints.module.enabled);
            return true;
        }
        int addX = cx + masterW + 5;
        if (Theme.inside(mx, my, addX, cy, 48, 18)) {
            Sounds.click();
            this.minecraft.gui.setScreen(new ShadeWaypointEditScreen(screen, null));
            return true;
        }
        int dimX = addX + 53;
        if (Theme.inside(mx, my, dimX, cy, 78, 18)) {
            wpShowAllDims = !wpShowAllDims;
            wpScroll = 0;
            Sounds.click();
            return true;
        }
        int setW = 58;
        int setX = cx + cw - setW;
        if (Theme.inside(mx, my, setX, cy, setW, 18) && ShadeWaypoints.module != null) {
            Sounds.click();
            screen.selected = ShadeWaypoints.module;
            screen.scroll = 0;
            return true;
        }

        // Clicks on the 4 deathpoint checkboxes
        int chkY = cy + 23;
        int chkH = 15;
        int chkGap = 6;
        int colW = (cw - chkGap) / 2;
        for (int i = 0; i < 4; i++) {
            int tx = cx + (i % 2) * (colW + chkGap);
            int ty = chkY + (i / 2) * (chkH + 3);
            if (Theme.inside(mx, my, tx, ty, colW, chkH)) {
                pl.smpessentials.module.Setting.BoolSetting setting = switch (i) {
                    case 0 -> ShadeWaypoints.switchToAutoOnDeath;
                    case 1 -> ShadeWaypoints.autoDeath;
                    case 2 -> ShadeWaypoints.oldDeathpoints;
                    default -> ShadeWaypoints.deleteReachedDeathpoints;
                };
                if (setting != null) {
                    setting.value = !setting.value;
                    Config.save();
                    Sounds.toggle(setting.value);
                }
                return true;
            }
        }

        int listY = chkY + (chkH + 3) * 2 + 5;
        int listH = Math.max(40, ch - (listY - cy));
        if (!Theme.inside(mx, my, cx, listY, cw, listH)) return true;

        List<ShadeWaypoint> list = meld$filteredWaypoints();
        int rowH = 30;
        int gap = 4;
        for (int i = 0; i < list.size(); i++) {
            ShadeWaypoint wp = list.get(i);
            int ry = listY + i * (rowH + gap) - (int) wpScroll;
            if (!Theme.inside(mx, my, cx, ry, cw, rowH)) continue;

            int by = ry + 6;
            int delX = cx + cw - 24;
            int togX = delX - 22;
            int editX = togX - 22;
            int tpX = editX - 30;
            if (Theme.inside(mx, my, togX, by, 18, 18)) {
                ShadeWaypoints.toggle(wp.id);
                Sounds.toggle(!wp.enabled);
                return true;
            }
            if (Theme.inside(mx, my, tpX, by, 26, 18)) {
                ShadeWaypoints.teleport(wp);
                Sounds.click();
                this.minecraft.gui.setScreen(null);
                return true;
            }
            if (Theme.inside(mx, my, editX, by, 18, 18)) {
                Sounds.click();
                this.minecraft.gui.setScreen(new ShadeWaypointEditScreen(screen, wp.copy()));
                return true;
            }
            if (Theme.inside(mx, my, delX, by, 18, 18)) {
                ShadeWaypoints.delete(wp.id);
                Sounds.click();
                return true;
            }
        }
        return true;
    }

    @Unique
    private static String findHoveredSettingId(ModulesScreen screen, int mouseX, int mouseY) {
        int cx = screen.contentX();
        int cy = screen.contentY();
        int cw = screen.contentWidth();
        int ch = screen.contentHeight();
        if (mouseX < cx || mouseX > cx + cw || mouseY < cy || mouseY > cy + ch) return null;
        List<ModulesScreen.Row> rows = screen.rows();
        for (int i = 0; i < rows.size(); i++) {
            ModulesScreen.Row row = rows.get(i);
            if (row.setting == null) continue;
            int ry = screen.rowY(i);
            if (mouseY >= ry && mouseY < ry + 24) {
                return row.setting.id;
            }
        }
        return null;
    }

    @Unique
    private static String configButtonLabel(String moduleId) {
        return switch (moduleId) {
            case "meld_glowing_trims" -> "Glow Style Config";
            case "meld_fresh_armor_hud" -> "Armor Bar Config";
            case "meld_mouse_tweaks" -> "Mouse Config";
            case "meld_waypoints" -> "Manage Waypoints";
            case "meld_screenshot_overhaul" -> "Screenshot Gallery";
            case "meld_mas_effects" -> "UkuLib Config";
            default -> null;
        };
    }

    @Unique
    private static void openModuleConfigScreen(String moduleId, Screen parent) {
        try {
            Screen target = switch (moduleId) {
                case "meld_glowing_trims" -> new MeldGlowConfigScreen(parent);
                case "meld_fresh_armor_hud" -> new MeldFreshArmorConfigScreen(parent);
                case "meld_mouse_tweaks" -> new MeldMouseTweaksConfigScreen(parent);
                case "meld_waypoints" -> new ShadeWaypointsScreen(parent);
                case "meld_screenshot_overhaul" -> (Screen) Class
                        .forName("me.Azz_9.screenshot_overhaul.client.gui.screen.ScreenshotGalleryScreen")
                        .getConstructor(Screen.class).newInstance(parent);
                case "meld_mas_effects" -> new MeldUkulibConfigScreen(parent);
                default -> null;
            };
            if (target != null) {
                Minecraft.getInstance().gui.setScreen(target);
            }
        } catch (Throwable error) {
            System.err.println("[Shade] Failed to open config screen for " + moduleId + ": " + error);
        }
    }

    @ModifyConstant(method = "extractRenderState", constant = @Constant(stringValue = "SMP Essentials"), require = 0)
    private String meld$clearUpstreamBranding(String original) { return ""; }

    @ModifyArg(
            method = "extractRenderState",
            at = @At(value = "INVOKE",
                    target = "Lpl/smpessentials/gui/Draw;text(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V",
                    ordinal = 1),
            index = 2,
            require = 0)
    private String meld$stripEnabledSuffix(String original) { return ""; }

    @ModifyConstant(method = "*", constant = @Constant(intValue = -11559425), require = 0)
    private int meld$accent(int original) { return 0xFFFFFFFF; }
    @ModifyConstant(method = "*", constant = @Constant(intValue = -13733935), require = 0)
    private int meld$accentDark(int original) { return BOLTClient.uiTheme == 0 ? 0xFF4F8740 : 0xFF29292E; }
    @ModifyConstant(method = "*", constant = @Constant(intValue = -15065306), require = 0)
    private int meld$panelHeader(int original) { return BOLTClient.uiTheme == 0 ? 0xFF484848 : 0xFF29292E; }
    @ModifyConstant(method = "*", constant = @Constant(intValue = -13880515), require = 0)
    private int meld$border(int original) { return BOLTClient.uiTheme == 0 ? 0xFF333333 : 0xFF55555D; }
    @ModifyConstant(method = "*", constant = @Constant(intValue = -15723496), require = 0)
    private int meld$badgeBg(int original) { return BOLTClient.uiTheme == 0 ? 0xFF424242 : 0xFF55555D; }
    @ModifyConstant(method = "*", constant = @Constant(intValue = -12959155), require = 0)
    private int meld$switchOff(int original) { return BOLTClient.uiTheme == 0 ? 0xFF404040 : 0xFF55555D; }
    @ModifyConstant(method = "*", constant = @Constant(intValue = -854793), require = 0)
    private int meld$text(int original) { return BOLTClient.uiTheme == 0 ? 0xFFFFFFFF : 0xFFE5E5E9; }
    @ModifyConstant(method = "*", constant = @Constant(intValue = -7497819), require = 0)
    private int meld$textDim(int original) { return BOLTClient.uiTheme == 0 ? 0xFFD8D8D8 : 0xFFBDBDC4; }
}
