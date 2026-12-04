package com.november.mcphone.feature.wallet.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * ESS 钱包的钻石兑换命令：/esswallet buy|sell <数量>
 *
 * 不编译依赖 NeoEssentials：走反射调用它的 EconomyAPI，服务器没装 ESS 时只给提示，不会 NoClassDefFoundError。
 * 汇率沿用 happyddz 的 100 金币 = 1 钻石。
 */
public final class EssWalletCommand {

    private static final long RATE = 100L;
    private static final int MAX = 2304;

    private EssWalletCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("esswallet")
                .then(Commands.literal("buy")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, MAX))
                                .executes(ctx -> exchange(ctx.getSource(), ctx.getArgument("amount", Integer.class), true))))
                .then(Commands.literal("sell")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, MAX))
                                .executes(ctx -> exchange(ctx.getSource(), ctx.getArgument("amount", Integer.class), false)))));
    }

    private static int exchange(CommandSourceStack src, int amount, boolean buy) {
        ServerPlayer player;
        try {
            player = src.getPlayerOrException();
        } catch (CommandSyntaxException e) {
            src.sendFailure(Component.literal("[ESS钱包] 只能由玩家执行"));
            return 0;
        }
        UUID uuid = player.getUUID();
        BigDecimal cost = BigDecimal.valueOf(amount * RATE);

        if (buy) {
            if (!hasRoomForDiamonds(player, amount)) {
                src.sendFailure(Component.literal("[ESS钱包] 背包放不下 " + amount + " 颗钻石"));
                return 0;
            }
            BigDecimal current = essBalance(uuid);
            if (current == null) {
                src.sendFailure(Component.literal("[ESS钱包] 服务器未安装 NeoEssentials"));
                return 0;
            }
            if (current.compareTo(cost) < 0) {
                return 0; // 和 happyddz 一致：钱不够静默无事发生
            }
            if (!essCall("withdraw", uuid, cost)) {
                return 0;
            }
            player.getInventory().add(new ItemStack(Items.DIAMOND, amount));
            src.sendSuccess(() -> Component.literal("[ESS钱包] 已用 " + cost.toPlainString() + " 金币兑换 " + amount + " 钻石"), false);
            return 1;
        }

        if (countDiamonds(player) < amount) {
            return 0; // 与原版一致：钻石不够就静默无事发生
        }
        takeDiamonds(player, amount);
        if (!essCall("deposit", uuid, cost)) {
            player.getInventory().add(new ItemStack(Items.DIAMOND, amount));
            src.sendFailure(Component.literal("[ESS钱包] 服务器经济不可用，钻石已退回"));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("[ESS钱包] 已卖出 " + amount + " 钻石，获得 " + cost.toPlainString() + " 金币"), false);
        return 1;
    }

    private static BigDecimal essBalance(UUID uuid) {
        try {
            Class<?> api = Class.forName("com.zerog.neoessentials.api.EconomyAPI");
            Method m = api.getMethod("getBalance", UUID.class);
            Object result = m.invoke(null, uuid);
            return result instanceof BigDecimal b ? b : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean essCall(String method, UUID uuid, BigDecimal value) {
        try {
            Class<?> api = Class.forName("com.zerog.neoessentials.api.EconomyAPI");
            Method m = api.getMethod(method, UUID.class, BigDecimal.class);
            Object result = m.invoke(null, uuid, value);
            return result instanceof Boolean b && b;
        } catch (Throwable t) {
            return false;
        }
    }

    private static int countDiamonds(ServerPlayer player) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(Items.DIAMOND)) total += stack.getCount();
        }
        return total;
    }

    private static void takeDiamonds(ServerPlayer player, int amount) {
        int left = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; ++i) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty() || !stack.is(Items.DIAMOND)) continue;
            int take = Math.min(left, stack.getCount());
            stack.shrink(take);
            left -= take;
        }
    }

    private static boolean hasRoomForDiamonds(ServerPlayer player, int amount) {
        int room = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) room += 64;
            else if (stack.is(Items.DIAMOND)) room += Math.max(0, 64 - stack.getCount());
        }
        return room >= amount;
    }
}
