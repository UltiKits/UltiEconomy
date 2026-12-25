# UltiEconomy - 经济模块 / Economy Module

[![UltiTools-API](https://img.shields.io/badge/UltiTools--API-7.8.0%2B-blue)](https://github.com/UltiKits/UltiTools-Reborn)
[![License](https://img.shields.io/badge/License-MIT-green)](LICENSE)

A full-featured Vault economy provider for UltiTools-API with dual-wallet (cash + bank), interest mechanics, leaderboard rankings, and PlaceholderAPI integration.

UltiTools-API 的完整 Vault 经济提供者模块。支持双钱包（现金 + 银行）、利息机制、财富排行榜和 PlaceholderAPI 集成。

## Features / 功能

- **Vault Economy** - Vault economy provider (no shared banks). Deprecated name-based calls work for players who are online or in the server's player cache; other names are refused. In offline mode the name's letter case must match exactly / Vault 经济提供者（不含共享银行）。已弃用的按玩家名调用适用于在线或在服务器玩家缓存中的玩家，其他名字会被拒绝。离线模式下名字的大小写必须完全一致
- **Dual Wallet** - Separate cash and bank balances / 现金和银行双钱包
- **Bank System** - Deposit, withdraw, min deposit, max balance / 存款、取款、最低存款、最高余额
- **Interest** - Bank interest on a configurable interval (30 minutes by default), off by default. With `bank.enabled: false` the primary currency earns none / 按可配置间隔（默认 30 分钟）发放的银行利息，默认关闭；`bank.enabled: false` 时主货币没有利息
- **Wealth tax** - A bracketed tax on cash plus bank, collected into the treasury once a day; off by default, see [Wealth tax](#wealth-tax--财富税) / 财富税：每天按现金加银行存款分档收取，存入国库；默认关闭，见[财富税](#wealth-tax--财富税)
- **Leaderboard** - Cached wealth rankings on a configurable refresh interval (60 seconds by default) / 按可配置间隔（默认 60 秒）刷新的财富排行榜
- **PlaceholderAPI** - Rich placeholder support / 丰富的占位符支持
- **Admin Commands** - Give, take, set, check player balances / 管理员经济管理命令
- **Money notes** - `/note` turns cash into a tradeable item. A note whose currency has been removed from `config/currencies.yml` cannot be redeemed, by design: the player keeps the note and is told the currency no longer exists, and the console names the currency; adding the currency back makes such notes redeemable again / 纸币：`/note` 把现金换成可交易的物品。货币已从 `config/currencies.yml` 删除的纸币按设计无法兑换：玩家保留纸币并收到该货币已不存在的提示，控制台记录货币名；把该货币加回后即可再次兑换
- **i18n** - Chinese and English language support / 中英文支持
- **Shared database** - Several servers can share one economy database: every balance change is a conditional write that retries when another server changed the row, and replies "busy, please try again" if it keeps losing. Measured on SQLite, the JSON store and MySQL 8+/9; **MariaDB is untested** — older MariaDB versions may return fewer decimal digits for a `DOUBLE`, which would make such writes fail. Module transfers now commit the sender's debit and receiver's credit in one framework storage transaction, including JSON crash recovery (UltiKits/UltiEconomy#44). One exception to the retry: on MySQL, whose default isolation level is REPEATABLE READ, a transfer (`/pay` or an `EconomyService` transfer) re-reads its rows inside its own transaction and sees the same snapshot, so a transfer that loses this race to another server cannot win on retry and replies "busy, please try again" after its three attempts; nothing is written and the player can simply repeat it (UltiKits/UltiEconomy#60) / 共用数据库：多台服务器可共用一个经济数据库，每次余额变动都是条件写入，被其他服务器抢先修改时重试，持续失败则提示「请稍后再试」。已在 SQLite、JSON 存储和 MySQL 8+/9 上验证；**MariaDB 未经测试**——较旧版本可能返回较少的小数位，导致此类写入失败。模块转账的扣款与入账现由框架的一次存储事务共同提交，包括 JSON 崩溃恢复（UltiKits/UltiEconomy#44）。例外：MySQL 默认隔离级别为 REPEATABLE READ，转账（`/pay` 或 `EconomyService` 的转账）在自身事务内重读时看到的是同一快照，因此与其他服务器同时修改同一余额而落败的转账重试也无法成功，在三次尝试后提示「请稍后再试」；不会写入任何数据，玩家重新执行即可（UltiKits/UltiEconomy#60）

### Transfer guarantees and limits / 转账保证与限制

`/pay` and `EconomyService` transfers commit both wallets together on the framework's SQLite, MySQL and JSON backends. An interrupted transaction leaves neither wallet changed; a committed transfer survives a restart or a server process crash. After a power loss or an operating system crash, SQLite can lose the last few committed balance changes under the framework's default `sqlite.synchronous: NORMAL`; a transfer is still kept or lost as a whole. Set `sqlite.synchronous: FULL` in `plugins/UltiTools/config.yml` and restart to sync every commit. The JSON backend's framework warning about a filesystem that cannot force its journal directory still applies to power loss. Transaction tax is deposited into the treasury separately after the wallet transaction, so a treasury failure can still leave that tax uncollected. Separate Vault withdrawal and deposit calls made by another plugin are not one module transfer and are not made atomic by this change.

If the database connection fails during commit, both wallets may already have changed even though the caller sees an error. Check both balances before retrying; the module does not retry or refund an unknown commit outcome. On MySQL the same applies to any balance change that reaches the framework's `mysql.socketTimeout` (30 seconds by default): the database may still finish the write after the command reports an error. If a transfer that ended in such an error did go through, its transaction tax was taken from the amount received but is not added to the treasury, and no log line mentions the tax.

**Known limit: money notes after a database error (UltiKits/UltiEconomy#109).** If the database reports an error while `/note` takes the cash or a redemption adds it, for example after a lost connection or a MySQL read timeout, the module cannot tell whether the change was stored, and it does not check or correct this by itself. When creating, the player gets no note, but the cash may have been taken. When redeeming, the player keeps the note, but its value may already have been added, so the same note could be paid out again. The player is told that the result is unknown, and the console logs one ERROR line with the player's name and UUID, whether a note was being created or redeemed, the amount, the currency and the reason. Refusals that changed nothing, such as an insufficient balance or a busy balance, keep their own messages.

To settle one: ask the player not to use notes until you are done, wait until the database answers normally again (MySQL may finish the write late), and read the balance with `/eco check <player> [currency]`. The module does not record the balance from before the attempt, so compare with a backup, the database's own transaction or audit records, or the player's other recent payments. Creating: if the cash was taken, credit that amount; if not, nothing is owed. Redeeming: if the value was added, take that one note away; if not, the player can redeem it again. If you cannot tell, change nothing yet.

**Known limit: money notes and a server crash (UltiKits/UltiEconomy#127).** Balances are stored at once, but an inventory is stored only when the server saves that player: when the player leaves, at a normal stop, at the regular autosave and with `save-all`. If the server crashes in between, a note redeemed since the last save is back in the inventory although its value was added, so it can be redeemed again; a note created since then is gone although its cash was taken. The module does not detect or correct this, and no log line mentions it. A normal stop or restart is not affected. After a crash, check the balances of players who used notes shortly before it.

`/pay` 和 `EconomyService` 转账在框架的 SQLite、MySQL、JSON 后端上将两个钱包共同提交；事务中断时两个钱包都不变，已提交的转账在重启或服务器进程崩溃后保留。断电或操作系统崩溃时，SQLite 在框架默认的 `sqlite.synchronous: NORMAL` 下可能丢失最后几次已提交的余额变动，但一笔转账仍然要么整笔保留、要么整笔丢失；在 `plugins/UltiTools/config.yml` 中设 `sqlite.synchronous: FULL` 并重启，可让每次提交都落盘。若文件系统无法强制落盘日志目录，JSON 后端关于断电风险的框架警告仍然适用。转账税在钱包事务之后单独存入国库，国库失败仍可能导致该笔税未入库。其他插件分别发起的 Vault 扣款与入账不是一次模块转账，本改动不保证这两个独立调用的原子性。

数据库连接在提交时失败，可能出现双方余额已改变、调用方却收到错误的情况。重试前请先核对双方余额；模块不会对提交结果未知的事务自动重试或退款。MySQL 上任何达到框架 `mysql.socketTimeout`（默认 30 秒）的余额变动同理：命令报错后，数据库仍可能完成这次写入。如果这样报错的转账其实已生效，转账税已从到账金额中扣除，但不会存入国库，日志也不会提到这笔税。

**已知限制：数据库报错后的纸币（UltiKits/UltiEconomy#109）。** `/note` 扣款或兑换入账时，如果数据库报错（例如连接中断或 MySQL 读取超时），模块无法判断这次改动是否已存入，也不会自动核对或更正。开票时，玩家拿不到纸币，但现金可能已扣。兑换时，纸币留在玩家手中，但面值可能已入账，同一张纸币因此可能被再次兑付。玩家会收到“结果无法确认”的提示，控制台记录一行 ERROR，写明玩家名和 UUID、开票还是兑换、金额、货币和原因。余额不足、余额正被修改等确定没有改动的失败，提示不变。

核对方法：请玩家在处理完之前不要使用纸币；等数据库恢复正常（MySQL 可能稍后才完成写入），再用 `/eco check <玩家> [货币]` 查看余额。模块不记录操作前的余额，请对照备份、数据库自身的事务或审计记录，或玩家最近的其他收支。开票：已扣款就补回该金额，没扣款则无需补偿。兑换：已入账就收回这一张纸币，没入账则玩家可以重新兑换。无法判断时，先不要改动。

**已知限制：服务器崩溃与纸币（UltiKits/UltiEconomy#127）。** 余额会立即保存，背包则要等服务器保存该玩家时才写入：玩家离开、正常停服、定期自动保存或执行 `save-all` 时。如果服务器在这之间崩溃，上次保存之后兑换的纸币会回到背包，而面值已经入账，因此可以再次兑换；上次保存之后创建的纸币会消失，而现金已经扣除。模块不会发现或更正这种情况，日志也不会提到。正常停服或重启不受影响。崩溃之后，请核对崩溃前不久用过纸币的玩家的余额。

## Transfer and redemption failure feedback / 转账与兑换失败提示

If a balance is too large to change by the amount of a `/pay`, the sender sees `Invalid amount` and neither wallet changes; `/deposit` and `/withdraw` do the same. From about 1,000,000,000,000 (one trillion), a balance with decimals can be refused for an ordinary amount too; another amount may work. A failed receiver credit rolls back both wallets. If note redemption fails, the player keeps the note. Both paths report `Invalid amount` when the credit would overflow, `Operation failed` when the credit could not be made (a note whose credit ends in a database error has an unknown result, see the known limit above), and a busy message when conditional-write retries run out. An unaffordable debit still reports `Insufficient balance`. There is no compensating refund or refund-failed state (#45, #73).

**Known limit: decimals and very large balances (UltiKits/UltiEconomy#120).** Below 100,000,000,000 (100 billion), players, the treasury and other plugins through Vault can always spend the whole balance shown. A balance keeps 6 decimals, 5 from one billion on and 4 from 10 billion on; real parts of a cent within that are kept and never shown as a whole cent. When a balance changes, decimals beyond that are rounded down, so it may end up lower by less than its last kept decimal. A command amount with more decimals, and any amount below 0.0000005, is refused with `Invalid amount`; interest below 0.0000005 per payment is not paid. `/pay`, `/deposit` and `/withdraw` can also refuse amounts below 0.001 from one billion on, and below 0.01 from 10 billion on; for a taxed payment, what is left after tax counts. Amounts in whole cents are not affected by this. From 100 billion on balances are not rounded this way, as in 5.0.0, so the whole balance can still be refused; one cent less works.

These replies do not redefine the transaction limits above: tax collection is separate, independent Vault calls are not atomic transfers, and a JDBC commit acknowledgement failure can leave both wallets committed despite an error. Operators should check both balances and database transaction/audit records before retrying an uncertain commit; do not blindly repeat the payment or apply a manual refund.

如果余额大到无法按 `/pay` 的金额增减，付款方会看到“无效的金额”，双方余额均保持不变；`/deposit` 和 `/withdraw` 同理。余额约达 1,000,000,000,000（一万亿）以上且带小数时，普通金额也可能被拒绝，换一个金额可能可以。接收方入账失败时，双方钱包都会回滚。纸币兑换失败时，玩家保留纸币。两种操作在入账金额导致余额溢出时均提示“无效的金额”，无法入账时提示“操作失败”（兑换纸币时数据库报错属于结果未知，见上文已知限制），条件写入重试耗尽时提示余额正在被修改，请稍后再试。付款方余额确实不足时仍提示“余额不足”。不再执行补偿退款，也没有退款失败状态（#45、#73）。

**已知限制：小数位数与特别大的余额（UltiKits/UltiEconomy#120）。** 余额低于 100,000,000,000（一千亿）时，玩家、国库和通过 Vault 扣款的其他插件都能用光显示出来的全部金额。余额保留 6 位小数，十亿起保留 5 位，一百亿起保留 4 位；在此范围内不足一分的真实零头会保留，也不会显示成一分。余额加减后超出的位数向下舍去，所以余额可能少不到一个最后保留位。命令中小数位更多的金额，以及任何小于 0.0000005 的金额，都会被拒绝并提示“无效的金额”；每次不足 0.0000005 的利息不发放。`/pay`、`/deposit`、`/withdraw` 还可能拒绝很小的金额：余额十亿起是不足 0.001 的，一百亿起是不足 0.01 的；带税转账按税后金额算。以整分为单位的金额不受此影响。达到一千亿起不再这样取整，与 5.0.0 相同，用光全部余额仍可能被拒绝，少一分即可。

这些提示不改变上文的事务限制：国库税款另行入账，独立的 Vault 调用不构成原子转账，JDBC 提交确认失败时双方钱包仍可能已提交。提交结果未知时，管理员应结合数据库事务或审计记录核对双方余额，再决定是否重试；不要盲目重付或人工退款。

## Commands / 命令

| Command | Description | Permission |
|---------|-------------|------------|
| `/money` or `/bal` | Show your balance / 查看余额 | `ultieconomy.money` |
| `/bank` | Show bank balance / 查看银行余额 | `ultieconomy.bank` |
| `/pay <player> <amount>` | Transfer cash to an online player, by full name / 转账给在线玩家，须输入完整名字 | `ultieconomy.pay` |
| `/deposit <amount>` or `/ck` | Deposit cash to bank / 存款到银行 | `ultieconomy.deposit` |
| `/withdraw <amount>` or `/qk` | Withdraw from bank / 从银行取款 | `ultieconomy.withdraw` |
| `/eco give <player> <amount>` | Give cash to player / 给予玩家现金 | `ultieconomy.admin` |
| `/eco take <player> <amount>` | Take cash from player / 扣除玩家现金 | `ultieconomy.admin` |
| `/eco set <player> <amount>` | Set player balance / 设置玩家余额 | `ultieconomy.admin` |
| `/eco check <player>` | Check player balance / 查看玩家余额 | `ultieconomy.admin` |

`/eco give`, `take`, `set` and `check` also work for offline players. If the player is neither online nor in the server's player cache, the name is looked up in the background and the reply comes a moment later; commands for the same player still run in the order they were entered. A panel or RCON client that only shows immediate output may not show that reply. If the sender leaves, or the server stops, before the lookup ends, the command is not carried out and the console logs the whole command.

`/eco give`、`take`、`set`、`check` 也可用于离线玩家。玩家既不在线、也不在服务器玩家缓存中时，会在后台查询名字，稍后才回复；对同一玩家的命令仍按输入顺序执行。只显示即时输出的面板或 RCON 客户端可能看不到这条回复。查询结束前发送者离开或服务器停止，命令不会执行，控制台会记录整条命令。

## Configuration / 配置

```yaml
# config/config.yml
initial-cash: 1000.0           # Starting cash for new players / 新玩家初始现金
currency-name: Coins            # Currency display name / 货币名称
currency-symbol: "$"            # Currency symbol / 货币符号

bank:
  enabled: true                 # The primary currency's bank; false keeps the balances but stops their interest / 主货币的银行；为 false 时余额保留，但不产生利息
  min-deposit: 100.0            # Minimum deposit amount / 最低存款金额
  max-balance: -1               # Max bank balance: -1 = unlimited, otherwise above 0 (0 or another negative is refused with a warning and -1 used) / 最高银行余额：-1 为无限，否则须大于 0（0 或其他负数会被拒绝并警告，改用 -1）

interest:
  enabled: false                # Pay bank interest (creates money); the primary currency also needs bank.enabled: true / 发放银行利息（凭空产生货币）；主货币还需要 bank.enabled: true
  rate: 0.03                    # Interest rate per payment / 每次发放的利率
  interval: 1800                # Seconds between payments; /ul reload applies / 发放间隔（秒），重载生效
  max-interest: 10000.0         # Max interest per payment / 单次最大利息

leaderboard:
  update-interval: 60           # Seconds between refreshes; /ul reload applies / 刷新间隔（秒），重载生效

tax:
  enabled: true                 # Master switch: false collects no tax at all / 总开关：false 时不征收任何税

wealth-tax:
  enabled: false                # Collect the wealth tax / 收取财富税
  interval: 86400               # Seconds between collections, 60 or more / 两次收税的间隔（秒），不小于 60
  inactive-days: 7              # Not online for this many days: not taxed; -1 = tax everyone, also exempt players not seen since the tax was turned on / 超过这么多天没上线则暂停收税；-1 为所有人都收，包括开启后还没上过线的免税玩家
  exempt-permission: ultieconomy.wealthtax.exempt  # Not taxed / 免税权限
  brackets:                     # Each rate applies only to the part above its amount / 每档税率只对超过该档金额的部分收取
    - above: 10000
      rate: 0.01                # 1% per collection / 每次收税 1%
    - above: 100000
      rate: 0.02
```

## Wealth tax / 财富税

Off by default. Set `wealth-tax.enabled: true`, keep `tax.enabled: true`, and run `/ul reload UltiTools-Economy`. The first collection comes one interval later.

- **Amount.** With the default brackets a player with 200,000 pays 2,900 per collection: 1% of the 90,000 between 10,000 and 100,000, and 2% of the 100,000 above. Cash is taken first, then bank, and everything goes into the treasury (`/eco treasury`).
- **The rate is per collection, not per day.** If you shorten `interval`, lower the rates too: `interval: 3600` with the default brackets takes the tax 24 times a day.
- **What counts.** Only the primary currency's cash plus bank. Other currencies do not count, and neither do money notes: a player who keeps wealth in paper risks losing it instead of paying tax.
- **Who pays.** Every player who was online in the last `inactive-days` days, online or not at that moment. Others are not taxed, and nothing is collected later for the time they were away. When you first turn the tax on, players are counted from the first time they are seen with it on: someone who was last online before that is not taxed until they return, unless `inactive-days` is `-1`. With `-1`, exempt players and operators who have not been online since then are taxed too, until they come online once.
- **Exemption.** Give a player `ultieconomy.wealthtax.exempt`; operators have it by default. This is not the transfer tax's `ultieconomy.tax.exempt`. For a player who is offline, the permission as it was when they were last online with the tax running applies: nothing is recorded while the tax is off, so after you turn it on again, a player who got the permission in between is taxed until they come online once.
- **Restarts and several servers.** The time of the last collection is kept in the database. A restart neither repeats nor postpones a collection, and intervals missed while the server was down are collected once. Servers sharing a database collect once between them; keep `wealth-tax` the same on all of them.
- **Mistakes in the settings.** If a bracket, `interval`, `inactive-days` or `exempt-permission` cannot be used, nothing is collected and the console names the setting. `interval` and `inactive-days` are whole numbers: `7d` is not read as seven days. Entries under `brackets` go from low to high.
- **Messages.** A charged player sees one chat line within 30 seconds of the collection, or one line with the total at the next login. If the server stops at the very moment a line is about to be shown, that line is lost; the amount charged is not affected.
- Turning the tax off and on again continues from the last collection, so one may be due at once.

默认关闭。设置 `wealth-tax.enabled: true`，保持 `tax.enabled: true`，执行 `/ul reload UltiTools-Economy` 即可开启。开启后满一个间隔才第一次收税。

- **金额。** 按默认分档，有 200,000 的玩家每次交 2,900：10,000 到 100,000 之间的 90,000 收 1%，超过 100,000 的 100,000 收 2%。先扣现金，再扣银行，全部存入国库（`/eco treasury`）。
- **税率按每次收税计，不是按天计。** 缩短 `interval` 时请同时调低税率：`interval: 3600` 配默认分档，等于一天收 24 次。
- **计税范围。** 只算主货币的现金加银行存款。其他货币不算，纸币也不算：把财富换成纸币的玩家不用交税，但要自己承担丢失的风险。
- **向谁收。** 最近 `inactive-days` 天内上过线的玩家都收，收税时不必在线。其余玩家暂停收税，回来后也不补收。首次开启时，从开启后第一次见到该玩家算起：开启前上过线、之后没有回来的玩家，在再次上线之前不收税，除非 `inactive-days` 为 `-1`。设为 `-1` 时，开启后还没上过线的免税玩家和 OP 也会被收税，直到上线一次。
- **免税。** 给玩家 `ultieconomy.wealthtax.exempt` 权限；OP 默认拥有。它与转账税的 `ultieconomy.tax.exempt` 是两个权限。离线玩家按收税开启期间最后一次在线时是否拥有该权限计算：关闭期间不做记录，所以重新开启后，关闭期间才拿到权限的玩家要上线一次才会免税。
- **重启与多台服务器。** 上次收税时间保存在数据库中。重启不会重复收税，也不会重新计时；停服期间错过的多次只收一次。共用数据库的几台服务器合起来只收一次，请让它们的 `wealth-tax` 设置保持一致。
- **设置写错。** 分档、`interval`、`inactive-days` 或 `exempt-permission` 无法使用时不收税，控制台会指出是哪一项。`interval` 和 `inactive-days` 只能写整数，`7d` 不会当作七天。`brackets` 里的各项须从低到高排列。
- **通知。** 被收税的玩家会在收税后 30 秒内看到一行聊天消息；不在线的，下次登录时看到一行合计。如果服务器恰好在显示的那一刻停止，这行消息会丢失，扣款金额不受影响。
- 关闭后再开启会接着上次收税的时间算，因此可能马上就到期。

## PlaceholderAPI Placeholders / 占位符

| Placeholder | Description |
|-------------|-------------|
| `%ultieconomy_cash%` | Cash balance / 现金余额 |
| `%ultieconomy_bank%` | Bank balance / 银行余额 |
| `%ultieconomy_total%` | Total wealth / 总资产 |
| `%ultieconomy_cash_formatted%` | Cash with currency symbol / 带符号的现金 |
| `%ultieconomy_rank%` | Wealth rank / 财富排名 |
| `%ultieconomy_top_name_N%` | Nth richest player name / 第 N 名玩家名 |
| `%ultieconomy_top_balance_N%` | Nth richest player balance / 第 N 名玩家余额 |
| `%ultieconomy_<currency>_cash%` | The same for one currency; also `_bank`, `_total`, `_cash_formatted` and `_rank` / 指定货币的现金；`_bank`、`_total`、`_cash_formatted`、`_rank` 同理 |

`<currency>` is the currency's id as written in `config/currencies.yml`. Ids with capital letters or underscores work, for example `%ultieconomy_vip_points_cash%`. Write the id exactly as it is there; an id that is all lowercase also works in any other letter case. / `<currency>` 是 `config/currencies.yml` 中写的货币 ID。带大写字母或下划线的 ID 也可以用，例如 `%ultieconomy_vip_points_cash%`。请照 ID 原样写；全小写的 ID 用任何大小写都可以。

## Dependencies / 依赖

- **UltiTools-API 7.8.0 or later**
- **Vault 1.7.3** (required) - Economy API framework
- **PlaceholderAPI 2.12.3 or later** (optional) - Placeholder support

## Changing The Primary Currency / 更换主货币

Do not change which currency is `primary` in `config/currencies.yml` (`plugins/UltiTools/pluginConfig/UltiTools-Economy/config/currencies.yml`) once players have accounts. The accounts keep the old currency's amounts, so UltiEconomy refuses to start, without changing any balance, until the previous primary currency is set again.

While no player has an account yet, for example on a new server that was started once before `currencies.yml` was edited, you can still change it: stop the server, move `primary: true`, and start it again. If several servers share the database, stop all of them and make the same change on each.

An older database may not show which currency its accounts are in, mainly when upgrading directly from 2.0.0, when some of 2.0.0's second wallets could not be merged on 3.0.0 or 4.0.0 (the log of the latest start then says `N player(s) left unmerged` with N above 0), or when a currency is added in the same restart that first installs this version. UltiEconomy then does not start and says so in the console. If the primary currency has never been changed, add `account-currency: <its id>` at the top level of `config/currencies.yml` and restart. If it was changed, set the previous one back instead, without that line; if UltiEconomy then still asks for the line, add it with the previous one's id. Declaring the wrong currency mixes balances that cannot be separated again. The line is read only once and can then be removed.

The first start logs which currency it recorded for the accounts. Do not change the primary currency in the restart that first installs this version: if the new currency has no wallets yet, the change may not be noticed, for example when upgrading directly from 2.0.0 or when the old currency was removed from the file. The amounts stay the same, but they are recorded as the new currency, and setting the old one back is then refused. To correct a wrong record:

1. Stop every server that uses this database and back it up.
2. Delete the record: `DELETE FROM economy_account_currency;` (SQLite: `plugins/UltiTools/sqliteDB/UltiTools-Economy.db`). On JSON storage, delete `account-currency.json` in the `economy_account_currency` folder.
3. In `config/currencies.yml`, make the currency the accounts have really always held primary again and add `account-currency: <its id>` at the top level.
4. Start the server. Any wallets still stored for that currency are added to the accounts, as in every upgrade from 2.0.0. Do not use these steps to switch to another currency.

已有玩家账户后，不要在 `config/currencies.yml`（`plugins/UltiTools/pluginConfig/UltiTools-Economy/config/currencies.yml`）中更换 `primary` 主货币。账户里存的仍是原货币的金额，因此 UltiEconomy 会拒绝启动且不改动任何余额，直到改回原来的主货币。

还没有任何玩家账户时仍可以更换，例如新服务器先启动过一次、之后才编辑 `currencies.yml`：停服，把 `primary: true` 移到新货币，再启动即可。多台服务器共用数据库时，请全部停服，并在每台上做同样的修改。

旧数据库可能无法判断账户用的是哪种货币，主要出现在从 2.0.0 直接升级时、2.0.0 的第二钱包在 3.0.0 或 4.0.0 上没有全部合并时（最近一次启动日志写着“N 位玩家未合并”且 N 大于 0），或在首次安装本版本的同一次重启里新增货币时；此时 UltiEconomy 不启动，并在控制台说明。主货币从未更换过的，在 `config/currencies.yml` 顶层加入 `account-currency: <主货币 ID>` 后重启。更换过的，请改回原来的主货币，不要加这一行；改回后仍要求加入时，再用原货币的 ID 加入。声明错误会把余额混在一起且无法再分开。该行只读取一次，之后可以删除。

首次启动会在日志中写明为账户记录了哪种货币。不要在首次安装本版本的那次重启里更换主货币：如果新货币还没有钱包记录，可能检测不到更换，例如从 2.0.0 直接升级，或旧货币已从文件中删除。金额不变，但会被记为新货币，之后改回旧货币会被拒绝。更正错误记录的步骤：

1. 停止所有使用此数据库的服务器，并备份数据库。
2. 删除记录：`DELETE FROM economy_account_currency;`（SQLite 文件为 `plugins/UltiTools/sqliteDB/UltiTools-Economy.db`）。JSON 存储则删除 `economy_account_currency` 文件夹中的 `account-currency.json`。
3. 在 `config/currencies.yml` 中，把账户实际一直使用的货币改回主货币，并在顶层加入 `account-currency: <该货币 ID>`。
4. 启动服务器。该货币仍存有的钱包会并入账户，与从 2.0.0 升级时相同。不要用这些步骤换成另一种货币。

## Unreadable Balance Files On JSON Storage / JSON 存储中无法读取的余额文件

With `datasource.type: json`, every balance is a file in `plugins/UltiTools/data/UltiTools-Economy/`, in the folder `economy_accounts` (primary currency), `currency_balances` (other currencies) or `economy_treasury` (the tax treasury, one file per currency). If any of these files cannot be read when the server starts, UltiEconomy does not start and changes no file. **One damaged file therefore stops the economy for the whole server**: a player whose file is damaged would otherwise look like a new player and get the starting balance, and a damaged treasury could start again from zero.

The console lists the files. Stop the server, restore them from a backup or repair them, and start again. `/ul reload` is not enough. Move a file out of its folder only if you are sure its balance is no longer wanted; its owner then gets the starting balance at the next join, and a treasury starts from zero. Do not keep copies ending in `.json` in these folders: when a file's name does not match the id inside it, the framework stops the module first, with its own error `ULTI-3007` naming that file. Move the copy out and start again. SQLite and MySQL are not affected. Second accounts and second treasury files created by earlier versions are not merged (UltiKits/UltiEconomy#112, UltiKits/UltiEconomy#116).

使用 `datasource.type: json` 时，每份余额是 `plugins/UltiTools/data/UltiTools-Economy/` 下的一个文件，主货币在 `economy_accounts` 文件夹，其他货币在 `currency_balances` 文件夹，国库在 `economy_treasury` 文件夹（每种货币一个文件）。服务器启动时只要有一个文件无法读取，UltiEconomy 就不启动，也不改动任何文件。**因此一个损坏的文件会让全服经济停用**：否则文件损坏的玩家会被当成新玩家，重新得到初始金额；损坏的国库则可能从 0 重新记起。

控制台会列出这些文件。请停服，从备份还原或修好它们，再启动；只用 `/ul reload` 不行。只有确定不要其中的余额时，才把文件移出所在文件夹，文件的主人下次进服会得到初始金额，国库则从 0 记起。不要在这些文件夹里存放以 `.json` 结尾的副本：文件名与文件内的 id 不一致时，框架会先报错 `ULTI-3007` 并写明该文件，模块同样不启动；把副本移走后再启动即可。SQLite 和 MySQL 不受影响。旧版本已经多建的账户和国库文件不会合并（UltiKits/UltiEconomy#112、UltiKits/UltiEconomy#116）。

## Upgrading To 5.0.0 / 升级到 5.0.0

1. Stop the server and back up the economy database (or JSON data), `plugins/UltiTools/`, and player and world data from the same moment ([how](#backing-up-and-restoring--备份与还原)). Update UltiTools-API to 7.8.0 or later, then replace this module's JAR.
2. If several servers share one MySQL database, stop and update all of them together. If you cannot, keep the wealth tax off and `config/currencies.yml` unchanged until all run 5.0.0.
3. On JSON storage, move copies ending in `.json` out of the data folders first.
4. Do not change the primary currency in this restart. If this server ever ran 2.0.0, also when it now runs 3.0.0 or 4.0.0, it may not start until you add `account-currency`. No balance changes. Who needs it and how to check: [Changing The Primary Currency](#changing-the-primary-currency--更换主货币).
5. From a version before 4.0.0, also read the upgrade notes of every version in between in the [changelog](CHANGELOG.md).
6. The wealth tax stays off until you turn it on.

4.0.0 can still read balances, the treasury and money notes afterwards, but collects no wealth tax. On JSON storage it also starts with an unreadable balance file, whose owner can then get a second account with the starting balance. To undo collected tax or return to an older UltiTools as well, restore the whole backup, including player and world data. The [5.0.0 changelog](CHANGELOG.md) has the details, including the new SQLite and MySQL defaults.

From 5.0.0, 5.0.1 or 5.0.2 to 5.0.3, stop the server, make a backup, replace this module's JAR and start again. With `bank.enabled: false`, 5.0.3 pays no interest on the primary currency; to keep paying it, set `bank.enabled: true`. From an earlier version directly to 5.0.3, follow the steps for 5.0.0 above. On JSON storage, 5.0.1 and later do not start while a treasury file is damaged; see [Unreadable Balance Files On JSON Storage](#unreadable-balance-files-on-json-storage--json-存储中无法读取的余额文件).

1. 停服，在同一时间点备份经济数据库（或 JSON 数据）、`plugins/UltiTools/` 以及玩家和世界数据（[做法](#backing-up-and-restoring--备份与还原)）。先把 UltiTools-API 更新到 7.8.0 或更高版本，再替换本模块的 JAR。
2. 多台服务器共用一个 MySQL 数据库时，请全部停服、一起更新。做不到时，在全部升到 5.0.0 之前请关闭财富税，也不要改动 `config/currencies.yml`。
3. 使用 JSON 存储时，先把数据文件夹中以 `.json` 结尾的副本移走。
4. 不要在这次重启里更换主货币。服务器曾运行过 2.0.0 的，即使现在是 3.0.0 或 4.0.0，也可能要加入 `account-currency` 才能启动；余额不会改动。哪些服务器需要、怎么查看，见[更换主货币](#changing-the-primary-currency--更换主货币)。
5. 从 4.0.0 之前的版本升级时，请把[更新日志](CHANGELOG.md)中间各版本的升级说明都读一遍。
6. 财富税在你开启之前保持关闭。

升级后，4.0.0 仍能读取余额、国库和纸币，但不收财富税。使用 JSON 存储时，它遇到无法读取的余额文件也会照常启动，文件的主人可能得到第二个只有初始金额的账户。若要撤销已收的税，或同时退回旧版 UltiTools，请还原整份备份，包括玩家和世界数据。详情见 [5.0.0 更新日志](CHANGELOG.md)，其中包括 SQLite 和 MySQL 的新默认值。

从 5.0.0、5.0.1 或 5.0.2 升级到 5.0.3：停服、备份、更换本模块的 JAR，再启动。`bank.enabled: false` 时，5.0.3 不再发放主货币的利息；要继续发放，请设置 `bank.enabled: true`。从更早的版本直接升级到 5.0.3 时，请照上面“升级到 5.0.0”的步骤做。使用 JSON 存储时，如果国库文件已损坏，5.0.1 及之后的版本会拒绝启动，见[JSON 存储中无法读取的余额文件](#unreadable-balance-files-on-json-storage--json-存储中无法读取的余额文件)。

### Backing Up And Restoring / 备份与还原

Stop the server before you copy anything, and copy everything while it is stopped: the UltiTools-API JAR in `plugins/`, the whole folder `plugins/UltiTools/` with the module JARs in it, and the player and world data, because money notes are items in player and world data. If several servers share the database, stop all of them.

- **SQLite:** the database is `plugins/UltiTools/sqliteDB/UltiTools-Economy.db`. If `UltiTools-Economy.db-wal` or `UltiTools-Economy.db-shm` is still there after the server has stopped, copy it together with the database.
- **JSON:** copy the whole folder `plugins/UltiTools/data/`, including hidden files.
- **MySQL:** the balances are not in these folders. Export the whole database separately, for example with `mysqldump`.

To restore, stop the server (with a shared database, all servers that use it) and use files from the same backup only:

- **SQLite:** first move the current `UltiTools-Economy.db`, `UltiTools-Economy.db-wal` and `UltiTools-Economy.db-shm` away, then put the files of the backup in place. A leftover `-wal` file can bring newer changes back into the restored database.
- **UltiTools-API:** to go back to an older version, put its JAR back into `plugins/` and move the newer one away.
- **Folders:** replace each folder as a whole. Do not copy a backup over an existing folder: files that are newer than the backup would stay.
- **MySQL:** first export the current data to a separate file as well. Then import the backup into an empty database: tables that are not in the backup would otherwise stay with their newer data. Data of other plugins in the same database goes back to the backup too.

复制任何东西之前先停服，并在停服期间全部复制完：`plugins/` 中的 UltiTools-API JAR、整个 `plugins/UltiTools/` 文件夹（各模块的 JAR 也在其中），以及玩家和世界数据，因为纸币是存在玩家和世界数据里的物品。多台服务器共用数据库时，请全部停服。

- **SQLite：** 数据库是 `plugins/UltiTools/sqliteDB/UltiTools-Economy.db`。停服后如果还有 `UltiTools-Economy.db-wal` 或 `UltiTools-Economy.db-shm`，要和数据库文件一起复制。
- **JSON：** 复制整个 `plugins/UltiTools/data/` 文件夹，包括隐藏文件。
- **MySQL：** 余额不在这些文件夹里，请另外导出整个数据库，例如用 `mysqldump`。

还原时先停服（多台服务器共用数据库时，全部停服），并且只用同一份备份里的文件：

- **SQLite：** 先移走现有的 `UltiTools-Economy.db`、`UltiTools-Economy.db-wal` 和 `UltiTools-Economy.db-shm`，再放入备份的文件。留下的 `-wal` 文件可能把较新的改动带回还原后的数据库。
- **UltiTools-API：** 要退回旧版本时，把旧的 JAR 放回 `plugins/`，并移走较新的 JAR。
- **文件夹：** 整个替换，不要把备份覆盖到现有文件夹上，否则比备份新的文件会留下来。
- **MySQL：** 先把现有数据也另外导出一份，再把备份导入到空的数据库；否则备份里没有的表会带着较新的数据留下来。同一数据库中其他插件的数据也会一起回到备份时的状态。

## Upgrading From 3.x / 从 3.x 升级

1. Stop the server and back up the previous plugin and module JARs, `plugins/UltiTools/`, the economy database (including any external SQL database), and player and world data. Keep the matching backups together.
2. Update the server as required by the UltiTools-API version you install, and update UltiTools, Vault and, if installed, PlaceholderAPI. Replace the module JAR and start the server. Verify the Vault provider and check an existing balance before reopening the server to players.
3. To migrate customised `lang/` text, use [the old text to message key table](docs/migration-6x-to-7x.md). Copy your overrides into `plugins/UltiTools/pluginConfig/UltiTools-Economy/messages/<locale>.yml` and convert the format and placeholders to MiniMessage. Run `/ul reload UltiTools-Economy` to apply changes. Old `lang/` files are not imported.
4. For per-player language, set `language: auto` in `plugins/UltiTools/config.yml`; set `fallback-language` for the console and logs, and run `/ul reload`. The old default currency names `Coins` and `金币` follow the recipient's language without being written back. Custom currency names and legacy `&` colours are retained.

Rollback requires stopping the server and restoring the matched pre-upgrade JARs, config and data backups. Older servers cannot read item data saved after this upgrade; do not downgrade in place using upgraded player or world data.

升级前停服，备份旧 JAR、`plugins/UltiTools/`、经济数据库和玩家／世界数据。按所装 UltiTools-API 的要求升级服务器，升级后核对 Vault 提供方与已有余额。自定义 `lang/` 文案按对照表迁到 `messages/<locale>.yml` 并改为 MiniMessage；旧文件不会自动导入。回滚时停服恢复同一时间点的备份，不使用新版写过的物品数据。

## Version History / 版本历史

- **5.0.3** - No interest on the primary currency while `bank.enabled` is `false` / `bank.enabled: false` 时主货币不再产生利息
- **5.0.2** - `/pay` needs the full player name; `/eco` no longer holds up the server while it looks up a name; clearer refusals and placeholder fixes / `/pay` 必须输入完整名字；`/eco` 查询玩家名字时不再卡住服务器；拒绝原因更准确，并修复占位符
- **5.0.1** - The whole balance shown can be spent; on JSON storage, a damaged treasury file stops the start / 显示出来的余额可以全部用光；使用 JSON 存储时，国库文件损坏会拒绝启动
- **5.0.0** - Requires UltiTools-API 7.8.0. Optional wealth tax; safer primary-currency changes, money notes, transfers and Vault payments / 需要 UltiTools-API 7.8.0。新增可选的财富税；更换主货币、纸币、转账和 Vault 付款更安全
- **4.0.0** - Requires UltiTools-API 7.1.0. Messages in each player's language / 需要 UltiTools-API 7.1.0。消息按玩家语言显示
- **3.0.0** - One wallet for the primary currency; interest and `tax.enabled` take effect / 主货币只有一个钱包；利息和 `tax.enabled` 开始生效

See [CHANGELOG.md](CHANGELOG.md) for everything. / 完整内容见 [CHANGELOG.md](CHANGELOG.md)。

## UltiTools-API Features Used

- `@Service` + constructor injection (IoC)
- `@UltiToolsModule` plugin registration
- `@CmdExecutor` / `@CmdMapping` command system
- `@ConfigEntity` / `@ConfigEntry` config management
- Config-bound `@Scheduled` triggers run on the server thread. Interest processing and leaderboard refreshes run asynchronously. Each job skips triggers while its previous run is active. Rankings update when a refresh completes.
- `BaseDataEntity<String>` + `@Table` / `@Column` ORM
- Query DSL (`operator.query().where("x").eq(y).list()`)
- `DataOperator<T>` for account persistence
- `Messages` for locale-aware Adventure text and configuration comments
- PlaceholderAPI expansion integration
