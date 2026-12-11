package com.november.mcphone.feature.wallet.client;

import com.november.mcphone.api.client.ui.IPhonePage;
import com.november.mcphone.api.client.app.RequiredMod;
import com.november.mcphone.core.client.PhoneApp;

import java.util.List;

/**
 * ESS 钱包 App：和 happyddz 自带的钱包是两个独立图标。
 * 这里的余额和转账全部走服务器的 NeoEssentials（/balance、/pay），初始金额与斗地主金币不同。
 */
public final class WalletApp extends PhoneApp {

    public WalletApp() {
        super("ess_wallet");
    }

    @Override
    public List<RequiredMod> companionMods() {
        return List.of(new RequiredMod("neoessentials", "NeoEssentials"));
    }

    @Override
    public boolean isAvailable() {
        return true; // 命令树检测放在页面里，未连服时图标仍在
    }

    @Override
    public void onPress() {
        // openPage() 已覆盖，正常不会走这里
    }

    @Override
    public IPhonePage openPage() {
        return new WalletPage();
    }
}
