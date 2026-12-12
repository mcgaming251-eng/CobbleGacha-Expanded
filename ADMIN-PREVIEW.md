# CobbleGacha 3.1 admin preview 15

Use the JAR for your loader on Minecraft 1.21.1 with Java 21 and the usual Cobblemon dependencies. The web panel and PostgreSQL support run on dedicated servers. Each feature is opt-in. Existing installations keep using their world-local JSON wallets unless you configure PostgreSQL.

## Web admin

1. Open `config/cobblegacha/server-admin.properties` after the first dedicated server startup, or use [the example](server-admin.properties.example).
2. Set `web.enabled=true`. The default web port is `8765`. Use a different web port for each server on the same host.
3. Set `COBBLEGACHA_WEB_TOKEN` in the server process environment. Use a randomly generated secret, for example the output of `openssl rand -hex 32`. Restart the server.
4. Open `http://127.0.0.1:8765`, choose **Use recovery token instead**, and enter the token. From your own computer, forward the port through SSH and open the same URL locally. For example, use `ssh -N -L 8765:127.0.0.1:8765 user@minecraft-host`.

The panel has separate Overview, Banners, Player Banks, Shop & Economy, Quests, Pity & Wishes, Potential Prism, Chest Loot, Network, Accounts and Activity sections. It starts/stops limited banners, manages banks and rankings, and edits validated settings through forms. Each panel controls the server that hosts it; settings marked **Shared network** affect participating servers. Everyone with its recovery token or an enabled admin account has full panel access. Browser tabs keep the current authorization in memory until sign-out or reload.

### Username and password sign-in

1. On first setup, sign in using the existing recovery token.
2. Open **Accounts → Create or update an admin**.
3. Enter a username (3–32 letters, numbers, dots, underscores or hyphens) and a password (12–128 characters), confirm the password, and leave **Account enabled** on.
4. Select **Review account**, enter a reason and apply. Sign out, switch to username/password mode and sign in with the account you created.

Use **Edit** to change a password or enable/disable an account. Leave the new-password fields blank to retain an existing password. Accounts have full admin access, are local to this server, and are not synced by SQL. Create them separately on each server you administer. No default username/password is created. Keep at least one enabled account; the panel rejects removing or disabling the last one.

Password records are stored in `config/cobblegacha/web-admin-users.json` as salted PBKDF2-HMAC-SHA256 hashes with 600,000 iterations ([OWASP guidance](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html#pbkdf2)). Plaintext passwords are not saved or returned by the account API. Account changes/reasons are recorded separately in `web-admin-security.jsonl`, with one rotated previous file retained. Back up/protect the user file with the rest of the server configuration; manage passwords through the panel instead of manually editing hashes.

Named sessions expire after eight hours, end at server restart, and are revoked by sign-out, account changes or password changes. Five failed password attempts from one source within a minute temporarily block further attempts from that source. If you change your own account, sign in again. The recovery token remains available for forgotten passwords. Once at least one enabled account exists, the panel can also start without a recovery-token environment value; restoring that value and restarting restores recovery access. Remote access should use the SSH tunnel or a properly secured HTTPS proxy rather than exposing raw HTTP credentials.

### Admin workspace controls

- **Overview:** live banners, quest/offer counts, SQL health and recent settings activity.
- **Banners:** searchable cards with active/inactive filters and reviewed start/stop controls. Full banner creation and reward-pool artwork editing remain in-game.
- **Player Banks:** search known players by name/UUID, select any of the seven currencies, review Add/Remove/Set changes, and see observed 50/50 and early-legendary rates. Public rankings can be toggled separately.
- **Shop & Economy:** automatic offer settings, eight wish-offer price/limit controls, shared budgets/refresh cycles, and custom item/Pokémon offer editing.
- **Quests:** quest definitions, objective types, conditions, item/Pokémon rewards, wish types, schedule pools and recurring reward balancing. The balancing tool updates the draft for a 30-day/four-week reference month; review before saving. Progress resets and reward-claim resets are separate maintenance actions.
- **Pity & Wishes:** Global/Wish Type mode, regular-wish-only switch, Global thresholds, and per-wish overrides/inheritance.
- **Potential Prism:** IV upgrade rules, prices, stock, per-player limits and a reviewed usage reset.
- **Chest Loot:** enablement, rule scopes, item IDs, quantities, chances and table lists. The in-game simulator remains available in-game.
- **Network:** connection/category configuration. Saving changes the JSON file; **restart this server** to apply them. Passwords remain in the launch environment.
- **Activity:** up to 100 recent panel settings changes on this server, recorded in `config/cobblegacha/web-admin-activity.jsonl` (one rotated previous file is retained). Existing bank audit records are separate.

Settings saves require a reason and show the changed fields for review. Stale drafts are rejected. **Discard edits** restores the loaded values; Refresh reloads the current section. JSON export saves the current draft, and Advanced JSON can load typed configuration back into the form before review. Maintenance resets affect every stored player, and shared SQL wallets make purchase/Prism resets network-wide even if their rules are local. They do not remove currency balances.

## Shared wallets with PostgreSQL

1. Provision a PostgreSQL database and a dedicated role that can create and use the CobbleGacha tables. Download the [official PostgreSQL JDBC driver](https://jdbc.postgresql.org/download/) and place it at `config/cobblegacha/postgresql-jdbc.jar` on each server.
2. Start the updated dedicated server once to generate `config/cobblegacha/network-sync.json`. Stop it before editing the file. Settings from earlier preview builds are copied from `server-admin.properties` when the JSON file is first generated. After that, edit the JSON file for all PostgreSQL and network sync changes.
3. Set `postgresqlEnabled` to `true`, set the host/IP and port, and enter the database and username. Set `COBBLEGACHA_POSTGRES_PASSWORD` in the server process environment. Use the same database and `network` value on servers that should share wallets. The default `tlsMode` is `verify-full`, which requires a valid certificate and matching database hostname.
4. To import existing wallets, back up the source world's `data/cobblegacha-bank` directory. Choose one authoritative server and start it first with `importLegacyWallets` set to `true`. New networks can leave it `false`.

Example generated settings for a new server:

```json
{
  "postgresqlEnabled": false,
  "host": "127.0.0.1",
  "port": 5432,
  "database": "cobblegacha",
  "username": "cobblegacha",
  "network": "main",
  "tlsMode": "verify-full",
  "importLegacyWallets": false,
  "seedSettings": false,
  "settingsToSync": []
}
```

Import validates each legacy wallet and commits the import and its marker together. Later startups reuse the shared rows. Keep the original JSON files as a pre-migration backup. If servers already have divergent balances, reconcile the source wallets before import. Switching back to file mode would use the old local data. Export or reconcile the database balances before reverting storage.

The shared wallet contains banked balances, quest reward receipts, shop purchase limits and Potential Prism usage. Enable the categories below to also share progress and configuration. Player inventories use Minecraft's own server storage. A wallet whose name is unknown to a server can be found by UUID.

Concurrent updates to a wallet are checked against its database revision. If a browser edit conflicts, refresh the balance and review it again. SQL mode requires the database to be available at startup. Treat database errors during a live operation as failures to investigate before retrying. For production use, keep database latency low and back up the database regularly.

## Optional network settings sync

Use `settingsToSync` in `network-sync.json` to choose what this server shares. PostgreSQL must be enabled. This example enables every category.

Preview 12 adds an automatically maintained `_help` section to that JSON file, including every allowed category, field instructions, and copyable array examples. It is reference text, so edit the real settings underneath it. Existing settings and extra fields are preserved when help is added. The file remains valid JSON: use double quotes and no trailing commas or `//` comments. [Download the complete default example](network-sync.example.json). Stop the server before editing and restart it to apply changes.

```json
"settingsToSync": [
  "shop", "auto-shop", "quests", "quest-progress",
  "pity-history", "banners", "backgrounds", "prism",
  "chest-loot", "player-stats", "rankings"
]
```

| Category | What it shares |
| --- | --- |
| `shop` | Custom shop offers. |
| `auto-shop` | Automatic banner offer settings, built-in wish offer prices and caps, shared wish budgets, weekly or monthly wish cycles, and reset days. |
| `quests` | Quest definitions, schedules, budgets, and reset epochs. Resetting quests in the editor affects the participating servers. |
| `quest-progress` | Daily, weekly, monthly, and event objective progress for each player. Requires `quests`. |
| `pity-history` | Global and Wish Type pity, threshold settings, extra-wish enablement, 50/50 guarantees, pull totals, cooldown and retained history. |
| `banners` | Banner definitions, Pokémon and item pools, wish types, animation and framing choices, start/end schedules and automatic rotation settings/state. Enable `backgrounds` to distribute uploaded artwork. |
| `backgrounds` | Uploaded PNG artwork, catalogue and integrity hashes. Existing bounded mod packets deliver artwork to clients. |
| `prism` | Potential Prism prices, exchange stock, IV settings and usage rules. Wallet storage already shares usage counts. |
| `chest-loot` | Chest loot rules. Each server reloads its loot tables after applying a change and uses its own installed structure/table registry. |
| `player-stats` | Known player names and observed 50/50 and early legendary statistics for bank reports and rankings. |
| `rankings` | Whether public rankings are visible. The web panel labels the scope. |

1. Back up each server and the database, then upgrade all participating servers to the same preview. Choose the server whose settings and existing progress should initialize the network. Set its `settingsToSync` list and set `seedSettings` to `true`, then start it first.
2. On each other server, set `settingsToSync` to the categories it should share. Leave `seedSettings` set to `false` and restart it.
3. Once the settings are initialized, set `seedSettings` back to `false` on the first server. Seeding inserts missing categories, imports that server's saved quest progress, pity/history, guarantees, statistics and artwork, and preserves existing network records. Additional player records are copied on first use. Pre-existing records from different worlds are never added together.

Use **Sync Status** in the in-game Banner Editor toolbar or **Sync status** in the web admin panel to see each enabled category's status and last successful check. The web panel shows the full local date and time.

Shared settings normally appear on the other servers within a few seconds. Shared player progress is read when used. Pulls and quest updates acquire a player lock, and document writes check their revision. If an editor warns that network data changed, reopen it before saving again. Keep the same quest and pity categories enabled on all servers where players continue the same progress.

A database interruption leaves the last loaded settings active and rejects shared changes until PostgreSQL returns. Original banner and pity configuration files are backed up under `config/cobblegacha/local-before-sync` while shared files are active. They are restored on normal shutdown or when a later startup disables the category, including after a previous crash.

Before disabling shared player data or changing the network name, reconcile or export the current network records. World-local player files contain that server's last copy. PostgreSQL's shared documents and background tables are included in a full database backup.

## Wish exchange and banner items

Open **Shop Editor → Auto Shop Management → Wish Purchase Rules** to set separate Wishlight and Wishprism budgets, choose a weekly or monthly cycle, and edit each built-in wish offer. A zero cap means unlimited. Enable `auto-shop` on all servers that should use the same rules. On an existing network, upgrade all participating servers first, then seed `auto-shop` from the server with the intended rules. Servers using local rules need matching configurations if they share purchase counts.

Use **Banner Editor → Items → Edit** or **+ Custom Item** to enter a component-bearing item or copy one from either hand. Set the quantity range, apply the item, and save the banner. Clients need the source resource pack to display its custom model.

## Exporting and recovering shared wallets

Run this from the source directory with PostgreSQL's `psql` client. Set the connection details through your PostgreSQL service file or client environment, and substitute your configured network name. The export includes the player UUID, wallet revision and full wallet JSON for that network.

```text
psql -X -v ON_ERROR_STOP=1 -v network=main -f tools/export-wallets.sql -o wallets.csv
```

For a restorable backup, run `pg_dump --format=custom --file=cobblegacha.dump` against the database. This includes wallet data, the audit records, the legacy-import marker and shared settings. Restore the dump into a fresh database with `pg_restore --exit-on-error --dbname=cobblegacha_restore cobblegacha.dump` and verify the wallet export and settings there. Stop all participating Minecraft servers before changing their database connection to the restored database.

## Building

The NeoForge build uses the repository's Gradle wrapper and the pinned dependencies in the main README. For Fabric, `tools/build-fabric-admin.py` applies the shared admin code to the verified Fabric Alpha59 baseline. Supply the Alpha59 source/build directory, its dependency directory and JDK 21. Run the script with `--help` for argument names.
