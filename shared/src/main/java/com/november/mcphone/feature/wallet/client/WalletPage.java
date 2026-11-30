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

/** ESS 钱包页：坐标与 happyddz WalletPage 完全一致（200×360 设计坐标）。 */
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
    private int activeField, view, tab, ox, oy;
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
        ox = c.x();
        oy = c.y();
        int mx = c.mouseX();
        int my = c.mouseY();

        g.fill(ox, oy, ox + c.width(), oy + c.height(), 0xFFF8F9FE);
        g.fill(ox, oy, ox + c.width(), oy + 150, NAVY);
        drawArc(g, ox + c.width() - 154, oy, 154);
        g.drawString(font, who() + " " + tr("mcphone.wallet.of"), ox + 12, oy + 12, 0xFFC7CCE8, false);
        g.drawString(font, view == 0 ? tr("mcphone.wallet.title") : tr("mcphone.wallet.send"), ox + 12, oy + 26, WHITE, false);
        for (int i = 0; i < 3; ++i) {
            g.fill(ox + c.width() - 34, oy + 16 + i * 6, ox + c.width() - 14, oy + 18 + i * 6, WHITE);
        }
        if (!WalletSync.serverHasBalance() && !WalletSync.serverHasEssWallet()) {
            g.drawString(font, tr("mcphone.wallet.no_server"), ox + 12, oy + 170, NAVY, false);
            return;
        }
        if (view == 0) drawMain(g, font, mx, my);
        else drawSend(g, font, mx, my);
    }

    private void drawMain(GuiGraphics g, Font font, int mx, int my) {
        roundRect(g, ox + 10, oy + 112, 180, 124, 14, WHITE);
        roundRect(g, ox + 118, oy + 112, 72, 62, 14, CREAM);
        g.drawString(font, tr("mcphone.wallet.account") + " · " + tr("mcphone.wallet.diamond") + " " + diamonds(),
                ox + 24, oy + 124, NAVY, false);
        String count = trades.size() + " 笔";
        g.drawString(font, count, ox + 152 - font.width(count), oy + 124, GREY, false);
        g.fill(ox + 24, oy + 164, ox + 54, oy + 177, ORANGE);
        g.drawString(font, tr("mcphone.wallet.coin"), ox + 28, oy + 167, WHITE, false);
        String bal = WalletSync.balance();
        g.drawString(font, "--".equals(bal) ? "--" : bal, ox + 60, oy + 158, NAVY, false);
        if (WalletSync.isSyncing()) g.drawString(font, tr("mcphone.wallet.syncing"), ox + 24, oy + 146, GREY, false);

        transferRect = new int[]{ox + 26, oy + 196, 88, 28};
        buyRect = new int[]{ox + 120, oy + 196, 30, 28};
        sellRect = new int[]{ox + 154, oy + 196, 30, 28};
        roundRect(g, transferRect[0], transferRect[1], 88, 28, 8, hit(transferRect, mx, my) ? BUTTON_HOVER : BUTTON);
        roundRect(g, buyRect[0], buyRect[1], 30, 28, 8, hit(buyRect, mx, my) ? BUTTON_HOVER : BUTTON);
        roundRect(g, sellRect[0], sellRect[1], 30, 28, 8, hit(sellRect, mx, my) ? BUTTON_HOVER : BUTTON);
        g.drawString(font, tr("mcphone.wallet.send"), ox + 70 - font.width(tr("mcphone.wallet.send")) / 2, oy + 206, NAVY, false);
        g.drawString(font, tr("mcphone.wallet.diamond") + "+", ox + 125, oy + 206, NAVY, false);
        g.drawString(font, tr("mcphone.wallet.diamond") + "-", ox + 159, oy + 206, NAVY, false);

        String[] tabs = new String[]{tr("mcphone.wallet.all"), tr("mcphone.wallet.income"), tr("mcphone.wallet.expense")};
        for (int i = 0; i < 3; ++i) {
            g.drawString(font, tabs[i], ox + tabXs[i], oy + 254, i == tab ? NAVY : GREY, false);
            if (i == tab) g.fill(ox + tabXs[i], oy + 268, ox + tabXs[i] + 26, oy + 271, NAVY);
        }
        List<Trade> list = filtered();
        if (list.isEmpty()) {
            String empty = tr("mcphone.wallet.empty");
            g.drawString(font, empty, ox + 100 - font.width(empty) / 2, oy + 288, GREY, false);
            return;
        }
        int ry = oy + 288;
        for (int i = 0; i < Math.min(5, list.size()); ++i) {
            Trade t = list.get(i);
            g.drawString(font, t.text(), ox + 12, ry, NAVY, false);
            String val = (t.amount() > 0 ? "+" : "") + t.amount();
            g.drawString(font, val, ox + 188 - font.width(val), ry, t.amount() >= 0 ? GREEN : RED, false);
            ry += 13;
        }
    }

    private void drawSend(GuiGraphics g, Font font, int mx, int my) {
        g.drawString(font, tr("mcphone.wallet.target_hint"), ox + 12, oy + 170, NAVY, false);
        List<String> players = onlinePlayers();
        int ry = oy + 186;
        for (int i = 0; i < Math.min(4, players.size()); ++i) {
            boolean hot = mx >= ox + 10 && mx < ox + 190 && my >= ry && my < ry + 16;
            roundRect(g, ox + 10, ry, 180, 16, 4, hot ? CREAM : WHITE);
            g.drawString(font, players.get(i), ox + 16, ry + 2, NAVY, false);
            ry += 18;
        }
        targetRect = new int[]{ox + 10, oy + 262, 180, 20};
        amountRect = new int[]{ox + 10, oy + 286, 180, 20};
        drawField(g, font, targetRect, tr("mcphone.wallet.target"), target.toString(), activeField == 1);
        drawField(g, font, amountRect, tr("mcphone.wallet.amount"), amount.toString(), activeField == 2);
        sendRect = new int[]{ox + 10, oy + 310, 86, 22};
        cancelRect = new int[]{ox + 104, oy + 310, 86, 22};
        roundRect(g, sendRect[0], sendRect[1], 86, 22, 6, hit(sendRect, mx, my) ? BUTTON_HOVER : BUTTON);
        roundRect(g, cancelRect[0], cancelRect[1], 86, 22, 6, hit(cancelRect, mx, my) ? BUTTON_HOVER : BUTTON);
        g.drawString(font, tr("mcphone.wallet.confirm"), ox + 22, oy + 316, NAVY, false);
        g.drawString(font, tr("mcphone.wallet.cancel"), ox + 116, oy + 316, NAVY, false);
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

    private static void drawField(GuiGraphics g, Font font, int[] r, String label, String value, boolean active) {
        roundRect(g, r[0], r[1], r[2], r[3], 5, active ? 0xFFE8F0FF : WHITE);
        g.renderOutline(r[0], r[1], r[0] + r[2], r[1] + r[3], active ? ORANGE : GREY);
        String shown = value.isEmpty() ? label : value;
        g.drawString(font, shown, r[0] + 4, r[1] + 5, NAVY, false);
        if (active) {
            int cx = r[0] + 4 + font.width(shown) + 1;
            g.fill(cx, r[1] + 3, cx + 1, r[1] + 17, ORANGE);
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
        int mx = (int) mouseX;
        int my = (int) mouseY;
        if (view == 1) {
            if (hit(sendRect, mx, my)) { confirmPay(); return true; }
            if (hit(cancelRect, mx, my)) { view = 0; activeField = 0; return true; }
            if (hit(targetRect, mx, my)) { activeField = 1; return true; }
            if (hit(amountRect, mx, my)) { activeField = 2; return true; }
            List<String> players = onlinePlayers();
            int index = (my - oy - 186) / 18;
            if (index >= 0 && index < Math.min(4, players.size()) && mx >= ox + 10 && mx < ox + 190) {
                target.setLength(0);
                target.append(players.get(index));
                activeField = 2;
                return true;
            }
            activeField = 0;
            return false;
        }
        if (hit(transferRect, mx, my)) { view = 1; activeField = 1; return true; }
        if (hit(buyRect, mx, my)) { exchange(1); return true; }
        if (hit(sellRect, mx, my)) { exchange(-1); return true; }
        for (int i = 0; i < 3; ++i) {
            if (mx >= ox + tabXs[i] && mx < ox + tabXs[i] + 40 && my >= oy + 250 && my < oy + 272) {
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
