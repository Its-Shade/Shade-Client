package dev.sh1de.bolt.client;

import java.awt.Color;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

/**
 * Reflection-based integration with Essential Mod (when installed):
 *  - moves Essential's 3D player model cleanly to the left of Essential's right button column,
 *  - removes Wardrobe beneath Multiplayer (wardrobe_2) and beneath Social (wardrobe) on Title/Pause,
 *  - collapses the gap left by Wardrobe and stacks Host/Social/Pictures/Settings/Account evenly,
 *  - styles visible Essential MenuButtons to match Shade's Glass UI / Dark theme,
 *  - hides Essential's floating beta/update/message flags on Shade Panorama,
 *  - tracks handler/window identity so GUI scale changes never lose the 3D player model,
 *  - exposes openWardrobe(screen) so Shade renders a crisp compact Wardrobe button below the model.
 */
public final class MeldEssentialCompat {
    private static final String PROXY_EXT = "gg.essential.gui.proxies.ScreenWithVanillaProxyElementsExt";
    private static final String PROXY_BASE = "gg.essential.gui.proxies.EssentialProxyElement";
    private static final String MENU_BUTTON = "gg.essential.gui.common.MenuButton";
    private static final String MENU_BUTTON_STYLE = "gg.essential.gui.common.MenuButton$Style";
    private static final String PIXEL_CONSTRAINT = "gg.essential.elementa.constraints.PixelConstraint";
    private static final String BASIC_STATE = "gg.essential.elementa.state.BasicState";
    private static final String MAPPED_STATE = "gg.essential.elementa.state.MappedState";
    private static final String STATE = "gg.essential.elementa.state.State";
    private static final String X_CONSTRAINT = "gg.essential.elementa.constraints.XConstraint";
    private static final String Y_CONSTRAINT = "gg.essential.elementa.constraints.YConstraint";
    private static final String W_CONSTRAINT = "gg.essential.elementa.constraints.WidthConstraint";
    private static final String H_CONSTRAINT = "gg.essential.elementa.constraints.HeightConstraint";
    private static final String UI_COMPONENT = "gg.essential.elementa.UIComponent";

    private static final String[] RIGHT_COLUMN_IDS = {"invite_host", "social", "pictures", "settings", "account"};

    // Keyed by Essential's ScreenWithProxiesHandler instance (recreated on GUI scale / screen re-init!)
    private static final Map<Object, Integer> APPLIED_THEME = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, Boolean> REPARENTED_PLAYER = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<String> LOGGED_ERRORS = Collections.synchronizedSet(new java.util.HashSet<>());

    /** Guard flag used by MeldSuppressVersionMixin to hide ModernFix/other-mod text on TitleScreen. */
    public static volatile boolean inTitleScreenExtract;
    public static volatile int activeTitleHeight;
    public static volatile String meldVersionLabel = "";

    private MeldEssentialCompat() {
    }

    public static boolean isInstalled() {
        FabricLoader loader = FabricLoader.getInstance();
        return loader.isModLoaded("essential") || loader.isModLoaded("essential-container");
    }

    public static boolean isEssentialWidget(Object widget) {
        return widget != null && widget.getClass().getName().startsWith("gg.essential.");
    }

    public static Screen createConfigScreen(Screen parent) {
        if (!isInstalled()) return null;
        try {
            Class<?> compat = Class.forName("gg.essential.compatibility.ModMenuCompat");
            Object instance = compat.getDeclaredConstructor().newInstance();
            Object factory = compat.getMethod("getModConfigScreenFactory").invoke(instance);
            if (factory != null) {
                Method create;
                try {
                    create = Class.forName("com.terraformersmc.modmenu.api.ConfigScreenFactory")
                            .getMethod("create", Screen.class);
                } catch (Throwable ignored) {
                    create = factory.getClass().getMethod("create", Screen.class);
                    create.setAccessible(true);
                }
                if (create.invoke(factory, parent) instanceof Screen s) return s;
            }
        } catch (Throwable ignored) {
        }
        try {
            Class<?> cfgClass = Class.forName("gg.essential.config.McEssentialConfig");
            Object instance = cfgClass.getField("INSTANCE").get(null);
            for (Method m : cfgClass.getMethods()) {
                if (m.getName().equals("gui") && m.getParameterCount() == 0) {
                    if (m.invoke(instance) instanceof Screen s) return s;
                }
            }
            Method guiDefault = cfgClass.getMethod("gui$default", cfgClass, String.class, int.class, Object.class);
            if (guiDefault.invoke(null, instance, null, 1, null) instanceof Screen s) return s;
        } catch (Throwable err) {
            logOnce("openConfig", err);
        }
        return null;
    }

    /** Opens Essential's Wardrobe screen directly (invoked by Shade's compact Wardrobe button). */
    public static void openWardrobe(Screen screen) {
        if (!isInstalled()) return;
        try {
            Object handler = getProxyHandler(screen);
            if (handler != null) {
                Map<String, ?> proxies = getProxiesById(handler);
                if (proxies != null) {
                    Object wProxy = proxies.get("wardrobe");
                    if (wProxy == null) wProxy = proxies.get("wardrobe_2");
                    if (wProxy != null) {
                        Object comp = getEssentialComponent(wProxy);
                        if (comp != null && comp.getClass().getName().equals(MENU_BUTTON)) {
                            comp.getClass().getMethod("runAction").invoke(comp);
                            return;
                        }
                    }
                }
            }
        } catch (Throwable err) {
            logOnce("openWardrobeProxy", err);
        }
        try {
            Class<?> wardrobeClass = Class.forName("gg.essential.gui.wardrobe.Wardrobe");
            Screen wardrobe = (Screen) wardrobeClass.getDeclaredConstructor().newInstance();
            Class<?> guiUtil = Class.forName("gg.essential.util.GuiUtil");
            Object inst = guiUtil.getField("INSTANCE").get(null);
            guiUtil.getMethod("openScreen", Screen.class).invoke(inst, wardrobe);
        } catch (Throwable err) {
            logOnce("openWardrobeDirect", err);
        }
    }

    /** Opens Essential's Account Switcher screen directly when installed. */
    public static boolean openAccount(Screen screen) {
        if (!isInstalled()) return false;
        try {
            Object handler = getProxyHandler(screen);
            if (handler != null) {
                Map<String, ?> proxies = getProxiesById(handler);
                if (proxies != null) {
                    Object aProxy = proxies.get("account");
                    if (aProxy != null) {
                        Object comp = getEssentialComponent(aProxy);
                        if (comp != null && comp.getClass().getName().equals(MENU_BUTTON)) {
                            comp.getClass().getMethod("runAction").invoke(comp);
                            return true;
                        }
                    }
                }
            }
        } catch (Throwable err) {
            logOnce("openAccountProxy", err);
        }
        try {
            Class<?> cls = Class.forName("gg.essential.gui.account.factory.AccountManagerFactory");
            Object mgr = cls.getMethod("create").invoke(null);
            if (mgr != null) {
                mgr.getClass().getMethod("openAccountSwitcher").invoke(mgr);
                return true;
            }
        } catch (Throwable err) {
            logOnce("openAccountDirect", err);
        }
        return false;
    }

    /**
     * Computes aligned coordinates across GUI scales 1-4 where:
     *  - V2: [5 Essential Glass buttons] 18px [3D Player + Wide Wardrobe] on the right,
     *  - V1: [3D Player + Compact 20x20 Wardrobe] 18px [5 Essential Glass buttons] on the right,
     *  - top of Essential's 3D player head == top of Host (startY),
     *  - bottom of Wardrobe == bottom of Account (startY + totalH),
     *  - MULTIPLAYER center == Pictures center == mpCenterY.
     */
    public static int[] computeModernLayout(int screenW, int screenH) {
        boolean v2 = BOLTClient.titleScreenMode == 2;
        int navStartY = Math.max(88, screenH / 2 - 42);
        int mpCenterY = navStartY + 22 + 9;

        int colW = 86;
        int btnH = 20;
        int gap = 4;
        int btnCount = RIGHT_COLUMN_IDS.length; // 5
        int totalH = btnCount * btnH + (btnCount - 1) * gap; // 116
        int picOffset = 2 * (btnH + gap) + btnH / 2; // 58
        int startY = Math.max(46, Math.min(screenH - totalH - 8, mpCenterY - picOffset));

        int wbH = 20;
        int wbGap = 4;
        int wbY = startY + totalH - wbH; // Wardrobe bottom == Account bottom

        int modelY = startY; // Top of player's head == top of Host
        int modelH = Math.max(48, wbY - wbGap - modelY); // 92px
        int modelW = Math.min(Math.round(modelH * 0.68f), 63);
        int wbW = v2 ? Math.max(76, modelW + 14) : 20;

        int colX, wbX, modelX;
        if (v2) {
            // V2 layout: player + wide Wardrobe on far right, 5 Essential buttons 18px to its left
            wbX = Math.max(240, screenW - wbW - 14);
            modelX = wbX + (wbW - modelW) / 2;
            colX = Math.max(140, wbX - 18 - colW);
        } else {
            colX = screenW - colW - 14;
            modelX = Math.max(138, colX - modelW - 18);
            wbX = modelX + (modelW - wbW) / 2;
        }
        // [0]=modelX, [1]=modelY, [2]=modelW, [3]=modelH, [4]=colX, [5]=colW, [6]=wbX, [7]=wbY, [8]=mpCenterY, [9]=wbW
        return new int[]{modelX, modelY, modelW, modelH, colX, colW, wbX, wbY, mpCenterY, wbW};
    }

    /** Called each frame on Shade's modern Title Screen when Essential is installed. */
    public static void applyModernTitleLayout(Screen screen, int modelX, int modelY, int modelW, int modelH, int colX, int colW) {
        if (!isInstalled()) return;
        try {
            Object handler = getProxyHandler(screen);
            if (handler == null) return;
            Map<String, ?> proxies = getProxiesById(handler);
            if (proxies == null || proxies.isEmpty()) return;
            Object window = getLayerWindow(handler);
            if (window == null) {
                window = findRootWindow(proxies);
            }

            // Hide wardrobe beneath Multiplayer (wardrobe_2), wardrobe beneath Social (wardrobe),
            // and floating beta/update/message flags. Shade renders its own compact Glass UI Wardrobe button.
            hideProxy(proxies.get("wardrobe_2"));
            hideProxy(proxies.get("wardrobe"));
            hideProxy(proxies.get("beta"));
            hideProxy(proxies.get("update"));
            hideProxy(proxies.get("message"));

            // Move Essential's 3D player model by repositioning LeftSideBar + playerWardrobeContainer + player
            // directly (avoids breaking UIPlayer's boundTo(playerWardrobeContainer) constraint).
            Object playerProxy = proxies.get("player");
            if (playerProxy != null) {
                Object pContainer = getEssentialContainer(playerProxy);
                Object pComponent = getEssentialComponent(playerProxy);
                Object start = pComponent != null ? pComponent : pContainer;
                if (start != null) {
                    Class<?> uiClass = Class.forName(UI_COMPONENT);
                    Method getParent = uiClass.getMethod("getParent");
                    Object cur = start;
                    for (int depth = 0; depth < 6 && cur != null; depth++) {
                        String cn = cur.getClass().getName();
                        if (cur == window) break;
                        if (cn.endsWith(".LeftSideBar")) {
                            if (!Boolean.TRUE.equals(REPARENTED_PLAYER.get(cur))) {
                                reparentToWindow(cur, window);
                                REPARENTED_PLAYER.put(cur, Boolean.TRUE);
                            }
                            placeComponent(cur, modelX, modelY, modelW, modelH);
                            break;
                        }
                        if (depth >= 1 && cn.contains("UIContainer")) {
                            placeComponent(cur, 0, 0, modelW, modelH);
                        }
                        cur = getParent.invoke(cur);
                    }
                    if (pContainer != null) {
                        placeComponent(pContainer, modelX, modelY, modelW, modelH);
                        // If still inside LeftSideBar, zero offset; only override to absolute if reparented.
                        Object pp = getParent.invoke(pContainer);
                        if (pp != null && pp != window) {
                            placeComponent(pContainer, 0, 0, modelW, modelH);
                        }
                        unhideComponent(pContainer);
                    }
                    if (pComponent != null) {
                        placeComponent(pComponent, 0, 0, modelW, modelH);
                        Object pp = getParent.invoke(pComponent);
                        if (pp == null || pp == window) {
                            placeComponent(pComponent, modelX, modelY, modelW, modelH);
                        }
                        unhideComponent(pComponent);
                    }
                    syncProxyBounds(playerProxy, modelX, modelY, modelW, modelH);
                }
            }

            // Stack visible Essential right-column buttons evenly, anchoring Pictures horizontally with MULTIPLAYER.
            List<String> visibleIds = new ArrayList<>();
            List<Object> visibleButtons = new ArrayList<>();
            for (String id : RIGHT_COLUMN_IDS) {
                Object proxy = proxies.get(id);
                if (proxy == null) continue;
                Object c = getEssentialContainer(proxy);
                Object comp = getEssentialComponent(proxy);
                if ((c != null || comp != null) && !isComponentHidden(comp != null ? comp : c)) {
                    visibleIds.add(id);
                    visibleButtons.add(proxy);
                }
            }
            if (!visibleButtons.isEmpty() && window != null) {
                int btnH = 20;
                int gap = 4;
                int totalH = visibleButtons.size() * btnH + (visibleButtons.size() - 1) * gap;
                int navStartY = Math.max(88, screen.height / 2 - 42);
                int mpCenterY = navStartY + 22 + 9;
                int anchorIdx = visibleIds.indexOf("pictures");
                if (anchorIdx < 0) anchorIdx = visibleButtons.size() / 2;
                int anchorOffset = anchorIdx * (btnH + gap) + btnH / 2;
                int startY = Math.max(46, Math.min(screen.height - totalH - 8, mpCenterY - anchorOffset));
                for (int i = 0; i < visibleButtons.size(); i++) {
                    Object proxy = visibleButtons.get(i);
                    Object container = getEssentialContainer(proxy);
                    Object comp = getEssentialComponent(proxy);
                    Object target = container != null ? container : comp;
                    if (!Boolean.TRUE.equals(REPARENTED_PLAYER.get(target))) {
                        reparentToWindow(target, window);
                        REPARENTED_PLAYER.put(target, Boolean.TRUE);
                    }
                    int by = startY + i * (btnH + gap);
                    // Subtract actual parent offset (handles cases where RightSideBarNew keeps a non-zero top/left).
                    float pLeft = 0.0f;
                    float pTop = 0.0f;
                    try {
                        Class<?> uiClass = Class.forName(UI_COMPONENT);
                        Object parent = uiClass.getMethod("getParent").invoke(target);
                        if (parent != null && parent != window) {
                            pLeft = ((Number) uiClass.getMethod("getLeft").invoke(parent)).floatValue();
                            pTop = ((Number) uiClass.getMethod("getTop").invoke(parent)).floatValue();
                        }
                    } catch (Throwable ignored) {
                    }
                    placeComponent(target, Math.round(colX - pLeft), Math.round(by - pTop), colW, btnH);
                    if (comp != null && comp != target) {
                        placeComponent(comp, 0, 0, colW, btnH);
                    }
                    unhideComponent(target);
                    if (comp != null) unhideComponent(comp);
                    syncProxyBounds(proxy, colX, by, colW, btnH);
                }
            }

            // Style all visible Essential MenuButtons to match Shade's UI theme (Glass UI / Dark / Default).
            int desiredTheme = BOLTClient.uiTheme;
            Integer lastTheme = APPLIED_THEME.get(handler);
            if (lastTheme == null || lastTheme != desiredTheme) {
                boolean styledAny = false;
                for (Map.Entry<String, ?> entry : proxies.entrySet()) {
                    String id = entry.getKey();
                    if ("wardrobe".equals(id) || "wardrobe_2".equals(id) || "beta".equals(id)
                            || "update".equals(id) || "message".equals(id) || "player".equals(id)) {
                        continue;
                    }
                    Object comp = getEssentialComponent(entry.getValue());
                    if (comp != null && comp.getClass().getName().equals(MENU_BUTTON)) {
                        applyButtonTheme(comp, desiredTheme);
                        styledAny = true;
                    }
                }
                if (styledAny) {
                    APPLIED_THEME.put(handler, desiredTheme);
                }
            }
        } catch (Throwable err) {
            logOnce("applyModernTitleLayout", err);
        }
    }

    /** Returns the on-screen bounds [x, y, w, h] of Essential's 3D player model on PauseScreen, or null if absent. */
    public static int[] getPausePlayerBounds(Screen screen) {
        if (!isInstalled()) return null;
        try {
            Object handler = getProxyHandler(screen);
            if (handler == null) return null;
            Map<String, ?> proxies = getProxiesById(handler);
            if (proxies == null) return null;
            Object playerProxy = proxies.get("player");
            if (playerProxy == null) return null;
            Object comp = getEssentialComponent(playerProxy);
            Object container = getEssentialContainer(playerProxy);
            Object target = comp != null ? comp : container;
            if (target != null) {
                Class<?> uiClass = Class.forName(UI_COMPONENT);
                float left = ((Number) uiClass.getMethod("getLeft").invoke(target)).floatValue();
                float top = ((Number) uiClass.getMethod("getTop").invoke(target)).floatValue();
                float width = ((Number) uiClass.getMethod("getWidth").invoke(target)).floatValue();
                float height = ((Number) uiClass.getMethod("getHeight").invoke(target)).floatValue();
                if (width > 4 && height > 4) {
                    return new int[]{Math.round(left), Math.round(top), Math.round(width), Math.round(height)};
                }
            }
            if (playerProxy instanceof AbstractWidget w && w.getWidth() > 4 && w.getHeight() > 4) {
                return new int[]{w.getX(), w.getY(), w.getWidth(), w.getHeight()};
            }
        } catch (Throwable err) {
            logOnce("getPausePlayerBounds", err);
        }
        return null;
    }

    /** Called on PauseScreen to remove Essential's Wardrobe button beneath Social (and wardrobe_2). */
    public static void applyPauseMenuFixes(Screen screen) {
        if (!isInstalled()) return;
        try {
            Object handler = getProxyHandler(screen);
            if (handler == null) return;
            Map<String, ?> proxies = getProxiesById(handler);
            if (proxies == null) return;
            hideProxy(proxies.get("wardrobe"));
            hideProxy(proxies.get("wardrobe_2"));
        } catch (Throwable err) {
            logOnce("applyPauseMenuFixes", err);
        }
    }

    private static Object getProxyHandler(Screen screen) {
        try {
            Class<?> ext = Class.forName(PROXY_EXT);
            if (!ext.isInstance(screen)) return null;
            return ext.getMethod("essential$getProxyHandler").invoke(screen);
        } catch (Throwable ignored) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, ?> getProxiesById(Object handler) throws Exception {
        Field f = handler.getClass().getDeclaredField("proxiesById");
        f.setAccessible(true);
        Object map = f.get(handler);
        return map instanceof Map<?, ?> ? (Map<String, ?>) map : null;
    }

    private static Object getLayerWindow(Object handler) {
        try {
            Object layer = handler.getClass().getMethod("getLayer").invoke(handler);
            if (layer == null) return null;
            // Layer is a public interface implemented by a non-public class; invoke through the interface!
            return Class.forName("gg.essential.gui.overlay.Layer").getMethod("getWindow").invoke(layer);
        } catch (Throwable err) {
            logOnce("getLayerWindow", err);
            return null;
        }
    }

    private static Object findRootWindow(Map<String, ?> proxies) {
        try {
            Class<?> uiClass = Class.forName(UI_COMPONENT);
            Method getParent = uiClass.getMethod("getParent");
            for (Object proxy : proxies.values()) {
                Object cur = getEssentialContainer(proxy);
                if (cur == null) cur = getEssentialComponent(proxy);
                for (int depth = 0; depth < 12 && cur != null; depth++) {
                    if (cur.getClass().getName().endsWith(".Window")) return cur;
                    cur = getParent.invoke(cur);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Object getEssentialContainer(Object proxy) {
        try {
            Field f = Class.forName(PROXY_BASE).getDeclaredField("essentialContainer");
            f.setAccessible(true);
            return f.get(proxy);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object getEssentialComponent(Object proxy) {
        try {
            return Class.forName(PROXY_BASE).getMethod("getEssentialComponent").invoke(proxy);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean isComponentHidden(Object comp) {
        if (comp == null) return true;
        try {
            Class<?> uiClass = Class.forName(UI_COMPONENT);
            Method getParent = uiClass.getMethod("getParent");
            Object cur = comp;
            for (int depth = 0; depth < 6 && cur != null; depth++) {
                Field f = findField(cur.getClass(), "hasEffect");
                if (f != null) break;
                cur = getParent.invoke(cur);
            }
            // Check width == 0 only when not hidden via hide()
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Field findField(Class<?> cls, String name) {
        while (cls != null) {
            try {
                return cls.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                cls = cls.getSuperclass();
            }
        }
        return null;
    }

    private static void hideProxy(Object proxy) {
        if (proxy == null) return;
        try {
            Object container = getEssentialContainer(proxy);
            Object component = getEssentialComponent(proxy);
            if (container != null) hideComponent(container);
            if (component != null) hideComponent(component);
            if (proxy instanceof AbstractWidget w) {
                w.active = false;
                w.setPosition(-9999, -9999);
                setWidgetVisible(w, false);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void setWidgetVisible(AbstractWidget widget, boolean visible) {
        try {
            AbstractWidget.class.getMethod("setVisible", boolean.class).invoke(widget, visible);
        } catch (NoSuchMethodException e) {
            try {
                AbstractWidget.class.getField("visible").setBoolean(widget, visible);
            } catch (Throwable ignored) {
            }
        } catch (Throwable ignored) {
        }
    }

    private static void hideComponent(Object comp) {
        try {
            Class.forName(UI_COMPONENT).getMethod("hide", boolean.class).invoke(comp, Boolean.TRUE);
        } catch (Throwable ignored) {
        }
    }

    private static void unhideComponent(Object comp) {
        try {
            Class.forName(UI_COMPONENT).getMethod("unhide", boolean.class).invoke(comp, Boolean.FALSE);
        } catch (Throwable ignored) {
        }
    }

    private static void reparentToWindow(Object comp, Object window) {
        if (comp == null || window == null) return;
        try {
            Class<?> uiClass = Class.forName(UI_COMPONENT);
            Object parent = uiClass.getMethod("getParent").invoke(comp);
            if (parent == null || parent == window) return;
            Object parentChildren = uiClass.getMethod("getChildren").invoke(parent);
            Object windowChildren = uiClass.getMethod("getChildren").invoke(window);
            if (parentChildren instanceof List<?> pc && windowChildren instanceof List<?> wc) {
                String pn = parent.getClass().getSimpleName();
                if (pn.contains("Window")) return;
                @SuppressWarnings("unchecked")
                List<Object> wList = (List<Object>) wc;
                pc.remove(comp);
                if (!wList.contains(comp)) {
                    wList.add(comp);
                }
                try {
                    uiClass.getMethod("setParent", uiClass).invoke(comp, window);
                } catch (Throwable ignored) {
                    Field parentField = uiClass.getDeclaredField("parent");
                    parentField.setAccessible(true);
                    parentField.set(comp, window);
                }
                try {
                    uiClass.getMethod("setIsFloating", boolean.class).invoke(comp, Boolean.TRUE);
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable err) {
            logOnce("reparentToWindow", err);
        }
    }

    private static void placeComponent(Object comp, int x, int y, int w, int h) {
        try {
            Class<?> uiClass = Class.forName(UI_COMPONENT);
            Class<?> pxClass = Class.forName(PIXEL_CONSTRAINT);
            Constructor<?> ctor = pxClass.getConstructor(float.class, boolean.class, boolean.class);
            uiClass.getMethod("setX", Class.forName(X_CONSTRAINT)).invoke(comp, ctor.newInstance((float) x, false, false));
            uiClass.getMethod("setY", Class.forName(Y_CONSTRAINT)).invoke(comp, ctor.newInstance((float) y, false, false));
            uiClass.getMethod("setWidth", Class.forName(W_CONSTRAINT)).invoke(comp, ctor.newInstance((float) w, false, false));
            uiClass.getMethod("setHeight", Class.forName(H_CONSTRAINT)).invoke(comp, ctor.newInstance((float) h, false, false));
        } catch (Throwable err) {
            logOnce("placeComponent", err);
        }
    }

    private static void syncProxyBounds(Object proxy, int x, int y, int w, int h) {
        if (proxy instanceof AbstractWidget widget) {
            widget.setPosition(x, y);
            widget.setWidth(w);
            widget.setHeight(h);
            widget.active = true;
            setWidgetVisible(widget, true);
        }
    }

    private static void applyButtonTheme(Object menuButton, int uiTheme) {
        if (uiTheme == 0) return;
        try {
            Class<?> styleClass = Class.forName(MENU_BUTTON_STYLE);
            Constructor<?> styleCtor = styleClass.getConstructor(
                    Color.class, Color.class, Color.class, Color.class, Color.class, Set.class);
            Class<?> sideClass = Class.forName("gg.essential.elementa.effects.OutlineEffect$Side");
            Set<?> allSides = java.util.EnumSet.allOf((Class) sideClass);

            Color normalFill, hoverFill, disFill, normalBorder, hoverBorder, disBorder, normalText, disText, shadow;
            if (uiTheme == 1) {
                normalFill = new Color(0x2B, 0x2E, 0x34, 0xFF);
                hoverFill = new Color(0x3E, 0x44, 0x4F, 0xFF);
                disFill = new Color(0x1F, 0x22, 0x27, 0xFF);
                normalBorder = new Color(0x58, 0x5E, 0x6A, 0xFF);
                hoverBorder = new Color(0xA2, 0xAA, 0xBB, 0xFF);
                disBorder = new Color(0x3E, 0x42, 0x4A, 0xFF);
                normalText = new Color(0xE8, 0xEC, 0xF4, 0xFF);
                disText = new Color(0x88, 0x90, 0xA0, 0xFF);
                shadow = new Color(0x00, 0x00, 0x00, 0x90);
            } else {
                normalFill = new Color(0x34, 0x3A, 0x45, 0x7A);
                hoverFill = new Color(0x43, 0x4A, 0x56, 0x9E);
                disFill = new Color(0x23, 0x27, 0x2E, 0x55);
                normalBorder = new Color(0x55, 0x55, 0x5D, 0xCC);
                hoverBorder = new Color(0x9E, 0xA4, 0xB0, 0xEE);
                disBorder = new Color(0x3E, 0x41, 0x48, 0x99);
                normalText = new Color(0xF0, 0xF3, 0xF8, 0xFF);
                disText = new Color(0x9A, 0xA1, 0xAE, 0xCC);
                shadow = new Color(0x00, 0x00, 0x00, 0x80);
            }

            Object defStyle = styleCtor.newInstance(normalText, normalFill, normalBorder, new Color(255, 255, 255, uiTheme == 2 ? 24 : 16), shadow, allSides);
            Object hovStyle = styleCtor.newInstance(Color.WHITE, hoverFill, hoverBorder, new Color(255, 255, 255, uiTheme == 2 ? 42 : 24), shadow, allSides);
            Object disStyle = styleCtor.newInstance(disText, disFill, disBorder, new Color(255, 255, 255, 0), shadow, allSides);

            rebindMappedState(menuButton, "defaultStyle", defStyle);
            rebindMappedState(menuButton, "hoverStyle", hovStyle);
            rebindMappedState(menuButton, "disabledStyle", disStyle);
        } catch (Throwable err) {
            logOnce("applyButtonTheme", err);
        }
    }

    private static void rebindMappedState(Object target, String fieldName, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(fieldName);
        f.setAccessible(true);
        Object mapped = f.get(target);
        if (mapped == null) return;
        Object basic = Class.forName(BASIC_STATE).getConstructor(Object.class).newInstance(value);
        Class.forName(MAPPED_STATE).getMethod("rebind", Class.forName(STATE)).invoke(mapped, basic);
        Class.forName(STATE).getMethod("set", Object.class).invoke(mapped, value);
    }

    private static void logOnce(String where, Throwable err) {
        if (!LOGGED_ERRORS.add(where)) return;
        System.err.println("[Shade] Essential integration note (" + where + "): " + err);
    }
}
