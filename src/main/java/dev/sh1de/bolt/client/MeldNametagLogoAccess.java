package dev.sh1de.bolt.client;

/**
 * Duck access implemented on EntityRenderState to tag entities that should render
 * the Shade logo beside their nametag or matched TextDisplay line without custom font glyphs.
 */
public interface MeldNametagLogoAccess {
    boolean meld$hasShadeLogo();

    void meld$setHasShadeLogo(boolean hasLogo);

    int meld$getShadeLogoLine();

    void meld$setShadeLogoLine(int lineIndex);

    int meld$getShadePadWidth();

    void meld$setShadePadWidth(int padWidth);
}
