package me.alpha432.oxevy.features.modules.misc;

import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.manager.ModuleManager;
import org.polyfrost.oneconfig.api.hud.v1.Hud;
import org.polyfrost.oneconfig.api.hud.v1.HudManager;

import java.util.List;

public class SelfDestructModule extends Module {
    public SelfDestructModule() {
        super("Self Destruct", "Disables every module and HUD, restores the vanilla main menu and makes the client look stock.", Category.MISC);
    }

    @Override
    public void onEnable() {
        Oxevy.selfDestructed = true;

        // Kill every other module.
        for (Module m : Oxevy.moduleManager.getModules()) {
            if (m == this) continue;
            try { if (m.isEnabled()) m.disable(); } catch (Throwable ignored) { }
        }

        // Remove all Oxevy HUD elements from rendering.
        try {
            for (Hud hud : HudManager.instances()) {
                HudManager.INSTANCE.unregister(hud, true, false);
            }
        } catch (Throwable ignored) { }

        // Drop custom menus / branding.
        try {
            com.oxevy.bundle.client.gui.MainMenuReplacement.INSTANCE.fallBackToVanilla();
        } catch (Throwable ignored) { }
        try {
            com.oxevy.bundle.client.OxevyBundleConfig.INSTANCE.setWatermarkEnabled(false);
        } catch (Throwable ignored) { }

        // Disable itself so it can't be re-triggered accidentally.
        this.disable();
    }
}
