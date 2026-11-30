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
 * ESS 钱包页：和 happyddz WalletPage 用同一套 200×360 设计坐标，
 * 按手机实际内容区等比缩放，避免橙色弧铺满整屏。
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
    private static final long RATE = 100L;

    private record Trade(String text, long amount) {}

    private final StringBuilder target = new StringBuilder();
    private final StringBuilder amount = new StringBuilder();
    private final List<Trade> trades = new ArrayList<>();
    private int activeField, view, tab;
    private int lastDx = -1, lastDy = -1;

    private float scale = 1.0f;
    private int baseX, baseY;

    private int transferRect[], buyRect[], sellRect[];
    private int targetRect[], amountRect[], sendRect[], cancelRect[];
    private final int[] tabXs = {14, 80, 146};

    @Override
    public void onOpen() {
        target.setLength(0);
        amount.setLength(0);
        activeField = 0;
        view = 0;
        WalletSync.startSync();
    }

    @Override
    public void tick() { WalletSync.tick(); }

    @Override
    public void onClose() { activeField = 0; }

    private int X(int v) { return baseX + Math.round(v * scale); }
    private int Y(int v) { return baseY + Math.round(v * scale); }
    private int S(int v) { return Math.max(1, Math.round(v * scale)); }

    private static String tr(String key) { return Component.translatable(key).getString(); }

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
        scale = Math.max(0.1f, Math.min((c.width() - 8) / 200.0f, (c.height() - 8) / 360.0f));
        baseX = c.x() + Math.round((c.width() - 200 * scale) / 2.0f);
        baseY = c.y() + Math.round((c.height() - 360 * scale) / 2.0f);

        g.fill(c.x(), c.y(), c.x() + c.width(), c.y() + c.height(), 0xFFF8F9FE);
        g.fill(baseX, baseY, X(200), Y(150), NAVY);
        drawArc(g, X(46), baseY, S(154));

        g.drawString(font, who() + " " + tr("mcphone.wallet.of"), X(12), Y(12), 0xFFC7CCE8, false);
        g.drawString(font, view == 0 ? tr("mcphone.wallet.title") : tr("mcphone.wallet.send"), X(12), Y(26), WHITE, false);
        for (int i = 0; i < 3; ++i) {
            g.fill(X(166), Y(16 + i * 6), X(186), Y(18 + i * 6), WHITE);
        }
        if (!WalletSync.serverHasBalance() && !WalletSync.serverHasEssWallet()) {
            g.drawString(font, tr("mcphone.wallet.no_server"), X(12), Y(170), NAVY, false);
            return;
        }
        if (view == 0) drawMain(g, font);
        else drawSend(g, font);
    }

    private void drawMain(GuiGraphics g, Font font) {
        roundRect(g, X(10), Y(112), S(180), S(124), S(14), WHITE);
        roundRect(g, X(118), Y(112), S(72), S(62), S(14), CREAM);
        g.drawString(font, tr("mcphone.wallet.account") + " · " + tr("mcphone.wallet.diamond") + " " + diamonds(),
                X(24), Y(124), NAVY, false);
        String count = trades.size() + " 笔";
        g.drawString(font, count, X(152) - Math.round(font.width(count) * scale), Y(124), GREY, false);

        g.fill(X(24), Y(164), X(54), Y(177), ORANGE);
        g.drawString(font, tr("mcphone.wallet.coin"), X(28), Y(167), WHITE, false);
        String bal = WalletSync.balance();
        g.drawString(font, "--".equals(bal) ? "--" : bal, X(60), Y(158), NAVY, false);
        if (WalletSync.isSyncing()) g.drawString(font, tr("mcphone.wallet.syncing"), X(24), Y(146), GREY, false);

        transferRect = new int[]{26, 196, 88, 28};
        buyRect = new int[]{120, 196, 30, 28};
        sellRect = new int[]{154, 196, 30, 28};
        roundRect(g, X(26), Y(196), S(88), S(28), S(8), hit(transferRect, lastDx, lastDy) ? BUTTON_HOVER : BUTTON);
        roundRect(g, X(120), Y(196), S(30), S(28), S(8), hit(buyRect, lastDx, lastDy) ? BUTTON_HOVER : BUTTON);
        roundRect(g, X(154), Y(196), S(30), S(28), S(8), hit(sellRect, lastDx, lastDy) ? BUTTON_HOVER : BUTTON);
        g.drawString(font, tr("mcphone.wallet.send"), X(70) - Math.round(font.width(tr("mcphone.wallet.send")) * scale / 2), Y(206), NAVY, false);
        g.drawString(font, tr("mcphone.wallet.diamond") + "+", X(125), Y(206), NAVY, false);
        g.drawString(font, tr("mcphone.wallet.diamond") + "-", X(159), Y(206), NAVY, false);

        String[] tabs = new String[]{tr("mcphone.wallet.all"), tr("mcphone.wallet.income"), tr("mcphone.wallet.expense")};
        for (int i = 0; i < 3; ++i) {
            g.drawString(font, tabs[i], X(tabXs[i]), Y(254), i == tab ? NAVY : GREY, false);
            if (i == tab) g.fill(X(tabXs[i]), Y(268), X(tabXs[i] + 26), Y(271), NAVY);
        }
        List<Trade> list = filtered();
        if (list.isEmpty()) {
            String empty = tr("mcphone.wallet.empty");
            g.drawString(font, empty, X(100) - Math.round(font.width(empty) * scale / 2), Y(288), GREY, false);
            return;
        }
        int ry = 288;
        for (int i = 0; i < Math.min(5, list.size()); ++i) {
            Trade t = list.get(i);
            g.drawString(font, t.text(), X(12), Y(ry), NAVY, false);
            String val = (t.amount() > 0 ? "+" : "") + t.amount();
            g.drawString(font, val, X(188) - Math.round(font.width(val) * scale), Y(ry), t.amount() >= 0 ? GREEN : RED, false);
            ry += 13;
        }
    }

    private void drawSend(GuiGraphics g, Font font) {
        g.drawString(font, tr("mcphone.wallet.target_hint"), X(12), Y(170), NAVY, false);
        List<String> players = onlinePlayers();
        int ry = 186;
        for (int i = 0; i < Math.min(4, players.size()); ++i) {
            boolean hot = lastDx >= 10 && lastDx < 190 && lastDy >= ry && lastDy < ry + 16;
            roundRect(g, X(10), Y(ry), S(180), S(16), S(4), hot ? CREAM : WHITE);
            g.drawString(font, players.get(i), X(16), Y(ry + 2), NAVY, false);
            ry += 18;
        }
        targetRect = new int[]{10, 262, 180, 20};
        amountRect = new int[]{10, 286, 180, 20};
        sendRect = new int[]{10, 310, 86, 22};
        cancelRect = new int[]{104, 310, 86, 22};
        drawField(g, font, targetRect, tr("mcphone.wallet.target"), target.toString(), activeField == 1);
        drawField(g, font, amountRect, tr("mcphone.wallet.amount"), amount.toString(), activeField == 2);
        roundRect(g, X(10), Y(310), S(86), S(22), S(6), hit(sendRect, lastDx, lastDy) ? BUTTON_HOVER : BUTTON);
        roundRect(g, X(104), Y(310), S(86), S(22), S(6), hit(cancelRect, lastDx, lastDy) ? BUTTON_HOVER : BUTTON);
        g.drawString(font, tr("mcphone.wallet.confirm"), X(22), Y(316), NAVY, false);
        g.drawString(font, tr("mcphone.wallet.cancel"), X(116), Y(316), NAVY, false);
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
            if (left + inset < left + size) g.fill(left + inset, top + row, left + size, top + row + 1, ORANGE);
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

    private void drawField(GuiGraphics g, Font font, int[] r, String label, String value, boolean active) {
        roundRect(g, X(r[0]), Y(r[1]), S(r[2]), S(r[3]), S(5), active ? 0xFFE8F0FF : WHITE);
        g.renderOutline(X(r[0]), Y(r[1]), X(r[0] + r[2]), Y(r[1] + r[3]), active ? ORANGE : GREY);
        String shown = value.isEmpty() ? label : value;
        g.drawString(font, shown, X(r[0] + 4), Y(r[1] + 5), NAVY, false);
        if (active) {
            int cx = X(r[0] + 4) + Math.round(font.width(shown) * scale) + 1;
            g.fill(cx, Y(r[1] + 3), cx + 1, Y(r[1] + 17), ORANGE);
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
                trades.add(0, new Trade(tr("mcphone.wallet.to") + " " + t, -Math.abs(Long.parseLong(a))));
            } catch (NumberFormatException ignored) {}
        }
        activeField = 0;
        view = 0;
    }

    private void exchange(int dir) {
        sendCommand("/esswallet " + (dir > 0 ? "buy" : "sell") + " 1");
        trades.add(0, new Trade(tr(dir > 0 ? "mcphone.wallet.buy_diamond" : "mcphone.wallet.sell_diamond"),
                dir > 0 ? -RATE : RATE));
        WalletSync.scheduleResync(2000L);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != BUTTON_LEFT) return false;
        lastDx = (int) ((mouseX - baseX) / scale);
        lastDy = (int) ((mouseY - baseY) / scale);
        if (view == 1) {
            if (hit(sendRect, lastDx, lastDy)) { confirmPay(); return true; }
            if (hit(cancelRect, lastDx, lastDy)) { view = 0; activeField = 0; return true; }
            if (hit(targetRect, lastDx, lastDy)) { activeField = 1; return true; }
            if (hit(amountRect, lastDx, lastDy)) { activeField = 2; return true; }
            List<String> players = onlinePlayers();
            int index = (lastDy - 186) / 18;
            if (index >= 0 && index < Math.min(4, players.size()) && lastDx >= 10 && lastDx < 190) {
                target.setLength(0);
                target.append(players.get(index));
                activeField = 2;
                return true;
            }
            activeField = 0;
            return false;
        }
        if (hit(transferRect, lastDx, lastDy)) { view = 1; activeField = 1; return true; }
        if (hit(buyRect, lastDx, lastDy)) { exchange(1); return true; }
        if (hit(sellRect, lastDx, lastDy)) { exchange(-1); return true; }
        for (int i = 0; i < 3; ++i) {
            if (lastDx >= tabXs[i] && lastDx < tabXs[i] + 40 && lastDy >= 250 && lastDy < 272) {
                tab = i;
                return true;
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
        if (activeField == 1 && target.length() < 32) target.append(ch);
        else if (activeField == 2 && ((ch >= '0' && ch <= '9') || ch == '.') && amount.length() < 16) amount.append(ch);
        return true;
    }
}
