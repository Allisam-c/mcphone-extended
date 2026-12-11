package com.november.mcphone.feature.wallet.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ESS 钱包同步器：和 HomesSync 一样走聊天命令，不依赖任何服务器 API jar。
 *
 * NeoEssentials 的 /balance 回包格式是 "余额：{amount}{symbol}"（中文）或
 * "Balance: {amount}{symbol}"（英文），这里只抓数字，显示时由本页面补符号。
 */
public final class WalletSync {
    private static final Pattern BALANCE = Pattern.compile("(?:余额|Balance)\\s*[:：]\\s*([0-9]+(?:\\.[0-9]+)?)");
    private static final Pattern ADMIN_ADJUST = Pattern.compile("\\[\\u8d26\\u76ee\\]\\s*([+-])\\s*([0-9]+)");
    private static final Pattern GAME_RESULT = Pattern.compile("\\[\\u68cb\\u5c40\\]\\s*(\\u6597\\u5730\\u4e3b|\\u4e94\\u5b50\\u68cb|\\u56f4\\u68cb)\\s*(\\u8d62|\\u8f93)\\s*([0-9]+)");
    private static final Pattern RECEIVED = Pattern.compile("(?:Received|收到)\\s+([0-9]+(?:\\.[0-9]+)?)\\S*\\s+(?:from|来自)\\s+(\\S+)");
    private static final long CAPTURE_WINDOW_MS = 3000L;

    private static String balance = "--";
    private static boolean syncing;
    private static long captureUntilMs;
    private static final List<long[]> timers = new ArrayList<>();
    private static final List<Runnable> actions = new ArrayList<>();

    private WalletSync() {}

    public static String balance() { return balance; }
    public static boolean isSyncing() { return syncing; }

    /** 服务器命令树里有没有 balance（NeoEssentials 注册的就是它） */
    public static boolean serverHasBalance() {
        ClientPacketListener conn = Minecraft.getInstance().getConnection();
        if (conn == null || conn.getCommands() == null) return true; // 未连接：乐观
        return conn.getCommands().getRoot().getChild("balance") != null;
    }

    /** 服务器有没有我们的 /esswallet 兑换命令 */
    public static boolean serverHasEssWallet() {
        ClientPacketListener conn = Minecraft.getInstance().getConnection();
        if (conn == null || conn.getCommands() == null) return true;
        return conn.getCommands().getRoot().getChild("esswallet") != null;
    }

    /** 本地立即调整余额，马上反映到 UI，再短暂延迟后重新同步 */
    public static void adjustBalance(long delta) {
        try {
            BigDecimal current = new BigDecimal(balance);
            balance = current.add(BigDecimal.valueOf(delta)).stripTrailingZeros().toPlainString();
        } catch (NumberFormatException ignored) {
            return;
        }
        schedule(600L, WalletSync::startSync);
    }

    /** 兑换后延迟重取余额 */
    public static void scheduleResync(long delayMs) {
        schedule(delayMs, WalletSync::startSync);
    }

    /** 打开页面 / 手动刷新：开一个短暂捕获窗口，发 /balance */
    public static void startSync() {
        syncing = true;
        captureUntilMs = System.currentTimeMillis() + CAPTURE_WINDOW_MS;
        send("balance");
    }

    /** /pay <玩家> <金额>，2 秒后重新取余额 */
    public static void requestPay(String target, String amount) {
        send("pay " + target + " " + amount);
        schedule(2000L, WalletSync::startSync);
    }

    /** 平台侧聊天事件转发进来；返回 true 表示这条是余额回包，别刷进聊天栏 */
    private static String tr(String key) {
        return Component.translatable(key).getString();
    }

    public static boolean onChat(String text) {
        if (text == null) return false;
        boolean hide = false;
        for (String line : text.split("\n")) {
            String t = line.replace("[NE]", "").trim();
            Matcher a = ADMIN_ADJUST.matcher(t);
            if (a.find()) {
                long amount;
                try {
                    amount = Long.parseLong(a.group(2));
                } catch (NumberFormatException e) {
                    continue;
                }
                if (amount > 0) {
                    long delta = "+".equals(a.group(1)) ? amount : -amount;
                    String note = t.replaceFirst("^\\[\\u8d26\\u76ee\\]\\s*[+-]?[0-9]+\\s*\\u91d1\\u5e01\\s*\\u00b7\\s*", "");
                    WalletLedger.add(note.isEmpty() ? tr("mcphone.wallet.admin_adjust") : note, delta);
                    adjustBalance(delta);
                }
                continue;
            }
            Matcher g = GAME_RESULT.matcher(t);
            if (g.find()) {
                long amount;
                try {
                    amount = Long.parseLong(g.group(3));
                } catch (NumberFormatException e) {
                    continue;
                }
                if (amount > 0) {
                    boolean win = "\u8d62".equals(g.group(2));
                    long delta = win ? amount : -amount;
                    WalletLedger.add(Component.translatable("mcphone.wallet.game_entry",
                            g.group(1),
                            Component.translatable(win ? "mcphone.wallet.game_win" : "mcphone.wallet.game_lose").getString(),
                            amount).getString(), delta);
                    adjustBalance(delta);
                }
                continue;
            }
            Matcher r = RECEIVED.matcher(t);
            if (r.find()) {
                long amount;
                try {
                    amount = Math.round(Double.parseDouble(r.group(1)));
                } catch (NumberFormatException e) {
                    continue;
                }
                if (amount > 0) {
                    WalletLedger.add(Component.translatable("mcphone.wallet.received_from", r.group(2)).getString(), amount);
                    adjustBalance(amount);
                }
                continue;
            }
            if (syncing) {
                Matcher m = BALANCE.matcher(t);
                if (m.find()) {
                    balance = m.group(1);
                    hide = true;
                }
            }
        }
        return hide;
    }

    /** 页面每 tick 调一次：关闭过期窗口，执行延迟任务 */
    public static void tick() {
        if (syncing && System.currentTimeMillis() > captureUntilMs) syncing = false;
        for (int i = timers.size() - 1; i >= 0; --i) {
            if (System.currentTimeMillis() >= timers.get(i)[0]) {
                Runnable action = actions.remove(i);
                timers.remove(i);
                action.run();
            }
        }
    }

    private static void schedule(long delayMs, Runnable action) {
        timers.add(new long[]{System.currentTimeMillis() + delayMs});
        actions.add(action);
    }

    private static void send(String cmd) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.connection.sendCommand(cmd);
    }
}
