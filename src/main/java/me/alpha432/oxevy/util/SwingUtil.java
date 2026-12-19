package me.alpha432.oxevy.util;

//? if >= 26.3 {
/*import net.minecraft.world.item.component.SwingAnimation;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

/** 26.3 replaced the swing packet with a LivingEntity.swing animation call. */
public final class SwingUtil {
    private SwingUtil() {
    }

    public static void swing(Player player, InteractionHand hand) {
        //? if >= 26.3 {
        /*player.swing(hand, SwingAnimation.DEFAULT, true);
        *///?} else {
        player.swing(hand);
        //?}
    }

    public static void swingMainHand() {
        Player player = Minecraft.getInstance().player;
        if (player != null) swing(player, InteractionHand.MAIN_HAND);
    }
}
