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

import java.lang.reflect.Method;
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

    private final StringBuilder target = new StringBuilder();
    private final StringBuilder amount = new StringBuilder();
    private int activeField, view, tab;
    private int lastDx = -1, lastDy = -1;
    private String notice = "";
    private long noticeUntil;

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

    private static Object pose(GuiGraphics g) { return g.pose(); }

    private static void poseNoArg(Object p, String... names) {
        for (String name : names) {
            for (Method m : p.getClass().getMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == 0) {
                    try { m.invoke(p); return; } catch (Throwable ignored) {}
                }
            }
        }
    }

    private static void poseTransform(Object p, String name, float a, float b, float c) {
        for (Method m : p.getClass().getMethods()) {
            if (!m.getName().equals(name)) continue;
            Class<?>[] t = m.getParameterTypes();
            try {
                if (t.length == 2 && t[0] == float.class && t[1] == float.class) {
                    m.invoke(p, a, b);
                    return;
                }
                if (t.length == 2 && t[0] == double.class && t[1] == double.class) {
                    m.invoke(p, (double) a, (double) b);
                    return;
                }
                if (t.length == 3 && t[0] == double.class && t[1] == double.class && t[2] == double.class) {
                    m.invoke(p, (double) a, (double) b, (double) c);
                    return;
                }
            } catch (Throwable ignored) {}
        }
    }

    private void text(GuiGraphics g, Font font, String value, int dx, int dy, int color) {
        Object p = pose(g);
        poseNoArg(p, "pushMatrix", "pushPose");
        poseTransform(p, "translate", X(dx), Y(dy), 0.0f);
        poseTransform(p, "scale", scale, scale, 1.0f);
        try {
            g.drawString(font, value, 0, 0, color, false);
        } finally {
            poseNoArg(p, "popMatrix", "popPose");
        }
    }

    private void bigText(GuiGraphics g, Font font, String value, int dx, int dy, int color, float extra) {
        Object p = pose(g);
        poseNoArg(p, "pushMatrix", "pushPose");
        poseTransform(p, "translate", X(dx), Y(dy), 0.0f);
        poseTransform(p, "scale", scale * extra, scale * extra, 1.0f);
        try {
            g.drawString(font, value, 0, 0, color, false);
        } finally {
            poseNoArg(p, "popMatrix", "popPose");
        }
    }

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
        g.fill(c.x(), c.y(), c.x() + c.width(), Y(150), NAVY);
        drawArc(g, c.x() + c.width() - S(154), c.y(), S(154));

        if (view == 0) text(g, font, who() + " " + tr("mcphone.wallet.of"), 12, 12, 0xFFC7CCE8);
        bigText(g, font, view == 0 ? tr("mcphone.wallet.title") : tr("mcphone.wallet.send"), 12, 26, WHITE, 2.0f);
        for (int i = 0; i < 3; ++i) {
            g.fill(c.x() + c.width() - S(34), Y(16 + i * 6), c.x() + c.width() - S(14), Y(18 + i * 6), WHITE);
        }
        if (!WalletSync.serverHasBalance() && !WalletSync.serverHasEssWallet()) {
            text(g, font, tr("mcphone.wallet.no_server"), 12, 170, NAVY);
            return;
        }
        if (view == 0) drawMain(g, font);
        else drawSend(g, font);
        if (System.currentTimeMillis() < noticeUntil) {
            text(g, font, notice, 100 - font.width(notice) / 2, 330, ORANGE);
        }
    }

    private void drawMain(GuiGraphics g, Font font) {
        roundRect(g, X(10), Y(112), S(180), S(124), S(14), WHITE);
        roundRect(g, X(118), Y(112), S(72), S(62), S(14), CREAM);
        text(g, font, tr("mcphone.wallet.account") + " · " + tr("mcphone.wallet.diamond") + " " + diamonds(), 24, 124, NAVY);
        String records = WalletLedger.all().size() + " 笔";
        text(g, font, records, 182 - font.width(records), 124, GREY);

        g.fill(X(24), Y(164), X(54), Y(177), ORANGE);
        text(g, font, tr("mcphone.wallet.coin"), 28, 167, WHITE);
        String bal = WalletSync.balance();
        bigText(g, font, "--".equals(bal) ? "--" : bal, 60, 158, NAVY, Math.max(1.0f, Math.min(2.0f, 126.0f / Math.max(1, font.width("--".equals(bal) ? "--" : bal)))));

        transferRect = new int[]{26, 196, 88, 28};
        buyRect = new int[]{120, 196, 30, 28};
        sellRect = new int[]{154, 196, 30, 28};
        roundRect(g, X(26), Y(196), S(88), S(28), S(8), hit(transferRect, lastDx, lastDy) ? BUTTON_HOVER : BUTTON);
        roundRect(g, X(120), Y(196), S(30), S(28), S(8), hit(buyRect, lastDx, lastDy) ? BUTTON_HOVER : BUTTON);
        roundRect(g, X(154), Y(196), S(30), S(28), S(8), hit(sellRect, lastDx, lastDy) ? BUTTON_HOVER : BUTTON);
        text(g, font, tr("mcphone.wallet.send"), 70 - font.width(tr("mcphone.wallet.send")) / 2, 206, NAVY);
        text(g, font, tr("mcphone.wallet.diamond") + "+", 125, 206, NAVY);
        text(g, font, tr("mcphone.wallet.diamond") + "-", 159, 206, NAVY);

        String[] tabs = new String[]{tr("mcphone.wallet.all"), tr("mcphone.wallet.income"), tr("mcphone.wallet.expense")};
        for (int i = 0; i < 3; ++i) {
            text(g, font, tabs[i], tabXs[i], 254, i == tab ? NAVY : GREY);
            if (i == tab) g.fill(X(tabXs[i]), Y(268), X(tabXs[i] + 26), Y(271), NAVY);
        }
        String totals = "收 " + WalletLedger.income() + "    支 " + WalletLedger.expense();
        text(g, font, totals, 12, 274, GREY);
        List<WalletLedger.Entry> list = filtered();
        if (list.isEmpty()) {
            String empty = tr("mcphone.wallet.empty");
            text(g, font, empty, 100 - font.width(empty) / 2, 288, GREY);
            return;
        }
        int ry = 288;
        for (int i = 0; i < Math.min(5, list.size()); ++i) {
            WalletLedger.Entry t = list.get(i);
            String val = (t.amount > 0 ? "+" : "") + t.amount;
            String label = ago(t.at) + "  " + t.text;
            int room = 188 - font.width(val) - 10;
            text(g, font, clip(font, label, Math.max(30, room)), 12, ry, NAVY);
            text(g, font, val, 188 - font.width(val), ry, t.amount >= 0 ? GREEN : RED);
            ry += 13;
        }
    }

    private void drawSend(GuiGraphics g, Font font) {
        String bal = WalletSync.balance();
        text(g, font, tr("mcphone.wallet.sent_coins"), 12, 12, 0xFFC7CCE8);
        bigText(g, font, tr("mcphone.wallet.send"), 12, 26, WHITE, 2.0f);
        text(g, font, tr("mcphone.wallet.balance_prefix") + ("--".equals(bal) ? "--" : bal), 12, 50, 0xFFC7CCE8);
        text(g, font, tr("mcphone.wallet.select_recipient"), 12, 66, NAVY);

        List<String> players = onlinePlayers();
        if (players.isEmpty()) {
            text(g, font, tr("mcphone.wallet.no_players"), 12, 84, GREY);
            text(g, font, tr("mcphone.wallet.multiplayer_required"), 12, 98, GREY);
        } else {
            int shown = Math.min(5, players.size());
            for (int i = 0; i < shown; ++i) {
                int ry = 78 + i * 20;
                String name = players.get(i);
                boolean sel = name.equals(target.toString());
                roundRect(g, X(10), Y(ry), S(180), S(18), S(5), sel ? 0xFFE8F0FF : WHITE);
                text(g, font, name, 18, ry + 5, NAVY);
            }
        }

        text(g, font, tr("mcphone.wallet.amount"), 12, 188, NAVY);
        String amountText = amount.toString().isEmpty() ? "0" : amount.toString();
        if (activeField == 2 && (System.currentTimeMillis() / 500) % 2 == 0) amountText += "|";
        roundRect(g, X(52), Y(200), S(96), S(20), S(5), activeField == 2 ? 0xFFE8F0FF : WHITE);
        text(g, font, amountText, 100 - font.width(amountText) / 2, 205, NAVY);
        roundRect(g, X(14), Y(200), S(34), S(20), S(5), BUTTON);
        roundRect(g, X(152), Y(200), S(34), S(20), S(5), BUTTON);
        text(g, font, "-100", 20, 205, NAVY);
        text(g, font, "+100", 156, 205, NAVY);

        String[] quick = new String[]{tr("mcphone.wallet.quick1"), tr("mcphone.wallet.quick2"), tr("mcphone.wallet.all_coins")};
        for (int i = 0; i < 3; ++i) {
            int qx = 14 + i * 60;
            roundRect(g, X(qx), Y(226), S(54), S(16), S(4), BUTTON);
            text(g, font, quick[i], qx + 27 - font.width(quick[i]) / 2, 230, NAVY);
        }

        boolean ready = !target.toString().isEmpty() && !amount.toString().isEmpty();
        roundRect(g, X(26), Y(250), S(148), S(26), S(8), ready ? BUTTON : GREY);
        text(g, font, tr("mcphone.wallet.confirm_send"), 100 - font.width(tr("mcphone.wallet.confirm_send")) / 2, 259, NAVY);
        roundRect(g, X(26), Y(284), S(148), S(22), S(8), BUTTON);
        text(g, font, tr("mcphone.wallet.back"), 100 - font.width(tr("mcphone.wallet.back")) / 2, 292, NAVY);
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

    private List<WalletLedger.Entry> filtered() {
        List<WalletLedger.Entry> out = new ArrayList<>();
        for (WalletLedger.Entry t : WalletLedger.all()) {
            if (tab == 1 && t.amount <= 0) continue;
            if (tab == 2 && t.amount >= 0) continue;
            out.add(t);
        }
        return out;
    }

    private static String ago(long at) {
        long diff = Math.max(0L, System.currentTimeMillis() - at);
        if (diff < 60000L) return "刚刚";
        if (diff < 3600000L) return (diff / 60000L) + "分钟前";
        if (diff < 86400000L) return (diff / 3600000L) + "小时前";
        return (diff / 86400000L) + "天前";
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
        text(g, font, shown, r[0] + 4, r[1] + 5, NAVY);
        if (active) {
            int cx = X(r[0] + 4) + Math.round(font.width(shown) * scale) + 1;
            g.fill(cx, Y(r[1] + 3), cx + 1, Y(r[1] + 17), ORANGE);
        }
    }

    /** 太长的流水文案截断，避免压到右侧金额 */
    private static String clip(Font font, String value, int maxWidth) {
        if (font.width(value) <= maxWidth) return value;
        String out = value;
        while (out.length() > 1 && font.width(out + "…") > maxWidth) {
            out = out.substring(0, out.length() - 1);
        }
        return out + "…";
    }

    private static long balanceValue() {
        try {
            return (long) Double.parseDouble(WalletSync.balance());
        } catch (NumberFormatException ignored) {
            return Long.MAX_VALUE;
        }
    }

    private void adjustAmount(long delta) {
        long v = 0;
        try { v = Long.parseLong(amount.toString().isEmpty() ? "0" : amount.toString()); } catch (NumberFormatException ignored) {}
        v = Math.max(0L, Math.min(balanceValue(), v + delta));
        amount.setLength(0);
        amount.append(v);
    }

    private void deleteLastChar() {
        if (activeField == 1 && target.length() > 0) target.deleteCharAt(target.length() - 1);
        else if (activeField == 2 && amount.length() > 0) amount.deleteCharAt(amount.length() - 1);
    }

    private void confirmPay() {
        String t = target.toString().trim();
        String a = amount.toString().trim();
        // 没有收款人或没有金额：按钮是灰的，点了也不该离开当前页
        if (t.isEmpty() || a.isEmpty()) return;
        try {
            long value = Math.abs(Long.parseLong(a));
            if (value <= 0L) return;
            if (value > balanceValue()) {
                notice = tr("mcphone.wallet.insufficient");
                noticeUntil = System.currentTimeMillis() + 2500L;
                return;
            }
            WalletSync.requestPay(t, a);
            WalletSync.adjustBalance(-value);
            WalletLedger.add(tr("mcphone.wallet.to") + " " + t, -value);
        } catch (NumberFormatException ignored) {
            return;
        }
        activeField = 0;
        view = 0;
    }

    private void exchange(int dir) {
        if (!WalletSync.serverHasEssWallet()) {
            notice = tr("mcphone.wallet.server_missing");
            noticeUntil = System.currentTimeMillis() + 2500L;
            return;
        }
        if (dir < 0 && diamonds() <= 0) {
            return; // 和 happyddz 一致：身上没钻石，点卖钻石什么都不发生
        }
        if (dir > 0) {
            String bal = WalletSync.balance();
            try {
                if (!"--".equals(bal) && Double.parseDouble(bal) < RATE) return; // 钱不够，静默
            } catch (NumberFormatException ignored) {}
        }
        sendCommand("esswallet " + (dir > 0 ? "buy" : "sell") + " 1"); // sendCommand 不能带前导斜杠
        WalletSync.adjustBalance(dir > 0 ? -RATE : RATE);
        WalletLedger.add(tr(dir > 0 ? "mcphone.wallet.buy_diamond" : "mcphone.wallet.sell_diamond"),
                dir > 0 ? -RATE : RATE);
        WalletSync.scheduleResync(2000L);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != BUTTON_LEFT) return false;
        lastDx = (int) ((mouseX - baseX) / scale);
        lastDy = (int) ((mouseY - baseY) / scale);
        if (view == 1) {
            if (lastDx >= 26 && lastDx < 174 && lastDy >= 250 && lastDy < 276) { confirmPay(); return true; }
            if (lastDx >= 26 && lastDx < 174 && lastDy >= 284 && lastDy < 306) { view = 0; activeField = 0; return true; }
            if (lastDx >= 52 && lastDx < 148 && lastDy >= 200 && lastDy < 220) { activeField = 2; return true; }
            if (lastDx >= 14 && lastDx < 48 && lastDy >= 200 && lastDy < 220) { adjustAmount(-100); return true; }
            if (lastDx >= 152 && lastDx < 186 && lastDy >= 200 && lastDy < 220) { adjustAmount(100); return true; }
            String[] quickKeys = {"1000", "10000", "--".equals(WalletSync.balance()) ? "0" : WalletSync.balance()};
            for (int i = 0; i < 3; ++i) {
                int qx = 14 + i * 60;
                if (lastDx >= qx && lastDx < qx + 54 && lastDy >= 226 && lastDy < 242) {
                    amount.setLength(0);
                    amount.append(quickKeys[i].replace(".0", "").replace(".", ""));
                    return true;
                }
            }
            List<String> players = onlinePlayers();
            int index = (lastDy - 78) / 20;
            if (index >= 0 && index < Math.min(5, players.size()) && lastDx >= 10 && lastDx < 190) {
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
