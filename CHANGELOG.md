# Changelog

All notable changes to this project are documented in this file.
Format based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

本文件记录本项目的所有重要更改，格式基于 [Keep a Changelog](https://keepachangelog.com/en/1.1.0/)。

## [5.0.3] - 2026-12-25

**If your server has `bank.enabled: false` and `interest.enabled: true`, the primary currency stops earning interest after
this update.** To keep paying it, set `bank.enabled: true` in `config/config.yml`; players can then also deposit and withdraw.

**如果你的服务器设置了 `bank.enabled: false`，同时 `interest.enabled: true`，更新后主货币的利息会停止发放。** 要继续发放，请在
`config/config.yml` 中设置 `bank.enabled: true`；玩家也会因此可以存款和取款。

Requires UltiTools-API 7.8.0 or later. When updating from a version before 5.0.2, first read each of these changelog
sections that is newer than your version, in this order:

1. [3.0.0](https://github.com/UltiKits/UltiEconomy/blob/v5.0.3/CHANGELOG.md#300---2026-10-21)
2. [4.0.0](https://github.com/UltiKits/UltiEconomy/blob/v5.0.3/CHANGELOG.md#400---2026-12-07)
3. [5.0.0](https://github.com/UltiKits/UltiEconomy/blob/v5.0.3/CHANGELOG.md#500---2026-12-24)
4. [5.0.1](https://github.com/UltiKits/UltiEconomy/blob/v5.0.3/CHANGELOG.md#501---2026-12-24)
5. [5.0.2](https://github.com/UltiKits/UltiEconomy/blob/v5.0.3/CHANGELOG.md#502---2026-12-25)

Stop the server and make a backup first: [how to back up and restore](https://github.com/UltiKits/UltiEconomy/blob/v5.0.3/README.md#backing-up-and-restoring--备份与还原).

需要 UltiTools-API 7.8.0 或更高版本。从 5.0.2 以前的版本升级时，请先按顺序阅读下列更新日志中比你当前版本新的各节：

1. [3.0.0](https://github.com/UltiKits/UltiEconomy/blob/v5.0.3/CHANGELOG.md#300---2026-10-21)
2. [4.0.0](https://github.com/UltiKits/UltiEconomy/blob/v5.0.3/CHANGELOG.md#400---2026-12-07)
3. [5.0.0](https://github.com/UltiKits/UltiEconomy/blob/v5.0.3/CHANGELOG.md#500---2026-12-24)
4. [5.0.1](https://github.com/UltiKits/UltiEconomy/blob/v5.0.3/CHANGELOG.md#501---2026-12-24)
5. [5.0.2](https://github.com/UltiKits/UltiEconomy/blob/v5.0.3/CHANGELOG.md#502---2026-12-25)

更新前请先停服并备份：[备份与还原的做法](https://github.com/UltiKits/UltiEconomy/blob/v5.0.3/README.md#backing-up-and-restoring--备份与还原)。

### Changed

- **With `bank.enabled: false`, the primary currency no longer earns interest** (UltiKits/UltiEconomy#132). Other currencies
  already earned none while their own `bank-enabled` was false. Before, the primary balance kept growing while `/bank` did not
  show it. Money already in the bank is kept.
  - If you turned the bank off on purpose to stop deposits and withdrawals but keep paying interest, interest on the primary
    currency stops after this update. To keep paying it, set `bank.enabled: true`.
  - After you turn the bank on and run `/ul reload UltiTools-Economy`, interest resumes with the next payment. The time the
    bank was off is not paid.
  - The start-up warning about interest and the comments of `bank.enabled` and `interest.enabled` in `config/config.yml` say
    this. Comments of earlier versions are replaced at the next start; your values and your own notes stay.
- **`bank.enabled: false` 时，主货币不再产生利息**（UltiKits/UltiEconomy#132）。其他货币在自己的 `bank-enabled` 为 false 时本来就没有利息。
  以前主货币的银行余额仍会增长，而 `/bank` 看不到。已存入银行的钱保留。
  - 如果你以前特意关闭银行，只停用存取款而继续发利息，更新后主货币的利息会停止。要继续发放，请设置 `bank.enabled: true`。
  - 打开银行并执行 `/ul reload UltiTools-Economy` 后，从下一次发放起恢复，银行关闭期间的利息不补发。
  - 启动时关于利息的警告，以及 `config/config.yml` 中 `bank.enabled` 和 `interest.enabled` 的注释已写明这一点。
    旧版本写入的注释会在下次启动时更新，你设置的值和自己写的备注不变。

### Fixed

- With `interest.max-interest: -1` or `0` (no limit), the start-up warning about interest shows that value instead of `<cap>`.
- `interest.max-interest` 为 `-1` 或 `0`（不设上限）时，启动时关于利息的警告会显示该值，不再显示 `<cap>`。

## [5.0.2] - 2026-12-25

Requires UltiTools-API 7.8.0 or later. When updating from a version before 5.0.1, first read each of these changelog
sections that is newer than your version, in this order:

1. [3.0.0](https://github.com/UltiKits/UltiEconomy/blob/v5.0.2/CHANGELOG.md#300---2026-10-21)
2. [4.0.0](https://github.com/UltiKits/UltiEconomy/blob/v5.0.2/CHANGELOG.md#400---2026-12-07)
3. [5.0.0](https://github.com/UltiKits/UltiEconomy/blob/v5.0.2/CHANGELOG.md#500---2026-12-24)
4. [5.0.1](https://github.com/UltiKits/UltiEconomy/blob/v5.0.2/CHANGELOG.md#501---2026-12-24)

需要 UltiTools-API 7.8.0 或更高版本。从 5.0.1 以前的版本升级时，请先按顺序阅读下列更新日志中比你当前版本新的各节：

1. [3.0.0](https://github.com/UltiKits/UltiEconomy/blob/v5.0.2/CHANGELOG.md#300---2026-10-21)
2. [4.0.0](https://github.com/UltiKits/UltiEconomy/blob/v5.0.2/CHANGELOG.md#400---2026-12-07)
3. [5.0.0](https://github.com/UltiKits/UltiEconomy/blob/v5.0.2/CHANGELOG.md#500---2026-12-24)
4. [5.0.1](https://github.com/UltiKits/UltiEconomy/blob/v5.0.2/CHANGELOG.md#501---2026-12-24)

What server owners will notice after updating:

- `/pay` needs the player's full name. Part of a name is answered with `Player not found`.
- `/eco give`, `take`, `set` and `check` reply a moment later for a player who is neither online nor in the server's player
  cache. A panel or RCON client that only shows immediate output may not show that reply.

升级后服主会看到的变化：

- `/pay` 必须输入玩家的完整名字，只输入一部分会提示“玩家不存在”。
- 玩家既不在线、也不在服务器玩家缓存中时，`/eco give`、`take`、`set`、`check` 的回复会稍后才到。只显示即时输出的面板或 RCON
  客户端可能看不到这条回复。

### Changed

- **`/pay` pays only the player whose full name was typed** (UltiKits/UltiEconomy#126). Before, part of a name was enough: with
  Alexander online and Alex offline, `/pay Alex 100` paid Alexander. Letter case still does not matter, and the reply names
  the player who was paid.
- **`/eco give`, `take`, `set` and `check` no longer hold up the server while a player's name is looked up**
  (UltiKits/UltiEconomy#129). Nothing changes for players who are online or in the server's player cache. For any other name
  the reply now comes a moment later, so a panel or RCON client that only shows immediate output may not show it. Commands
  for one player still run in the order they were entered. If the sender leaves or the server stops first, no balance
  changes and the console logs the whole command. If Mojang cannot be reached, the server treats the name as unknown and
  the reply is `Player not found`.
- New money notes show the currency's display name instead of its id (UltiKits/UltiEconomy#133). Existing notes keep their
  text and can still be redeemed.
- **`/pay` 只付给输入了完整名字的玩家**（UltiKits/UltiEconomy#126）。以前输入名字的一部分就会付款：Alexander 在线、Alex 离线时，
  `/pay Alex 100` 会付给 Alexander。大小写仍然不限，回复会写明实际收款的玩家。
- **`/eco give`、`take`、`set`、`check` 查询玩家名字时不再卡住服务器**（UltiKits/UltiEconomy#129）。在线或在服务器玩家缓存中的玩家
  没有变化。其他名字的回复会稍后才到，只显示即时输出的面板或 RCON 客户端可能看不到。对同一玩家的命令仍按输入顺序执行。发送者离开
  或服务器先停止时，余额不变，控制台会记录整条命令。无法连接 Mojang 时，服务器会把这个名字当作不存在，回复“玩家不存在”。
- 新纸币显示货币的显示名，不再显示 ID（UltiKits/UltiEconomy#133）。已有纸币的文字不变，仍可兑换。

### Fixed

- `/deposit` with a currency says why it was refused: bank not enabled, below the minimum, or bank full. Before, all of them
  read `Insufficient balance`. `/eco treasury withdraw` answers `Currency not found` for a currency that does not exist, and
  now also replies to an amount of 0 (UltiKits/UltiEconomy#128).
- With `bank.enabled: false`, `/bank` and `/withdraw` answer `Bank feature is not enabled` for the primary currency's id too
  (UltiKits/UltiEconomy#131).
- Placeholders such as `%ultieconomy_vip_points_cash%` work for currency ids with underscores or capital letters
  (UltiKits/UltiEconomy#134). If two ids differ only in letter case, a placeholder now reads the one spelled exactly like it.
- The primary currency can be changed as long as no player has an account, for example on a new server that was started once
  before `currencies.yml` was edited (UltiKits/UltiEconomy#135). With accounts it is still refused.
- The README names the right permissions for `/deposit` and `/withdraw`: `ultieconomy.deposit` and `ultieconomy.withdraw`
  (UltiKits/UltiEconomy#136).
- 带货币的 `/deposit` 会说明被拒绝的原因：银行功能未启用、低于最低存款或银行余额已达上限，以前一律提示“余额不足”。
  `/eco treasury withdraw` 遇到不存在的货币会提示“货币不存在”，金额为 0 时也会给出回复（UltiKits/UltiEconomy#128）。
- `bank.enabled: false` 时，`/bank` 和 `/withdraw` 写上主货币的 ID 也会提示“银行功能未启用”（UltiKits/UltiEconomy#131）。
- 货币 ID 带下划线或大写字母时，`%ultieconomy_vip_points_cash%` 这类占位符也能使用（UltiKits/UltiEconomy#134）。两个 ID 仅大小写不同时，
  占位符现在读取写法完全一致的那个。
- 只要还没有任何玩家账户，就可以更换主货币，例如新服务器先启动过一次、之后才编辑 `currencies.yml`
  （UltiKits/UltiEconomy#135）。已有账户时仍会拒绝。
- README 中 `/deposit` 和 `/withdraw` 的权限改为正确的 `ultieconomy.deposit` 和 `ultieconomy.withdraw`（UltiKits/UltiEconomy#136）。

### Known limits

- After a server crash, a money note and the balance can disagree, because the balance is stored at once and the inventory
  only when the player is saved. The README describes both cases (UltiKits/UltiEconomy#127).
- 服务器崩溃后，纸币和余额可能对不上：余额立即保存，背包要等保存玩家时才写入。README 说明了两种情况
  （UltiKits/UltiEconomy#127）。

## [5.0.1] - 2026-12-24

### Fixed

- **The whole balance shown can now be spent everywhere** (UltiKits/UltiEconomy#120). After purchases with decimals, a player
  shown `$0.20` could be refused by other plugins through Vault, `/note` and `/eco take` when spending exactly 0.20, and
  `/eco treasury withdraw` had the same problem. Existing balances work at once: nothing has to be converted, and going back
  to 5.0.0 is possible. Money that is really missing is still refused: 0.196 does not pay 0.20.
  - A balance now keeps 6 decimals (5 from one billion on, 4 from 10 billion on). Small real amounts such as 0.003 interest
    still add up. When a balance changes, decimals beyond that are rounded down. From 100 billion on balances behave as
    in 5.0.0.
  - `/pay`, `/deposit` and `/withdraw` can now refuse amounts with that many decimals on very large balances: below 0.001
    from one billion on, below 0.01 from 10 billion on. For a taxed payment, what is left after tax counts.
  - A command amount with more decimals than that, such as `0.1234567`, is refused with `Invalid amount`. An amount below
    0.0000005 is refused everywhere, also through Vault, and interest that small is not paid.
  - Vault's `has` answers no for an amount that small, as the withdrawal does.
  - Transaction tax is rounded to the same decimals, so tax and credit add up to exactly what was sent. Balances of one
    billion or more are then rounded down as described above.
- **JSON storage: UltiEconomy no longer starts while a treasury file cannot be read** (UltiKits/UltiEconomy#116), as it already does
  for players' balances. Before, the next tax could start a second treasury from zero beside a file created by 2.0.0, and the
  old amount stayed hidden even after the file was repaired. No file is changed and the console lists the damaged ones: stop
  the server, restore or repair them, and start again. One damaged file stops the economy for the whole server until then.
  Second treasury files created by earlier versions are not merged.
- **显示出来的余额现在在任何地方都能全部用光**（UltiKits/UltiEconomy#120）。在带小数的消费之后，显示 `$0.20` 的玩家正好花 0.20 时，
  可能被通过 Vault 扣款的其他插件、`/note` 和 `/eco take` 拒绝，`/eco treasury withdraw` 也有同样的问题。已有余额立即可用，不需要转换，
  也可以退回 5.0.0。真正不足的仍会拒绝：0.196 付不了 0.20。
  - 余额现在保留 6 位小数（十亿起 5 位，一百亿起 4 位）。0.003 的利息这类真实的小额仍会累加。余额加减后超出的位数
    向下舍去。一千亿起与 5.0.0 相同。
  - 余额特别大时，`/pay`、`/deposit`、`/withdraw` 现在可能拒绝小数位这么多的很小金额：十亿起是不足 0.001 的，一百亿起是不足 0.01 的。
    带税转账按税后金额算。
  - 命令中小数位更多的金额（例如 `0.1234567`）会提示“无效的金额”。小于 0.0000005 的金额在任何地方都会被拒绝，包括通过 Vault；
    这么小的利息也不发放。
  - Vault 的 `has` 对这么小的金额回答“不够”，与扣款的结果一致。
  - 转账税按同样的小数位取整，税与到账金额合计正好等于转出的金额；十亿及以上的余额入账时再按上面的规则向下舍去。
- **JSON 存储：国库文件无法读取时，UltiEconomy 不再启动**（UltiKits/UltiEconomy#116），与玩家余额文件的处理相同。以前，如果损坏的是 2.0.0
  创建的文件，下一次收税可能另建一个从 0 开始的国库，即使之后修好文件，原来的金额仍然看不到。现在不会改动任何文件，控制台会列出损坏的
  文件：请停服，还原或修好它们，再启动。在此之前，一个损坏的文件会让全服经济停用。旧版本已经多建的国库文件不会合并。

## [5.0.0] - 2026-12-24

### Upgrade notes

- **Back up first.** Stop the server and back up the economy database (or the JSON data folder), `plugins/UltiTools/` and
  the player and world data, all from the same moment: money notes are items in player and world data. Update UltiTools-API
  to 7.8.0 or later, then replace this module's JAR. Existing accounts, balances, treasury amounts and money notes are kept.
  Three tables are added: `economy_account_currency`, `economy_wealth_tax` and `economy_wealth_tax_players`.
- **If this server ever ran 2.0.0, you may have to set `account-currency` before it starts**, also when it now runs 3.0.0 or
  4.0.0. Otherwise UltiEconomy, and every plugin that needs its Vault economy, is unavailable until you do.
  - Who: servers upgrading directly from 2.0.0, and servers on 3.0.0 or 4.0.0 where some of 2.0.0's second wallets could not
    be merged. To check the latter, look in the log of the latest start for the INFO line that begins with
    `Primary-currency wallet merge finished`. If it says `N player(s) left unmerged` with N above 0, this applies. Without
    that line, no wallet is left over.
  - What to do: if the primary currency was never changed, add `account-currency: <id of the primary currency>` at the top
    level of `config/currencies.yml`, before the first 5.0.0 start or after the refusal, and restart. If it was changed, set
    the previous one back instead: a wrong answer mixes balances for good.
  - The refused start changes no balance. Wallets that still cannot be merged stay stored, as before.
  - The same refusal can appear when another currency is added in the restart that first installs this version.
- **Upgrading from a version before 4.0.0:** also read the upgrade notes of every version in between, under 3.0.0 and 4.0.0 below.
- **Do not change the primary currency in the restart that first installs this version.** If the new currency has no wallets
  yet, and the old one was removed from the file or the database comes directly from 2.0.0, the accounts are recorded as the
  new currency. No amount changes, but setting the old currency back is then refused. The first start logs the recorded
  currency, and the README explains how to correct a wrong record.
- **Several servers sharing one MySQL database:** stop them all, update them all, then start them. A server still on 4.0.0
  does not record who was online or exempt for the wealth tax, does not check the primary currency, and can create a second
  account for a new player. If you must update one at a time, keep the wealth tax off and leave `config/currencies.yml`
  unchanged until all of them run 5.0.0. Servers on 2.0.0 must all be stopped before the first 5.0.0 start.
- **JSON storage:** remove copies ending in `.json` from the data folders before starting, for example `<id> - copy.json`.
  UltiTools refuses a table that holds a file whose name differs from the ID inside it, and UltiEconomy then does not start.
  Move such copies elsewhere and keep the original file.
- **Returning to 4.0.0:** 4.0.0 ignores the new tables and the `wealth-tax` settings, and still reads balances, the treasury
  and money notes. No wealth tax is collected while it runs, and tax already collected stays in the treasury. It does not
  check the primary currency, so do not change that. On JSON storage it also starts with an unreadable balance file, whose
  owner can then get a second account with the starting balance. When you install 5.0.0 again with the tax on, a collection can be due at
  once. To undo collected tax, or to go back to an older UltiTools as well, restore the whole backup, including player and
  world data, not only the database.
- **SQLite:** UltiTools-API 7.8.0 uses `sqlite.synchronous: NORMAL` by default. Balance changes survive a server process crash,
  but a power loss or operating system crash can lose the last few. A money note and its balance change are saved separately, so
  the two can then disagree. To sync every change as before, set `sqlite.synchronous: FULL` in
  `plugins/UltiTools/config.yml` and restart.
- **MySQL:** UltiTools-API 7.8.0 stops waiting for a reply after 30 seconds by default (`mysql.socketTimeout`). Over TLS, closing
  that connection can take as long again. MySQL may still finish the write, so check the balance before repeating a payment
  or compensating a player for a money note that ended in an error.
- 请先备份：停服后，在同一时间点备份经济数据库（或 JSON 数据文件夹）、`plugins/UltiTools/` 以及玩家和世界数据，因为纸币是存在
  玩家和世界数据里的物品。先把 UltiTools-API 更新到 7.8.0 或更高版本，再替换本模块的 JAR。已有账户、余额、国库金额和纸币都会保留。
  新增三张表：`economy_account_currency`、`economy_wealth_tax`、`economy_wealth_tax_players`。
- **服务器曾运行过 2.0.0 的，可能要先设置 `account-currency` 才能启动**，现在是 3.0.0 或 4.0.0 的也一样。设置之前，UltiEconomy
  以及所有依赖它的 Vault 经济服务的插件都无法使用经济功能。
  - 哪些服务器：从 2.0.0 直接升级的；以及现在是 3.0.0 或 4.0.0、但 2.0.0 留下的第二钱包没有全部合并的。后者请看最近一次启动的日志，
    找以“主货币钱包合并完成”开头的 INFO 行：写着“N 位玩家未合并”且 N 大于 0，就属于这种。没有这一行，说明没有残留的钱包。
  - 怎么处理：主货币从未更换过的，在首次启动 5.0.0 之前或被拒绝启动之后，在 `config/currencies.yml` 顶层加入
    `account-currency: <主货币 ID>`，然后重启。更换过的，请改回原来的主货币：填错会把余额永久混在一起。
  - 拒绝启动不会改动任何余额。仍无法合并的钱包照旧保留。
  - 在首次安装本版本的重启里新增其他货币，也可能这样拒绝启动。
- **从 4.0.0 之前的版本升级：** 请把中间各版本的升级说明都读一遍，见下方 3.0.0 和 4.0.0。
- **不要在首次安装本版本的那次重启里更换主货币。** 如果新货币还没有钱包记录，且旧货币已从文件中删除或数据库直接来自 2.0.0，
  账户会被记为新货币。金额不变，但之后改回旧货币会被拒绝。首次启动会在日志中写明记录的货币，README 说明了如何更正错误记录。
- **多台服务器共用一个 MySQL 数据库：** 请全部停服、全部更新，再启动。仍在 4.0.0 的服务器不会为财富税记录谁上过线、谁免税，
  不检查主货币，还可能给新玩家多建一个账户。只能逐台更新时，在全部升到 5.0.0 之前请关闭财富税，也不要改动
  `config/currencies.yml`。仍在 2.0.0 的服务器必须在首次启动 5.0.0 之前全部停止。
- **JSON 存储：** 启动前请把数据文件夹中以 `.json` 结尾的副本移走，例如 `<id> - 副本.json`。文件名与文件内的 ID 不一致时，
  UltiTools 会拒绝打开该表，UltiEconomy 因此不启动。请把副本移到别处，保留原文件。
- **退回 4.0.0：** 4.0.0 会忽略新表和 `wealth-tax` 设置，仍能读取余额、国库和纸币。期间不收财富税，已收的税留在国库。它不检查主货币，
  请不要更换。使用 JSON 存储时，它遇到无法读取的余额文件也会照常启动，文件的主人可能得到第二个只有初始金额的账户。再次安装 5.0.0 且财富税开启时，可能马上就到期收税。若要撤销已收的税，或同时退回旧版 UltiTools，请还原整份备份，
  包括玩家和世界数据，不要只还原数据库。
- **SQLite：** UltiTools-API 7.8.0 默认使用 `sqlite.synchronous: NORMAL`。服务器进程崩溃不会丢失余额变动，但断电或操作系统崩溃可能
  丢失最后几次。纸币与对应的余额变动分别保存，此时两者可能对不上。若要像以前一样每次变动都落盘，请在 `plugins/UltiTools/config.yml`
  中设 `sqlite.synchronous: FULL` 并重启。
- **MySQL：** UltiTools-API 7.8.0 默认等待回复 30 秒后超时（`mysql.socketTimeout`）；使用 TLS 时，关闭该连接可能再等同样长的时间。
  MySQL 仍可能完成那次写入，因此付款或纸币操作报错后，请先核对余额，再决定是否重试或补偿玩家。

### Added

- **Wealth tax, off by default** (UltiKits/UltiEconomy#38). Set `wealth-tax.enabled: true` in `config/config.yml` to turn it on;
  `tax.enabled` must be `true` too. Every 24 hours (`wealth-tax.interval`) it moves part of each player's primary-currency cash
  plus bank into the treasury. By default nothing is taken from the first 10,000, 1% from the part up to 100,000 and 2% from
  the part above. The rates apply to every collection, so a shorter interval takes more. Cash is taken first, then bank.
  - The first collection comes one full interval after the tax is first turned on. A restart neither repeats nor postpones a
    collection, and intervals missed while the server was down are collected once. Servers sharing a database collect once
    between them and need the same `wealth-tax` settings.
  - Players seen online in the last 7 days (`wealth-tax.inactive-days`, `-1` for everyone) are taxed, whether or not they are
    online at that moment. The module only knows who was online while the tax is on: a player last online before it was first
    turned on is not taxed until they return, unless you set `-1`. Nothing is collected later for the time away.
  - Players with `ultieconomy.wealthtax.exempt` are not taxed; operators have it by default. For an offline player it counts as
    it was when they were last online with the tax on. With `inactive-days: -1`, an exempt player or operator who has not been
    online since the tax was turned on is taxed until they come online once.
  - Money notes and other currencies are not taxed. A charged player is told in chat, or at the next login.
  - A setting that cannot be used stops the tax, and the console names it. The old `tax.wealth-tax.*` keys from 2.0.0 still
    have no effect.
- **财富税，默认关闭**（UltiKits/UltiEconomy#38）。在 `config/config.yml` 中设置 `wealth-tax.enabled: true` 即可开启，`tax.enabled`
  也须为 `true`。每 24 小时（`wealth-tax.interval`）按玩家主货币的现金加银行存款收取一部分，存入国库。默认 1 万以内不收，1 万到 10 万
  的部分收 1%，10 万以上的部分收 2%。税率按每次收税计，间隔越短收得越多。先扣现金，再扣银行。
  - 首次开启后满一个间隔才第一次收税。重启不会重复收税，也不会重新计时；停服期间错过的多次只收一次。共用数据库的几台服务器合起来
    只收一次，它们的 `wealth-tax` 设置须保持一致。
  - 最近 7 天内（`wealth-tax.inactive-days`，`-1` 为所有人）上过线的玩家都会被收，收税时不必在线。模块只知道财富税开启期间谁上过线：
    首次开启前上过线、之后没有回来的玩家，在再次上线之前不收税，除非设为 `-1`。离开期间的税之后也不补收。
  - 拥有 `ultieconomy.wealthtax.exempt` 权限的玩家免税，OP 默认拥有。离线玩家按财富税开启期间最后一次在线时的情况计算。
    `inactive-days` 为 `-1` 时，开启后还没上过线的免税玩家或 OP 也会被收税，直到上线一次。
  - 纸币和其他货币不计税。被收税的玩家会在聊天栏看到金额，不在线的下次登录时看到。
  - 设置无法使用时不收税，控制台会指出是哪一项。2.0.0 遗留的 `tax.wealth-tax.*` 旧键仍然不起作用。

### Changed

- **Requires UltiTools-API 7.8.0 or later** (`api-version: 780`, raised from `710`). An older framework refuses to load
  this module, so its commands and Vault economy are unavailable until UltiTools is updated.
- `tax.enabled: false` now switches off the wealth tax as well as the transaction tax.
- A command amount with more digits than a balance can store is refused with `Invalid amount` instead of being rounded. This
  covers `/pay`, `/deposit`, `/withdraw`, `/note` and `/eco` (UltiKits/UltiEconomy#99).
- Rounding can no longer make `/pay`, `/deposit` or `/withdraw` change one balance by a noticeably different amount than the
  other. When a balance is too large to change by the amount entered, the player sees `Invalid amount` and nothing changes
  (UltiKits/UltiEconomy#93, UltiKits/UltiEconomy#102).
- A balance that really holds part of a cent is no longer rounded up on display and in placeholders: 0.196 is shown as 0.19,
  not 0.20. Other balances look the same, and stored balances are unchanged.
- Interest payments and leaderboard refreshes no longer read and write all accounts on the server thread. A run is skipped
  while the previous one is still working (UltiKits/UltiEconomy#80, UltiKits/UltiEconomy#81).
- For plugins that use this module's Java API: an own implementation of `EconomyService` must add
  `createAccountIfAbsent(UUID, String)`. Callers need no change. New methods with defaults are `addCashWithBalance`,
  `takeCashWithBalance`, `isLastChangeInvalid` and `isLastChangeBankFull`.
- **需要 UltiTools-API 7.8.0 或更高版本**（`api-version` 由 `710` 提高到 `780`）。旧框架会拒绝加载本模块，更新 UltiTools 之前，
  本模块的命令和 Vault 经济服务都不可用。
- `tax.enabled: false` 现在同时关闭交易税和财富税。
- 命令金额的位数超出余额能保存的精度时，现在提示“无效的金额”，不再自动舍入。涉及 `/pay`、`/deposit`、`/withdraw`、`/note` 和 `/eco`
  （UltiKits/UltiEconomy#99）。
- `/pay`、`/deposit`、`/withdraw` 不再因为舍入而让两边的变动金额明显不一致。余额大到无法按输入的金额增减时，玩家会看到“无效的金额”，
  双方余额都不变（UltiKits/UltiEconomy#93、UltiKits/UltiEconomy#102）。
- 余额确实带有不足一分的部分时，显示和占位符不再进位：0.196 显示为 0.19，不再是 0.20。其他余额的显示不变，存储的余额也不变。
- 发放利息和刷新排行榜不再在服务器主线程上读写全部账户。上一次还没做完时，跳过本次（UltiKits/UltiEconomy#80、
  UltiKits/UltiEconomy#81）。
- 对使用本模块 Java API 的插件：自行实现 `EconomyService` 的，须新增 `createAccountIfAbsent(UUID, String)`；只调用的无需改动。
  新增的带默认实现的方法有 `addCashWithBalance`、`takeCashWithBalance`、`isLastChangeInvalid` 和 `isLastChangeBankFull`。

### Fixed

- Changing which currency is `primary` in `config/currencies.yml` no longer mixes two currencies. The database now records which
  currency its player accounts are in, and UltiEconomy refuses to start, before changing any balance, when the primary
  currency is a different one. The console says which currency to set back. Converting accounts to another currency is not
  supported (UltiKits/UltiEconomy#72).
- **JSON storage: UltiEconomy no longer starts while a balance file cannot be read.** Before, its owner could join and get a
  second account with the starting balance. Now no file is changed and the console lists the files. Stop the server, restore
  or repair them, and start again; the balances are back. One damaged file stops the economy for the whole server until then.
  Second accounts created by earlier versions are not merged (UltiKits/UltiEconomy#112). Known limitation: treasury files are
  not checked. If a treasury file created by 2.0.0 is damaged, the treasury starts again from zero for that currency
  (UltiKits/UltiEconomy#116).
- A new installation starts again. On newer UltiTools versions (seen with 7.7.1), 4.0.0 could look for `config/currencies.yml` before it
  was created and not load (UltiKits/UltiEconomy#91).
- `/note` with a full inventory no longer takes the cash without giving a note. The player keeps the cash and is asked to make
  room (UltiKits/UltiEconomy#71).
- `/pay`, `/deposit` and `/withdraw` can now move the whole balance the player is shown, up to 100 billion. Before, they could answer
  `Insufficient balance` after purchases with decimals, because the stored balance was a tiny fraction short. Known
  limitation: `/note`, `/eco take`, `/eco treasury withdraw` and payments by other plugins through Vault can still be refused in that case, as in
  4.0.0; any smaller amount works (UltiKits/UltiEconomy#120).
- When creating or redeeming a money note ends in a database error, the player is now told that the result is unknown and to
  contact an administrator, and one log line gives the player, amount, currency and reason. Known limitation: the module does
  not find out whether the cash was changed, so the balance may not match the notes. The README explains how to check
  (UltiKits/UltiEconomy#109).
- One right-click on a plain block now redeems one money note of a held stack, not two.
- Money notes and balance changes with an amount that is not a finite number are refused, as is a change that would make a
  balance too large to store. One such balance could stop interest and leaderboards for everyone on SQLite. Rows damaged
  earlier are not repaired (UltiKits/UltiEconomy#73, UltiKits/UltiEconomy#85).
- A negative or non-finite `initial-cash` is no longer given to new players: the default (1,000 for the primary currency, 0
  for others) is used, and the console names the setting (UltiKits/UltiEconomy#90). Amounts of other currencies written as text in
  `config/currencies.yml`, such as `initial-cash: '25'`, still count as the default, but the console now warns
  (UltiKits/UltiEconomy#98).
- When two servers sharing a database create the same new player's account or wallet at once, only one is stored. Duplicates
  from earlier versions are logged when used, not merged (UltiKits/UltiEconomy#78).
- Vault, for shops and other plugins:
  - The deprecated name-based methods now use the same account as their `OfflinePlayer` versions, for a player who is online
    or in the server's player cache. Any other name is refused with `Player not found`. In offline mode the letter case must
    match (UltiKits/UltiEconomy#75).
  - Deposits and withdrawals of zero succeed for an existing account (UltiKits/UltiEconomy#74).
  - A successful payment reports the balance it wrote, and no longer ends in an error when reading the balance afterwards
    fails (UltiKits/UltiEconomy#79).
  - `createPlayerAccount` returns `true` only to the caller that created the account (UltiKits/UltiEconomy#86).
- The first transaction tax collected in a currency is no longer counted twice when the database stores the new treasury row
  but reports an error, such as a MySQL read timeout (UltiKits/UltiEconomy#108). On JSON storage, two first payments at the
  same time are both kept (UltiKits/UltiEconomy#89).
- When writing interest or transaction tax ends in a database error, the log now says that the result is unknown instead of
  saying that nothing was added. The interest line names the player, currency, balance and interest, so you can check the
  balance before crediting it by hand (UltiKits/UltiEconomy#110).
- A database error while interest re-reads a balance that changed at the same moment no longer stops that payment for the
  remaining players. That balance gets no interest this time, and the log says so.
- 在 `config/currencies.yml` 中更换 `primary` 主货币不再把两种货币混在一起。数据库现在会记录玩家账户用的是哪种货币；主货币与之不同时，
  UltiEconomy 会在改动任何余额之前拒绝启动，并在控制台说明应改回哪种货币。不支持把账户转换成另一种货币（UltiKits/UltiEconomy#72）。
- **JSON 存储：有余额文件无法读取时，UltiEconomy 不再启动。** 以前，文件的主人进服可能得到第二个只有初始金额的账户。现在不改动任何文件，
  并在控制台列出这些文件。请停服，还原或修好文件后再启动，原余额都在。在此之前，一个损坏的文件会让全服经济停用。
  旧版本已经多建的账户不会合并（UltiKits/UltiEconomy#112）。已知限制：不检查国库文件。由 2.0.0 创建的国库文件损坏时，该货币的国库会从 0
  重新记起（UltiKits/UltiEconomy#116）。
- 全新安装可以正常启动。在较新的 UltiTools 上（7.7.1 上出现过），4.0.0 可能在 `config/currencies.yml` 创建之前就读取它，导致模块不加载
  （UltiKits/UltiEconomy#91）。
- 背包已满时，`/note` 不再扣了现金却不给纸币。现金保留，并提示玩家腾出空间（UltiKits/UltiEconomy#71）。
- `/pay`、`/deposit`、`/withdraw` 现在可以用光显示出来的余额（一千亿以内）。以前在带小数的消费之后，存储的余额可能差极小的尾数，因而提示余额不足。
  已知限制：`/note`、`/eco take`、`/eco treasury withdraw` 和其他插件通过 Vault 的扣款在这种情况下仍可能被拒绝，与 4.0.0 相同；金额稍小一点即可
  （UltiKits/UltiEconomy#120）。
- 开票或兑换纸币时数据库报错，玩家现在会收到“结果无法确认、请联系管理员”的提示，日志用一行写明玩家、金额、货币和原因。已知限制：模块不会
  查明现金是否已改动，因此余额可能与纸币对不上。核对方法见 README（UltiKits/UltiEconomy#109）。
- 手持一叠纸币右键点击普通方块，一次现在只兑换一张，不再兑换两张。
- 金额不是有限数的纸币和余额变动会被拒绝，会让余额大到无法存储的变动也会被拒绝。以前在 SQLite 上，一条这样的余额就可能让所有人的利息和
  排行榜停止。此前已损坏的记录不会修复（UltiKits/UltiEconomy#73、UltiKits/UltiEconomy#85）。
- 负数或非有限数的 `initial-cash` 不再发给新玩家：改用默认值（主货币 1,000，其他货币 0），控制台会指出该设置
  （UltiKits/UltiEconomy#90）。`config/currencies.yml` 中其他货币的金额写成文本时，例如 `initial-cash: '25'`，仍按默认值处理，
  但控制台现在会警告（UltiKits/UltiEconomy#98）。
- 共用数据库的两台服务器同时为同一名新玩家创建账户或钱包时，只会保存一份。旧版本留下的重复记录在使用时写入日志，不会合并
  （UltiKits/UltiEconomy#78）。
- Vault（商店等插件使用）：
  - 已弃用的按玩家名调用的方法，现在对在线或在服务器玩家缓存中的玩家，与 `OfflinePlayer` 版本使用同一账户。其他名字会被拒绝并返回
    “玩家不存在”。离线模式下大小写必须一致（UltiKits/UltiEconomy#75）。
  - 对已有账户存取 0 会返回成功（UltiKits/UltiEconomy#74）。
  - 付款成功时返回写入后的余额；随后读取余额失败，也不再让这次付款报错（UltiKits/UltiEconomy#79）。
  - `createPlayerAccount` 只对真正创建了账户的调用方返回 `true`（UltiKits/UltiEconomy#86）。
- 数据库已存入新的国库记录却返回错误（例如 MySQL 读取超时）时，某货币的第一笔交易税不再重复计入国库（UltiKits/UltiEconomy#108）。
  使用 JSON 存储时，同时到达的两笔首次税款都会保留（UltiKits/UltiEconomy#89）。
- 写入利息或交易税时数据库报错，日志现在会说明结果未知，不再说未入账。利息日志会写明玩家、货币、原余额和利息，方便先核对余额再决定是否手工补发
  （UltiKits/UltiEconomy#110）。
- 发放利息时，若某个余额恰好被同时修改、重新读取又遇到数据库错误，不再中断其余玩家的本次利息。该余额本次不发利息，日志会说明。

## [4.0.0] - 2026-12-07

- Requires Paper 26.3, Java 25 and UltiTools-API 7.1.0 or later (`api-version: 710`). Vault remains required (tested with 1.7.3). Optional PlaceholderAPI integration requires 2.12.3 or later.
- Ships English and Chinese MiniMessage catalogues. Manually port any old `lang/` edits using [the migration table](docs/migration-6x-to-7x.md) into `plugins/UltiTools/pluginConfig/UltiTools-Economy/messages/<locale>.yml`; convert template placeholders and formatting to MiniMessage. Use `language: auto` for client locales and `fallback-language` for the console.
- Treats historical default currency names `Coins` and `金币` as translatable defaults without rewriting the configured value. Keeps custom names and their legacy `&` colours. Interest still settles on its due tick; Vault writes still return the result and balance synchronously.
- Without a recipient, built-in currency names (including Vault's singular and plural names), Vault errors, and module logs use the configured `language`; with `language: auto` they use `fallback-language`. Console command replies still use `fallback-language`.
- Legacy `&` codes in currency symbols are rendered in Adventure messages. Vault and PlaceholderAPI string results preserve the original `&` codes wherever they include a configured symbol.
- Back up before upgrading. For rollback, restore the matching pre-upgrade server, configuration, economy and player/world data; older servers cannot read item data saved on the new stack.

## [3.0.0] - 2026-10-21

### Changed

- The start-up and reload warnings no longer begin with a second `UltiEconomy: ` of their own. The framework
  already writes `[UltiTools-Economy] ` in front of every line this module logs, so a warning now reads
  `[UltiTools-Economy] tax.enabled is false in config/config.yml, …` instead of
  `[UltiTools-Economy] UltiEconomy: tax.enabled is false in config/config.yml, …`. A log filter that matched the old
  `UltiEconomy: ` text should match `[UltiTools-Economy]` instead.
  启动和重载时的警告不再自带第二个 `UltiEconomy: ` 前缀；框架已在本模块的每一行日志前写上 `[UltiTools-Economy] `。
  匹配旧 `UltiEconomy: ` 文本的日志过滤器应改为匹配 `[UltiTools-Economy]`。

- Language keys were renamed from Chinese sentences to ASCII keys (for example `economy.money.header`).
  If you customised this module's messages in your own language file -- a copy of an official file
  whose name starts with that file's language code and a hyphen (for example `lang/zh-myserver.json`),
  selected with `language: zh-myserver` in `plugins/UltiTools/config.yml` -- re-apply those edits to the new
  keys; until then each renamed message shows the text of the official language the name starts with. A copy
  whose name does not start with an official language code and a hyphen is still read, but every message
  it lacks then shows in English, with one warning. An edit made directly in an official
  language file (`lang/en.json`, `lang/zh.json`) is not kept: the framework restores the official files at
  every start and on every module reload and keeps the edited file as `.bak` (UltiKits/UltiTools-Reborn#616). A server that never
  customised messages needs no action.
- 语言键已从中文句子改为 ASCII 键（例如 `economy.money.header`）。如果你在自己的语言文件中自定义过本模块的消息——即把官方文件复制一份，文件名以该文件的语言代码加连字符开头
  （例如 `lang/zh-myserver.json`），并在 `plugins/UltiTools/config.yml` 中设置 `language: zh-myserver` 选择它——请把改动重新套到新键上；
  在此之前，改名的消息显示文件名开头那种官方语言的文本。文件名不以官方语言代码加连字符开头的副本仍会被读取，但其中缺少的消息
  都显示英文，并记录一条警告。
  直接在官方语言文件（`lang/en.json`、`lang/zh.json`）中做的修改不会保留：框架会在每次启动以及每次模块重载时恢复官方文件，并把修改过的文件
  保留为 `.bak`（UltiKits/UltiTools-Reborn#616）。从未自定义过消息的服务器无需任何操作。

- **Requires UltiTools 6.3.0.** `plugin.yml` raises `api-version` from `620` in the released 2.0.0
  to `630`. The interest payment
  and the leaderboard refresh read their intervals from `interest.interval` and
  `leaderboard.update-interval` through a framework feature added in UltiTools 6.3.0
  (UltiKits/UltiTools-Reborn#531). UltiTools 6.2.x refuses to load this module because of that
  `api-version`.
  Upgrade UltiTools to 6.3.0 or later before replacing this module's JAR.
- **需要 UltiTools 6.3.0。** `plugin.yml` 将 `api-version` 从已发布的 2.0.0 中的 `620` 提高到 `630`。
  利息发放与排行榜刷新通过 UltiTools 6.3.0 新增的框架功能
  （UltiKits/UltiTools-Reborn#531）从 `interest.interval` 与 `leaderboard.update-interval` 读取间隔。UltiTools 6.2.x
  会因该 `api-version` 拒绝加载本模块。
  请先将 UltiTools 升级到 6.3.0 或更高版本，再替换本模块的 JAR。
- `plugin.yml` now declares `identify-string: ultieconomy`, the key of this module's entry in the
  UltiCloud catalogue. The framework's update check and `/upm update` skip a module that does not
  declare it, so this module now takes part in both (UltiKits/UltiTools-Reborn#474).
- `plugin.yml` 现在声明 `identify-string: ultieconomy`，即本模块在 UltiCloud 模块目录中的条目键。框架的更新检查和
  `/upm update` 会跳过未声明该键的模块，因此本模块现在会参与两者（UltiKits/UltiTools-Reborn#474）。
- Why the released 2.0.0 carries that number (UltiKits/UltiEconomy#3). The module version follows the rule in
  UltiKits/UltiTools-Dev-Doc#7 (the version-number specification) and its criteria list in
  UltiKits/UltiTools-Dev-Doc#12: the question is what the server owner has to do after swapping the JAR,
  and raising the `api-version` floor is a MAJOR change because the owner must upgrade UltiTools first.
  The 2.0.0 JAR already referenced framework symbols that exist only from UltiTools 6.2.1
  (`DataOperator.insert` and `DataOperator.update` take `BaseDataEntity` from 6.2.1; they take
  `AbstractDataEntity` in 6.2.0), so it effectively raised the floor above the `620` its `plugin.yml`
  declared. The multi-currency additions alone (defaulted config fields, an automatically created table,
  an optional currency argument) would have been a MINOR change. The released 2.0.0 therefore keeps its
  number and is not lowered; the module version only ever increases. Version 3.0.0 raises
  `api-version` from `620` (as 2.0.0 was released) to `630`, which is a MAJOR change by the same rule.
- 已发布的 2.0.0 为何是这个版本号（UltiKits/UltiEconomy#3）。模块版本号遵循 UltiKits/UltiTools-Dev-Doc#7（版本号规范）及其在
  UltiKits/UltiTools-Dev-Doc#12 中的判据清单：看的是服主换 JAR 之后要做什么，而抬高 `api-version` 地板属于 MAJOR，
  因为服主必须先升级 UltiTools。2.0.0 的 JAR 已经引用了只存在于 UltiTools 6.2.1 起的框架符号
  （`DataOperator.insert` 与 `DataOperator.update` 自 6.2.1 起接收 `BaseDataEntity`，6.2.0 中接收 `AbstractDataEntity`），
  实际上把地板抬到了其 `plugin.yml` 所声明的 `620` 之上。仅就多货币的新增内容（带默认值的配置项、自动建表、可选的货币参数）
  本应是 MINOR。因此已发布的 2.0.0 保留其版本号，不会降回；模块版本只增不减。3.0.0 将 `api-version` 从
  `620`（2.0.0 发布时的声明）提高到 `630`，按同一规则属于 MAJOR 变更。
- **Upgrade consequence — interest may start being paid.** `interest.enabled` in
  `config/config.yml` now takes effect (UltiKits/UltiEconomy#15). Previously nothing ever scheduled
  the payment, so no interest was paid on any server whatever the key said. The shipped file said
  `interest.enabled: true` in both 1.0.0 and 2.0.0, so every server that has run either holds `true`
  unless its operator changed it — **on such a server, upgrading starts paying interest, which creates money**:
  every `interest.interval` seconds (the first payment one interval after the module loads), a player's primary-currency bank balance — the one `/bank`, `/money`, `/eco check <player>`
  and Vault show, also when `/bank <primary currency>` names it, paid once per player and not
  also on any remaining old primary-currency row (UltiKits/UltiEconomy#25) — and their bank balance in every other
  currency with `bank-enabled: true` in `config/currencies.yml` each earn `interest.rate` of itself (`0.03`, 3%, by
  default), capped per payment only when `interest.max-interest` is above 0 (`10000.0` by default;
  both `0` and `-1` mean no per-payment cap, not disabled interest)
  and never taking a balance above its bank maximum (`bank.max-balance`, or the currency's own
  `max-bank-balance`, when set above 0 — a balance already at the maximum earns nothing), and an
  online player is told in chat once the credit has been written. **If several servers share one
  database, each server with interest on pays the full rate on every balance in it: turn interest
  on for exactly one of them.** The value in the file is the one that applies. While it is `true`
  the module logs one WARNING at every boot naming the rate, the interval, the cap and the
  shared-database rule. `/ul reload UltiTools-Economy` applies a changed `interest.interval` keeping
  the payment's place in its cycle: the next payment is the last one (or, before the first, the
  module load) plus the new interval, or at once if that moment has passed — a reload never pays
  early and never postpones a payment. **The interval that applies is the one in your file.** 1.0.0
  and 2.0.0 shipped `interest.interval: 1800` (30 minutes) but nothing read it; a value your file
  holds — for example a changed `60`, which pays every minute — applies from this release, and
  `1800` is only what a file without the key gets. A value below 1 or above 107374182 refuses the
  **whole economy module** at load, naming the key — the Vault economy provider included, so every
  plugin that uses Vault loses it and `/money`, `/pay` and the other commands are unavailable, even
  while `interest.enabled` is `false` — until the value is fixed and the server restarted; at
  `/ul reload` it is not applied, the running interval is kept and a WARNING names the key. To not
  pay interest, set `interest.enabled: false` and run `/ul reload UltiTools-Economy`; the switch is
  read at every payment, so the next one is skipped. The declared default and the shipped file now
  say `false`, which reaches only a file that does not hold the key yet.
- **升级后果——可能开始发放利息。** `config/config.yml` 中的 `interest.enabled` 现在生效
  （UltiKits/UltiEconomy#15）。此前从未有任何代码调度利息发放，因此无论该键如何设置，任何服务器上都从未发放过利息。
  1.0.0 与 2.0.0 的出厂文件都写的是 `interest.enabled: true`，所以所有运行过其中任一版本的服务器，除非运维改过，文件里都是 `true`——
  **这样的服务器升级后开始发放利息，这会凭空产生货币**：每 `interest.interval` 秒（模块加载后满一个间隔首次发放），
  玩家的主货币银行余额——即 `/bank`、`/money`、`/eco check <玩家>` 与 Vault 显示的那一个，`/bank <主货币>` 显示的也是它；
  每名玩家只计一次，不会再对任何残留的旧主货币记录重复计息（UltiKits/UltiEconomy#25）——以及其在 `config/currencies.yml`
  中其他所有 `bank-enabled: true` 货币的银行余额，各自获得其自身
  `interest.rate`（默认 `0.03`，即 3%）的利息，仅在 `interest.max-interest` 大于 0 时按其限制单次利息（默认 `10000.0`；
  `0` 与 `-1` 均表示不设单次上限，而不是停发利息），
  且不会使余额超过其银行上限（`bank.max-balance`，或该货币自己的 `max-bank-balance`，大于 0 时生效——已达上限的余额不再获得利息），
  利息写入成功后在线玩家才会收到聊天提示。**若多台服务器共用同一个数据库，每台开启利息的服务器都会对其中每个余额按全额利率发放：
  请只在其中一台上开启利息。** 以文件中的值为准。该值为 `true` 时，本模块每次启动都会记录一条 WARNING，点名利率、间隔、上限与共用数据库的规则。
  `/ul reload UltiTools-Economy` 会应用修改后的 `interest.interval` 并保持发放节拍：下一次发放 = 上一次发放（首次发放前则为模块加载时刻）
  加新间隔，若该时刻已过则立即发放——重载既不会提前发放，也不会推迟发放。**生效的是你文件里的间隔。** 1.0.0 与 2.0.0 出厂写的是
  `interest.interval: 1800`（30 分钟），但从未被读取；你文件中的值——例如改过的 `60`，即每分钟发放一次——自本版本起生效，
  `1800` 只是缺少该键的文件得到的值。小于 1 或大于 107374182 的值在加载时使**整个经济模块**拒载并点名该键——包括 Vault 经济提供者，
  所有使用 Vault 的插件都会失去它，`/money`、`/pay` 等命令也不可用，即使 `interest.enabled` 为 `false` 也是如此——直到修正该值并重启服务器；
  在 `/ul reload` 时则不生效，保留正在使用的间隔并记录一条点名该键的 WARNING。
  若不想发放利息，请设置 `interest.enabled: false` 并执行 `/ul reload UltiTools-Economy`；该开关在每次发放时读取，
  下一次发放即被跳过。声明默认值与出厂文件现均为 `false`，只影响尚未包含该键的文件。
- **Upgrade consequence — the transfer tax may stop.** `tax.enabled` in `config/config.yml` now
  takes effect, as the master switch over all taxation: while it is `false`, `/pay` takes no
  transaction tax and nothing is paid into the treasury, whatever `tax.transaction-tax.*` says
  (UltiKits/UltiEconomy#16). Previously nothing read it, and a transfer was taxed at
  `tax.transaction-tax.rate` (5% by default) whenever `tax.transaction-tax.enabled` was true. The
  key is not in the shipped file, and the framework writes a missing key into the operator's file
  with its declared default on first boot; that default was `false` in 2.0.0, the release that
  added the tax settings, so every server that has run 2.0.0 holds `tax.enabled: false` unless its
  operator changed it — **on such a server, upgrading stops the transfer tax.** The value in the file is the one that applies. While
  it is `false` the module logs one WARNING at every boot saying so. To keep taxing transfers, set
  `tax.enabled: true` and run `/ul reload UltiTools-Economy`; the switch is read at every transfer.
  The declared default is now `true`, which reaches only a file that does not hold the key yet.
- **升级后果——转账税可能停止征收。** `config/config.yml` 中的 `tax.enabled` 现在生效，作为全部税收的总开关：
  其为 `false` 时，`/pay` 不收取交易税，也不向国库存入任何金额，无论 `tax.transaction-tax.*` 如何设置
  （UltiKits/UltiEconomy#16）。此前没有任何代码读取该键，只要 `tax.transaction-tax.enabled` 为 true，
  转账就按 `tax.transaction-tax.rate`（默认 5%）征税。该键不在出厂文件中，而框架会在首次启动时把缺失的键按
  其声明默认值写入运维的文件；在加入税收设置的 2.0.0 版本中，该默认值为 `false`，因此所有运行过 2.0.0 的服务器，
  除非运维改过，文件里都是 `tax.enabled: false`——**这样的服务器升级后，转账税停止征收。** 以文件中的值为准。该值为 `false` 时，
  本模块每次启动都会记录一条 WARNING 说明这一点。若要继续对转账征税，请设置 `tax.enabled: true` 并执行
  `/ul reload UltiTools-Economy`；该开关在每次转账时读取。声明默认值现为 `true`，只影响尚未包含该键的文件。

- **The primary currency now has one wallet** (UltiKits/UltiEconomy#25). Since 2.0.0 every player
  also had a second primary-currency wallet, credited with its own starting amount when they first
  joined. The commands and placeholders that name the currency — `/money coins`, `/bank coins`,
  `/pay <player> <amount> coins`, `/deposit <amount> coins`, `/withdraw <amount> coins`,
  `/eco give|take|set|check <player> … coins`, `/note <amount> coins`, `%ultieconomy_coins_*%` and the
  `coins` leaderboard — used that second wallet, while Vault, `/money`, `/pay` and `/bank` used the
  account wallet. All of them now use the account wallet, and a player joining for the first time is
  given `initial-cash` once. The primary currency's starting cash, bank switch (for deposits and
  withdrawals alike), minimum deposit and maximum bank balance are read from `config/config.yml`; the primary entry's `initial-cash`,
  `bank-enabled`, `min-deposit` and `max-bank-balance` in `config/currencies.yml` are no longer read
  (its display name and symbol also come from `config/config.yml`'s `currency-name` and
  `currency-symbol`, not that entry's `display-name` and `symbol`). Every other currency keeps its own wallet.
- **主货币现在只有一个钱包**（UltiKits/UltiEconomy#25）。自 2.0.0 起，每位玩家还有第二个主货币钱包，首次进服时按其自身的
  初始金额入账。带货币名的命令与占位符——`/money coins`、`/bank coins`、`/pay <玩家> <金额> coins`、`/deposit <金额> coins`、
  `/withdraw <金额> coins`、`/eco give|take|set|check <玩家> … coins`、`/note <金额> coins`、`%ultieconomy_coins_*%` 以及
  `coins` 排行榜——使用的是这第二个钱包，而 Vault、`/money`、`/pay`、`/bank` 使用账户钱包。现在它们全部使用账户钱包，
  新玩家首次进服只获得一次 `initial-cash`。主货币的初始金额、银行开关（存款与取款都受其约束）、最低存款与银行上限读取 `config/config.yml`；
  `config/currencies.yml` 中主货币条目的 `initial-cash`、`bank-enabled`、`min-deposit`、`max-bank-balance` 不再被读取
  （显示名称和符号也取自 `config/config.yml` 的 `currency-name` 与 `currency-symbol`，而非该条目的 `display-name` 与 `symbol`）。
  其他货币仍各自拥有独立的钱包。

- **Upgrade consequence — the second wallet is merged where possible** (UltiKits/UltiEconomy#25). On the first
  start after upgrading, before anything can read or move a balance, the module attempts to add each
  player's second primary-currency wallet to their account wallet — its cash to their cash, its bank
  balance to their bank balance — and removes each successfully merged second wallet. If the sum cannot
  be stored exactly, nothing is moved for that player: a warning is logged and the second wallet is
  kept for an operator to settle. The module still starts, and primary-currency commands and Vault
  use the account wallet, not the unmerged second wallet. The server log gets one line per merged
  player with the amounts and the new balances, and one total line including the unmerged count.
  A later start can still find unmerged wallets; it finds nothing to merge only if none remain. Nobody's
  balance goes down: an amount below zero in a second wallet (which no command of this module can
  produce) is not taken from the account, and is logged. A merged bank balance may end above
  `bank.max-balance`; deposits and interest then stop at the cap as before. **Known trade-off:** the
  starting amount 2.0.0 credited a second time stays in circulation — on a 103-player test server,
  103,588.95 was merged, 101,000 of it untouched duplicated starting amounts. If storage fails during
  the merge, the module does not start (so no balance changes); fix storage and restart, and the merge
  resumes without adding anything twice. Stopping the server at any point during the merge is safe on
  SQLite and MySQL; on JSON storage it is safe too, except that a stop while a player's file is being
  rewritten can leave that one file unreadable, which the JSON storage risks at every save. **Servers that
  share one database** can be started together: one of them runs the merge — it takes a claim, a row
  in a new table `economy_wallet_merge_claim` that it removes when the merge is done — and the others
  wait for it, logging every 10 seconds that they are waiting, then start without merging anything
  again. If the server running the merge stops in the middle, the next one takes the claim over
  after 30 seconds and finishes the merge without adding anything twice. Stop every server still
  running 2.0.0 before starting the first upgraded one, and never run 2.0.0 against that database
  again — a 2.0.0 server gives each joining player a new second wallet, which the next start would
  merge as more money, and it takes no part in the claim. JSON storage cannot be shared by two
  servers at all (each keeps its own copy of the records). While a player's merge is in progress,
  their second-wallet rows carry a `currency_id` starting with `~merging-into-account.marker:`, which
  no currency can have (a `.` in a `currencies.yml` key nests the key).
- **升级后果——第二钱包在可合并时并入**（UltiKits/UltiEconomy#25）。升级后首次启动时，在任何余额可以被读取或变动之前，模块会尝试将每位玩家的
  第二个主货币钱包并入其账户钱包——现金并入现金，存款并入存款——成功合并的第二钱包随后删除。若总和无法被精确存储，该玩家的金额不会被转移：
  模块记录警告，保留第二钱包等待运维处理。模块仍会启动，主货币命令与 Vault 使用账户钱包，而非未合并的第二钱包。
  服务器日志为每位被合并的玩家记录一行（含金额与合并后余额），并记录包含未合并人数的一行总计。
  之后的启动仍可能发现未合并的钱包；只有没有残留时才无内容可合并。没有人的余额会减少：第二钱包中低于零的金额（本模块的任何命令都无法产生）不会从账户扣除，
  并会记入日志。合并后的存款可能高于 `bank.max-balance`；此后存款与利息照旧在上限处停止。**已知取舍：** 2.0.0 重复发放的初始金额会继续流通——
  在一台 103 名玩家的测试服务器上，共并入 103,588.95，其中 101,000 是从未动用的重复初始金额。若合并过程中存储出错，模块不会启动
  （因此任何余额都不会变化）；修复存储后重启，合并会从中断处继续，不会重复并入。使用 SQLite 与 MySQL 时，
  在合并过程中的任何时刻停止服务器都是安全的；使用 JSON 存储时同样安全，只是在某个玩家的文件正被改写时停止，可能使该文件无法读取——
  这是 JSON 存储每次保存都存在的风险。**多台服务器共用一个数据库时**可以同时启动：其中一台执行合并——它先取得认领，即新表
  `economy_wallet_merge_claim` 中的一行，合并完成后由它删除——其余服务器等待它完成（每 10 秒记录一次正在等待），随后启动且不再重复合并。
  若执行合并的服务器中途停止，下一台服务器会在 30 秒后接手认领并完成合并，不会重复并入。启动第一台升级后的服务器之前，
  请停止所有仍在运行 2.0.0 的服务器，此后也不要再让 2.0.0 连接该数据库——2.0.0 服务器会给每位进服玩家新建一个第二钱包，
  下次启动时会被当作更多的钱并入，而且它不参与认领。JSON 存储根本无法由两台服务器共用（每台服务器各自保留一份记录副本）。
  某位玩家的合并进行期间，其第二钱包记录的 `currency_id` 以 `~merging-into-account.marker:` 开头；任何货币都不可能使用这样的 ID
  （`currencies.yml` 中键名里的 `.` 会使该键成为嵌套键）。

- When `config/currencies.yml` gives the primary currency an `initial-cash`, `bank-enabled`,
  `min-deposit` or `max-bank-balance` different from `config/config.yml`'s `initial-cash`,
  `bank.enabled`, `bank.min-deposit` or `bank.max-balance`, a WARNING at startup names both files,
  both keys and both values, and says that the `config.yml` value applies (UltiKits/UltiEconomy#25).
- 当 `config/currencies.yml` 中主货币的 `initial-cash`、`bank-enabled`、`min-deposit` 或 `max-bank-balance` 与
  `config/config.yml` 的 `initial-cash`、`bank.enabled`、`bank.min-deposit` 或 `bank.max-balance` 不一致时，启动时会记录一条
  WARNING，写明两个文件、两个键与两个值，并说明以 `config.yml` 的值为准（UltiKits/UltiEconomy#25）。

### Removed

- `leaderboard.display-count` is removed from `config.yml`. Nothing ever read it: no command or
  placeholder shows a fixed number of leaderboard entries, and each top-N placeholder
  (`%ultieconomy_top_name_<N>%`, `%ultieconomy_top_balance_<N>%`) names its own N. A `config.yml` that
  still holds it gets one warning at start-up saying it no longer has any effect and can be deleted;
  the file is not changed (UltiKits/UltiEconomy#36).
- 从 `config.yml` 删除 `leaderboard.display-count`。它从未被读取：没有任何命令或变量显示固定数量的排行榜条目，每个前 N 名
  变量（`%ultieconomy_top_name_<N>%`、`%ultieconomy_top_balance_<N>%`）都自己指定 N。仍含有该键的 `config.yml` 会在启动时
  给出一条警告，说明它已不再起作用、可以删除；文件不会被修改（UltiKits/UltiEconomy#36）。

- The wealth tax's settings `tax.wealth-tax.enabled`, `tax.wealth-tax.interval` and
  `tax.wealth-tax.exempt-permission` are removed. The wealth tax never collected anything: nothing
  scheduled it, nothing took money, and no setting defined its brackets. A `config.yml` that still holds
  one of them gets one warning per key at start-up saying it no longer has any effect and can be
  deleted; the file is not changed. Implementing a wealth tax is a feature request for a later version
  (UltiKits/UltiEconomy#38; maintainer decision 2026-09-29, UltiKits/UltiEconomy#27).
- 删除财富税的设置 `tax.wealth-tax.enabled`、`tax.wealth-tax.interval` 和 `tax.wealth-tax.exempt-permission`。财富税
  从未收取过任何税款：从未被调度、从未扣款，也没有定义税率档位的设置。仍含有这些键的 `config.yml` 会在启动时每个键给出一条
  警告，说明它已不再起作用、可以删除；文件不会被修改。财富税本身作为功能请求排到以后的版本（UltiKits/UltiEconomy#38；
  维护者 2026-09-29 的决定，UltiKits/UltiEconomy#27）。

### Fixed

- A balance change that gives up because another server kept changing the row now replies "The balance
  is being changed on another server right now; please try again." (`/pay`, `/deposit`, `/withdraw`,
  `/note` and redeeming a note, which is kept, `/eco give`/`take`/`set`, `/eco treasury withdraw`, and Vault as `FAILURE`) instead of
  "insufficient funds". A transfer whose credit throws a storage error after the sender was debited now
  refunds the sender, like a refused credit; if the refund cannot be written either, one error line names
  both players, the amount and the currency so an operator can restore it. A storage error while adding a
  completed transfer's tax to the treasury is logged instead of reported as a failed transfer. Known
  limitation: a server stopping between a transfer's debit and its credit can lose that amount
  (UltiKits/UltiEconomy#44). MariaDB is untested for these conditional writes (UltiKits/UltiEconomy#41).
- 因其他服务器持续修改而放弃的余额变动，现在提示「该余额正在被另一台服务器修改，请稍后再试」（`/pay`、`/deposit`、`/withdraw`、
  `/note` 及兑换纸币（纸币保留）、`/eco give`/`take`/`set`、`/eco treasury withdraw`，Vault 返回 `FAILURE`），而不是「余额不足」。转账在扣除发送方后、接收方
  写入抛出存储错误时，现在也会退款；若退款也无法写入，会记录一条错误日志，写明双方玩家、金额和货币，便于管理员手动恢复。已完成转账的
  税款存入国库时出现存储错误，会记录日志而不是报告转账失败。已知限制：转账扣款后、入账前服务器中止可能丢失该笔金额
  （UltiKits/UltiEconomy#44）。这些条件写入未在 MariaDB 上测试（UltiKits/UltiEconomy#41）。

- Servers that share one database no longer overwrite each other's balance changes. Every cash, bank
  and treasury change — `/pay`, `/deposit`, `/withdraw`, `/eco give`/`take`/`set`, Vault, money notes,
  interest, the transfer tax and `/eco treasury withdraw` — now applies only if the balance is still the
  value this server read; otherwise it reads again and decides again, up to three times, and then fails
  the way a failed write already did (the change is reported as not made and logged; a transfer whose
  receiver cannot be credited refunds the sender). Two servers making the first tax deposit of a
  currency now create one treasury row. Before, the second server's write replaced the first server's
  change, creating or destroying money (UltiKits/UltiEconomy#41).
- 多台服务器共用一个数据库时，不再互相覆盖余额变动。所有现金、银行和国库变动——`/pay`、`/deposit`、`/withdraw`、
  `/eco give`/`take`/`set`、Vault、纸币、利息、交易税以及 `/eco treasury withdraw`——现在只在余额仍是本服读到的值时才生效，否则重新
  读取再决定，最多三次，之后按原有的写入失败方式处理（报告未完成并记录日志；无法给接收方入账的转账会退还发送方）。两台服务器同时为
  某货币首次存入交易税时只会创建一条国库记录。此前后写入的服务器会覆盖先写入的修改，凭空增减货币（UltiKits/UltiEconomy#41）。

- A money note whose currency has been removed from `config/currencies.yml` is now refused by design,
  by `/note redeem` and by right-clicking it: nothing is credited, the player keeps the note and is told
  the currency no longer exists, and the console logs one warning naming the player, the value and the
  currency. Adding the currency back makes such notes redeemable again. Before, a player who still had a
  wallet for that currency redeemed the note into it — the note was consumed and the money went into a
  wallet no command shows (UltiKits/UltiEconomy#37).
- 货币已从 `config/currencies.yml` 删除的纸币，现在按设计拒绝兑换（`/note redeem` 与右键均如此）：不入账，玩家保留纸币并收到该货币已
  不存在的提示，控制台记录一条警告，写明玩家、面值和货币。把该货币加回后可再次兑换。此前仍持有该货币钱包的玩家会兑换成功——纸币被消耗，
  钱进入一个任何命令都看不到的钱包（UltiKits/UltiEconomy#37）。

- A balance or treasury change whose stored row another writer removed after it was read is now a
  failure on every storage type, as a failed write already was: the change is logged as failed (`... The
  stored row no longer exists ...`) and reported as not made — a `/pay` whose sender row is gone credits
  nobody, one whose receiver row is gone writes the sender's money back, and `/eco treasury withdraw`
  says the withdrawal failed. A transfer tax whose treasury row is gone is stored in a new treasury row
  instead of being lost. Before, these writes wrote nothing and counted as made (UltiKits/UltiEconomy#42).
- 余额或国库变动若在读取后对应记录被其他写入方删除，现在在所有存储类型上都按失败处理（与写入失败一致）：记录失败日志
  （「数据库中已没有这条记录」），并报告未完成——发送方记录已不存在的 `/pay` 不会给任何人入账，接收方记录已不存在时会把发送方的钱
  写回，`/eco treasury withdraw` 会报告取款失败。国库记录已不存在时，交易税会存入一条新的国库记录而不是丢失。此前这些写入什么都
  没写却被当作成功（UltiKits/UltiEconomy#42）。

- The one-time wallet merge on servers that share one database can no longer add a player's second
  wallet twice or undo a later change to their account when the server merging stalls for longer than
  the 30-second takeover and then resumes while the server that took over is merging: every account
  and second-wallet write now applies only if the row still holds what the merge read, and otherwise
  the merge reads again and decides again; an account the merge creates gets an id derived from
  the player's UUID, which the database admits once per player, so it cannot be created twice
  (UltiKits/UltiEconomy#39).
- 多台服务器共用一个数据库时，一次性钱包合并在负责合并的服务器卡住超过 30 秒的接手时间、又在接手的服务器合并期间继续执行时，
  不会再把玩家的第二钱包加两次，也不会撤销之后对账户的修改：每次写账户和第二钱包记录都只在记录仍是合并读到的值时才生效，
  否则重新读取再决定；合并新建的账户使用由玩家 UUID 推导的唯一 id，数据库只接受一次，不会被创建两次
  （UltiKits/UltiEconomy#39）。

- `bank.max-balance` in `config.yml`, and each non-primary currency's `max-bank-balance` in
  `currencies.yml`, must now be `-1` (no cap) or above 0. Any other value (`0`, another negative, `.inf`)
  is not used: there is no cap (`-1`), and a warning names the key, the value as written and the
  default — for `config.yml` at start-up and after every reload, for `currencies.yml` at start-up.
  Before, `0` and every negative silently meant "no cap" too, although the setting documented only
  `-1`, so writing `0` to mean "no bank deposits" gave an unlimited bank (UltiKits/UltiEconomy#35).
- `config.yml` 的 `bank.max-balance` 以及 `currencies.yml` 中每种非主货币的 `max-bank-balance` 现在必须为 `-1`（不设
  上限）或大于 0。其他值（`0`、其他负数、`.inf`）不会被使用：不设上限（`-1`），并发出警告写明配置项、原值和默认值——
  `config.yml` 在启动和每次重载后检查，`currencies.yml` 在启动时检查。此前 `0` 和所有负数也悄悄表示「不设上限」，而注释只写了
  `-1`，因此写 `0` 想表示「禁止存款」实际上得到的是无上限的银行（UltiKits/UltiEconomy#35）。

- An interest payment whose bank balance row another writer removed after the payment read it is now
  reported as not credited on every storage type: the failure is logged (`Interest payment: failed to
  write a bank balance, it was not credited: The stored balance row no longer exists ...`), the
  balance is not changed and the player is not told they were paid. Before, only the JSON backend
  reported it; on SQLite and MySQL the payment counted as made (UltiKits/UltiEconomy#40).
- 利息发放读取某条银行余额记录后，若该记录已被其他写入方删除，现在在所有存储类型上都报告为未入账：记录失败日志
  （原因为「数据库中已没有这条余额记录」），余额不变，也不会告诉玩家利息已到账。此前只有 JSON 后端会报告；SQLite 和
  MySQL 上会当作已发放（UltiKits/UltiEconomy#40）。

- `tax.transaction-tax.rate` outside 0 to 1 is no longer used: the default 0.05 applies, with a warning
  naming the key, the value as written and the default, at start-up and after every reload. A negative
  rate credited the recipient more than the payer paid, and a rate above 1 credited a negative amount.
- `tax.transaction-tax.rate` 超出 0 到 1 的值不再使用：改用默认值 0.05，并在启动和每次重载后发出警告，写明键名、所写的值和
  默认值。此前负税率会让收款人收到比付款人付出更多的钱，大于 1 的税率则让收款人收到负数金额。
- The primary currency's name and symbol now come from `config.yml` (`currency-name`, `currency-symbol`)
  everywhere: Vault, `/eco treasury` and every other place that shows them. The primary entry of
  `currencies.yml` follows it; a different `display-name` or `symbol` written there is reported at
  start-up. While `currency-name` is still the shipped `Coins`, it is written in the server's language
  (`金币` under `language: zh`). Previously the two files were read by different paths and a rename in
  one showed up in only half of the output (UltiKits/UltiEconomy#32).
- 主货币的名称和符号现在一律取自 `config.yml`（`currency-name`、`currency-symbol`）：Vault、`/eco treasury` 以及所有
  显示它们的地方都是如此。`currencies.yml` 中主货币那一条跟随它，若在那里写了不同的 `display-name` 或 `symbol`，启动
  时会发出警告。`currency-name` 仍为出厂的 `Coins` 时，会按服务器语言写入（`language: zh` 下为 `金币`）。此前两个文件由
  不同代码路径读取，只改其中一个只会影响一半的输出（UltiKits/UltiEconomy#32）。
- `interest.rate` must now be from 0 to 1 and `interest.max-interest` must be -1 or at least 0.
  Both `0` and `-1` mean no per-payment cap; only a positive value caps the payment. To stop paying
  interest, set `interest.enabled: false` and run `/ul reload UltiTools-Economy`.
  A value outside its range is not used: the default (`0.03`, `10000`) is, with a warning naming the
  key, the value as written and the default, at start-up and after every reload. Previously any value
  was used, so a typo such as `rate: 3` paid 300% per payment (UltiKits/UltiEconomy#29).
- `interest.rate` 现在必须在 0 到 1 之间，`interest.max-interest` 必须为 -1 或不小于 0。
  `0` 与 `-1` 均表示不设单次上限；只有正值会限制单次利息。要停发利息，请设置 `interest.enabled: false` 并执行 `/ul reload UltiTools-Economy`。
  超出范围的值不会被使用，而是改用默认值（`0.03`、`10000`），并在启动与每次重载后发出警告，写明配置项、原值和默认值。此前任何值都会被
  直接使用，`rate: 3` 这样的笔误会让每次付息 300%（UltiKits/UltiEconomy#29）。
- Unloading this module (`/upm uninstall UltiTools-Economy`) now also unregisters its PlaceholderAPI
  expansion; `%ultieconomy_...%` placeholders used to keep answering from the unloaded module until a
  restart (UltiKits/UltiEconomy#23).
- 卸载本模块（`/upm uninstall UltiTools-Economy`）现在也会注销其 PlaceholderAPI 扩展；此前 `%ultieconomy_...%` 变量会在
  重启前一直由已卸载的模块应答（UltiKits/UltiEconomy#23）。
- A server without PlaceholderAPI no longer logs a class-load error for this module's placeholder
  expansion at every start: the expansion is loaded only after the module has checked that
  PlaceholderAPI is installed (UltiKits/UltiEconomy#20).
- 未安装 PlaceholderAPI 的服务器不再在每次启动时为本模块的变量扩展记录类加载错误：扩展只在确认已安装 PlaceholderAPI
  之后才加载（UltiKits/UltiEconomy#20）。
- `tax.transaction-tax.exempt-permission` now works: a player holding it (`ultieconomy.tax.exempt` by
  default) pays no transaction tax on `/pay`; it used to be declared but never checked
  (UltiKits/UltiEconomy#26).
- `tax.transaction-tax.exempt-permission` 现在生效：持有该权限（默认 `ultieconomy.tax.exempt`）的玩家使用 `/pay` 时不再
  缴纳交易税；此前该配置项只有声明、从未检查（UltiKits/UltiEconomy#26）。
- `/pay` now tells both players the amount the receiver was actually credited, after transaction tax
  (for example `$95.00` for `/pay <player> 100` at the shipped 5% rate); it used to quote the amount
  sent (UltiKits/UltiEconomy#18).
- `/pay` 现在告诉双方收款人扣税后实际到账的金额（例如默认税率 5% 时 `/pay <玩家> 100` 显示 `$95.00`）；此前显示的是
  发出的金额（UltiKits/UltiEconomy#18）。
- `/deposit`, `/withdraw` and `/pay` with a currency name now refuse a currency that does not exist,
  saying so (`Currency not found`), before any balance is touched; they used to answer with the
  generic insufficient-balance line (UltiKits/UltiEconomy#13).
- 带货币名的 `/deposit`、`/withdraw`、`/pay` 现在会在动用任何余额之前拒绝不存在的货币，并如实提示“货币不存在”；
  此前回复的是通用的余额不足提示（UltiKits/UltiEconomy#13）。
- `language: en` now applies to the command messages that showed their Chinese source text in every
  language because their keys were missing from both language files: the `/money` and `/bank`
  balance lines, the `/pay`, `/deposit` and `/withdraw` success lines, the `/eco give`, `take`, `set`
  and `check` lines, the primary-currency interest notification, and the `/bank`, `/deposit`,
  `/withdraw`, `/pay` and `/money` help and command descriptions, and the `/eco` and `/note` command
  descriptions (UltiKits/UltiEconomy#14).
  `language: zh` now also applies to text that was fixed English: the six help headers
  (`=== UltiEconomy Bank ===` and the rest), a money note's name and lore (`[Money Note] …`,
  `Currency:`, `Value:`, `Created by:`), the two startup warnings about `interest.enabled` and
  `tax.enabled`, three console errors (a failed account, balance or interest write), and the messages
  the Vault bridge returns when a withdrawal or deposit fails, which shop plugins show to the player.
  English wording is unchanged, except that `/pay` to yourself now answers `You cannot pay yourself`
  instead of `Invalid amount`. A money note made before this change keeps the name it was made with; notes
  are recognised by their stored data, not their name, so old and new notes both redeem.
- `language: en` 现在对以下命令消息生效（它们的键在两份语言文件中都缺失，因此在任何语言下都显示中文源文本）：`/money` 与
  `/bank` 的余额行，`/pay`、`/deposit`、`/withdraw` 的成功提示，`/eco give`、`take`、`set`、`check` 的提示，主货币利息到账通知，
  以及 `/bank`、`/deposit`、`/withdraw`、`/pay`、`/money` 的帮助与命令描述和 `/eco`、`/note` 的命令描述（UltiKits/UltiEconomy#14）。`language: zh` 现在也对
  原先写死为英文的文本生效：六个帮助标题（`=== UltiEconomy Bank ===` 等）、纸币的名称与说明、`interest.enabled` 与
  `tax.enabled` 的两条启动警告、三条控制台错误（账户、余额或利息写入失败），以及 Vault 接口在扣款或存款失败时返回的消息
  （商店插件会把它显示给玩家）。英文措辞不变，唯一例外是向自己 `/pay` 时现在提示“不能向自己转账”，而不是“无效的金额”。改动前制作的纸币保留原名称；
  纸币按存储的数据识别而非名称，新旧纸币都能兑换。

- The wealth leaderboard is now refreshed: once as soon as the module loads, then every
  `leaderboard.update-interval` seconds — the value in your file; 1.0.0 and 2.0.0 shipped `60` but
  nothing read it, and `60` is only what a file without the key gets. `/ul reload` applies a change.
  A value below 1 or above 107374182 refuses the whole economy module at load, the Vault provider
  included, until it is fixed; at reload it is ignored with a WARNING.
  Previously nothing refreshed it, so `%ultieconomy_rank%` and `%ultieconomy_<currency>_rank%` always
  returned `-`, `%ultieconomy_top_name_<N>%` always `-` and `%ultieconomy_top_balance_<N>%` always
  `0.00`, whatever the players' balances (UltiKits/UltiEconomy#15).
- 财富排行榜现在会刷新：模块加载后立即刷新一次，之后每 `leaderboard.update-interval` 秒一次（默认 60；`/ul reload` 生效，
  小于 1 或大于 107374182 的值在加载时使整个经济模块（包括 Vault 提供者）拒载直到修正，在重载时不生效并记录 WARNING；
  生效的是你文件里的值，1.0.0 与 2.0.0 出厂写的 `60` 从未被读取，`60` 只是缺少该键的文件得到的值）。此前从未刷新，因此无论玩家余额如何，
  `%ultieconomy_rank%` 与 `%ultieconomy_<currency>_rank%` 始终返回 `-`，`%ultieconomy_top_name_<N>%` 始终为 `-`，
  `%ultieconomy_top_balance_<N>%` 始终为 `0.00`（UltiKits/UltiEconomy#15）。
- `/upm uninstall UltiTools-Economy` now runs the framework's own command and listener cleanup,
  right after this module's own cleanup work (removing its Vault economy provider from Bukkit's
  services manager, unchanged): after it, the module's commands are really removed and its listeners
  stop firing; previously both stayed active until the server restarted (UltiKits/UltiEconomy#22).
  Reload is unaffected: this module never replaced the framework's reload method.
- `/upm uninstall UltiTools-Economy` 现在会在本模块自身的清理工作（从 Bukkit 服务管理器移除其 Vault 经济提供者，
  行为不变）之后，执行框架自身的命令与监听器清理：执行后，本模块的命令会被真正移除，其监听器也不再触发；此前两者都会
  保持生效，直到服务器重启（UltiKits/UltiEconomy#22）。重载不受影响：本模块从未替换框架的重载方法。
