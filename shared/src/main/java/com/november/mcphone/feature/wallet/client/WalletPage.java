package com.november.mcphone.feature.wallet.client;

import com.november.mcphone.api.client.ui.IPhonePage;
import com.november.mcphone.api.client.ui.PhoneCanvas;
import com.november.mcphone.core.client.FontPalette;
import com.november.mcphone.core.client.PhoneTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * ESS 钱包页：余额来自 /balance 回包，转账走 /pay。
 * 与 happyddz 钱包完全独立，初始余额不一样，两个图标可以同时存在。
 */
public final class WalletPage implements IPhonePage {

    private static final int PAD = 4;
    private static final int MAX_TARGET = 32;
    private static final int MAX_AMOUNT = 16;

    private final StringBuilder target = new StringBuilder();
    private final StringBuilder amount = new StringBuilder();
    private int activeField; // 0=none, 1=target, 2=amount
    private int targetRect[], amountRect[], sendRect[], refreshRect[];
    private boolean sendHovered, refreshHovered;

    @Override
    public void onOpen() {
        target.setLength(0);
        amount.setLength(0);
        activeField = 0;
        WalletSync.startSync();
    }

    @Override
    public void tick() {
        WalletSync.tick();
    }

    @Override
    public void onClose() {
        activeField = 0;
    }

    private static String tr(String key) {
        return Component.translatable(key).getString();
    }

    @Override
    public void render(PhoneCanvas c) {
        GuiGraphics g = c.graphics();
        Font font = c.font();
        int x = c.x();
        int y = c.y();
        int w = c.width();
        int bottom = y + c.height();
        int mx = c.mouseX();
        int my = c.mouseY();

        g.drawString(font, tr("mcphone.wallet.title"), x + PAD, y + 2, FontPalette.title(), true);
        g.fill(x + PAD, y + 16, x + w - PAD, y + 17, PhoneTheme.COLOR_DIVIDER);

        if (!WalletSync.serverHasBalance()) {
            int ty = y + 28;
            for (String line : tr("mcphone.wallet.no_server").split("\n")) {
                g.drawString(font, line, x + PAD, ty, FontPalette.preview(), false);
                ty += font.lineHeight + 3;
            }
            return;
        }

        String balLabel = tr("mcphone.wallet.balance") + " " + WalletSync.balance();
        g.drawString(font, balLabel, x + PAD, y + 24, FontPalette.title(), false);
        if (WalletSync.isSyncing()) {
            g.drawString(font, tr("mcphone.wallet.syncing"), x + PAD, y + 24 + font.lineHeight + 2,
                    FontPalette.dim(), false);
        }

        int fieldTop = y + 58;
        int fieldH = 20;
        targetRect = new int[]{x + PAD, fieldTop, w - PAD * 2, fieldH};
        amountRect = new int[]{x + PAD, fieldTop + fieldH + 6, w - PAD * 2, fieldH};

        drawField(g, font, targetRect, tr("mcphone.wallet.target"), target.toString(), activeField == 1);
        drawField(g, font, amountRect, tr("mcphone.wallet.amount"), amount.toString(), activeField == 2);

        int btnY = amountRect[1] + fieldH + 10;
        int btnW = (w - PAD * 3) / 2;
        sendRect = new int[]{x + PAD, btnY, btnW, 20};
        refreshRect = new int[]{x + PAD * 2 + btnW, btnY, btnW, 20};
        sendHovered = hit(sendRect, mx, my);
        refreshHovered = hit(refreshRect, mx, my);
        drawButton(g, font, sendRect, tr("mcphone.wallet.send"), sendHovered);
        drawButton(g, font, refreshRect, tr("mcphone.wallet.refresh"), refreshHovered);

        g.drawString(font, tr("mcphone.wallet.hint"), x + PAD, Math.min(bottom - font.lineHeight - 2, btnY + 26),
                FontPalette.dim(), false);
    }

    private static boolean hit(int[] r, int mx, int my) {
        return r != null && mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    private static void drawField(GuiGraphics g, Font font, int[] r, String label, String value, boolean active) {
        g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0x66000000);
        g.renderOutline(r[0], r[1], r[0] + r[2], r[1] + r[3], active ? FontPalette.title() : FontPalette.dim());
        String shown = value.isEmpty() ? label : value;
        g.drawString(font, shown, r[0] + 3, r[1] + 4, active ? FontPalette.title() : FontPalette.preview(), false);
        if (active) {
            int cx = r[0] + 3 + font.width(shown) + 1;
            g.fill(cx, r[1] + 3, cx + 1, r[1] + 3 + font.lineHeight, FontPalette.title());
        }
    }

    private static void drawButton(GuiGraphics g, Font font, int[] r, String label, boolean hovered) {
        g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], hovered ? PhoneTheme.COLOR_ROW_HOVER : 0x55000000);
        g.renderOutline(r[0], r[1], r[0] + r[2], r[1] + r[3], FontPalette.dim());
        g.drawString(font, label, r[0] + (r[2] - font.width(label)) / 2, r[1] + 4, FontPalette.title(), false);
    }

    private void deleteLastChar() {
        if (activeField == 1 && target.length() > 0) target.deleteCharAt(target.length() - 1);
        else if (activeField == 2 && amount.length() > 0) amount.deleteCharAt(amount.length() - 1);
    }

    private void confirmPay() {
        String t = target.toString().trim();
        String a = amount.toString().trim();
        if (!t.isEmpty() && !a.isEmpty()) WalletSync.requestPay(t, a);
        activeField = 0;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != BUTTON_LEFT) return false;
        int mx = (int) mouseX;
        int my = (int) mouseY;
        if (hit(sendRect, mx, my)) {
            confirmPay();
            return true;
        }
        if (hit(refreshRect, mx, my)) {
            WalletSync.startSync();
            return true;
        }
        if (hit(targetRect, mx, my)) {
            activeField = 1;
            return true;
        }
        if (hit(amountRect, mx, my)) {
            activeField = 2;
            return true;
        }
        activeField = 0;
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (activeField == 0) return false;
        if (keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN
                || keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_NUMPADENTER) {
            confirmPay();
            return true;
        }
        if (keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_BACKSPACE
                || scanCode == 259 || scanCode == 42) {
            deleteLastChar();
            return true;
        }
        if (keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE) {
            activeField = 0;
            return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(int codePoint, int modifiers) {
        if (activeField == 0) return false;
        if (codePoint == 8 || codePoint == 127) {
            deleteLastChar();
            return true;
        }
        char ch = (char) codePoint;
        if (Character.isWhitespace(ch)) return true;
        if (activeField == 1 && target.length() < MAX_TARGET) target.append(ch);
        else if (activeField == 2 && ((ch >= '0' && ch <= '9') || ch == '.') && amount.length() < MAX_AMOUNT) amount.append(ch);
        return true;
    }
}
