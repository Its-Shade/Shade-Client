package dev.sh1de.bolt.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sh1de.bolt.client.BOLTClient;
import dev.sh1de.bolt.client.MeldTexturePackModules;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Spacious, searchable multi-column Keybinds menu with interactive US Keyboard view (60%/75%/100%), conflict filtering, and Vanilla switcher. */
public final class MeldKeybindsScreen extends Screen {
    private static final int CARD_H = 30;
    private static final int CARD_GAP = 5;
    private static final String TAB_KEYBOARD = "Keyboard";

    private final Screen parent;
    private final Options options;
    private final List<String> tabs = new ArrayList<>();
    private final MeldKeyboardView keyboardView;
    private String activeTab = "All";
    private EditBox searchBox;
    private KeyMapping listening;
    private KeyMapping hoveredKey;
    private double scroll;

    public MeldKeybindsScreen(Screen parent, Options options) {
        super(Component.literal("Keybinds"));
        this.parent = parent;
        this.options = options;
        this.keyboardView = new MeldKeyboardView(options, this::saveKeyMappings);
        rebuildTabs();
    }

    private void rebuildTabs() {
        tabs.clear();
        tabs.add("All");
        tabs.add("Conflicts");
        tabs.add("Modified");
        Set<String> cats = new LinkedHashSet<>();
        for (KeyMapping km : options.keyMappings) {
            cats.add(shortCategory(km.getCategory().label().getString()));
        }
        tabs.addAll(cats);
        tabs.add(TAB_KEYBOARD);
    }

    private boolean isKeyboardTab() {
        return TAB_KEYBOARD.equals(activeTab);
    }

    private static String shortCategory(String label) {
        if (label.length() > 14) return label.substring(0, 12) + "..";
        return label;
    }

    private static String actionLabel(KeyMapping km) {
        return Component.translatable(km.getName()).getString();
    }

    private int conflictCount(KeyMapping target) {
        if (target.isUnbound()) return 0;
        int c = 0;
        for (KeyMapping other : options.keyMappings) {
            if (other != target && !other.isUnbound() && target.same(other)) c++;
        }
        return c;
    }

    private String conflictNames(KeyMapping target) {
        if (target.isUnbound()) return "";
        StringBuilder sb = new StringBuilder();
        for (KeyMapping other : options.keyMappings) {
            if (other != target && !other.isUnbound() && target.same(other)) {
                if (!sb.isEmpty()) sb.append(", ");
                sb.append(actionLabel(other));
            }
        }
        return sb.toString();
    }

    private int totalConflictEntries() {
        int c = 0;
        for (KeyMapping km : options.keyMappings) {
            if (conflictCount(km) > 0) c++;
        }
        return c;
    }

    private int totalBoundEntries() {
        int c = 0;
        for (KeyMapping km : options.keyMappings) {
            if (!km.isUnbound()) c++;
        }
        return c;
    }

    private List<KeyMapping> filtered() {
        String query = searchBox == null ? "" : searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        List<KeyMapping> out = new ArrayList<>();
        for (KeyMapping km : options.keyMappings) {
            if ("Conflicts".equals(activeTab) && conflictCount(km) == 0) continue;
            if ("Modified".equals(activeTab) && km.isDefault()) continue;
            if (!"All".equals(activeTab) && !"Conflicts".equals(activeTab) && !"Modified".equals(activeTab) && !isKeyboardTab()) {
                if (!shortCategory(km.getCategory().label().getString()).equals(activeTab)) continue;
            }
            if (!query.isEmpty()) {
                String hay = (actionLabel(km) + " " + km.getTranslatedKeyMessage().getString() + " "
                        + km.getCategory().label().getString()).toLowerCase(Locale.ROOT);
                if (!hay.contains(query)) continue;
            }
            out.add(km);
        }
        return out;
    }

    private int panelW() { return Math.min(isKeyboardTab() ? 720 : 680, this.width - 14); }
    private int panelH() { return Math.min(isKeyboardTab() ? 350 : 340, this.height - 12); }
    private int panelX() { return (this.width - panelW()) / 2; }
    private int panelY() { return (this.height - panelH()) / 2; }
    private int gridX() { return panelX() + 10; }
    private int gridW() { return panelW() - 20; }
    private int gridY() { return panelY() + 72; }
    private int gridH() { return Math.max(40, panelH() - 104); }
    private int kbAreaY() { return panelY() + 50; }
    private int kbAreaH() { return Math.max(100, panelH() - 80); }
    private int cols() { return gridW() >= 560 ? 3 : 2; }
    private int cardW() {
        int c = cols();
        return (gridW() - CARD_GAP * (c - 1)) / c;
    }

    @Override
    protected void init() {
        int sx = panelX() + 10;
        int sy = panelY() + 28;
        int sw = panelW() - 20;
        String prev = searchBox != null ? searchBox.getValue() : "";
        searchBox = new EditBox(this.font, sx, sy, sw, 18, Component.literal("Search keybinds"));
        searchBox.setHint(Component.literal("Search actions, keys, or categories..."));
        searchBox.setValue(prev);
        searchBox.setResponder(s -> scroll = 0);
        searchBox.visible = !isKeyboardTab();
        searchBox.active = !isKeyboardTab();
        this.addRenderableWidget(searchBox);
    }

    private void syncSearchBox() {
        if (searchBox == null) return;
        boolean show = !isKeyboardTab();
        searchBox.visible = show;
        searchBox.active = show;
        if (!show) searchBox.setFocused(false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        renderUi(graphics, mouseX, mouseY);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        if (isKeyboardTab() && keyboardView.isPopupOpen()) {
            // Ensure popup renders above nothing else interfering (searchBox is hidden)
        }
    }

    private void renderUi(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        boolean glass = BOLTClient.glassUiEnabled;
        int px = panelX(), py = panelY(), pw = panelW(), ph = panelH();

        if (BOLTClient.uiTheme == 2) {
            g.fill(0, 0, this.width, this.height, 0x5508080A);
            MeldRoundedGui.roundedHollowPanel(g, px, py, pw, ph, 6, 0xAA141417, 0xCCF4F4F5);
        } else if (BOLTClient.uiTheme == 1) {
            g.fill(0, 0, this.width, this.height, 0xC0101010);
            MeldRoundedGui.vanillaPanel(g, px, py, pw, ph, 0xFF18181B, 0xFF52525B, 0xFF0E0E11);
        } else {
            g.fill(0, 0, this.width, this.height, 0xA0101010);
            MeldRoundedGui.vanillaPanel(g, px, py, pw, ph, 0xFF585858, 0xFF929292, 0xFF323232);
        }

        // Header row
        int conflicts = totalConflictEntries();
        g.text(font, "Keybinds", px + 12, py + 10, 0xFFFFFFFF, true);
        String stats = "Bound: " + totalBoundEntries() + "/" + options.keyMappings.length;
        g.text(font, stats, px + 68, py + 10, 0xFFD8D8D8, false);

        // Header buttons (right-to-left): Done, Reset All, Vanilla, Conflicts
        boolean blockHeaderHover = isKeyboardTab() && keyboardView.isPopupOpen();
        int doneW = 46, resetAllW = 58, vanillaW = 48, confW = 74;
        int bx = px + pw - 10 - doneW;
        int by = py + 6;
        drawBtn(g, font, bx, by, doneW, 18, "Done", !blockHeaderHover && inside(mouseX, mouseY, bx, by, doneW, 18), false, false, false, glass);
        bx -= resetAllW + 4;
        drawBtn(g, font, bx, by, resetAllW, 18, "Reset All", !blockHeaderHover && inside(mouseX, mouseY, bx, by, resetAllW, 18), false, false, false, glass);
        bx -= vanillaW + 4;
        drawBtn(g, font, bx, by, vanillaW, 18, "Vanilla", !blockHeaderHover && inside(mouseX, mouseY, bx, by, vanillaW, 18), false, false, false, glass);
        if (conflicts > 0) {
            bx -= confW + 4;
            boolean activeConf = "Conflicts".equals(activeTab);
            drawBtn(g, font, bx, by, confW, 18, "Conflicts: " + conflicts,
                    !blockHeaderHover && inside(mouseX, mouseY, bx, by, confW, 18), activeConf, true, false, glass);
        }

        // Filter & view pill strip — reserve space for Keyboard right beside Spectator so it never clips
        int pillY = isKeyboardTab() ? py + 28 : py + 50;
        drawPillStrip(g, font, px + 10, pillY, pw - 20, conflicts, mouseX, mouseY, blockHeaderHover, glass);

        if (isKeyboardTab()) {
            keyboardView.render(g, font, gridX(), kbAreaY(), gridW(), kbAreaH(), mouseX, mouseY, glass);
            hoveredKey = null;
        } else {
            renderGrid(g, font, mouseX, mouseY, glass);
        }

        // Bottom inspector bar
        int iy = py + ph - 26;
        drawBox(g, px + 10, iy, pw - 20, 18, glass ? 0x771E242E : 0xFF202020, 0xFF4D5462, 4, glass);
        String info;
        int infoColor = 0xFFB8C0CE;
        if (isKeyboardTab() && keyboardView.rebindingAction != null) {
            info = "Rebinding: " + actionLabel(keyboardView.rebindingAction) + "  \u2022  Press any key or mouse button  \u2022  Esc: Cancel";
            infoColor = 0xFFF4F4F5;
        } else if (listening != null) {
            info = "Binding: " + actionLabel(listening) + "  \u2022  Press any key/mouse button  \u2022  Esc: Cancel  \u2022  Backspace/Del: Unbind";
            infoColor = 0xFFF4F4F5;
        } else if (isKeyboardTab()) {
            String hover = keyboardView.hoverSummary();
            if (hover != null) {
                info = hover;
                infoColor = keyboardView.hoverIsConflict() ? 0xFFFF8C8C : 0xFFDCE2EC;
            } else {
                info = "Hover a key to inspect  \u2022  Click any key or mouse chip to edit its actions  \u2022  Esc: Back";
            }
        } else if (hoveredKey != null) {
            String cn = conflictNames(hoveredKey);
            if (!cn.isEmpty()) {
                info = "Conflict (" + hoveredKey.getTranslatedKeyMessage().getString() + "): " + actionLabel(hoveredKey) + " vs " + cn;
                infoColor = 0xFFFFC866;
            } else {
                info = actionLabel(hoveredKey) + "  [" + hoveredKey.getTranslatedKeyMessage().getString() + "]  \u2022  Click keycap to bind \u2022 Right-click to unbind";
                infoColor = 0xFFDCE2EC;
            }
        } else {
            info = "Click a keycap to bind  \u2022  Right-click: Unbind  \u2022  Keyboard tab: Visual editor  \u2022  Esc: Back";
        }
        g.text(font, trim(font, info, pw - 34), px + 17, iy + 5, infoColor, false);
    }

    private void drawPillStrip(GuiGraphicsExtractor g, Font font, int startX, int y, int maxW, int conflicts,
                               int mouseX, int mouseY, boolean blockHover, boolean glass) {
        int kbW = font.width(TAB_KEYBOARD) + 14;
        int limitX = startX + maxW - kbW - 4;
        int pillX = startX;
        for (String tab : tabs) {
            if (TAB_KEYBOARD.equals(tab)) continue;
            int tw = font.width(tab) + 12;
            if (pillX + tw > limitX) break;
            boolean sel = activeTab.equals(tab);
            boolean hov = !blockHover && inside(mouseX, mouseY, pillX, y, tw, 16);
            boolean warn = "Conflicts".equals(tab) && conflicts > 0;
            drawBtn(g, font, pillX, y, tw, 16, tab, hov, sel, warn, false, glass);
            pillX += tw + 4;
        }
        // Always place Keyboard pill right beside the last visible category pill (Spectator)
        boolean selKb = isKeyboardTab();
        boolean hovKb = !blockHover && inside(mouseX, mouseY, pillX, y, kbW, 16);
        drawBtn(g, font, pillX, y, kbW, 16, TAB_KEYBOARD, hovKb, selKb, false, true, glass);
    }

    private void renderGrid(GuiGraphicsExtractor g, Font font, int mouseX, int mouseY, boolean glass) {
        List<KeyMapping> items = filtered();
        int gx = gridX(), gy = gridY(), gw = gridW(), gh = gridH();
        int cCount = cols(), cw = cardW();
        int rows = (items.size() + cCount - 1) / cCount;
        int totalH = rows * (CARD_H + CARD_GAP);
        double maxScroll = Math.max(0, totalH - gh);
        if (scroll > maxScroll) scroll = maxScroll;
        if (scroll < 0) scroll = 0;

        hoveredKey = null;
        g.enableScissor(gx, gy, gx + gw, gy + gh);
        for (int i = 0; i < items.size(); i++) {
            KeyMapping km = items.get(i);
            int col = i % cCount;
            int row = i / cCount;
            int cx = gx + col * (cw + CARD_GAP);
            int cy = gy + row * (CARD_H + CARD_GAP) - (int) scroll;
            if (cy + CARD_H < gy || cy > gy + gh) continue;

            boolean isHover = inside(mouseX, mouseY, cx, cy, cw, CARD_H) && mouseY >= gy && mouseY <= gy + gh;
            if (isHover) hoveredKey = km;
            boolean isListening = km == listening;
            boolean hasConflict = conflictCount(km) > 0;

            int fill = glass ? (isHover ? 0x8827272A : 0x6618181B) : (isHover ? 0xFF3E3E3E : 0xFF333333);
            int border = isListening ? 0xFFF4F4F5 : (hasConflict ? 0xEEFFAA33 : (isHover ? 0xFFD4D4D8 : 0xFF52525B));
            drawBox(g, cx, cy, cw, CARD_H, fill, border, 4, glass);

            boolean modified = !km.isDefault();
            int rightEdge = cx + cw - 5;
            int keyW = Math.min(68, Math.max(40, cw / 3));
            if (modified) {
                int rx = rightEdge - 14;
                int ry = cy + 7;
                boolean rhov = inside(mouseX, mouseY, rx, ry, 14, 16) && mouseY >= gy && mouseY <= gy + gh;
                drawBox(g, rx, ry, 14, 16,
                        glass ? (rhov ? 0xAA4A5364 : 0x662A303C) : (rhov ? 0xFF555555 : 0xFF404040),
                        rhov ? 0xFFD0D6E2 : 0xFF555A66, 3, glass);
                g.centeredText(font, "\u21BA", rx + 7, ry + 4, rhov ? 0xFFFFFFFF : 0xFFB8C0CE);
                rightEdge = rx - 3;
            }

            int kx = rightEdge - keyW;
            int ky = cy + 7;
            boolean khov = inside(mouseX, mouseY, kx, ky, keyW, 16) && mouseY >= gy && mouseY <= gy + gh;
            String kText = isListening ? "..." : (km.isUnbound() ? "None" : trim(font, km.getTranslatedKeyMessage().getString(), keyW - 8));
            int kFill = isListening ? 0xCC27272A : (hasConflict ? 0xCC3C2A12 : (khov ? 0xBB3F3F46 : (glass ? 0x9918181B : 0xFF464646)));
            int kBorder = isListening ? 0xFFF4F4F5 : (hasConflict ? 0xFFFFB547 : (khov ? 0xFFF4F4F5 : 0xFF52525B));
            int kFg = isListening ? 0xFFFFFFFF : (hasConflict ? 0xFFFFD07A : (km.isUnbound() ? 0xFF71717A : 0xFFF4F4F5));
            drawBox(g, kx, ky, keyW, 16, kFill, kBorder, 3, glass);
            g.centeredText(font, kText, kx + keyW / 2, ky + 4, kFg);

            int textMaxW = Math.max(24, kx - cx - 10);
            String title = trim(font, actionLabel(km), textMaxW);
            String cat = trim(font, km.getCategory().label().getString(), textMaxW);
            g.text(font, title, cx + 6, cy + 5, 0xFFEAECEF, false);
            g.text(font, cat, cx + 6, cy + 16, 0xFF8B93A2, false);
        }
        g.disableScissor();

        if (maxScroll > 0) {
            int trackX = panelX() + panelW() - 6;
            int thumbH = Math.max(18, (int) (gh * (gh / (double) totalH)));
            int thumbY = gy + (int) ((gh - thumbH) * (scroll / maxScroll));
            g.fill(trackX, gy, trackX + 3, gy + gh, 0x33FFFFFF);
            g.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, 0xAAAEB6C4);
        }
    }

    private void drawBtn(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h,
                         String label, boolean hover, boolean selected, boolean warn, boolean accent, boolean glass) {
        int fill;
        int border;
        int fg;
        if (warn) {
            fill = selected ? 0xCC553810 : (hover ? 0xAA463014 : 0x8833240F);
            border = 0xEEFFAA33;
            fg = 0xFFFFD07A;
        } else if (accent) {
            fill = selected ? (glass ? 0xCC27272A : 0xFF555555) : (hover ? (glass ? 0x9927272A : 0xFF484848) : (glass ? 0x7718181B : 0xFF363636));
            border = selected ? 0xFFF4F4F5 : (hover ? 0xFFD4D4D8 : 0xFF52525B);
            fg = selected ? 0xFFFFFFFF : 0xFFF4F4F5;
        } else {
            fill = selected ? (glass ? 0xCC27272A : 0xFF555555)
                    : (hover ? (glass ? 0x99202024 : 0xFF484848) : (glass ? 0x77141417 : 0xFF363636));
            border = selected ? 0xFFF4F4F5 : (hover ? 0xFFA1A1AA : 0xFF52525B);
            fg = (selected || hover) ? 0xFFFFFFFF : 0xFFD4D4D8;
        }
        drawBox(g, x, y, w, h, fill, border, 4, glass);
        g.centeredText(font, label, x + w / 2, y + (h - font.lineHeight) / 2 + 1, fg);
    }

    private void drawBox(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int border, int r, boolean glass) {
        if (glass) {
            MeldRoundedGui.roundedHollowPanel(g, x, y, w, h, r, fill, border);
        } else {
            MeldRoundedGui.sharpHollowPanel(g, x, y, w, h, fill, border);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();

        if (isKeyboardTab() && keyboardView.isPopupOpen()) {
            return keyboardView.mouseClicked(mx, my, event.button(), gridX(), kbAreaY(), gridW(), kbAreaH());
        }

        if (listening != null) {
            listening.setKey(InputConstants.Type.MOUSE.getOrCreate(event.button()));
            saveKeyMappings();
            listening = null;
            return true;
        }

        int px = panelX(), py = panelY(), pw = panelW();
        int doneW = 46, resetAllW = 58, vanillaW = 48, confW = 74;
        int bx = px + pw - 10 - doneW;
        int by = py + 6;
        if (inside(mx, my, bx, by, doneW, 18)) {
            onClose();
            return true;
        }
        bx -= resetAllW + 4;
        if (inside(mx, my, bx, by, resetAllW, 18)) {
            for (KeyMapping km : options.keyMappings) {
                km.setKey(km.getDefaultKey());
            }
            saveKeyMappings();
            return true;
        }
        bx -= vanillaW + 4;
        if (inside(mx, my, bx, by, vanillaW, 18)) {
            MeldTexturePackModules.setBetterKeybinds(false);
            if (this.minecraft != null && this.minecraft.gui != null) {
                this.minecraft.gui.setScreen(new KeyBindsScreen(parent, options));
            }
            return true;
        }
        if (totalConflictEntries() > 0) {
            bx -= confW + 4;
            if (inside(mx, my, bx, by, confW, 18)) {
                activeTab = "Conflicts".equals(activeTab) ? "All" : "Conflicts";
                keyboardView.closePopup();
                scroll = 0;
                syncSearchBox();
                return true;
            }
        }

        // Category + Keyboard pills
        Font font = Minecraft.getInstance().font;
        int pillY = isKeyboardTab() ? py + 28 : py + 50;
        int kbW = font.width(TAB_KEYBOARD) + 14;
        int startX = px + 10;
        int limitX = startX + (pw - 20) - kbW - 4;
        int pillX = startX;
        for (String tab : tabs) {
            if (TAB_KEYBOARD.equals(tab)) continue;
            int tw = font.width(tab) + 12;
            if (pillX + tw > limitX) break;
            if (inside(mx, my, pillX, pillY, tw, 16)) {
                activeTab = tab;
                keyboardView.closePopup();
                scroll = 0;
                syncSearchBox();
                return true;
            }
            pillX += tw + 4;
        }
        if (inside(mx, my, pillX, pillY, kbW, 16)) {
            activeTab = TAB_KEYBOARD;
            listening = null;
            syncSearchBox();
            return true;
        }

        if (isKeyboardTab()) {
            return keyboardView.mouseClicked(mx, my, event.button(), gridX(), kbAreaY(), gridW(), kbAreaH());
        }

        int gx = gridX(), gy = gridY(), gw = gridW(), gh = gridH();
        if (inside(mx, my, gx, gy, gw, gh)) {
            List<KeyMapping> items = filtered();
            int cCount = cols(), cw = cardW();
            for (int i = 0; i < items.size(); i++) {
                KeyMapping km = items.get(i);
                int cx = gx + (i % cCount) * (cw + CARD_GAP);
                int cy = gy + (i / cCount) * (CARD_H + CARD_GAP) - (int) scroll;
                if (cy + CARD_H < gy || cy > gy + gh) continue;
                if (!inside(mx, my, cx, cy, cw, CARD_H)) continue;

                int rightEdge = cx + cw - 5;
                int keyW = Math.min(68, Math.max(40, cw / 3));
                if (!km.isDefault()) {
                    int rx = rightEdge - 14;
                    if (inside(mx, my, rx, cy + 7, 14, 16)) {
                        km.setKey(km.getDefaultKey());
                        saveKeyMappings();
                        return true;
                    }
                    rightEdge = rx - 3;
                }
                int kx = rightEdge - keyW;
                if (inside(mx, my, kx, cy + 7, keyW, 16)) {
                    if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                        km.setKey(InputConstants.UNKNOWN);
                        saveKeyMappings();
                    } else {
                        listening = km;
                    }
                    return true;
                }
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (isKeyboardTab()) {
            return keyboardView.mouseScrolled(mouseX, mouseY, scrollY, gridX(), kbAreaY(), gridW(), kbAreaH());
        }
        if (inside(mouseX, mouseY, gridX(), gridY(), gridW(), gridH())) {
            scroll -= scrollY * 22.0;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (isKeyboardTab() && keyboardView.rebindingAction != null) {
            if (event.isEscape()) {
                keyboardView.rebindingAction = null;
                return true;
            }
            int input = event.input();
            if (input == InputConstants.KEY_BACKSPACE || input == InputConstants.KEY_DELETE) {
                keyboardView.rebindingAction.setKey(InputConstants.UNKNOWN);
            } else {
                keyboardView.rebindingAction.setKey(InputConstants.getKey(event));
            }
            keyboardView.rebindingAction = null;
            saveKeyMappings();
            return true;
        }
        if (listening != null) {
            if (event.isEscape()) {
                listening = null;
                return true;
            }
            int input = event.input();
            if (input == InputConstants.KEY_BACKSPACE || input == InputConstants.KEY_DELETE) {
                listening.setKey(InputConstants.UNKNOWN);
            } else {
                listening.setKey(InputConstants.getKey(event));
            }
            saveKeyMappings();
            listening = null;
            return true;
        }
        if (event.isEscape()) {
            if (isKeyboardTab() && keyboardView.isPopupOpen()) {
                keyboardView.closePopup();
                return true;
            }
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    private void saveKeyMappings() {
        KeyMapping.resetMapping();
        options.save();
    }

    @Override
    public void onClose() {
        if (this.minecraft != null && this.minecraft.gui != null) {
            this.minecraft.gui.setScreen(parent);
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
        return out + dots;
    }
}
