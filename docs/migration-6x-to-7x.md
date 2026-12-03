# Migrating language overrides from 6.x to 7.x

Copy changed entries from the former `lang/` catalogue into
`plugins/UltiTools/pluginConfig/UltiTools-Economy/messages/<locale>.yml` and change positional format
specifiers to the named MiniMessage placeholders in the bundled 7.x catalogue.

| New key or removal | Previous Chinese | Previous English |
| --- | --- | --- |
| `economy.money.header` | 经济系统 | Economy System |
| `economy.error.insufficient_balance` | 余额不足 | Insufficient balance |
| `economy.error.insufficient_bank_balance` | 银行存款不足 | Insufficient bank balance |
| `economy.error.amount_not_positive` | 金额必须大于零 | Amount must be greater than zero |
| `economy.deposit.below_minimum` | 最低存款金额: %s | Minimum deposit: %s |
| `economy.deposit.bank_full` | 银行余额已达上限 | Bank balance has reached the limit |
| `economy.error.player_not_found` | 玩家不存在 | Player not found |
| `economy.error.invalid_amount` | 无效的金额 | Invalid amount |
| `economy.error.bank_disabled` | 银行功能未启用 | Bank feature is not enabled |
| `economy.error.currency_not_found` | 货币不存在 | Currency not found |
| `economy.interest.received_currency` | %s 银行利息到账: %s | %s bank interest received: %s |
| `economy.note.created` | 纸币已创建: %s | Money note created: %s |
| `economy.note.redeemed` | 纸币已兑换: %s | Money note redeemed: %s |
| `economy.note.not_holding` | 手中没有纸币 | You are not holding a money note |
| `economy.note.currency_removed` | 这张纸币的货币 %s 已不在本服务器的货币列表中，无法兑换，纸币已保留。 | This money note is in %s, a currency this server no longer has. It was not redeemed, and you keep it. |
| `economy.error.busy` | 该余额正在被另一台服务器修改，请稍后再试。 | The balance is being changed on another server right now; please try again. |
| `economy.help.note_create` | 创建纸币 | Create money note |
| `economy.help.note_create_currency` | 创建指定货币纸币 | Create money note (specific currency) |
| `economy.help.note_redeem` | 兑换手中纸币 | Redeem held money note |
| `economy.treasury.withdrawn` | 已从国库提取 %s | Withdrew %s from treasury |
| `economy.treasury.insufficient` | 国库余额不足 | Insufficient treasury balance |
| `economy.vault.insufficient_funds` | 余额不足 | Insufficient funds |
| `economy.vault.negative_withdraw` | 不能扣除负数金额 | Cannot withdraw negative amount |
| `economy.vault.negative_deposit` | 不能存入负数金额 | Cannot deposit negative amount |
| `economy.vault.deposit_failed` | 存入失败 | Deposit failed |
| `economy.vault.no_shared_banks` | UltiEconomy 不支持 Vault 共享银行 | UltiEconomy does not support Vault shared banks |
| `economy.error.operation_failed` | 操作失败 | Operation failed |
| `economy.money.cash` | 你的余额: %s | Your balance: %s |
| `economy.money.bank` | 你的银行存款: %s | Your bank balance: %s |
| `economy.money.total` | 总资产: %s | Total wealth: %s |
| `economy.pay.sent` | 成功转账 %s 给 %s | Successfully transferred %s to %s |
| `economy.pay.received` | %s 向你转账了 %s | %s transferred %s to you |
| `economy.pay.self` | 不能向自己转账 | You cannot pay yourself |
| `economy.deposit.success` | 成功存入 %s 到银行 | Successfully deposited %s to bank |
| `economy.withdraw.success` | 成功从银行取出 %s | Successfully withdrew %s from bank |
| `economy.admin.gave` | 已给予 %s %s | Gave %s %s |
| `economy.admin.took` | 已扣除 %1$s %2$s | Took %2$s from %1$s |
| `economy.admin.set` | 已设置 %s 的余额为 %s | Set %s's balance to %s |
| `economy.admin.check_cash` | %s 的余额: %s | %s's balance: %s |
| `economy.admin.check_bank` | %s 的银行存款: %s | %s's bank balance: %s |
| `economy.interest.received` | 银行利息到账: %s | Bank interest received: %s |
| `economy.help.bank` | 查看银行存款 | View bank balance |
| `economy.help.bank_currency` | 查看指定货币银行存款 | View bank balance (specific currency) |
| `economy.help.deposit` | 存款到银行 | Deposit to bank |
| `economy.help.deposit_currency` | 指定货币存款 | Deposit (specific currency) |
| `economy.help.withdraw` | 从银行取款 | Withdraw from bank |
| `economy.help.withdraw_currency` | 指定货币取款 | Withdraw (specific currency) |
| `economy.help.money` | 查看余额 | View balance |
| `economy.help.money_currency` | 查看指定货币余额 | View balance (specific currency) |
| `economy.help.pay` | 转账 | Transfer |
| `economy.help.pay_currency` | 指定货币转账 | Transfer (specific currency) |
| `economy.command.pay.description` | 转账给其他玩家 | Transfer money to another player |
| `economy.command.eco.description` | 经济管理命令 | Economy administration command |
| `economy.command.note.description` | 创建/兑换纸币 | Create or redeem money notes |
| `economy.help.header.bank` | UltiEconomy 银行 | UltiEconomy Bank |
| `economy.help.header.deposit` | UltiEconomy 存款 | UltiEconomy Deposit |
| `economy.help.header.withdraw` | UltiEconomy 取款 | UltiEconomy Withdraw |
| `economy.help.header.pay` | UltiEconomy 转账 | UltiEconomy Pay |
| `economy.help.header.notes` | 纸币 | Money Notes |
| `economy.help.header.admin` | UltiEconomy 管理 | UltiEconomy Admin |
| `economy.note.item_name` | [纸币] %s %s | [Money Note] %s %s |
| `economy.note.item_currency` | 货币: %s | Currency: %s |
| `economy.note.item_value` | 面额: %s | Value: %s |
| `economy.note.item_creator` | 创建者: %s | Created by: %s |
| `economy.log.account_update_failed` | 更新账户失败: %s | Failed to update account: %s |
| `economy.log.balance_update_failed` | 更新余额失败: %s | Failed to update balance: %s |
| `economy.log.row_gone` | 数据库中已没有这条记录（读取后被其他写入方删除） | The stored row no longer exists (another writer removed it after it was read) |
| `economy.log.note_currency_removed` | %s 尝试兑换一张面值 %s 的 %s 纸币，该货币已不在 config/currencies.yml 中；已拒绝兑换并保留纸币。将该货币加回后即可兑换此类纸币。 | %s tried to redeem a money note worth %s of %s, a currency no longer defined in config/currencies.yml; the note was refused and kept. Add the currency back to redeem such notes. |
| `economy.log.write_contended` | 重试期间这条记录一直在被修改（另一台服务器正在写入），本次未写入 | The stored row kept changing while this write was retried (another server is writing it); nothing was written |
| `economy.log.treasury_write_failed` | 交易税 %s（%s）未能存入国库：%s | Transaction tax of %s (%s) could not be added to the treasury: %s |
| `economy.log.interest_write_failed` | 利息发放：写入银行余额失败，本次未入账：%s | Interest payment: failed to write a bank balance, it was not credited: %s |
| `economy.log.interest_row_gone` | 数据库中已没有这条余额记录（本次发放读取后被其他写入方删除） | The stored balance row no longer exists (another writer removed it after this payment read it) |
| Removed: `economy.warn.config_save_failed` (7.x no longer writes translated defaults back to the config) | 按服务器语言写入内置文本后无法保存 %s：%s | Could not save %s after writing its built-in text in the server's language: %s |
| `economy.warn.interest_cap` | 每次最多 interest.max-interest = %s | capped at interest.max-interest = %s per payment |
| `economy.warn.interest_no_cap` | 不设上限，因为 interest.max-interest = %s 不大于 0 | with no cap, because interest.max-interest = %s is not above 0 |
| `economy.warn.interest_enabled_one_wallet` | %s 中 interest.enabled 为 true，因此会发放利息：每隔 interest.interval = %d 秒（首次发放在加载后一个间隔），玩家的主货币银行存款（即 /bank、/money 和 Vault 显示的那一项，命令写出主货币名时也是这一项；每位玩家只发放一次）以及其他每种 bank-enabled: true 货币的银行存款，各自获得自身的 interest.rate = %s 作为利息，%s，且不会超过银行自身的余额上限。这会凭空产生货币。在此版本之前（UltiEconomy 2.0.0 及更早），此开关不起作用，从未发放过利息。若多台服务器共用此数据库，每台开启利息的服务器都会按全额利率发放，因此只应在其中一台上开启。要停止发放利息，请在 %s 中设置 interest.enabled: false 并执行 /ul reload %s；下一次发放将被跳过。 | interest.enabled is true in %s, so interest is paid: every interest.interval = %d seconds (the first payment one interval after load), a player's primary-currency bank balance (the one /bank, /money and Vault show, also when a command names the primary currency; paid once per player) and their bank balance in every other currency with bank-enabled: true each earn interest.rate = %s of itself, %s, never above the bank's own maximum balance. This creates money. Before this release (UltiEconomy 2.0.0 and earlier) this switch had no effect and no interest was ever paid. If several servers share this database, each one that has interest on pays the full rate, so turn it on for exactly one of them. To stop paying interest, set interest.enabled: false in %s and run /ul reload %s; the next payment is skipped. |
| `economy.warn.value_out_of_range` | %s（%s）为 %s，超出了 %s 的范围，已改用默认值 %s。请设置该范围内的值并执行 /ul reload %s。 | %s in %s is %s, which is outside %s; the default %s is used instead. Set a value in that range and run /ul reload %s. |
| `economy.warn.currency_value_out_of_range` | %s（%s）为 %s，超出了 %s 的范围，已改用默认值 %s。请设置该范围内的值并重启服务器（currencies.yml 在模块加载时读取）。 | %s in %s is %s, which is outside %s; the default %s is used instead. Set a value in that range and restart the server (currencies.yml is read when the module loads). |
| `economy.warn.range_interest_rate` | 0 到 1 | 0 to 1 |
| `economy.warn.range_transaction_tax_rate` | 0 到 1 | 0 to 1 |
| `economy.warn.range_max_interest` | -1（不设上限）或不小于 0 | -1 (no cap) or 0 and above |
| `economy.warn.range_max_bank_balance` | -1（不设上限）或大于 0 | -1 (no cap) or above 0 |
| `economy.config.currency_name` | 金币 | Coins |
| Removed (the module no longer writes localized defaults) | 按服务器语言写入内置文本后无法保存 %s：%s | Could not save %s after writing its built-in text in the server's language: %s |
| `economy.warn.tax_disabled` | %s 中 tax.enabled 为 false，因此完全不征税：无论 tax.transaction-tax.* 如何设置，转账都不缴纳交易税。在此版本之前（UltiEconomy 2.0.0 及更早），此开关不起作用，只要 tax.transaction-tax.enabled 为 true，转账就会被征税。要征税，请在 %s 中设置 tax.enabled: true 并执行 /ul reload %s；下一笔转账即会被征税。 | tax.enabled is false in %s, so no tax is collected at all: transfers pay no transaction tax, whatever tax.transaction-tax.* says. Before this release (UltiEconomy 2.0.0 and earlier) this switch had no effect and transfers were taxed whenever tax.transaction-tax.enabled was true. To collect taxes, set tax.enabled: true in %s and run /ul reload %s; the next transfer is taxed. |
| `economy.warn.removed_key_reason.display_count` | 从未被读取；每个排行榜变量自己指定名次（%ultieconomy_top_name_<N>%、%ultieconomy_top_balance_<N>%），因此已在本版本中删除（UltiKits/UltiEconomy#36） | nothing read it; each leaderboard placeholder names its own number of entries (%ultieconomy_top_name_<N>%, %ultieconomy_top_balance_<N>%), so it was removed in this release (UltiKits/UltiEconomy#36) |
| `economy.warn.removed_key` | '%s'（%s）已不再起任何作用，可以从文件中删除：%s | '%s' in %s no longer has any effect and can be deleted from the file: %s |
| `economy.warn.removed_key_reason.wealth_tax` | 财富税从未收取过任何税款（从未被调度，也从未扣款），因此其设置已在本版本中删除；财富税作为功能请求排到以后的版本（UltiKits/UltiEconomy#38） | the wealth tax never collected anything (nothing scheduled it or took money), so its settings were removed in this release; a wealth tax is a feature request for a later version (UltiKits/UltiEconomy#38) |
| `economy.log.wallet_merge.player` | 主货币钱包合并：已将 %s 现金与 %s 存款从 %s 的第二钱包并入其账户，账户现有 %s 现金、%s 存款。 | Primary-currency wallet merge: added %s cash and %s bank from %s's second wallet to their account, which now holds %s cash and %s bank. |
| `economy.log.wallet_merge.total` | 主货币钱包合并完成：合并 %s 位玩家，共并入 %s 现金、%s 存款；删除 %s 条空的第二钱包记录；%s 位玩家未合并（见上方警告）。 | Primary-currency wallet merge finished: %s player(s) merged, %s cash and %s bank added in total; %s empty second-wallet row(s) removed; %s player(s) left unmerged (see the warnings above). |
| `economy.log.wallet_merge.negative_cash` | 主货币钱包合并：%s 的第二钱包现金为负数 %s；未从其账户扣除。 | Primary-currency wallet merge: %s's second wallet held negative cash of %s; it was not taken from their account. |
| `economy.log.wallet_merge.negative_bank` | 主货币钱包合并：%s 的第二钱包存款为负数 %s；未从其账户扣除。 | Primary-currency wallet merge: %s's second wallet held a negative bank balance of %s; it was not taken from their account. |
| `economy.log.wallet_merge.unsettled` | 主货币钱包合并：之前某次启动开始向 %s 的账户并入 %s 现金、%s 存款后，该账户或其第二钱包记录发生了变化，本次启动无法判断这笔金额是否已经并入。此玩家未做任何更改；其记录保留在 currency_balances 中（currency_id 为 %s），待运维处理。 | Primary-currency wallet merge: %s's account or second-wallet rows changed after an earlier start began merging %s cash and %s bank into the account, so this start cannot tell whether that amount was already added. Nothing was changed for this player; their rows stay in currency_balances (currency_id %s) until an operator settles them. |
| `economy.log.wallet_merge.failed` | 主货币钱包合并失败，因此 UltiEconomy 未启动，在其启动前任何余额都不会变化：%s。不会丢失任何数据：请修复存储问题后重启服务器；合并会从中断处继续，不会重复并入。 | Primary-currency wallet merge failed, so UltiEconomy did not start and no balance can change until it does: %s. Nothing is lost: fix the storage problem and restart the server; the merge resumes where it stopped and adds nothing twice. |
| `economy.warn.primary_currency_setting` | %s 为主货币设置了 %s = %s，但主货币的这项设置以 %s 为准，生效的是 %s = %s。请让两处一致，或删除 %s（位于 %s），以消除此警告。 | %s sets %s = %s for the primary currency, but the primary currency takes this setting from %s, where %s = %s applies. Make the two agree, or remove %s from %s, to silence this warning. |
| `economy.log.wallet_merge.too_large` | 主货币钱包合并：将 %s 现金与 %s 存款从 %s 的第二钱包并入后无法被准确存储——总和会过大、有效数字多于余额能保存的位数，或不是一个数——因此未做任何转移；第二钱包保留在 currency_balances 中，待运维处理。 | Primary-currency wallet merge: adding %s cash and %s bank from %s's second wallet cannot be stored exactly — the sum would be too large, or have more significant digits than a balance keeps, or is not a number — so nothing was moved; the second wallet stays in currency_balances for an operator to settle. |
| `economy.log.wallet_merge.claim_waiting` | 主货币钱包合并：共用此数据库的另一台服务器正在执行合并（其认领时间为 %s）。本服务器等待其完成后再启动 UltiEconomy。 | Primary-currency wallet merge: another server sharing this database is running the merge (it took the claim at %s). This server waits for it to finish before UltiEconomy starts. |
| `economy.log.wallet_merge.claim_wait_over` | 主货币钱包合并：另一台服务器的认领已删除，本服务器已取得认领，并合并剩余的部分（若合并已完成，则没有任何内容）。 | Primary-currency wallet merge: the other server's claim is gone, so this server has taken it and merges whatever is left (after a finished merge, nothing). |
| `economy.log.wallet_merge.claim_stale` | 主货币钱包合并：认领时间为 %s 的认领已有 %s 秒没有变化，因此视为认领它的服务器已停止。本服务器接手合并；它会完成未做完的部分，不会重复并入。 | Primary-currency wallet merge: the claim taken at %s has not changed for %s seconds, so the server that took it is taken to have stopped. This server takes the merge over; it finishes what was left half done and adds nothing twice. |
| `economy.log.wallet_merge.claim_lost` | 本服务器执行钱包合并期间，另一台服务器接手了合并（本服务器停止响应的时间过长），因此本服务器已停止合并；请在另一台服务器启动完成后再启动本服务器 | another server took the wallet merge over while this one was running it (this server had stopped responding for too long), so this server stopped merging; start it again once the other server has started |
| `economy.log.wallet_merge.claim_release_failed` | 主货币钱包合并：本服务器无法删除自己的钱包合并认领（%s）。下一台在此数据库上启动的服务器会等待 %s 秒后接手该认领。 | Primary-currency wallet merge: this server could not remove its wallet-merge claim (%s). The next server that starts on this database waits %s seconds and then takes the claim over. |
| `economy.log.wallet_merge.claim_malformed` | economy_wallet_merge_claim 表中的钱包合并认领没有持有者或没有心跳，这不是 UltiEconomy 写入的，无法安全接管；请在没有服务器正在合并时删除该行（DELETE FROM economy_wallet_merge_claim）后重新启动 | the wallet-merge claim in table economy_wallet_merge_claim has no holder or no heartbeat, which UltiEconomy never writes, so it cannot be taken over safely; with no server merging, delete that row (DELETE FROM economy_wallet_merge_claim) and start again |
