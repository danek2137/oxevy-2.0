package me.alpha432.oxevy.features.modules.render;

import java.awt.Color;
import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.features.settings.Setting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;

public class ShadersModule extends Module {

    public final Setting<Boolean> players = bool("Players", true);
    public final Setting<Boolean> self = bool("Self", true);
    public final Setting<Boolean> friends = bool("Friends", true);
    public final Setting<Boolean> crystals = bool("Crystals", true);
    public final Setting<Boolean> creatures = bool("Creatures", false);
    public final Setting<Boolean> monsters = bool("Monsters", false);
    public final Setting<Boolean> ambients = bool("Ambients", false);
    public final Setting<Boolean> others = bool("Others", false);
    public final Setting<ShaderMode> mode = mode("Mode", ShaderMode.Default);
    public final Setting<Integer> maxRange = num("MaxRange", 64, 16, 256);
    public final Setting<Float> factor = num("GradientFactor", 2.0f, 0.0f, 20.0f);
    public final Setting<Float> gradient = num("Gradient", 2.0f, 0.0f, 20.0f);
    public final Setting<Integer> gradientAlpha = num("GradientAlpha", 170, 0, 255);
    public final Setting<Integer> lineWidth = num("LineWidth", 2, 0, 500);
    public final Setting<Integer> quality = num("Quality", 3, 0, 6);
    public final Setting<Integer> smokeOctaves = num("SmokeOctaves", 10, 5, 30);
    public final Setting<Integer> fillAlpha = num("FillAlpha", 170, 0, 255);
    public final Setting<Boolean> glow = bool("SmokeGlow", true);
    public final Setting<Color> outlineColor = color("Outline", new Color(-2013200640, true));
    public final Setting<Color> smokeOutline = color("SmokeOutline", new Color(-2013200640, true));
    public final Setting<Color> smokeOutline2 = color("SmokeOutline2", new Color(-2013200640, true));
    public final Setting<Color> fillColor = color("Fill", new Color(-2013200640, true));
    public final Setting<Color> smokeFill = color("SmokeFill", new Color(-2013200640, true));
    public final Setting<Color> smokeFill2 = color("SmokeFil2", new Color(-2013200640, true));

    public ShadersModule() {
        super("Shaders", "Applies animated shaders to selected entity outlines", Category.RENDER);
        self.setVisibility(v -> players.getValue());
        maxRange.setVisibility(v -> hasEntityTargets());
        factor.setVisibility(v -> mode.getValue() == ShaderMode.Gradient);
        gradient.setVisibility(v -> mode.getValue() == ShaderMode.Gradient);
        gradientAlpha.setVisibility(v -> mode.getValue() == ShaderMode.Gradient);
        smokeOctaves.setVisibility(v -> mode.getValue() == ShaderMode.Smoke);
        smokeOutline.setVisibility(v -> mode.getValue() == ShaderMode.Smoke);
        smokeOutline2.setVisibility(v -> mode.getValue() == ShaderMode.Smoke);
        smokeFill.setVisibility(v -> mode.getValue() == ShaderMode.Smoke);
        smokeFill2.setVisibility(v -> mode.getValue() == ShaderMode.Smoke);
    }

    public boolean shouldRender(Entity entity) {
        if (!isEnabled() || entity == null || mc.player == null) {
            return false;
        }
        if (entity.position().distanceToSqr(mc.player.position()) > (double) maxRange.getValue() * (double) maxRange.getValue()) {
            return false;
        }
        if (entity instanceof Player player) {
            if (player == mc.player && !self.getValue()) {
                return false;
            }
            if (Oxevy.friendManager != null && Oxevy.friendManager.isFriend(player)) {
                return friends.getValue();
            }
            return players.getValue();
        }
        if (entity instanceof EndCrystal) {
            return crystals.getValue();
        }
        return switch (entity.getType().getCategory()) {
            case CREATURE, WATER_CREATURE -> creatures.getValue();
            case MONSTER -> monsters.getValue();
            case AMBIENT, WATER_AMBIENT -> ambients.getValue();
            default -> others.getValue();
        };
    }

    private boolean hasEntityTargets() {
        return players.getValue() || friends.getValue() || crystals.getValue()
                || creatures.getValue() || monsters.getValue() || ambients.getValue() || others.getValue();
    }

    public enum ShaderMode {
        Default,
        Smoke,
        Gradient,
        Snow,
        Fade
    }
}
