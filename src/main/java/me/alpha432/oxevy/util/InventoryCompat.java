package me.alpha432.oxevy.util;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
//? if >= 26.3 {
/*import net.minecraft.world.inventory.ContainerInput;
*///?} else {
import net.minecraft.world.inventory.ClickType;
//?}

/** 26.3 renamed ClickType to ContainerInput and the game-mode click method. */
public final class InventoryCompat {
    private InventoryCompat() {
    }

    public enum Click {
        PICKUP, QUICK_MOVE, SWAP, CLONE, THROW, QUICK_CRAFT, PICKUP_ALL
    }

    public static void click(int containerId, int slot, int button, Click type, Player player) {
        //? if >= 26.3 {
        /*Minecraft.getInstance().gameMode.handleContainerInput(containerId, slot, button, ContainerInput.valueOf(type.name()), player);
        *///?} else {
        Minecraft.getInstance().gameMode.handleInventoryMouseClick(containerId, slot, button, ClickType.valueOf(type.name()), player);
        //?}
    }
}
