package me.alpha432.oxevy.features.gui;

import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.features.modules.client.ClickGuiModule;
import me.alpha432.oxevy.util.render.AnimationUtil;
import me.alpha432.oxevy.util.render.CustomFont;
import me.alpha432.oxevy.util.render.RenderUtil;
import net.minecraft.client.Minecraft;
//? if >= 26.3
//import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if < 26.3
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
//? if >= 1.21.11
import net.minecraft.client.input.CharacterEvent;
//? if >= 1.21.11
import net.minecraft.client.input.KeyEvent;
//? if >= 1.21.11
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.awt.Color;
import java.util.List;

public class AccountsScreen extends net.minecraft.client.gui.screens.Screen {
    private static final Minecraft mc = Minecraft.getInstance();
    private final net.minecraft.client.gui.screens.Screen parent;

    private static final int WIDTH = 480;
    private static final int HEIGHT = 340;
    private static final int ROW_STEP = 28;
    private static final int ROW_H = 22;

    private float openAnimation = 0f;

    private List<String> accountsList;
    private int scrollOffset = 0;
    private int maxScroll = 0;
    private String message = "";
    private int messageTimer = 0;
    private boolean showCreateField = false;
    private EditBox createField;

    private String confirmAccount = null;

    public AccountsScreen(net.minecraft.client.gui.screens.Screen parent) {
        super(Component.literal("Account Manager"));
        this.parent = parent;
        refreshAccounts();
    }

    @Override
    protected void init() {
        createField = new EditBox(CustomFont.font(), width / 2 - 80, height / 2 + 10, 160, 18, Component.literal("Username"));
        createField.setMaxLength(16);
        createField.setVisible(false);
        createField.setValue("");
    }

    private void refreshAccounts() {
        accountsList = Oxevy.accountManager.getAccounts();
        int last = accountsList.size() * ROW_STEP;
        maxScroll = Math.max(0, last - (HEIGHT - 90));
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
    }

    private int accent() {
        return ClickGuiModule.getInstance().color.getValue().getRGB();
    }

    @Override
    //? if >= 26.3
    //public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
    //? if < 26.3
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        openAnimation = AnimationUtil.animate(openAnimation, 1.0f, 0.15f, AnimationUtil.Easing.EASE_OUT);

        int x = (context.guiWidth() - WIDTH) / 2;
        int y = (context.guiHeight() - HEIGHT) / 2;

        context.fill(0, 0, context.guiWidth(), context.guiHeight(), new Color(0, 0, 0, (int) (150 * openAnimation)).getRGB());

        RenderUtil.rect(context, x, y, x + WIDTH, y + HEIGHT, 0xFF121212);
        RenderUtil.rect(context, x, y, x + WIDTH, y + 2, accent());

        GuiPortCompat.text(context, CustomFont.font(), "Account Manager", x + 15, y + 12, 0xFFAAAAAA);

        String cur = mc.getUser().getName();
        String curText = "Active: " + cur;
        GuiPortCompat.text(context, CustomFont.font(), curText, x + WIDTH - 15 - CustomFont.font().width(curText), y + 12, 0xFF55FF55);

        // Account list
        int contentY = y + 35 - scrollOffset;
        String current = mc.getUser().getName();
        for (String account : accountsList) {
            if (contentY >= y + 35 && contentY <= y + HEIGHT - 60) {
                boolean hovered = mouseX >= x + 15 && mouseX <= x + WIDTH - 15 && mouseY >= contentY && mouseY <= contentY + ROW_H;
                boolean isCurrent = account.equalsIgnoreCase(current);

                int bgColor = isCurrent ? 0xFF2A2A3A : (hovered ? 0x1AFFFFFF : 0x12FFFFFF);
                RenderUtil.roundRect(context, x + 15, contentY, WIDTH - 30, ROW_H, 6f, bgColor);

                if (isCurrent) {
                    RenderUtil.roundRect(context, x + 15, contentY, 4, ROW_H, 2f, accent());
                }

                GuiPortCompat.text(context, CustomFont.font(), account, x + 27, contentY + 7, isCurrent ? 0xFFFFFFFF : 0xFFE6E6E6);

                // Delete button
                boolean delHover = mouseX >= x + WIDTH - 48 && mouseX <= x + WIDTH - 32 && mouseY >= contentY + 4 && mouseY <= contentY + 18;
                RenderUtil.roundRect(context, x + WIDTH - 48, contentY + 4, 16, 14, 4f, delHover ? 0x55FF5555 : 0x22FFFFFF);
                GuiPortCompat.text(context, CustomFont.font(), "x", x + WIDTH - 43, contentY + 7, 0xFFFF5555);
            }
            contentY += ROW_STEP;
        }

        // Bottom action bar
        int barY = y + HEIGHT - 34;
        drawButton(context, x + 15, barY, 110, 20, "Add Account", 0xFF55FF55, mouseX, mouseY);
        drawButton(context, x + 135, barY, 110, 20, "Back", 0xFFFF5555, mouseX, mouseY);

        // Add Account field overlay
        if (showCreateField) {
            int fx = x + WIDTH / 2 - 120;
            int fy = y + HEIGHT / 2 - 60;
            int fw = 240;
            int fh = 120;
            RenderUtil.rect(context, fx, fy, fx + fw, fy + fh, 0xE0121212);
            RenderUtil.rect(context, fx, fy, fx + fw, fy + 2, accent());
            GuiPortCompat.text(context, CustomFont.font(), "Enter Nickname", fx + 15, fy + 12, 0xFFAAAAAA);

            createField.setX(fx + 15);
            createField.setY(fy + 30);
            createField.setWidth(fw - 30);
            createField.setVisible(true);
            //? if >= 26.3
            //createField.extractRenderState(context, mouseX, mouseY, delta);
            //? if < 26.3
            createField.render(context, mouseX, mouseY, delta);

            drawButton(context, fx + 15, fy + 64, 100, 20, "Add", 0xFF55FF55, mouseX, mouseY);
            drawButton(context, fx + 125, fy + 64, 100, 20, "Cancel", 0xFFFF5555, mouseX, mouseY);
        } else {
            createField.visible = false;
        }

        // Confirmation dialog
        if (confirmAccount != null) {
            int fx = x + WIDTH / 2 - 120;
            int fy = y + HEIGHT / 2 - 45;
            int fw = 240;
            int fh = 90;
            RenderUtil.rect(context, fx, fy, fx + fw, fy + fh, 0xE0121212);
            RenderUtil.rect(context, fx, fy, fx + fw, fy + 2, 0xFFFF5555);
            GuiPortCompat.text(context, CustomFont.font(), "Delete account: " + confirmAccount + "?", fx + 15, fy + 14, 0xFFFF5555);
            drawButton(context, fx + 15, fy + 44, 100, 20, "Yes", 0xFFFF5555, mouseX, mouseY);
            drawButton(context, fx + 125, fy + 44, 100, 20, "Cancel", 0xFFAAAAAA, mouseX, mouseY);
        }

        if (messageTimer > 0) messageTimer--;
        if (!message.isEmpty() && messageTimer > 0) {
            GuiPortCompat.text(context, CustomFont.font(), message, x + 15, y + HEIGHT - 52, 0xFF55FF55);
        }

    //? if >= 26.3
    //super.extractRenderState(context, mouseX, mouseY, delta);
    //? if < 26.3
    super.render(context, mouseX, mouseY, delta);
    }

    //? if >= 26.3
    //private void drawButton(GuiGraphicsExtractor context, int bx, int by, int bw, int bh, String label, int textColor, int mouseX, int mouseY) {
    //? if < 26.3
    private void drawButton(GuiGraphics context, int bx, int by, int bw, int bh, String label, int textColor, int mouseX, int mouseY) {
        boolean hovered = mouseX >= bx && mouseX <= bx + bw && mouseY >= by && mouseY <= by + bh;
        RenderUtil.roundRect(context, bx, by, bw, bh, 4f, hovered ? 0x33FFFFFF : 0x22FFFFFF);
        GuiPortCompat.text(context, CustomFont.font(), label, bx + (bw - CustomFont.font().width(label)) / 2, by + 6, textColor);
    }

    private boolean inRect(double mouseX, double mouseY, int rx, int ry, int rw, int rh) {
        return mouseX >= rx && mouseX <= rx + rw && mouseY >= ry && mouseY <= ry + rh;
    }

    @Override
    //? if >= 1.21.11
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
    //? if < 1.21.11
    //public boolean mouseClicked(double mouseX, double mouseY, int button) {
        //? if >= 1.21.11
        double mouseX = click.x();
        //? if >= 1.21.11
        double mouseY = click.y();
        //? if >= 1.21.11
        int button = click.button();

        int x = (mc.getWindow().getGuiScaledWidth() - WIDTH) / 2;
        int y = (mc.getWindow().getGuiScaledHeight() - HEIGHT) / 2;

        if (button == 0) {
            // Confirmation dialog
            if (confirmAccount != null) {
                int fx = x + WIDTH / 2 - 120;
                int fy = y + HEIGHT / 2 - 45;
                if (inRect(mouseX, mouseY, fx + 15, fy + 44, 100, 20)) {
                    Oxevy.accountManager.removeAccount(confirmAccount);
                    setMessage("Deleted account: " + confirmAccount);
                    refreshAccounts();
                    confirmAccount = null;
                    return true;
                }
                if (inRect(mouseX, mouseY, fx + 125, fy + 44, 100, 20)) {
                    confirmAccount = null;
                    return true;
                }
                return true;
            }

            // Create field dialog
            if (showCreateField) {
                int fx = x + WIDTH / 2 - 120;
                int fy = y + HEIGHT / 2 - 60;
                if (inRect(mouseX, mouseY, fx + 15, fy + 64, 100, 20)) {
                    commitAdd();
                    return true;
                }
                if (inRect(mouseX, mouseY, fx + 125, fy + 64, 100, 20)) {
                    closeAdd();
                    return true;
                }
                if (inRect(mouseX, mouseY, fx + 15, fy + 30, 210, 18)) {
                    //? if >= 1.21.11
                    createField.mouseClicked(click, doubled);
                    //? if < 1.21.11
                    //createField.mouseClicked(mouseX, mouseY, button);
                    createField.setFocused(true);
                    return true;
                }
                return true;
            }

            // Click on an account row
            int contentY = y + 35 - scrollOffset;
            for (String account : accountsList) {
                boolean inRow = mouseX >= x + 15 && mouseX <= x + WIDTH - 15 && mouseY >= contentY && mouseY <= contentY + ROW_H;
                if (inRow) {
                    if (inRect(mouseX, mouseY, x + WIDTH - 48, contentY + 4, 16, 14)) {
                        confirmAccount = account;
                        return true;
                    }
                    // Switch to this account
                    Oxevy.accountManager.switchAccount(account);
                    setMessage("Switched to: " + account);
                    return true;
                }
                contentY += ROW_STEP;
            }

            // Bottom buttons
            int barY = y + HEIGHT - 34;
            if (inRect(mouseX, mouseY, x + 15, barY, 110, 20)) {
                showCreateField = true;
                createField.setValue("");
                createField.setFocused(true);
                return true;
            }
            if (inRect(mouseX, mouseY, x + 135, barY, 110, 20)) {
                GuiPortCompat.setScreen(mc, parent);
                return true;
            }
        }

        if (button == 1) {
            GuiPortCompat.setScreen(mc, parent);
            return true;
        }

        //? if >= 1.21.11
        return super.mouseClicked(click, doubled);
        //? if < 1.21.11
        //return super.mouseClicked(mouseX, mouseY, button);
    }

    private void commitAdd() {
        String name = createField.getValue().trim();
        if (name.isEmpty()) {
            setMessage("Invalid nickname");
            createField.setValue("");
            createField.setFocused(true);
            return;
        }
        if (accountsList.contains(name)) {
            setMessage("Account already exists");
            createField.setValue("");
            createField.setFocused(true);
            return;
        }
        Oxevy.accountManager.addAccount(name);
        setMessage("Added account: " + name);
        closeAdd();
        refreshAccounts();
    }

    private void closeAdd() {
        showCreateField = false;
        createField.setValue("");
        createField.setFocused(false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (confirmAccount != null || showCreateField) return true;
        scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) (verticalAmount * 10)));
        return true;
    }

    @Override
    //? if >= 1.21.11
    public boolean keyPressed(KeyEvent input) {
    //? if < 1.21.11
    //public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        //? if >= 1.21.11
        int keyCode = input.key();
        if (showCreateField) {
            if (keyCode == GuiPortCompat.KEY_ESCAPE) {
                closeAdd();
                return true;
            }
            if (keyCode == GuiPortCompat.KEY_ENTER || keyCode == GuiPortCompat.KEY_KP_ENTER) {
                commitAdd();
                return true;
            }
            //? if >= 1.21.11
            return createField.keyPressed(input);
            //? if < 1.21.11
            //return createField.keyPressed(keyCode, scanCode, modifiers);
        }
        if (confirmAccount != null) {
            if (keyCode == GuiPortCompat.KEY_ESCAPE) {
                confirmAccount = null;
                return true;
            }
            if (keyCode == GuiPortCompat.KEY_ENTER || keyCode == GuiPortCompat.KEY_KP_ENTER) {
                Oxevy.accountManager.removeAccount(confirmAccount);
                setMessage("Deleted account: " + confirmAccount);
                refreshAccounts();
                confirmAccount = null;
                return true;
            }
            return true;
        }
        if (keyCode == GuiPortCompat.KEY_ESCAPE) {
            GuiPortCompat.setScreen(mc, parent);
            return true;
        }
        //? if >= 1.21.11
        return super.keyPressed(input);
        //? if < 1.21.11
        //return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    //? if >= 1.21.11
    public boolean charTyped(CharacterEvent input) {
    //? if < 1.21.11
    //public boolean charTyped(char chr, int modifiers) {
        if (showCreateField) {
            //? if >= 1.21.11
            return createField.charTyped(input);
            //? if < 1.21.11
            //return createField.charTyped(chr, modifiers);
        }
        //? if >= 1.21.11
        return super.charTyped(input);
        //? if < 1.21.11
        //return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void setMessage(String msg) {
        this.message = msg;
        this.messageTimer = 100;
    }
}
