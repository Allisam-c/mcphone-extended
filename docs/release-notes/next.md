# MCphone v1.12.1+1.1.0
<!-- date: 2026-11-30 -->

## 简体中文

### 新增

- 家园 App：直接读取服务器真实家园列表（/listhomes 实时同步），点击传送、行内删除、上限显示全部以服务器为准，不再本地记账。
- 家园 App：开局自动获得一部预装家园 App 的手机；新建家园带乐观更新，名字输入即入列表，零等待。
- 家园 App 联动页：支持服务器端 Mod 判定——手机端 Mod 是否"已装"由服务器命令树确认，没装的服务器端联动物不再出现在列表中。
- ESS 钱包 App：新增独立钱包图标，余额与转账走服务器 NeoEssentials（/balance、/pay），与斗地主自带金币钱包并存，两边初始余额不同，一眼可区分。
- ESS 钱包页：实时查询余额、输入玩家名/金额转账、手动刷新；聊天回包解析成页面数据，不刷屏。
- ESS 钱包页外观按斗地主钱包复刻：深蓝头图、橙色四分之一圆、白色圆角卡片与金色按钮。
- 修复 ESS 钱包余额不同步：聊天转发桥接曾被 HomesSync 的早退挡住，现在余额回包先交给钱包解析，聊天栏已显示的 Balance 能正确落到页面。
- ESS 钱包按斗地主钱包完整复刻：转账页（在线玩家列表 + 输入）、钻+/钻- 兑换、全部/收入/支出标签与本地流水记录都齐了。
- 新增服务端 /esswallet buy|sell <数量>：按 100 金币 = 1 钻石与 NeoEssentials 经济兑换，反射调用 ESS API，没装 ESS 只会提示、不会崩。
- 交付包命名改为 `MCphoneExtend-<加载器>-<MC版本>-<fork版本>.jar`，不再把上游版本拼进文件名；上游基线写在 README。
- 手机钱包 App 主菜单名称由「ESS 钱包」改为「钱包」；斗地主自带的旧钱包 App 已从 SPI 隐藏，只保留手机这一套。
- 钱包流水补上三款游戏的输赢：斗地主/五子棋/围棋结算后服务端会播报一条收支，手机钱包自动记入「收入/支出」并即时更新余额。
- 管理员用 /wallet set/add 调整金币时，会给玩家播报一条趣味说明（"你做了好心事，老天奖励了你 X 元"这类），手机钱包同样记入流水。

### 改进

- 家园输入框：闪烁竖线光标，空态也始终可见；退格支持键值/双扫描码/字符事件三条路径；输入框旁提供"设置/取消"。
- 家园操作不再弹出"已执行命令"提示，结果以服务器聊天栏为准；同步用的 /listhomes 回包在聊天栏自动隐藏，不刷屏。
- 家园图标重绘为天蓝色圆角底色的小房子，与其他 App 图标同规格（20×20 满格）；本次真正把四角改成透明圆角，和其他像素图标的圆角样式一致。

### 修复

- 修复家园图标显示为粉黑棋盘格的问题：手写 PNG 生成器缺少 12 字节导致数据不完整，现已重建并通过解码回读校验。
- 修复新建家园后列表延迟不刷新：同步调度器改挂平台客户端 tick 链，不再依赖页面 tick 送达。

## English

### Added

- Home App: reads the server's real home list (/listhomes sync). Teleport, delete, and the capacity display all follow the server — no more local bookkeeping.
- Home App: a pre-installed phone with the Home App is given at world start; creating a home updates the list optimistically (instant, zero wait).
- Home App integrations: server-side mod detection — a server-side companion mod shows as installed only when the server's command tree confirms it.
- ESS Wallet App: a second, independent wallet icon backed by server NeoEssentials (/balance and /pay). It coexists with the Doudizhu wallet, and the two start with different balances so they are easy to tell apart.
- ESS Wallet page: live balance, recipient/amount input for transfers, and manual refresh. Chat replies are parsed into page data instead of spamming chat.
- ESS Wallet page visuals now follow the Doudizhu wallet: navy header, orange quarter-circle, white rounded card and gold buttons.
- Fixed ESS wallet balance not syncing: the chat bridge sat behind HomesSync's early return; balance replies are now parsed before that check.
- ESS Wallet is now a full clone of the Doudizhu wallet: transfer view with online player list, diamond +/- exchange, All/Income/Expense tabs and a local ledger.
- Added server-side /esswallet buy|sell <amount>: converts between NeoEssentials coins and diamonds at 100 coins = 1 diamond. ESS API is called reflectively so a missing ESS only produces a message, never a crash.
- Delivery jars are now named `MCphoneExtend-<loader>-<MC-version>-<fork-version>.jar`; the upstream version is documented in the README instead of the file name.
- The phone wallet app is now labeled "Wallet" in the launcher; the old Doudizhu wallet app is hidden from SPI so only the phone wallet remains.
- Wallet ledger now includes the three games: after a Dou Dizhu / Gomoku / Go match settles, the server announces the win/loss and the phone wallet records it as income or expense.
- Admin coin adjustments via /wallet set/add now announce a playful line to the player (e.g. "you did a good deed and were rewarded"), and the phone wallet records the change.

### Improved

- Home input box: blinking caret, visible even when empty; backspace works through key code, scan codes, and character events; explicit Set/Cancel buttons.
- No more "command sent" toasts; results come from the server chat. The /listhomes reply is hidden from chat automatically so it does not spam.
- Rebuilt the Home icon with a sky-blue rounded background, matching the other app icons (20×20 full tile). The four corners are now genuinely transparent and rounded like the other pixel icons.

### Fixed

- Fixed the Home icon rendering as a pink/black checkerboard: the hand-rolled PNG generator omitted 12 bytes, so the texture data was incomplete. The asset was rebuilt and verified by decoding it back.
- Fixed the home list not refreshing after creation: the sync scheduler now rides the platform client tick chain instead of the page tick.
