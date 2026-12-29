package dev.sh1de.bolt.gui;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Interactive US mechanical keyboard view (60% / 75% / 100% + mouse buttons) with hover inspection and inline key editor popup. */
public final class MeldKeyboardView {
    public static final int LAYOUT_60 = 0;
    public static final int LAYOUT_75 = 1;
    public static final int LAYOUT_100 = 2;

    private static final String[] LAYOUT_LABELS = {"60%", "75%", "100%"};
    private static final int[] MOUSE_BUTTONS = {0, 1, 2, 3, 4};
    private static final String[] MOUSE_LABELS = {"LMB", "RMB", "MMB", "M4", "M5"};

    public static final class KeyDef {
        public final String label;
        public final float x;
        public final float y;
        public final float w;
        public final float h;
        public final InputConstants.Key key; // null for non-bindable cosmetic key (e.g. Fn)

        KeyDef(String label, float x, float y, float w, float h, int keyCode) {
            this.label = label;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.key = keyCode >= 0 ? InputConstants.Type.KEYBOARD.getOrCreate(keyCode) : null;
        }
    }

    private static final List<KeyDef> KEYS_60 = build60();
    private static final List<KeyDef> KEYS_75 = build75();
    private static final List<KeyDef> KEYS_100 = build100();

    private final Options options;
    private final Runnable onSave;

    public int layout = LAYOUT_100;
    public InputConstants.Key hoveredKey;
    public String hoveredLabel;
    public InputConstants.Key editingKey;
    public String editingLabel;
    public KeyMapping rebindingAction;
    private double popupScroll;
    private double addScroll;

    public MeldKeyboardView(Options options, Runnable onSave) {
        this.options = options;
        this.onSave = onSave;
    }

    public boolean isPopupOpen() {
        return editingKey != null;
    }

    public void closePopup() {
        editingKey = null;
        editingLabel = null;
        rebindingAction = null;
        popupScroll = 0;
        addScroll = 0;
    }

    public String layoutName() {
        return LAYOUT_LABELS[layout];
    }

    private List<KeyDef> currentKeys() {
        return switch (layout) {
            case LAYOUT_60 -> KEYS_60;
            case LAYOUT_75 -> KEYS_75;
            default -> KEYS_100;
        };
    }

    private float layoutUnitsW() {
        return switch (layout) {
            case LAYOUT_60 -> 15.0f;
            case LAYOUT_75 -> 16.25f;
            default -> 22.7f;
        };
    }

    private float layoutUnitsH() {
        return switch (layout) {
            case LAYOUT_60 -> 5.0f;
            case LAYOUT_75 -> 6.25f;
            default -> 6.3f;
        };
    }

    private Map<String, List<KeyMapping>> buildBindMap() {
        Map<String, List<KeyMapping>> map = new HashMap<>();
        for (KeyMapping km : options.keyMappings) {
            if (km.isUnbound()) continue;
            map.computeIfAbsent(km.saveString(), k -> new ArrayList<>()).add(km);
        }
        return map;
    }

    private static List<KeyMapping> lookupBinds(Map<String, List<KeyMapping>> map, InputConstants.Key key) {
        if (key == null) return List.of();
        List<KeyMapping> found = map.get(key.getName());
        return found == null ? List.of() : found;
    }

    public int countSharedKeys() {
        Map<String, List<KeyMapping>> map = buildBindMap();
        int shared = 0;
        for (List<KeyMapping> list : map.values()) {
            if (list.size() > 1) shared++;
        }
        return shared;
    }

    public List<KeyMapping> actionsFor(InputConstants.Key key) {
        List<KeyMapping> out = new ArrayList<>();
        if (key == null) return out;
        String name = key.getName();
        for (KeyMapping km : options.keyMappings) {
            if (!km.isUnbound() && km.saveString().equals(name)) out.add(km);
        }
        return out;
    }

    public String hoverSummary() {
        if (hoveredKey == null) return null;
        List<KeyMapping> list = actionsFor(hoveredKey);
        String kName = hoveredLabel != null ? hoveredLabel : hoveredKey.getDisplayName().getString();
        if (list.isEmpty()) {
            return kName + "  \u2022  Unused  \u2022  Click to bind an action";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(kName).append("  \u2022  ");
        if (list.size() > 1) sb.append(list.size()).append(" shared: ");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(Component.translatable(list.get(i).getName()).getString());
        }
        sb.append("  \u2022  Click to edit");
        return sb.toString();
    }

    public boolean hoverIsConflict() {
        return hoveredKey != null && actionsFor(hoveredKey).size() > 1;
    }

    public void render(GuiGraphicsExtractor g, Font font, int areaX, int areaY, int areaW, int areaH,
                       int mouseX, int mouseY, boolean glass) {
        Map<String, List<KeyMapping>> bindMap = buildBindMap();
        hoveredKey = null;
        hoveredLabel = null;

        int topY = areaY;
        int totalToggleW = 3 * 34 + 2 * 4;
        int mouseChipW = 28;
        int totalMouseW = MOUSE_BUTTONS.length * mouseChipW + (MOUSE_BUTTONS.length - 1) * 3;
        int tx = areaX + Math.max(0, (areaW - totalToggleW - 14 - totalMouseW) / 2);

        for (int i = 0; i < 3; i++) {
            int bx = tx + i * 38;
            boolean sel = layout == i;
            boolean hov = !isPopupOpen() && inside(mouseX, mouseY, bx, topY, 34, 16);
            int fill = sel ? (glass ? 0xCC21464F : 0xFF4A666E) : (hov ? (glass ? 0x993E4656 : 0xFF464646) : (glass ? 0x77252B36 : 0xFF333333));
            int border = sel ? 0xFF7CE2EC : (hov ? 0xFF9EA4B0 : 0xFF555B68);
            int fg = (sel || hov) ? 0xFFFFFFFF : 0xFFD0D5DF;
            drawBox(g, bx, topY, 34, 16, fill, border, 3, glass);
            g.centeredText(font, LAYOUT_LABELS[i], bx + 17, topY + 4, fg);
        }

        int mx = tx + totalToggleW + 14;
        for (int i = 0; i < MOUSE_BUTTONS.length; i++) {
            int bx = mx + i * (mouseChipW + 3);
            InputConstants.Key mKey = InputConstants.Type.MOUSE.getOrCreate(MOUSE_BUTTONS[i]);
            List<KeyMapping> binds = lookupBinds(bindMap, mKey);
            boolean hov = !isPopupOpen() && inside(mouseX, mouseY, bx, topY, mouseChipW, 16);
            if (hov) {
                hoveredKey = mKey;
                hoveredLabel = MOUSE_LABELS[i];
            }
            drawKeyCap(g, font, bx, topY, mouseChipW, 16, MOUSE_LABELS[i], binds.size(), hov, true, glass);
        }

        int kbTop = areaY + 21;
        int legendH = 22;
        int kbBoxH = Math.max(80, areaH - 21 - legendH);
        drawBox(g, areaX, kbTop, areaW, kbBoxH,
                glass ? 0x8814181F : 0xFF1F1F1F,
                glass ? 0xBB4B5362 : 0xFF4E4E4E, 5, glass);

        float pad = 7.0f;
        float uw = (areaW - pad * 2.0f) / layoutUnitsW();
        float uh = (kbBoxH - pad * 2.0f) / layoutUnitsH();
        float unit = Math.max(10.0f, Math.min(uw, uh));
        float gridW = unit * layoutUnitsW();
        float gridH = unit * layoutUnitsH();
        float startX = areaX + (areaW - gridW) / 2.0f;
        float startY = kbTop + (kbBoxH - gridH) / 2.0f;

        for (KeyDef kd : currentKeys()) {
            int kx = Math.round(startX + kd.x * unit) + 1;
            int ky = Math.round(startY + kd.y * unit) + 1;
            int kw = Math.max(6, Math.round((kd.x + kd.w) * unit) - Math.round(kd.x * unit) - 2);
            int kh = Math.max(6, Math.round((kd.y + kd.h) * unit) - Math.round(kd.y * unit) - 2);
            List<KeyMapping> binds = lookupBinds(bindMap, kd.key);
            boolean hov = !isPopupOpen() && kd.key != null && inside(mouseX, mouseY, kx, ky, kw, kh);
            if (hov) {
                hoveredKey = kd.key;
                hoveredLabel = kd.label;
            }
            drawKeyCap(g, font, kx, ky, kw, kh, kd.label, binds.size(), hov, kd.key != null, glass);
        }

        int ly = kbTop + kbBoxH + 4;
        int legendW = font.width("Green: bound") + 14 + font.width("Red: shared / conflict") + 14 + font.width("Gray: unused");
        int lx = areaX + (areaW - legendW) / 2;
        g.text(font, "Green: bound", lx, ly, 0xFF62E694, false);
        lx += font.width("Green: bound") + 14;
        g.text(font, "Red: shared / conflict", lx, ly, 0xFFFF7676, false);
        lx += font.width("Red: shared / conflict") + 14;
        g.text(font, "Gray: unused", lx, ly, 0xFFD0D4DC, false);

        int shared = 0;
        for (List<KeyMapping> list : bindMap.values()) {
            if (list.size() > 1) shared++;
        }
        String summary = shared + " shared key" + (shared == 1 ? "" : "s") + " across all controls  \u00b7  US " + LAYOUT_LABELS[layout] + " layout";
        g.centeredText(font, summary, areaX + areaW / 2, ly + 10, shared > 0 ? 0xFFFF9696 : 0xFF8DE6A8);

        if (editingKey != null) {
            renderPopup(g, font, areaX, areaY, areaW, areaH, mouseX, mouseY, glass);
        }
    }

    private void drawKeyCap(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h,
                            String label, int bindCount, boolean hover, boolean interactive, boolean glass) {
        int fill;
        int border;
        int fg;
        if (!interactive) {
            fill = glass ? 0x551B2028 : 0xFF282828;
            border = 0xFF3A404D;
            fg = 0xFF697080;
        } else if (bindCount > 1) {
            fill = hover ? (glass ? 0xCC5A292E : 0xFF6B3238) : (glass ? 0xAA3A1F24 : 0xFF47252B);
            border = hover ? 0xFFFFA5A5 : 0xFFFF6B6B;
            fg = 0xFFFFF0F0;
        } else if (bindCount == 1) {
            fill = hover ? (glass ? 0xCC234B38 : 0xFF2C5C44) : (glass ? 0xAA1C352A : 0xFF224234);
            border = hover ? 0xFF96FFBC : 0xFF5CE08C;
            fg = 0xFFECFFF2;
        } else {
            fill = hover ? (glass ? 0xBB27272A : 0xFF484848) : (glass ? 0x8818181B : 0xFF323232);
            border = hover ? 0xFFF4F4F5 : 0xFF52525B;
            fg = hover ? 0xFFFFFFFF : 0xFFD4D4D8;
        }

        drawBox(g, x, y, w, h, fill, border, Math.min(3, Math.min(w, h) / 4), glass);

        String text = label;
        if (font.width(text) > w - 4 && text.length() > 3) {
            text = trim(font, text, w - 4);
        }
        if (font.width(text) <= w - 2) {
            g.centeredText(font, text, x + w / 2, y + (h - font.lineHeight) / 2 + 1, fg);
        } else {
            // Very narrow key on high GUI scale: show first 1 char cleanly centered
            g.centeredText(font, label.substring(0, 1), x + w / 2, y + (h - font.lineHeight) / 2 + 1, fg);
        }
    }

    private int popupW(int areaW) { return Math.min(430, areaW - 24); }
    private int popupH(int areaH) { return Math.min(228, areaH - 6); }

    private void renderPopup(GuiGraphicsExtractor g, Font font, int areaX, int areaY, int areaW, int areaH,
                             int mouseX, int mouseY, boolean glass) {
        g.fill(areaX - 10, areaY - 50, areaX + areaW + 10, areaY + areaH + 30, 0x9905070B);

        int pw = popupW(areaW);
        int ph = popupH(areaH);
        int px = areaX + (areaW - pw) / 2;
        int py = areaY + (areaH - ph) / 2;

        if (glass) {
            MeldRoundedGui.roundedHollowPanel(g, px, py, pw, ph, 6, 0xEE141417, 0xEEF4F4F5);
        } else {
            MeldRoundedGui.vanillaPanel(g, px, py, pw, ph, 0xFF2B2B2B, 0xFF707070, 0xFF1A1A1A);
        }

        String displayKey = editingLabel != null ? editingLabel : editingKey.getDisplayName().getString();
        List<KeyMapping> bound = actionsFor(editingKey);
        int titleColor = bound.size() > 1 ? 0xFFFF8888 : (bound.size() == 1 ? 0xFF7CEFA8 : 0xFFEAECEF);
        g.text(font, "Key: " + displayKey + "  (" + bound.size() + " bound)", px + 10, py + 9, titleColor, true);

        int closeX = px + pw - 24;
        int closeY = py + 6;
        boolean closeHov = inside(mouseX, mouseY, closeX, closeY, 18, 16);
        drawBox(g, closeX, closeY, 18, 16, closeHov ? 0xCC5A292E : (glass ? 0x882A313E : 0xFF3E3E3E),
                closeHov ? 0xFFFF8080 : 0xFF555B68, 3, glass);
        g.centeredText(font, "\u00D7", closeX + 9, closeY + 4, 0xFFFFFFFF);

        int topSectionY = py + 26;
        int topSectionH = 74;
        g.text(font, "Currently bound actions", px + 10, topSectionY, 0xFFAEB6C4, false);
        int listY = topSectionY + 11;
        int listH = topSectionH - 12;
        drawBox(g, px + 8, listY, pw - 16, listH, glass ? 0x6612161D : 0xFF202020, 0xFF454C59, 4, glass);

        int rowH = 19;
        double maxPopScroll = Math.max(0, bound.size() * rowH - (listH - 4));
        if (popupScroll > maxPopScroll) popupScroll = maxPopScroll;
        if (popupScroll < 0) popupScroll = 0;

        g.enableScissor(px + 9, listY + 1, px + pw - 9, listY + listH - 1);
        if (bound.isEmpty()) {
            g.centeredText(font, "No actions bound to this key.", px + pw / 2, listY + listH / 2 - 4, 0xFF838B9A);
        } else {
            for (int i = 0; i < bound.size(); i++) {
                KeyMapping km = bound.get(i);
                int ry = listY + 2 + i * rowH - (int) popupScroll;
                if (ry + rowH < listY || ry > listY + listH) continue;
                boolean isListen = km == rebindingAction;

                int rx = px + 11;
                int rw = pw - 22;
                int unbindX = rx + rw - 18;
                int resetX = unbindX - 18;
                int rebindX = resetX - 46;

                g.text(font, trim(font, Component.translatable(km.getName()).getString(), rebindX - rx - 6), rx + 2, ry + 5, 0xFFEAECEF, false);

                boolean rbh = inside(mouseX, mouseY, rebindX, ry + 2, 42, 14);
                drawBox(g, rebindX, ry + 2, 42, 14,
                        isListen ? 0xCC27272A : (rbh ? 0xAA3F3F46 : 0x8818181B),
                        isListen ? 0xFFF4F4F5 : 0xFF52525B, 3, glass);
                g.centeredText(font, isListen ? "..." : "Rebind", rebindX + 21, ry + 5, isListen ? 0xFFFFFFFF : 0xFFF4F4F5);

                if (!km.isDefault()) {
                    boolean rsh = inside(mouseX, mouseY, resetX, ry + 2, 15, 14);
                    drawBox(g, resetX, ry + 2, 15, 14, rsh ? 0xAA465063 : 0x88303744, 0xFF5D6677, 3, glass);
                    g.centeredText(font, "\u21BA", resetX + 7, ry + 5, 0xFFD0D6E2);
                }

                boolean unh = inside(mouseX, mouseY, unbindX, ry + 2, 15, 14);
                drawBox(g, unbindX, ry + 2, 15, 14, unh ? 0xCC6B2A2F : 0x883D2227, unh ? 0xFFFF8888 : 0xFF7D454B, 3, glass);
                g.centeredText(font, "\u00D7", unbindX + 7, ry + 5, 0xFFFFD0D0);
            }
        }
        g.disableScissor();

        int addTitleY = listY + listH + 6;
        g.text(font, "Click an action below to bind it to " + displayKey, px + 10, addTitleY, 0xFFAEB6C4, false);
        int addListY = addTitleY + 11;
        int addListH = Math.max(36, (py + ph - 8) - addListY);
        drawBox(g, px + 8, addListY, pw - 16, addListH, glass ? 0x6612161D : 0xFF202020, 0xFF454C59, 4, glass);

        KeyMapping[] all = options.keyMappings;
        int aRowH = 16;
        double maxAddScroll = Math.max(0, all.length * aRowH - (addListH - 4));
        if (addScroll > maxAddScroll) addScroll = maxAddScroll;
        if (addScroll < 0) addScroll = 0;

        g.enableScissor(px + 9, addListY + 1, px + pw - 9, addListY + addListH - 1);
        for (int i = 0; i < all.length; i++) {
            KeyMapping km = all[i];
            int ry = addListY + 2 + i * aRowH - (int) addScroll;
            if (ry + aRowH < addListY || ry > addListY + addListH) continue;
            boolean alreadyHere = !km.isUnbound() && km.saveString().equals(editingKey.getName());
            boolean rhov = inside(mouseX, mouseY, px + 10, ry, pw - 20, aRowH) && mouseY >= addListY && mouseY <= addListY + addListH;
            if (rhov) {
                g.fill(px + 10, ry, px + pw - 10, ry + aRowH, 0x33F4F4F5);
            }
            String curKey = km.isUnbound() ? "None" : km.getTranslatedKeyMessage().getString();
            int curW = font.width(curKey) + 6;
            String label = trim(font, Component.translatable(km.getName()).getString(), pw - 36 - curW);
            g.text(font, label, px + 14, ry + 4, alreadyHere ? 0xFF62E694 : 0xFFDCE2EC, false);
            g.text(font, curKey, px + pw - 14 - font.width(curKey), ry + 4, alreadyHere ? 0xFF62E694 : 0xFF8B93A2, false);
        }
        g.disableScissor();
    }

    public boolean mouseClicked(double mx, double my, int button, int areaX, int areaY, int areaW, int areaH) {
        if (editingKey != null) {
            if (rebindingAction != null) {
                rebindingAction.setKey(InputConstants.Type.MOUSE.getOrCreate(button));
                rebindingAction = null;
                onSave.run();
                return true;
            }
            int pw = popupW(areaW), ph = popupH(areaH);
            int px = areaX + (areaW - pw) / 2;
            int py = areaY + (areaH - ph) / 2;
            if (!inside(mx, my, px, py, pw, ph) || inside(mx, my, px + pw - 24, py + 6, 18, 16)) {
                closePopup();
                return true;
            }

            int listY = py + 37;
            int listH = 62;
            if (inside(mx, my, px + 8, listY, pw - 16, listH)) {
                List<KeyMapping> bound = actionsFor(editingKey);
                int rowH = 19;
                for (int i = 0; i < bound.size(); i++) {
                    KeyMapping km = bound.get(i);
                    int ry = listY + 2 + i * rowH - (int) popupScroll;
                    if (ry + rowH < listY || ry > listY + listH) continue;
                    int rx = px + 11, rw = pw - 22;
                    int unbindX = rx + rw - 18;
                    int resetX = unbindX - 18;
                    int rebindX = resetX - 46;
                    if (inside(mx, my, rebindX, ry + 2, 42, 14)) {
                        rebindingAction = km;
                        return true;
                    }
                    if (!km.isDefault() && inside(mx, my, resetX, ry + 2, 15, 14)) {
                        km.setKey(km.getDefaultKey());
                        onSave.run();
                        return true;
                    }
                    if (inside(mx, my, unbindX, ry + 2, 15, 14)) {
                        km.setKey(InputConstants.UNKNOWN);
                        onSave.run();
                        return true;
                    }
                }
                return true;
            }

            int addListY = listY + listH + 17;
            int addListH = Math.max(36, (py + ph - 8) - addListY);
            if (inside(mx, my, px + 8, addListY, pw - 16, addListH)) {
                KeyMapping[] all = options.keyMappings;
                int aRowH = 16;
                for (int i = 0; i < all.length; i++) {
                    int ry = addListY + 2 + i * aRowH - (int) addScroll;
                    if (ry + aRowH < addListY || ry > addListY + addListH) continue;
                    if (inside(mx, my, px + 10, ry, pw - 20, aRowH)) {
                        all[i].setKey(editingKey);
                        onSave.run();
                        return true;
                    }
                }
            }
            return true;
        }

        int topY = areaY;
        int totalToggleW = 3 * 34 + 2 * 4;
        int mouseChipW = 28;
        int totalMouseW = MOUSE_BUTTONS.length * mouseChipW + (MOUSE_BUTTONS.length - 1) * 3;
        int tx = areaX + Math.max(0, (areaW - totalToggleW - 14 - totalMouseW) / 2);

        for (int i = 0; i < 3; i++) {
            int bx = tx + i * 38;
            if (inside(mx, my, bx, topY, 34, 16)) {
                layout = i;
                return true;
            }
        }
        int mxStart = tx + totalToggleW + 14;
        for (int i = 0; i < MOUSE_BUTTONS.length; i++) {
            int bx = mxStart + i * (mouseChipW + 3);
            if (inside(mx, my, bx, topY, mouseChipW, 16)) {
                editingKey = InputConstants.Type.MOUSE.getOrCreate(MOUSE_BUTTONS[i]);
                editingLabel = MOUSE_LABELS[i];
                popupScroll = 0;
                addScroll = 0;
                return true;
            }
        }

        int kbTop = areaY + 21;
        int kbBoxH = Math.max(80, areaH - 21 - 22);
        float pad = 7.0f;
        float uw = (areaW - pad * 2.0f) / layoutUnitsW();
        float uh = (kbBoxH - pad * 2.0f) / layoutUnitsH();
        float unit = Math.max(10.0f, Math.min(uw, uh));
        float startX = areaX + (areaW - unit * layoutUnitsW()) / 2.0f;
        float startY = kbTop + (kbBoxH - unit * layoutUnitsH()) / 2.0f;

        for (KeyDef kd : currentKeys()) {
            if (kd.key == null) continue;
            int kx = Math.round(startX + kd.x * unit) + 1;
            int ky = Math.round(startY + kd.y * unit) + 1;
            int kw = Math.max(6, Math.round((kd.x + kd.w) * unit) - Math.round(kd.x * unit) - 2);
            int kh = Math.max(6, Math.round((kd.y + kd.h) * unit) - Math.round(kd.y * unit) - 2);
            if (inside(mx, my, kx, ky, kw, kh)) {
                editingKey = kd.key;
                editingLabel = kd.label;
                popupScroll = 0;
                addScroll = 0;
                return true;
            }
        }
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double scrollY, int areaX, int areaY, int areaW, int areaH) {
        if (editingKey == null) return false;
        int pw = popupW(areaW), ph = popupH(areaH);
        int px = areaX + (areaW - pw) / 2;
        int py = areaY + (areaH - ph) / 2;
        int listY = py + 37;
        int listH = 62;
        if (inside(mx, my, px + 8, listY, pw - 16, listH)) {
            popupScroll -= scrollY * 18.0;
            return true;
        }
        int addListY = listY + listH + 17;
        int addListH = Math.max(36, (py + ph - 8) - addListY);
        if (inside(mx, my, px + 8, addListY, pw - 16, addListH)) {
            addScroll -= scrollY * 20.0;
            return true;
        }
        return true;
    }

    private static void drawBox(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int border, int r, boolean glass) {
        if (glass) {
            MeldRoundedGui.roundedHollowPanel(g, x, y, w, h, r, fill, border);
        } else {
            MeldRoundedGui.sharpHollowPanel(g, x, y, w, h, fill, border);
        }
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static String trim(Font font, String s, int maxW) {
        if (maxW <= 0 || font.width(s) <= maxW) return s;
        String dots = "..";
        int dw = font.width(dots);
        String out = s;
        while (!out.isEmpty() && font.width(out) + dw > maxW) {
            out = out.substring(0, out.length() - 1);
        }
        return out.isEmpty() ? s.substring(0, 1) : out + dots;
    }

    private static void addMainBlock(List<KeyDef> list, float yBase) {
        list.add(new KeyDef("`", 0, yBase, 1, 1, InputConstants.KEY_GRAVE));
        list.add(new KeyDef("1", 1, yBase, 1, 1, InputConstants.KEY_1));
        list.add(new KeyDef("2", 2, yBase, 1, 1, InputConstants.KEY_2));
        list.add(new KeyDef("3", 3, yBase, 1, 1, InputConstants.KEY_3));
        list.add(new KeyDef("4", 4, yBase, 1, 1, InputConstants.KEY_4));
        list.add(new KeyDef("5", 5, yBase, 1, 1, InputConstants.KEY_5));
        list.add(new KeyDef("6", 6, yBase, 1, 1, InputConstants.KEY_6));
        list.add(new KeyDef("7", 7, yBase, 1, 1, InputConstants.KEY_7));
        list.add(new KeyDef("8", 8, yBase, 1, 1, InputConstants.KEY_8));
        list.add(new KeyDef("9", 9, yBase, 1, 1, InputConstants.KEY_9));
        list.add(new KeyDef("0", 10, yBase, 1, 1, InputConstants.KEY_0));
        list.add(new KeyDef("-", 11, yBase, 1, 1, InputConstants.KEY_MINUS));
        list.add(new KeyDef("=", 12, yBase, 1, 1, InputConstants.KEY_EQUALS));
        list.add(new KeyDef("Back", 13, yBase, 2, 1, InputConstants.KEY_BACKSPACE));

        float r2 = yBase + 1.0f;
        list.add(new KeyDef("Tab", 0, r2, 1.5f, 1, InputConstants.KEY_TAB));
        list.add(new KeyDef("Q", 1.5f, r2, 1, 1, InputConstants.KEY_Q));
        list.add(new KeyDef("W", 2.5f, r2, 1, 1, InputConstants.KEY_W));
        list.add(new KeyDef("E", 3.5f, r2, 1, 1, InputConstants.KEY_E));
        list.add(new KeyDef("R", 4.5f, r2, 1, 1, InputConstants.KEY_R));
        list.add(new KeyDef("T", 5.5f, r2, 1, 1, InputConstants.KEY_T));
        list.add(new KeyDef("Y", 6.5f, r2, 1, 1, InputConstants.KEY_Y));
        list.add(new KeyDef("U", 7.5f, r2, 1, 1, InputConstants.KEY_U));
        list.add(new KeyDef("I", 8.5f, r2, 1, 1, InputConstants.KEY_I));
        list.add(new KeyDef("O", 9.5f, r2, 1, 1, InputConstants.KEY_O));
        list.add(new KeyDef("P", 10.5f, r2, 1, 1, InputConstants.KEY_P));
        list.add(new KeyDef("[", 11.5f, r2, 1, 1, InputConstants.KEY_LBRACKET));
        list.add(new KeyDef("]", 12.5f, r2, 1, 1, InputConstants.KEY_RBRACKET));
        list.add(new KeyDef("\\", 13.5f, r2, 1.5f, 1, InputConstants.KEY_BACKSLASH));

        float r3 = yBase + 2.0f;
        list.add(new KeyDef("Caps", 0, r3, 1.75f, 1, InputConstants.KEY_CAPSLOCK));
        list.add(new KeyDef("A", 1.75f, r3, 1, 1, InputConstants.KEY_A));
        list.add(new KeyDef("S", 2.75f, r3, 1, 1, InputConstants.KEY_S));
        list.add(new KeyDef("D", 3.75f, r3, 1, 1, InputConstants.KEY_D));
        list.add(new KeyDef("F", 4.75f, r3, 1, 1, InputConstants.KEY_F));
        list.add(new KeyDef("G", 5.75f, r3, 1, 1, InputConstants.KEY_G));
        list.add(new KeyDef("H", 6.75f, r3, 1, 1, InputConstants.KEY_H));
        list.add(new KeyDef("J", 7.75f, r3, 1, 1, InputConstants.KEY_J));
        list.add(new KeyDef("K", 8.75f, r3, 1, 1, InputConstants.KEY_K));
        list.add(new KeyDef("L", 9.75f, r3, 1, 1, InputConstants.KEY_L));
        list.add(new KeyDef(";", 10.75f, r3, 1, 1, InputConstants.KEY_SEMICOLON));
        list.add(new KeyDef("'", 11.75f, r3, 1, 1, InputConstants.KEY_APOSTROPHE));
        list.add(new KeyDef("Enter", 12.75f, r3, 2.25f, 1, InputConstants.KEY_RETURN));
    }

    private static void addShiftRowLetters(List<KeyDef> list, float y, float leftShiftW, float rightShiftW) {
        list.add(new KeyDef("Shift", 0, y, leftShiftW, 1, InputConstants.KEY_LSHIFT));
        float x = leftShiftW;
        list.add(new KeyDef("Z", x, y, 1, 1, InputConstants.KEY_Z)); x += 1;
        list.add(new KeyDef("X", x, y, 1, 1, InputConstants.KEY_X)); x += 1;
        list.add(new KeyDef("C", x, y, 1, 1, InputConstants.KEY_C)); x += 1;
        list.add(new KeyDef("V", x, y, 1, 1, InputConstants.KEY_V)); x += 1;
        list.add(new KeyDef("B", x, y, 1, 1, InputConstants.KEY_B)); x += 1;
        list.add(new KeyDef("N", x, y, 1, 1, InputConstants.KEY_N)); x += 1;
        list.add(new KeyDef("M", x, y, 1, 1, InputConstants.KEY_M)); x += 1;
        list.add(new KeyDef(",", x, y, 1, 1, InputConstants.KEY_COMMA)); x += 1;
        list.add(new KeyDef(".", x, y, 1, 1, InputConstants.KEY_PERIOD)); x += 1;
        list.add(new KeyDef("/", x, y, 1, 1, InputConstants.KEY_SLASH)); x += 1;
        list.add(new KeyDef("Shift", x, y, rightShiftW, 1, InputConstants.KEY_RSHIFT));
    }

    private static List<KeyDef> build60() {
        List<KeyDef> list = new ArrayList<>();
        addMainBlock(list, 0.0f);
        addShiftRowLetters(list, 3.0f, 2.25f, 2.75f);
        float y = 4.0f;
        list.add(new KeyDef("Ctrl", 0, y, 1.25f, 1, InputConstants.KEY_LCONTROL));
        list.add(new KeyDef("Win", 1.25f, y, 1.25f, 1, InputConstants.KEY_LGUI));
        list.add(new KeyDef("Alt", 2.5f, y, 1.25f, 1, InputConstants.KEY_LALT));
        list.add(new KeyDef("Space", 3.75f, y, 6.25f, 1, InputConstants.KEY_SPACE));
        list.add(new KeyDef("Alt", 10.0f, y, 1.25f, 1, InputConstants.KEY_RALT));
        list.add(new KeyDef("Win", 11.25f, y, 1.25f, 1, InputConstants.KEY_RGUI));
        list.add(new KeyDef("Fn", 12.5f, y, 1.25f, 1, -1));
        list.add(new KeyDef("Ctrl", 13.75f, y, 1.25f, 1, InputConstants.KEY_RCONTROL));
        return list;
    }

    private static List<KeyDef> build75() {
        List<KeyDef> list = new ArrayList<>();
        int[] fCodes = {
                InputConstants.KEY_F1, InputConstants.KEY_F2, InputConstants.KEY_F3, InputConstants.KEY_F4,
                InputConstants.KEY_F5, InputConstants.KEY_F6, InputConstants.KEY_F7, InputConstants.KEY_F8,
                InputConstants.KEY_F9, InputConstants.KEY_F10, InputConstants.KEY_F11, InputConstants.KEY_F12
        };
        list.add(new KeyDef("Esc", 0, 0, 1, 0.92f, InputConstants.KEY_ESCAPE));
        for (int i = 0; i < 12; i++) {
            list.add(new KeyDef("F" + (i + 1), 1 + i, 0, 1, 0.92f, fCodes[i]));
        }
        list.add(new KeyDef("Prt", 13, 0, 1, 0.92f, InputConstants.KEY_PRINTSCREEN));
        list.add(new KeyDef("Ins", 14, 0, 1, 0.92f, InputConstants.KEY_INSERT));
        list.add(new KeyDef("Del", 15.25f, 0, 1, 0.92f, InputConstants.KEY_DELETE));

        addMainBlock(list, 1.25f);
        addShiftRowLetters(list, 4.25f, 2.25f, 1.75f);

        list.add(new KeyDef("Home", 15.25f, 1.25f, 1, 1, InputConstants.KEY_HOME));
        list.add(new KeyDef("PgU", 15.25f, 2.25f, 1, 1, InputConstants.KEY_PAGEUP));
        list.add(new KeyDef("PgD", 15.25f, 3.25f, 1, 1, InputConstants.KEY_PAGEDOWN));
        list.add(new KeyDef("End", 15.25f, 4.25f, 1, 1, InputConstants.KEY_END));

        list.add(new KeyDef("\u2191", 14.25f, 4.25f, 1, 1, InputConstants.KEY_UP));
        list.add(new KeyDef("\u2190", 13.25f, 5.25f, 1, 1, InputConstants.KEY_LEFT));
        list.add(new KeyDef("\u2193", 14.25f, 5.25f, 1, 1, InputConstants.KEY_DOWN));
        list.add(new KeyDef("\u2192", 15.25f, 5.25f, 1, 1, InputConstants.KEY_RIGHT));

        float y = 5.25f;
        list.add(new KeyDef("Ctrl", 0, y, 1.25f, 1, InputConstants.KEY_LCONTROL));
        list.add(new KeyDef("Win", 1.25f, y, 1.25f, 1, InputConstants.KEY_LGUI));
        list.add(new KeyDef("Alt", 2.5f, y, 1.25f, 1, InputConstants.KEY_LALT));
        list.add(new KeyDef("Space", 3.75f, y, 6.25f, 1, InputConstants.KEY_SPACE));
        list.add(new KeyDef("Alt", 10.0f, y, 1.0f, 1, InputConstants.KEY_RALT));
        list.add(new KeyDef("Fn", 11.0f, y, 1.0f, 1, -1));
        list.add(new KeyDef("Ctrl", 12.0f, y, 1.0f, 1, InputConstants.KEY_RCONTROL));
        return list;
    }

    private static List<KeyDef> build100() {
        List<KeyDef> list = new ArrayList<>();
        list.add(new KeyDef("Esc", 0, 0, 1, 0.92f, InputConstants.KEY_ESCAPE));
        list.add(new KeyDef("F1", 2.0f, 0, 1, 0.92f, InputConstants.KEY_F1));
        list.add(new KeyDef("F2", 3.0f, 0, 1, 0.92f, InputConstants.KEY_F2));
        list.add(new KeyDef("F3", 4.0f, 0, 1, 0.92f, InputConstants.KEY_F3));
        list.add(new KeyDef("F4", 5.0f, 0, 1, 0.92f, InputConstants.KEY_F4));
        list.add(new KeyDef("F5", 6.5f, 0, 1, 0.92f, InputConstants.KEY_F5));
        list.add(new KeyDef("F6", 7.5f, 0, 1, 0.92f, InputConstants.KEY_F6));
        list.add(new KeyDef("F7", 8.5f, 0, 1, 0.92f, InputConstants.KEY_F7));
        list.add(new KeyDef("F8", 9.5f, 0, 1, 0.92f, InputConstants.KEY_F8));
        list.add(new KeyDef("F9", 11.0f, 0, 1, 0.92f, InputConstants.KEY_F9));
        list.add(new KeyDef("F10", 12.0f, 0, 1, 0.92f, InputConstants.KEY_F10));
        list.add(new KeyDef("F11", 13.0f, 0, 1, 0.92f, InputConstants.KEY_F11));
        list.add(new KeyDef("F12", 14.0f, 0, 1, 0.92f, InputConstants.KEY_F12));
        list.add(new KeyDef("Prt", 15.35f, 0, 1, 0.92f, InputConstants.KEY_PRINTSCREEN));
        list.add(new KeyDef("Scr", 16.35f, 0, 1, 0.92f, InputConstants.KEY_SCROLLLOCK));
        list.add(new KeyDef("Pau", 17.35f, 0, 1, 0.92f, InputConstants.KEY_PAUSE));

        addMainBlock(list, 1.3f);
        addShiftRowLetters(list, 4.3f, 2.25f, 2.75f);
        float y = 5.3f;
        list.add(new KeyDef("Ctrl", 0, y, 1.25f, 1, InputConstants.KEY_LCONTROL));
        list.add(new KeyDef("Win", 1.25f, y, 1.25f, 1, InputConstants.KEY_LGUI));
        list.add(new KeyDef("Alt", 2.5f, y, 1.25f, 1, InputConstants.KEY_LALT));
        list.add(new KeyDef("Space", 3.75f, y, 6.25f, 1, InputConstants.KEY_SPACE));
        list.add(new KeyDef("Alt", 10.0f, y, 1.25f, 1, InputConstants.KEY_RALT));
        list.add(new KeyDef("Win", 11.25f, y, 1.25f, 1, InputConstants.KEY_RGUI));
        list.add(new KeyDef("Fn", 12.5f, y, 1.25f, 1, -1));
        list.add(new KeyDef("Ctrl", 13.75f, y, 1.25f, 1, InputConstants.KEY_RCONTROL));

        list.add(new KeyDef("Ins", 15.35f, 1.3f, 1, 1, InputConstants.KEY_INSERT));
        list.add(new KeyDef("Home", 16.35f, 1.3f, 1, 1, InputConstants.KEY_HOME));
        list.add(new KeyDef("PgU", 17.35f, 1.3f, 1, 1, InputConstants.KEY_PAGEUP));
        list.add(new KeyDef("Del", 15.35f, 2.3f, 1, 1, InputConstants.KEY_DELETE));
        list.add(new KeyDef("End", 16.35f, 2.3f, 1, 1, InputConstants.KEY_END));
        list.add(new KeyDef("PgD", 17.35f, 2.3f, 1, 1, InputConstants.KEY_PAGEDOWN));
        list.add(new KeyDef("\u2191", 16.35f, 4.3f, 1, 1, InputConstants.KEY_UP));
        list.add(new KeyDef("\u2190", 15.35f, 5.3f, 1, 1, InputConstants.KEY_LEFT));
        list.add(new KeyDef("\u2193", 16.35f, 5.3f, 1, 1, InputConstants.KEY_DOWN));
        list.add(new KeyDef("\u2192", 17.35f, 5.3f, 1, 1, InputConstants.KEY_RIGHT));

        float nx = 18.7f;
        list.add(new KeyDef("Num", nx, 1.3f, 1, 1, InputConstants.KEY_NUMLOCK));
        list.add(new KeyDef("/", nx + 1, 1.3f, 1, 1, InputConstants.KEY_SLASH));
        list.add(new KeyDef("*", nx + 2, 1.3f, 1, 1, InputConstants.KEY_MULTIPLY));
        list.add(new KeyDef("-", nx + 3, 1.3f, 1, 1, InputConstants.KEY_MINUS));

        list.add(new KeyDef("7", nx, 2.3f, 1, 1, InputConstants.KEY_NUMPAD7));
        list.add(new KeyDef("8", nx + 1, 2.3f, 1, 1, InputConstants.KEY_NUMPAD8));
        list.add(new KeyDef("9", nx + 2, 2.3f, 1, 1, InputConstants.KEY_NUMPAD9));
        list.add(new KeyDef("+", nx + 3, 2.3f, 1, 2, InputConstants.KEY_ADD));

        list.add(new KeyDef("4", nx, 3.3f, 1, 1, InputConstants.KEY_NUMPAD4));
        list.add(new KeyDef("5", nx + 1, 3.3f, 1, 1, InputConstants.KEY_NUMPAD5));
        list.add(new KeyDef("6", nx + 2, 3.3f, 1, 1, InputConstants.KEY_NUMPAD6));

        list.add(new KeyDef("1", nx, 4.3f, 1, 1, InputConstants.KEY_NUMPAD1));
        list.add(new KeyDef("2", nx + 1, 4.3f, 1, 1, InputConstants.KEY_NUMPAD2));
        list.add(new KeyDef("3", nx + 2, 4.3f, 1, 1, InputConstants.KEY_NUMPAD3));
        list.add(new KeyDef("Ent", nx + 3, 4.3f, 1, 2, InputConstants.KEY_NUMPADENTER));

        list.add(new KeyDef("0", nx, 5.3f, 2, 1, InputConstants.KEY_NUMPAD0));
        list.add(new KeyDef(".", nx + 2, 5.3f, 1, 1, InputConstants.KEY_NUMPADCOMMA));
        return list;
    }
}
