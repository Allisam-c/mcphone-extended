package com.november.mcphone.feature.wallet.client;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * ESS 钱包的本地流水（客户端侧）。ESS 本身不提供交易历史查询接口，
 * 所以沿用 happyddz 的体验：把通过本 App 发生的收支记到本地，重开 App 仍在。
 */
public final class WalletLedger {

    private static final Gson GSON = new Gson();
    private static final Type TYPE = new TypeToken<List<Entry>>() {}.getType();
    private static final int MAX = 100;

    private static List<Entry> entries;
    private static Path file;

    private WalletLedger() {}

    public static final class Entry {
        public String text;
        public long amount;
        public long at;

        public Entry() {}

        public Entry(String text, long amount, long at) {
            this.text = text;
            this.amount = amount;
            this.at = at;
        }
    }

    private static void ensureLoaded() {
        if (entries != null) return;
        entries = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.gameDirectory != null) {
            file = mc.gameDirectory.toPath().resolve("config").resolve("mcphone")
                    .resolve("ess_wallet_ledger.json");
            try {
                if (Files.exists(file)) {
                    String json = Files.readString(file, StandardCharsets.UTF_8);
                    List<Entry> loaded = GSON.fromJson(json, TYPE);
                    if (loaded != null) entries.addAll(loaded);
                }
            } catch (Throwable ignored) {
                // 流水坏了就当空，不要挡住钱包页面
            }
        }
    }

    public static List<Entry> all() {
        ensureLoaded();
        return entries;
    }

    public static long income() {
        long total = 0;
        for (Entry e : all()) if (e.amount > 0) total += e.amount;
        return total;
    }

    public static long expense() {
        long total = 0;
        for (Entry e : all()) if (e.amount < 0) total -= e.amount;
        return total;
    }

    public static void add(String text, long amount) {
        ensureLoaded();
        entries.add(0, new Entry(text, amount, System.currentTimeMillis()));
        while (entries.size() > MAX) entries.remove(entries.size() - 1);
        save();
    }

    private static void save() {
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(entries), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // 写失败不影响本次使用
        }
    }
}
