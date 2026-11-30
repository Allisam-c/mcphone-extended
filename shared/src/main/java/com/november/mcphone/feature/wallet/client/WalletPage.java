package com.november.mcphone.feature.wallet.client;

import com.november.mcphone.api.client.ui.IPhonePage;
import com.november.mcphone.api.client.ui.PhoneCanvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * ESS 钱包页：外观按 happyddz 钱包复刻（深蓝头图 + 橙色圆弧 + 白色卡片），
 * 余额和转账走服务器 NeoEssentials（/balance、/pay）。
 */
public final class WalletPage implements IPhonePage {

    private static final int BG = 0xFFF8F9FE;
    private static final int NAVY = 0xFF212B68;
    private static final int ORANGE = 0xFFFF9C01;
    private static final int BUTTON = 0xFFFFC23D;
    private static final int BUTTON_HOVER = 0xFFFFD166;
    private static final int CREAM = 0xFFFFF6E2;
    private static final int GREY = 0xFF8A90A6;
    private static final int WHITE = 0xFFFFFFFF;

    private static final int MAX_TARGET = 32;
    private static final int MAX_AMOUNT = 16;

    private final StringBuilder target = new StringBuilder();
    private final StringBuilder amount = new StringBuilder();
    private int activeField; // 0=none, 1=target, 2=amount

    private int targetRect[], amountRect[], sendRect[], refreshRect[], cardRect[];
    private boolean sendHovered, refreshHovered, transferHovered;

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

    private static String who() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? tr("mcphone.wallet.you") : mc.player.getGameProfile().name();
    }

    @Override
    public void render(PhoneCanvas c) {
        GuiGraphics g = c.graphics();
        Font font = c.font();
        int x = c.x();
        int y = c.y();
        int w = c.width();
        int h = c.height();
        int mx = c.mouseX();
        int my = c.mouseY();

        g.fill(x, y, x + w, y + h, BG);
        int headerH = Math.min(150, Math.max(110, h * 2 / 5));
        g.fill(x, y, x + w, y + headerH, NAVY);
        drawArc(g, x + w - headerH, y, headerH);

        g.drawString(font, who() + " " + tr("mcphone.wallet.of"), x + 12, y + 12, 0xFFC7CCE8, false);
        g.drawString(font, tr("mcphone.wallet.title"), x + 12, y + 27, WHITE, false);
        for (int i = 0; i < 3; ++i) {
            g.fill(x + w - 34, y + 16 + i * 6, x + w - 14, y + 18 + i * 6, WHITE);
        }

        if (!WalletSync.serverHasBalance()) {
            int ty = y + headerH + 10;
            for (String line : tr("mcphone.wallet.no_server").split("\n")) {
                g.drawString(font, line, x + 10, ty, NAVY, false);
                ty += font.lineHeight + 3;
            }
            return;
        }

        int cardY = y + Math.max(56, headerH - 62);
        int cardW = w - 20;
        int cardH = Math.min(124, h - (cardY - y) - 46);
        cardRect = new int[]{x + 10, cardY, cardW, cardH};
        roundRect(g, cardRect[0], cardRect[1], cardW, cardH, 14, WHITE);
        roundRect(g, cardRect[0] + cardW - 72, cardRect[1], 72, 62, 14, CREAM);

        g.drawString(font, tr("mcphone.wallet.account"), cardRect[0] + 14, cardRect[1] + 11, NAVY, false);
        String bal = WalletSync.balance();
        String shown = "--".equals(bal) ? "--" : bal;
        int labelW = Math.max(34, font.width(tr("mcphone.wallet.coin")) + 10);
        g.fill(cardRect[0] + 14, cardRect[1] + 39, cardRect[0] + 14 + labelW, cardRect[1] + 53, ORANGE);
        g.drawString(font, tr("mcphone.wallet.coin"), cardRect[0] + 18, cardRect[1] + 41, WHITE, false);
        g.drawString(font, shown, cardRect[0] + 20 + labelW, cardRect[1] + 36, NAVY, false);
        if (WalletSync.isSyncing()) {
            g.drawString(font, tr("mcphone.wallet.syncing"), cardRect[0] + 14, cardRect[1] + cardH - 18, GREY, false);
        }

        int btnY = cardRect[1] + cardH - 34;
        int transferW = Math.min(88, cardW / 2 - 12);
        transferHovered = hit(new int[]{cardRect[0] + 16, btnY, transferW, 26}, mx, my);
        roundRect(g, cardRect[0] + 16, btnY, transferW, 26, 8, transferHovered ? BUTTON_HOVER : BUTTON);
        g.drawString(font, tr("mcphone.wallet.send"), cardRect[0] + 16 + (transferW - font.width(tr("mcphone.wallet.send"))) / 2,
                btnY + 7, NAVY, false);

        int fieldY = cardRect[1] + cardH + 8;
        int fieldH = 18;
        if (fieldY + fieldH * 2 + 46 <= y + h) {
            targetRect = new int[]{x + 12, fieldY, w - 24, fieldH};
            amountRect = new int[]{x + 12, fieldY + fieldH + 4, w - 24, fieldH};
            drawField(g, font, targetRect, tr("mcphone.wallet.target"), target.toString(), activeField == 1);
            drawField(g, font, amountRect, tr("mcphone.wallet.amount"), amount.toString(), activeField == 2);

            int btn2Y = amountRect[1] + fieldH + 6;
            int bw = (w - 36) / 2;
            sendRect = new int[]{x + 12, btn2Y, bw, 20};
            refreshRect = new int[]{x + 24 + bw, btn2Y, bw, 20};
            sendHovered = hit(sendRect, mx, my);
            refreshHovered = hit(refreshRect, mx, my);
            drawButton(g, font, sendRect, tr("mcphone.wallet.send"), sendHovered);
            drawButton(g, font, refreshRect, tr("mcphone.wallet.refresh"), refreshHovered);
        } else {
            targetRect = amountRect = sendRect = refreshRect = null;
        }

        g.drawString(font, tr("mcphone.wallet.hint"), x + 12, y + h - font.lineHeight - 4, GREY, false);
    }

    /** 深蓝头图右上角的橙色四分之一圆，按像素算，不依赖贴图 */
    private static void drawArc(GuiGraphics g, int left, int top, int size) {
        for (int row = 0; row < size; ++row) {
            double dy = row;
            int inset = (int) Math.round(size - Math.sqrt(Math.max(0.0, (double) size * size - dy * dy)));
            int from = left + inset;
            if (from < left + size) {
                g.fill(from, top + row, left + size, top + row + 1, ORANGE);
            }
        }
    }

    private static void roundRect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w / 2, h / 2));
        for (int i = 0; i < h; ++i) {
            int dy = i < r ? r - i : (i >= h - r ? i - (h - r) + 1 : 0);
            int inset = dy > 0 ? r - (int) Math.sqrt(r * r - dy * dy) : 0;
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
        }
    }

    private static boolean hit(int[] r, int mx, int my) {
        return r != null && mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    private static void drawField(GuiGraphics g, Font font, int[] r, String label, String value, boolean active) {
        g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], 0x55000000);
        g.renderOutline(r[0], r[1], r[0] + r[2], r[1] + r[3], active ? ORANGE : GREY);
        String shown = value.isEmpty() ? label : value;
        g.drawString(font, shown, r[0] + 3, r[1] + 2, active ? WHITE : 0xFFC7CCE8, false);
        if (active) {
            int cx = r[0] + 3 + font.width(shown) + 1;
            g.fill(cx, r[1] + 1, cx + 1, r[1] + 1 + font.lineHeight, WHITE);
        }
    }

    private static void drawButton(GuiGraphics g, Font font, int[] r, String label, boolean hovered) {
        g.fill(r[0], r[1], r[0] + r[2], r[1] + r[3], hovered ? BUTTON_HOVER : BUTTON);
        g.drawString(font, label, r[0] + (r[2] - font.width(label)) / 2, r[1] + 4, NAVY, false);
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
        if (cardRect != null && transferHovered) {
            activeField = 1;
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
