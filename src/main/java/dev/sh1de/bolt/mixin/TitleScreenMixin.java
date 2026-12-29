package dev.sh1de.bolt.mixin;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.realmsclient.RealmsMainScreen;
import dev.sh1de.bolt.client.BOLTClient;
import dev.sh1de.bolt.client.MeldEssentialCompat;
import dev.sh1de.bolt.client.MeldGlassUi;
import dev.sh1de.bolt.client.MeldModMenuCompat;
import dev.sh1de.bolt.client.MeldQuickPlay;
import dev.sh1de.bolt.client.MeldTexturePackModules;
import dev.sh1de.bolt.gui.MeldProfilesScreen;
import dev.sh1de.bolt.gui.MeldRoundedGui;
import dev.sh1de.bolt.gui.MeldTitleBarIconButton;
import dev.sh1de.bolt.gui.MeldTitleProfileButton;
import dev.sh1de.bolt.resourcify.MeldResourcifyScreen;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.FriendsButton;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.PlayerSkinWidget;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.component.ResolvableProfile;
import org.lwjgl.sdl.SDLVideo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.smpessentials.gui.ModulesScreen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Mixin(value = TitleScreen.class, priority = 2000)
abstract class TitleScreenMixin extends Screen {
    @Unique
    private static final Identifier MELD_LOGO =
            Identifier.fromNamespaceAndPath("dev_sh1de", "textures/gui/title/shade_logo.png");
    @Unique
    private static final Identifier RESOURCIFY_SPRITE =
            Identifier.fromNamespaceAndPath("dev_sh1de", "pause_menu/resourcify");
    @Unique
    private static final Identifier WARDROBE_SPRITE =
            Identifier.fromNamespaceAndPath("dev_sh1de", "title/wardrobe");
    @Unique
    private static final String VERSION_LABEL = buildVersionLabel();

    @Unique
    private boolean meld$modernActive;
    @Unique
    private int meld$mode = 2;
    @Unique
    private int meld$modelX;
    @Unique
    private int meld$modelY;
    @Unique
    private int meld$modelW;
    @Unique
    private int meld$modelH;
    @Unique
    private int meld$essColX;
    @Unique
    private int meld$essColW;
    @Unique
    private boolean meld$versionDrawn;
    @Unique
    private float meld$lastFade = 1.0f;

    // Phase 7 dropdown state: 0 = none, 1 = Panorama, 2 = More, 3 = Quick Play
    @Unique
    private int meld$openDropdown;
    @Unique
    private MeldTitleBarIconButton meld$panoDropBtn;
    @Unique
    private MeldTitleBarIconButton meld$moreDropBtn;
    @Unique
    private Button meld$quickPlayBtn;
    @Unique
    private Button meld$origFriendsBtn;
    @Unique
    private Button meld$origRealmsBtn;
    @Unique
    private AbstractWidget meld$origLangBtn;
    @Unique
    private AbstractWidget meld$origAccessBtn;

    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Unique
    private static String buildVersionLabel() {
        String meldVer = FabricLoader.getInstance()
                .getModContainer("dev_sh1de")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("Shade");
        return "Shade " + meldVer + "  \u00b7  MC " + SharedConstants.getCurrentVersion().name();
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void bolt$cleanMainMenu(CallbackInfo ci) {
        this.meld$mode = BOLTClient.titleScreenMode;
        this.meld$modernActive = (this.meld$mode == 2);
        this.meld$lastFade = 1.0f;
        this.meld$versionDrawn = false;
        this.meld$openDropdown = 0;
        this.meld$panoDropBtn = null;
        this.meld$moreDropBtn = null;
        this.meld$quickPlayBtn = null;
        if (this.meld$mode == 2) {
            meld$initModernV2Layout();
        } else if (this.meld$mode == 1) {
            meld$initCenteredShadeLayout();
        } else {
            meld$initVanillaLayout();
        }
    }

    @Unique
    private void meld$initModernV2Layout() {
        TitleScreen screen = (TitleScreen) (Object) this;
        boolean essentialInstalled = MeldEssentialCompat.isInstalled();
        String spLabel = Component.translatable("menu.singleplayer").getString();
        String mpLabel = Component.translatable("menu.multiplayer").getString();
        String realmsLabel = Component.translatable("menu.online").getString();
        String optLabel = Component.translatable("menu.options").getString();
        String quitLabel = Component.translatable("menu.quit").getString();
        String langLabel = Component.translatable("options.language").getString().toLowerCase(Locale.ROOT);
        String accessLabel = Component.translatable("options.accessibility").getString().toLowerCase(Locale.ROOT);
        String shotLabel = Component.translatable("screenshot_overhaul.options.screenshots").getString().toLowerCase(Locale.ROOT);

        Button spBtn = null;
        Button mpBtn = null;
        Button realmsBtn = null;
        Button optBtn = null;
        FriendsButton friendsBtn = null;
        AbstractWidget langBtn = null;
        AbstractWidget accessBtn = null;
        List<GuiEventListener> toRemove = new ArrayList<>();

        for (GuiEventListener child : new ArrayList<>(this.children())) {
            if (!(child instanceof AbstractWidget widget)) continue;
            String label = widget.getMessage().getString();
            String lower = label.toLowerCase(Locale.ROOT);

            if (lower.contains("copyright") || lower.contains("mojang")) {
                toRemove.add(child);
            } else if (essentialInstalled && MeldEssentialCompat.isEssentialWidget(widget)) {
                continue;
            } else if (child instanceof FriendsButton fb) {
                friendsBtn = fb;
                toRemove.add(child);
            } else if (child instanceof Button b && label.equals(spLabel)) {
                spBtn = b;
                toRemove.add(child);
            } else if (child instanceof Button b && label.equals(mpLabel)) {
                mpBtn = b;
                toRemove.add(child);
            } else if (child instanceof Button b && label.equals(realmsLabel)) {
                realmsBtn = b;
                toRemove.add(child);
            } else if (child instanceof Button b && label.equals(optLabel)) {
                optBtn = b;
                toRemove.add(child);
            } else if (child instanceof Button b && label.equals(quitLabel)) {
                toRemove.add(child);
            } else if (lower.contains("screenshot") || lower.equals(shotLabel)) {
                toRemove.add(child);
            } else if (widget.getWidth() <= 24) {
                if (lower.equals(langLabel) || lower.contains("lang")) {
                    langBtn = widget;
                    toRemove.add(child);
                } else if (lower.equals(accessLabel) || lower.contains("access")) {
                    accessBtn = widget;
                    toRemove.add(child);
                } else if (langBtn == null && widget.getX() < this.width / 2) {
                    langBtn = widget;
                    toRemove.add(child);
                } else if (accessBtn == null && widget.getX() >= this.width / 2) {
                    accessBtn = widget;
                    toRemove.add(child);
                } else {
                    toRemove.add(child);
                }
            }
        }
        toRemove.forEach(this::removeWidget);

        this.meld$origFriendsBtn = friendsBtn;
        this.meld$origRealmsBtn = realmsBtn;
        this.meld$origLangBtn = langBtn;
        this.meld$origAccessBtn = accessBtn;

        int navX = 28;
        int navW = Math.min(164, Math.max(118, this.width / 4));
        int navStartY = Math.max(92, this.height / 2 - 22);
        int navH = 22;
        int navGap = 5;

        if (spBtn != null) {
            Button finalSp = spBtn;
            Button spGlass = new Button(navX, navStartY, navW, navH, Component.literal("Singleplayer"),
                    b -> ((MeldButtonAccessor) finalSp).meld$getOnPress().onPress(finalSp), n -> n.get()) {
                @Override
                protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float dt) {
                    boolean hov = this.isHovered() || this.isFocused();
                    MeldGlassUi.drawButton(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(),
                            this.isActive(), hov, ARGB.white(this.alpha));
                    int ty = this.getY() + (this.getHeight() - font.lineHeight) / 2 + 1;
                    g.centeredText(font, "Singleplayer", this.getX() + this.getWidth() / 2, ty,
                            hov ? 0xFFFFFFFF : 0xFFE6EAF2);
                }
            };
            this.addRenderableWidget(spGlass);
        }

        if (mpBtn != null) {
            Button finalMp = mpBtn;
            Button mpGlass = new Button(navX, navStartY + navH + navGap, navW, navH, Component.literal("Multiplayer"),
                    b -> ((MeldButtonAccessor) finalMp).meld$getOnPress().onPress(finalMp), n -> n.get()) {
                @Override
                protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float dt) {
                    boolean hov = this.isHovered() || this.isFocused();
                    MeldGlassUi.drawButton(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(),
                            this.isActive(), hov, ARGB.white(this.alpha));
                    int ty = this.getY() + (this.getHeight() - font.lineHeight) / 2 + 1;
                    g.centeredText(font, "Multiplayer", this.getX() + this.getWidth() / 2, ty,
                            hov ? 0xFFFFFFFF : 0xFFE6EAF2);
                }
            };
            this.addRenderableWidget(mpGlass);
        }

        MeldQuickPlay.refreshIconIfNeeded();
        int qpY = navStartY + (navH + navGap) * 2 + 4;
        int qpH = 30;
        Button quickPlayBtn = new Button(navX, qpY, navW, qpH, Component.literal("Quick Play"),
                b -> MeldQuickPlay.launch(screen), narration -> narration.get()) {
            @Override
            protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float dt) {
                boolean hov = this.isHovered() || this.isFocused();
                int x = this.getX();
                int y = this.getY();
                int w = this.getWidth();
                int h = this.getHeight();
                MeldRoundedGui.roundedPanel(g, x, y, w, h, 7,
                        hov ? 0xAA262B36 : 0x88141820,
                        hov ? 0xCC9AA6BC : 0x77626B7C);

                Identifier iconTex = MeldQuickPlay.getIconTexture();
                int ix = x + 6;
                int iy = y + (h - 18) / 2;
                if (iconTex != null) {
                    g.blit(RenderPipelines.GUI_TEXTURED, iconTex, ix, iy, 0.0f, 0.0f, 18, 18, 18, 18,
                            ARGB.white(this.alpha));
                } else {
                    int ic = hov ? 0xFFFFFFFF : 0xFFDDE3EF;
                    g.fill(ix + 1, iy + 2, ix + 17, iy + 3, ic);
                    g.fill(ix + 1, iy + 7, ix + 17, iy + 8, ic);
                    g.fill(ix + 1, iy + 2, ix + 2, iy + 8, ic);
                    g.fill(ix + 16, iy + 2, ix + 17, iy + 8, ic);
                    g.fill(ix + 4, iy + 4, ix + 6, iy + 6, ic);
                    g.fill(ix + 1, iy + 10, ix + 17, iy + 11, ic);
                    g.fill(ix + 1, iy + 15, ix + 17, iy + 16, ic);
                    g.fill(ix + 1, iy + 10, ix + 2, iy + 16, ic);
                    g.fill(ix + 16, iy + 10, ix + 17, iy + 16, ic);
                    g.fill(ix + 4, iy + 12, ix + 6, iy + 14, ic);
                }

                MeldQuickPlay.Entry entry = MeldQuickPlay.getEntry();
                int tx = x + 30;
                int maxTextW = Math.max(20, w - 50);
                g.text(font, "QUICK PLAY", tx, y + 6, 0xFFB4BDCB, false);
                String targetName = entry != null ? entry.name() : "Select World";
                String trimmed = font.plainSubstrByWidth(targetName, maxTextW - (entry != null ? 9 : 0));
                g.text(font, trimmed, tx, y + 16, hov ? 0xFFFFFFFF : 0xFFF0F4FA, true);
                if (entry != null) {
                    int dotX = tx + font.width(trimmed) + 4;
                    MeldRoundedGui.roundedFill(g, dotX, y + 18, 4, 4, 2, 0xFF4FE07A);
                }

                int px = x + w - 12;
                int py = y + h / 2;
                int pc = hov ? 0xFFFFFFFF : 0xFFE6EAF2;
                g.fill(px, py - 4, px + 1, py + 5, pc);
                g.fill(px + 1, py - 3, px + 2, py + 4, pc);
                g.fill(px + 2, py - 2, px + 3, py + 3, pc);
                g.fill(px + 3, py - 1, px + 4, py + 2, pc);
                g.fill(px + 4, py, px + 5, py + 1, pc);
            }
        };
        MeldQuickPlay.Entry qpEntry = MeldQuickPlay.getEntry();
        quickPlayBtn.setTooltip(Tooltip.create(Component.literal(
                qpEntry != null ? ("Quick Play: " + qpEntry.name()) : "Quick Play")));
        this.meld$quickPlayBtn = quickPlayBtn;
        this.addRenderableWidget(quickPlayBtn);

        int topY = 12;
        int iconH = 20;
        int iconW = 20;
        int gap = 2;
        int cursorX = this.width - 10;

        cursorX -= iconW;
        this.addRenderableWidget(new MeldTitleBarIconButton(cursorX, topY, iconW, iconH,
                MeldTitleBarIconButton.Kind.CLOSE, "Close", b -> this.minecraft.stop()));
        cursorX -= gap;

        cursorX -= iconW;
        this.addRenderableWidget(new MeldTitleBarIconButton(cursorX, topY, iconW, iconH,
                MeldTitleBarIconButton.Kind.MINIMIZE, "Minimize",
                b -> SDLVideo.SDL_MinimizeWindow(this.minecraft.getWindow().handle())));
        cursorX -= gap + 2;

        String playerName = this.minecraft.getUser() != null ? this.minecraft.getUser().getName() : "Player";
        int chipW = Math.max(64, 26 + this.font.width(playerName));
        cursorX -= chipW;
        this.addRenderableWidget(new MeldTitleProfileButton(
                cursorX, topY, chipW, iconH, playerName,
                b -> this.minecraft.gui.setScreen(new MeldProfilesScreen(screen))));
        cursorX -= gap + 2;

        // 5. More (â‹®) -> Friends, Realms, Language, Accessibility
        cursorX -= 16;
        MeldTitleBarIconButton moreBtn = new MeldTitleBarIconButton(cursorX, topY, 16, iconH,
                MeldTitleBarIconButton.Kind.MORE_VERTICAL, "More", b -> meld$toggleDropdown(2));
        this.meld$moreDropBtn = moreBtn;
        this.addRenderableWidget(moreBtn);
        cursorX -= gap;

        // 4. Panorama (â–¾) -> V2, V1, Vanilla
        cursorX -= 24;
        MeldTitleBarIconButton panoBtn = new MeldTitleBarIconButton(cursorX, topY, 24, iconH,
                MeldTitleBarIconButton.Kind.PANORAMA_DROPDOWN, "Panorama Mode", b -> meld$toggleDropdown(1));
        this.meld$panoDropBtn = panoBtn;
        this.addRenderableWidget(panoBtn);
        cursorX -= gap;

        Button finalOptBtn = optBtn;
        cursorX -= iconW;
        this.addRenderableWidget(new MeldTitleBarIconButton(cursorX, topY, iconW, iconH,
                MeldTitleBarIconButton.Kind.SETTINGS, Component.translatable("menu.options").getString(), b -> {
                    if (finalOptBtn != null) {
                        ((MeldButtonAccessor) finalOptBtn).meld$getOnPress().onPress(finalOptBtn);
                    } else {
                        this.minecraft.gui.setScreen(new OptionsScreen(screen, this.minecraft.options));
                    }
                }));
        cursorX -= gap;

        cursorX -= iconW;
        this.addRenderableWidget(new MeldTitleBarIconButton(cursorX, topY, iconW, iconH,
                MeldTitleBarIconButton.Kind.SHADE_STAR, "Shade",
                b -> this.minecraft.gui.setScreen(new ModulesScreen(screen, null))));
        cursorX -= gap;

        cursorX -= iconW;
        this.addRenderableWidget(new MeldTitleBarIconButton(cursorX, topY, iconW, iconH,
                MeldTitleBarIconButton.Kind.DOWNLOAD, "Discover Addons",
                b -> this.minecraft.gui.setScreen(new MeldResourcifyScreen(screen))));

        if (essentialInstalled) {
            int[] layout = MeldEssentialCompat.computeModernLayout(this.width, this.height);
            this.meld$modelX = layout[0];
            this.meld$modelY = layout[1];
            this.meld$modelW = layout[2];
            this.meld$modelH = layout[3];
            this.meld$essColX = layout[4];
            this.meld$essColW = layout[5];
            MeldEssentialCompat.applyModernTitleLayout(screen,
                    this.meld$modelX, this.meld$modelY, this.meld$modelW, this.meld$modelH,
                    this.meld$essColX, this.meld$essColW);

            int wbX = layout[6];
            int wbY = layout[7];
            int wbW = layout[9];
            Button wideWardrobe = new Button(wbX, wbY, wbW, 20, Component.literal("Wardrobe"),
                    b -> MeldEssentialCompat.openWardrobe(screen), narration -> narration.get()) {
                @Override
                protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float dt) {
                    boolean active = this.isHovered() || this.isFocused();
                    MeldGlassUi.drawButton(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(),
                            true, active, ARGB.white(this.alpha));
                    String lbl = "Wardrobe";
                    int contentW = 12 + 4 + font.width(lbl);
                    int sx = this.getX() + (this.getWidth() - contentW) / 2;
                    int sy = this.getY() + (this.getHeight() - 9) / 2;
                    g.blitSprite(RenderPipelines.GUI_TEXTURED, WARDROBE_SPRITE, sx, sy + 1, 10, 7,
                            ARGB.white(this.alpha));
                    g.text(font, lbl, sx + 14, this.getY() + (this.getHeight() - font.lineHeight) / 2 + 1,
                            active ? 0xFFFFFFFF : 0xFFE6EAF2, true);
                }
            };
            wideWardrobe.setTooltip(Tooltip.create(Component.literal("Wardrobe")));
            this.addRenderableWidget(wideWardrobe);
        } else {
            int mpCenterY = navStartY + 22 + 9;
            int modelH = Math.min(148, Math.max(88, this.height - 96));
            int modelW = Math.round(modelH * 0.72f);
            int modelX = this.width - modelW - 24;
            int modelY = Math.max(44, Math.min(this.height - modelH - 12, mpCenterY - modelH / 2));
            this.meld$modelX = modelX;
            this.meld$modelY = modelY;
            this.meld$modelW = modelW;
            this.meld$modelH = modelH;
            GameProfile gp = this.minecraft.getGameProfile();
            ResolvableProfile rp = gp != null
                    ? ResolvableProfile.createResolved(gp)
                    : ResolvableProfile.createUnresolved(playerName);
            PlayerSkinWidget playerModel = new PlayerSkinWidget(
                    modelW, modelH,
                    this.minecraft.getEntityModels(),
                    () -> this.minecraft.playerSkinRenderCache().getOrDefault(rp).playerSkin());
            playerModel.setPosition(modelX, modelY);
            this.addRenderableWidget(playerModel);
        }
    }

    @Unique
    private void meld$toggleDropdown(int id) {
        this.meld$openDropdown = (this.meld$openDropdown == id) ? 0 : id;
        if (this.meld$panoDropBtn != null) this.meld$panoDropBtn.setForceActiveHighlight(this.meld$openDropdown == 1);
        if (this.meld$moreDropBtn != null) this.meld$moreDropBtn.setForceActiveHighlight(this.meld$openDropdown == 2);
    }

    @Unique
    private void meld$switchMode(int nextMode) {
        this.meld$openDropdown = 0;
        MeldTexturePackModules.setTitleScreenMode(nextMode);
        this.minecraft.gui.setScreen(new TitleScreen(false));
    }

    @Unique
    private void meld$triggerWidget(AbstractWidget widget, Runnable fallback) {
        this.meld$openDropdown = 0;
        if (widget instanceof Button btn) {
            ((MeldButtonAccessor) btn).meld$getOnPress().onPress(btn);
        } else if (widget != null) {
            widget.onClick(new MouseButtonEvent(
                    widget.getX() + widget.getWidth() / 2.0,
                    widget.getY() + widget.getHeight() / 2.0,
                    new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
        } else {
            fallback.run();
        }
    }

    @Unique
    private int[] meld$dropdownBounds(int id) {
        if (id == 1 && this.meld$panoDropBtn != null) {
            int w = 78;
            int h = 3 * 18 + 8;
            int x = Math.max(4, Math.min(this.width - w - 4, this.meld$panoDropBtn.getX() + this.meld$panoDropBtn.getWidth() - w));
            int y = this.meld$panoDropBtn.getY() + this.meld$panoDropBtn.getHeight() + 4;
            return new int[]{x, y, w, h};
        }
        if (id == 2 && this.meld$moreDropBtn != null) {
            int w = 96;
            int h = 4 * 18 + 8;
            int x = Math.max(4, Math.min(this.width - w - 4, this.meld$moreDropBtn.getX() + this.meld$moreDropBtn.getWidth() - w));
            int y = this.meld$moreDropBtn.getY() + this.meld$moreDropBtn.getHeight() + 4;
            return new int[]{x, y, w, h};
        }
        if (id == 3 && this.meld$quickPlayBtn != null) {
            int w = 104;
            int h = 3 * 18 + 8;
            int x = this.meld$quickPlayBtn.getX();
            int y = Math.max(4, this.meld$quickPlayBtn.getY() - h - 4);
            return new int[]{x, y, w, h};
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.meld$openDropdown != 0) {
            int id = this.meld$openDropdown;
            int[] box = meld$dropdownBounds(id);
            double mx = event.x();
            double my = event.y();
            if (box != null && mx >= box[0] && mx < box[0] + box[2] && my >= box[1] && my < box[1] + box[3]) {
                int idx = (int) Math.floor((my - (box[1] + 4)) / 18.0);
                if (id == 1) {
                    if (idx == 0) meld$switchMode(2);
                    else if (idx == 1) meld$switchMode(1);
                    else if (idx == 2) meld$switchMode(0);
                } else if (id == 2) {
                    TitleScreen screen = (TitleScreen) (Object) this;
                    if (idx == 0) meld$triggerWidget(this.meld$origFriendsBtn, () -> this.minecraft.gui.setScreen(new SocialInteractionsScreen(screen)));
                    else if (idx == 1) meld$triggerWidget(this.meld$origRealmsBtn, () -> this.minecraft.gui.setScreen(new RealmsMainScreen(screen)));
                    else if (idx == 2) meld$triggerWidget(this.meld$origLangBtn, () -> this.minecraft.gui.setScreen(new LanguageSelectScreen(screen, this.minecraft.options, this.minecraft.getLanguageManager())));
                    else if (idx == 3) meld$triggerWidget(this.meld$origAccessBtn, () -> this.minecraft.gui.setScreen(new AccessibilityOptionsScreen(screen, this.minecraft.options)));
                } else if (id == 3) {
                    TitleScreen screen = (TitleScreen) (Object) this;
                    this.meld$openDropdown = 0;
                    if (idx == 0) this.minecraft.gui.setScreen(new SelectWorldScreen(screen));
                    else if (idx == 1) this.minecraft.gui.setScreen(new JoinMultiplayerScreen(screen));
                    else if (idx == 2) meld$triggerWidget(this.meld$origRealmsBtn, () -> this.minecraft.gui.setScreen(new RealmsMainScreen(screen)));
                }
                return true;
            }
            if (id == 1 && this.meld$panoDropBtn != null && this.meld$panoDropBtn.isMouseOver(mx, my)) {
                meld$toggleDropdown(1);
                return true;
            }
            if (id == 2 && this.meld$moreDropBtn != null && this.meld$moreDropBtn.isMouseOver(mx, my)) {
                meld$toggleDropdown(2);
                return true;
            }
            if (id == 3 && this.meld$quickPlayBtn != null && this.meld$quickPlayBtn.isMouseOver(mx, my)) {
                meld$toggleDropdown(3);
                return true;
            }
            meld$toggleDropdown(0);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.meld$openDropdown != 0 && event.isEscape()) {
            meld$toggleDropdown(0);
            return true;
        }
        return super.keyPressed(event);
    }

    @Unique
    private void meld$sweepLateEssentialWidgets() {
        if (!this.meld$modernActive || !MeldEssentialCompat.isInstalled()) return;
        MeldEssentialCompat.applyModernTitleLayout(
                (TitleScreen) (Object) this,
                this.meld$modelX, this.meld$modelY, this.meld$modelW, this.meld$modelH,
                this.meld$essColX, this.meld$essColW);
    }

    @Unique
    private void meld$initCenteredShadeLayout() {
        TitleScreen screen = (TitleScreen) (Object) this;
        int menuTop = this.height / 4 + 48;

        for (GuiEventListener child : this.children()) {
            if (child instanceof AbstractWidget widget
                    && widget.getX() == this.width / 2 - 100
                    && widget.getY() == menuTop + 48
                    && widget.getWidth() == 200) {
                this.removeWidget(child);
                break;
            }
        }

        this.addRenderableWidget(Button.builder(Component.literal("Shade"), button ->
                this.minecraft.gui.setScreen(MeldModMenuCompat.createModsScreen(screen))
        ).bounds(this.width / 2 - 100, menuTop + 48, 200, 20).build());

        List<GuiEventListener> smallIcons = new ArrayList<>();
        for (GuiEventListener child : this.children()) {
            if (child instanceof AbstractWidget widget
                    && !MeldEssentialCompat.isEssentialWidget(widget)
                    && widget.getWidth() <= 24
                    && !(widget instanceof FriendsButton)) {
                smallIcons.add(child);
            }
        }
        smallIcons.forEach(this::removeWidget);

        int rowY = menuTop + 72;
        int center = this.width / 2;
        for (GuiEventListener child : this.children()) {
            if (child instanceof Button button) {
                String label = button.getMessage().getString();
                if (label.equals(Component.translatable("menu.options").getString())) {
                    button.setX(center - 100);
                    button.setWidth(88);
                    button.setY(rowY);
                } else if (label.equals(Component.translatable("menu.quit").getString())) {
                    button.setX(center + 12);
                    button.setWidth(88);
                    button.setY(rowY);
                }
            }
            if (child instanceof FriendsButton friendsButton) {
                friendsButton.setX(center - 10);
                friendsButton.setY(rowY);
            }
        }

        List<GuiEventListener> copyrightWidgets = new ArrayList<>();
        for (GuiEventListener child : this.children()) {
            if (child instanceof AbstractWidget widget) {
                String label = widget.getMessage().getString().toLowerCase(Locale.ROOT);
                if (label.contains("copyright") || label.contains("mojang")) {
                    copyrightWidgets.add(child);
                }
            }
        }
        copyrightWidgets.forEach(this::removeWidget);

        SpriteIconButton classicResourcify = SpriteIconButton.builder(
                        Component.literal("Resourcepack Download"),
                        b -> this.minecraft.gui.setScreen(new MeldResourcifyScreen(screen)),
                        true)
                .width(20)
                .sprite(RESOURCIFY_SPRITE, 15, 15)
                .withTootip()
                .build();
        classicResourcify.setTooltip(Tooltip.create(Component.literal("Resourcepack Download")));
        classicResourcify.setPosition(this.width - 54, 6);
        this.addRenderableWidget(classicResourcify);

        MeldTitleBarIconButton toMeldBtn = new MeldTitleBarIconButton(
                this.width - 30, 6, 24, 20,
                MeldTitleBarIconButton.Kind.PANORAMA_DROPDOWN, "Panorama Mode",
                b -> meld$toggleDropdown(1));
        this.meld$panoDropBtn = toMeldBtn;
        this.addRenderableWidget(toMeldBtn);
    }

    @Unique
    private void meld$initVanillaLayout() {
        // Default Vanilla Minecraft panorama: keep every vanilla/Essential widget untouched,
        // exposing only a minimal top-right switcher to change back to V2 or V1.
        MeldTitleBarIconButton switcherBtn = new MeldTitleBarIconButton(
                this.width - 28, 6, 24, 20,
                MeldTitleBarIconButton.Kind.PANORAMA_DROPDOWN, "Panorama Mode",
                b -> meld$toggleDropdown(1));
        this.meld$panoDropBtn = switcherBtn;
        this.addRenderableWidget(switcherBtn);
    }

    @Inject(method = "realmsNotificationsEnabled", at = @At("HEAD"), cancellable = true)
    private void meld$hideFloatingRealmsNotifications(CallbackInfoReturnable<Boolean> cir) {
        if (this.meld$modernActive) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("HEAD")
    )
    private void meld$checkLateEssential(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        this.meld$versionDrawn = false;
        MeldEssentialCompat.inTitleScreenExtract = this.meld$modernActive;
        MeldEssentialCompat.activeTitleHeight = this.height;
        MeldEssentialCompat.meldVersionLabel = VERSION_LABEL;
        meld$sweepLateEssentialWidgets();
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("RETURN")
    )
    private void meld$endTitleExtract(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        MeldEssentialCompat.inTitleScreenExtract = false;
        if (this.meld$openDropdown != 0) {
            meld$renderDropdown(graphics, mouseX, mouseY, this.meld$openDropdown);
        }
    }

    @Unique
    private void meld$renderDropdown(GuiGraphicsExtractor g, int mouseX, int mouseY, int id) {
        int[] box = meld$dropdownBounds(id);
        if (box == null) return;
        int x = box[0], y = box[1], w = box[2], h = box[3];
        MeldRoundedGui.roundedPanel(g, x, y, w, h, 6, 0xCC12161E, 0x996B768B);
        String[] labels = switch (id) {
            case 1 -> new String[]{
                    (this.meld$mode == 2 ? "\u2713 " : "   ") + "V2",
                    (this.meld$mode == 1 ? "\u2713 " : "   ") + "V1",
                    (this.meld$mode == 0 ? "\u2713 " : "   ") + "Vanilla"
            };
            case 2 -> new String[]{"Friends", "Realms", "Language", "Accessibility"};
            case 3 -> new String[]{"Singleplayer", "Multiplayer", "Realms"};
            default -> new String[0];
        };
        for (int i = 0; i < labels.length; i++) {
            int iy = y + 4 + i * 18;
            boolean hov = mouseX >= x + 3 && mouseX < x + w - 3 && mouseY >= iy && mouseY < iy + 17;
            boolean isActiveMode = id == 1 && ((i == 0 && this.meld$mode == 2)
                    || (i == 1 && this.meld$mode == 1)
                    || (i == 2 && this.meld$mode == 0));
            if (hov) {
                MeldRoundedGui.roundedFill(g, x + 3, iy, w - 6, 17, 4, 0x44FFFFFF);
            } else if (isActiveMode) {
                MeldRoundedGui.roundedFill(g, x + 3, iy, w - 6, 17, 4, 0x33F4F4F5);
            }
            int color = (hov || isActiveMode) ? 0xFFFFFFFF : 0xFFDCE2EE;
            g.text(this.font, labels[i], x + 9, iy + 5, color, false);
        }
    }

    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/TitleScreen;extractPanorama(Lnet/minecraft/client/gui/GuiGraphicsExtractor;F)V",
                    shift = At.Shift.AFTER
            )
    )
    private void meld$blurAndTintPanorama(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!this.meld$modernActive) return;
        if (BOLTClient.titleScreenBlurPanorama) {
            this.extractBlurredBackground(graphics);
        }
        int baseAlpha = (int) Math.round(Math.max(0.0, Math.min(0.6, BOLTClient.titleScreenDimStrength)) * 255.0);
        if (baseAlpha > 0) {
            int top = (Math.max(0, baseAlpha - 22) << 24) | 0x0A0E16;
            int bot = (Math.min(255, baseAlpha + 36) << 24) | 0x0A0E16;
            graphics.fillGradient(0, 0, this.width, this.height, top, bot);
        }
        if (this.meld$mode == 2) {
            int barY = 10;
            int barH = 24;
            int closeLeft = this.width - 10 - 42;
            MeldRoundedGui.roundedPanel(graphics, closeLeft - 2, barY, 46, barH, 5, 0x8812161E, 0x665E6778);
            String playerName = this.minecraft.getUser() != null ? this.minecraft.getUser().getName() : "Player";
            int chipW = Math.max(64, 26 + this.font.width(playerName));
            int chipLeft = closeLeft - 4 - chipW;
            MeldRoundedGui.roundedPanel(graphics, chipLeft - 2, barY, chipW + 2, barH, 5, 0x8812161E, 0x665E6778);
            int moreLeft = chipLeft - 4 - 16;
            MeldRoundedGui.roundedPanel(graphics, moreLeft - 2, barY, 20, barH, 5, 0x8812161E, 0x665E6778);
            int groupRight = moreLeft - 4;
            int groupW = 24 + 2 + 20 + 2 + 20 + 2 + 20 + 6;
            MeldRoundedGui.roundedPanel(graphics, groupRight - groupW, barY, groupW, barH, 5, 0x8812161E, 0x665E6778);
        }
    }

    @Redirect(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/LogoRenderer;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IF)V"
            )
    )
    private void meld$drawBrandLogo(LogoRenderer logoRenderer, GuiGraphicsExtractor graphics, int width, float alpha) {
        this.meld$lastFade = alpha;
        if (this.meld$modernActive) {
            int navX = 28;
            int navW = Math.min(164, Math.max(118, this.width / 4));
            int navStartY = Math.max(92, this.height / 2 - 22);
            int starSize = 44;
            int starX = navX + (navW - starSize) / 2;
            int starY = Math.max(18, navStartY - starSize - 22);
            graphics.blit(RenderPipelines.GUI_TEXTURED, MELD_LOGO, starX, starY,
                    0.0f, 0.0f, starSize, starSize, starSize, starSize, ARGB.white(alpha));
            int aByte = Math.max(0, Math.min(255, Math.round(alpha * 255.0f)));
            if (aByte > 3) {
                graphics.centeredText(this.font, "S H A D E", navX + navW / 2, starY + starSize + 4,
                        (aByte << 24) | 0xFFFFFF);
            }
            return;
        }
        logoRenderer.extractRenderState(graphics, width, alpha);
    }

    @Redirect(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/SplashRenderer;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;ILnet/minecraft/client/gui/Font;F)V"
            )
    )
    private void meld$hideSplashInModernLayout(SplashRenderer splashRenderer, GuiGraphicsExtractor graphics,
                                               int width, Font font, float alpha) {
        if (this.meld$modernActive) return;
        splashRenderer.extractRenderState(graphics, width, font, alpha);
    }

    @Redirect(
            method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V"
            )
    )
    private void meld$replaceVersionText(GuiGraphicsExtractor graphics, Font font, String text,
                                         int x, int y, int color) {
        String lower = text == null ? "" : text.toLowerCase(Locale.ROOT);
        boolean isBottomVersion = y >= this.height - 26
                && (x <= 160 || lower.contains("mod") || lower.contains("fabric")
                || lower.contains("minecraft") || lower.contains("essential")
                || lower.contains("forge") || lower.contains("version"));
        if (isBottomVersion) {
            if (!this.meld$modernActive) {
                graphics.text(font, text, x, y, color);
                return;
            }
            if (!this.meld$versionDrawn) {
                this.meld$versionDrawn = true;
                int alphaByte = Math.max(0, Math.min(255, Math.round(this.meld$lastFade * 190.0f)));
                if (alphaByte > 3) {
                    graphics.text(font, VERSION_LABEL, 12, this.height - 14, (alphaByte << 24) | 0xE2E6EE, false);
                }
            }
            return;
        }
        graphics.text(font, text, x, y, color);
    }
}
