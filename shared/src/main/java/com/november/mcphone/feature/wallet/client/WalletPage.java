package com.november.mcphone.feature.wallet.client;

import com.november.mcphone.api.client.ui.IPhonePage;
import com.november.mcphone.api.client.ui.PhoneCanvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * ESS 钱包页：按 happyddz 钱包完整复刻（深蓝头图、橙色四分之一圆、白色圆角卡片、
 * 转账 / 钻+ / 钻- / 收支标签 / 流水）。余额走 /balance，转账走 /pay，
 * 钻石兑换走服务器的 /esswallet buy|sell（100 金币 = 1 钻石，与斗地主一致）。
 */
public final class WalletPage implements IPhonePage {

    private static final int NAVY = 0xFF212B68;
    private static final int ORANGE = 0xFFFF9C01;
    private static final int BUTTON = 0xFFFFC23D;
    private static final int BUTTON_HOVER = 0xFFFFD166;
    private static final int CREAM = 0xFFFFF6E2;
    private static final int GREY = 0xFF8A90A6;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GREEN = 0xFF2E7D32;
    private static final int RED = 0xFFC62828;

    private static final int MAX_TARGET = 32;
    private static final int MAX_AMOUNT = 16;
    private static final long RATE = 100L;

    private record Trade(String text, long amount, long at) {}

    private final StringBuilder target = new StringBuilder();
    private final StringBuilder amount = new StringBuilder();
    private final List<Trade> trades = new ArrayList<>();
    private int activeField;
    private int view;
    private int tab;
    private int lastX, lastY, lastW, lastH;

    private int targetRect[], amountRect[], sendRect[], cancelRect[], cardRect[];
    private int buyRect[], sellRect[], transferRect[], tabRects[];
    private boolean sendHovered, cancelHovered, buyHovered, sellHovered, transferHovered;

    @Override
    public void onOpen() {
        target.setLength(0);
        amount.setLength(0);
        activeField = 0;
        view = 0;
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

    private static int diamonds() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        int n = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); ++i) {
            ItemStack s = mc.player.getInventory().getItem(i);
            if (!s.isEmpty() && s.is(Items.DIAMOND)) n += s.getCount();
        }
        return n;
    }

    private static void sendCommand(String cmd) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.connection.sendCommand(cmd);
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
        lastX = x; lastY = y; lastW = w; lastH = h;

        g.fill(x, y, x + w, y + h, 0xFFF8F9FE);
        int headerH = Math.min(150, Math.max(108, h * 2 / 5));
        g.fill(x, y, x + w, y + headerH, NAVY);
        drawArc(g, x + w - headerH, y, headerH);
        g.drawString(font, who() + " " + tr("mcphone.wallet.of"), x + 12, y + 12, 0xFFC7CCE8, false);
        g.drawString(font, view == 0 ? tr("mcphone.wallet.title") : tr("mcphone.wallet.send"), x + 12, y + 27, WHITE, false);
        for (int i = 0; i < 3; ++i) {
            g.fill(x + w - 34, y + 16 + i * 6, x + w - 14, y + 18 + i * 6, WHITE);
        }

        if (!WalletSync.serverHasBalance() && !WalletSync.serverHasEssWallet()) {
            int ty = y + headerH + 10;
            for (String line : tr("mcphone.wallet.no_server").split("\n")) {
                g.drawString(font, line, x + 10, ty, NAVY, false);
                ty += font.lineHeight + 3;
            }
            return;
        }

        if (view == 1) drawSendView(g, font, x, y, w, h, mx, my);
        else drawMainView(g, font, x, y, w, h, mx, my, headerH);
    }

    private void drawMainView(GuiGraphics g, Font font, int x, int y, int w, int h, int mx, int my, int headerH) {
        int cardY = y + Math.max(56, headerH - 62);
        int cardW = w - 20;
        int cardH = Math.min(124, h - (cardY - y) - 96);
        cardRect = new int[]{x + 10, cardY, cardW, cardH};
        roundRect(g, cardRect[0], cardRect[1], cardW, cardH, 14, WHITE);
        roundRect(g, cardRect[0] + cardW - 72, cardRect[1], 72, 62, 14, CREAM);

        g.drawString(font, tr("mcphone.wallet.account") + " · " + tr("mcphone.wallet.diamond") + " " + diamonds(),
                cardRect[0] + 14, cardRect[1] + 11, NAVY, false);
        String bal = WalletSync.balance();
        String balanceText = "--".equals(bal) ? "--" : bal;
        int labelW = Math.max(34, font.width(tr("mcphone.wallet.coin")) + 10);
        g.fill(cardRect[0] + 14, cardRect[1] + 39, cardRect[0] + 14 + labelW, cardRect[1] + 53, ORANGE);
        g.drawString(font, tr("mcphone.wallet.coin"), cardRect[0] + 18, cardRect[1] + 41, WHITE, false);
        g.drawString(font, balanceText, cardRect[0] + 20 + labelW, cardRect[1] + 36, NAVY, false);
        if (WalletSync.isSyncing()) {
            g.drawString(font, tr("mcphone.wallet.syncing"), cardRect[0] + 14, cardRect[1] + cardH - 18, GREY, false);
        }

        int btnY = cardRect[1] + cardH - 34;
        int tw = Math.min(88, cardW / 2 - 12);
        transferRect = new int[]{cardRect[0] + 16, btnY, tw, 26};
        buyRect = new int[]{cardRect[0] + 24 + tw, btnY, 30, 26};
        sellRect = new int[]{cardRect[0] + 58 + tw, btnY, 30, 26};
        transferHovered = hit(transferRect, mx, my);
        buyHovered = hit(buyRect, mx, my);
        sellHovered = hit(sellRect, mx, my);
        roundRect(g, transferRect[0], transferRect[1], tw, 26, 8, transferHovered ? BUTTON_HOVER : BUTTON);
        roundRect(g, buyRect[0], buyRect[1], 30, 26, 8, buyHovered ? BUTTON_HOVER : BUTTON);
        roundRect(g, sellRect[0], sellRect[1], 30, 26, 8, sellHovered ? BUTTON_HOVER : BUTTON);
        g.drawString(font, tr("mcphone.wallet.send"), transferRect[0] + (tw - font.width(tr("mcphone.wallet.send"))) / 2, btnY + 7, NAVY, false);
        g.drawString(font, tr("mcphone.wallet.diamond") + "+", buyRect[0] + 5, btnY + 7, NAVY, false);
        g.drawString(font, tr("mcphone.wallet.diamond") + "-", sellRect[0] + 5, btnY + 7, NAVY, false);

        String[] tabs = new String[]{tr("mcphone.wallet.all"), tr("mcphone.wallet.income"), tr("mcphone.wallet.expense")};
        int[] xs = new int[]{x + 14, x + 80, x + 146};
        tabRects = xs;
        int ty = cardRect[1] + cardH + 10;
        for (int i = 0; i < 3; ++i) {
            g.drawString(font, tabs[i], xs[i], ty, i == tab ? NAVY : GREY, false);
            if (i == tab) g.fill(xs[i], ty + font.lineHeight + 2, xs[i] + 26, ty + font.lineHeight + 5, NAVY);
        }

        List<Trade> shown = filtered();
        if (shown.isEmpty()) {
            String empty = tr("mcphone.wallet.empty");
            g.drawString(font, empty, x + (w - font.width(empty)) / 2, ty + 36, GREY, false);
            return;
        }
        int rowY = ty + 22;
        int maxRows = Math.max(1, (y + h - 18 - rowY) / 14);
        for (int i = 0; i < Math.min(maxRows, shown.size()); ++i) {
            Trade t = shown.get(i);
            g.drawString(font, t.text(), x + 14, rowY, NAVY, false);
            String val = (t.amount() > 0 ? "+" : "") + t.amount();
            g.drawString(font, val, x + w - 14 - font.width(val), rowY, t.amount() >= 0 ? GREEN : RED, false);
            rowY += 14;
        }
    }

    private void drawSendView(GuiGraphics g, Font font, int x, int y, int w, int h, int mx, int my) {
        int top = y + 14;
        g.drawString(font, tr("mcphone.wallet.target_hint"), x + 12, top, NAVY, false);
        int listY = top + 16;
        List<String> players = onlinePlayers();
        int row = 0;
        for (String name : players) {
            int ry = listY + row * 18;
            if (ry + 18 > y + h - 110) break;
            boolean hot = mx >= x + 12 && mx < x + w - 12 && my >= ry && my < ry + 18;
            if (hot) g.fill(x + 12, ry, x + w - 12, ry + 18, CREAM);
            g.drawString(font, name, x + 16, ry + 3, NAVY, false);
            ++row;
        }
        int fieldY = y + h - 96;
        targetRect = new int[]{x + 12, fieldY, w - 24, 20};
        amountRect = new int[]{x + 12, fieldY + 24, w - 24, 20};
        drawField(g, font, targetRect, tr("mcphone.wallet.target"), target.toString(), activeField == 1);
        drawField(g, font, amountRect, tr("mcphone.wallet.amount"), amount.toString(), activeField == 2);

        int by = fieldY + 50;
        int bw = (w - 36) / 2;
        sendRect = new int[]{x + 12, by, bw, 22};
        cancelRect = new int[]{x + 24 + bw, by, bw, 22};
        sendHovered = hit(sendRect, mx, my);
        cancelHovered = hit(cancelRect, mx, my);
        roundRect(g, sendRect[0], sendRect[1], bw, 22, 6, sendHovered ? BUTTON_HOVER : BUTTON);
        roundRect(g, cancelRect[0], cancelRect[1], bw, 22, 6, cancelHovered ? BUTTON_HOVER : BUTTON);
        g.drawString(font, tr("mcphone.wallet.confirm"), sendRect[0] + (bw - font.width(tr("mcphone.wallet.confirm"))) / 2, by + 5, NAVY, false);
        g.drawString(font, tr("mcphone.wallet.cancel"), cancelRect[0] + (bw - font.width(tr("mcphone.wallet.cancel"))) / 2, by + 5, NAVY, false);
    }

    private static List<String> onlinePlayers() {
        List<String> out = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) return out;
        for (PlayerInfo info : mc.getConnection().getListedOnlinePlayers()) {
            String name = info.getProfile().name();
            if (!name.equals(who())) out.add(name);
        }
        return out;
    }

    private List<Trade> filtered() {
        List<Trade> out = new ArrayList<>();
        for (Trade t : trades) {
            if (tab == 1 && t.amount() <= 0) continue;
            if (tab == 2 && t.amount() >= 0) continue;
            out.add(t);
        }
        return out;
    }

    private static void drawArc(GuiGraphics g, int left, int top, int size) {
        for (int row = 0; row < size; ++row) {
            int inset = (int) Math.round(size - Math.sqrt(Math.max(0.0, (double) size * size - (double) row * row)));
            if (left + inset < left + size) {
                g.fill(left + inset, top + row, left + size, top + row + 1, ORANGE);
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
        g.drawString(font, shown, r[0] + 3, r[1] + 3, active ? WHITE : 0xFFC7CCE8, false);
        if (active) {
            int cx = r[0] + 3 + font.width(shown) + 1;
            g.fill(cx, r[1] + 2, cx + 1, r[1] + 2 + font.lineHeight, WHITE);
        }
    }

    private void deleteLastChar() {
        if (activeField == 1 && target.length() > 0) target.deleteCharAt(target.length() - 1);
        else if (activeField == 2 && amount.length() > 0) amount.deleteCharAt(amount.length() - 1);
    }

    private void confirmPay() {
        String t = target.toString().trim();
        String a = amount.toString().trim();
        if (!t.isEmpty() && !a.isEmpty()) {
            WalletSync.requestPay(t, a);
            try {
                long v = Math.abs(Long.parseLong(a));
                trades.add(0, new Trade(tr("mcphone.wallet.to") + " " + t, -v, System.currentTimeMillis()));
            } catch (NumberFormatException ignored) {}
        }
        activeField = 0;
        view = 0;
    }

    private void exchange(int dir) {
        sendCommand("/esswallet " + (dir > 0 ? "buy" : "sell") + " 1");
        trades.add(0, new Trade(tr(dir > 0 ? "mcphone.wallet.buy_diamond" : "mcphone.wallet.sell_diamond"),
                dir > 0 ? -RATE : RATE, System.currentTimeMillis()));
        WalletSync.scheduleResync(2000L);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != BUTTON_LEFT) return false;
        int mx = (int) mouseX;
        int my = (int) mouseY;

        if (view == 1) {
            if (hit(sendRect, mx, my)) { confirmPay(); return true; }
            if (hit(cancelRect, mx, my)) { view = 0; activeField = 0; return true; }
            if (hit(targetRect, mx, my)) { activeField = 1; return true; }
            if (hit(amountRect, mx, my)) { activeField = 2; return true; }
            List<String> players = onlinePlayers();
            int listY = lastY + 30;
            int row = (my - listY) / 18;
            if (row >= 0 && row < players.size() && mx >= lastX + 12 && mx < lastX + lastW - 12) {
                target.setLength(0);
                target.append(players.get(row));
                activeField = 2;
                return true;
            }
            activeField = 0;
            return false;
        }

        if (hit(buyRect, mx, my)) { exchange(1); return true; }
        if (hit(sellRect, mx, my)) { exchange(-1); return true; }
        if (hit(transferRect, mx, my)) { view = 1; activeField = 1; return true; }
        if (tabRects != null && cardRect != null) {
            int ty = cardRect[1] + cardRect[3] + 8;
            for (int i = 0; i < tabRects.length; ++i) {
                if (mx >= tabRects[i] && mx < tabRects[i] + 40 && my >= ty && my < ty + 22) {
                    tab = i;
                    return true;
                }
            }
        }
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
        if (keyCode == com.mojang.blaze3d.platform.InputConstants.KEY_BACKSPACE || scanCode == 259 || scanCode == 42) {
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
        if (codePoint == 8 || codePoint == 127) { deleteLastChar(); return true; }
        char ch = (char) codePoint;
        if (Character.isWhitespace(ch)) return true;
        if (activeField == 1 && target.length() < MAX_TARGET) target.append(ch);
        else if (activeField == 2 && ((ch >= '0' && ch <= '9') || ch == '.') && amount.length() < MAX_AMOUNT) amount.append(ch);
        return true;
    }
}
