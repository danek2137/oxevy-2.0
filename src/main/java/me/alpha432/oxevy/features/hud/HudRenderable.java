package me.alpha432.oxevy.features.hud;

import me.alpha432.oxevy.event.impl.render.Render2DEvent;

public interface HudRenderable {
    void onRender2DHud(Render2DEvent e);

    float getX();

    float getY();

    float getWidth();

    float getHeight();
}
