# CobbleGacha Expanded 4.1: Events and Banner Simulation

Minecraft 1.21.1, Fabric and native NeoForge. Install matching client/server versions.

## Open the tools

Open **Editor > Admin Tools > Event Manager** or **Banner Simulator**. The existing player-bank controls are now in that Admin Tools hub alongside the machine directory.

Commands:

```mcfunction
/cobblegacha events
/cobblegacha simulate
```

The web administration panel also has **Events** and **Banner simulator** sections. Web mutations use the existing review-and-reason dialog.

## Event bundles

An event stores a reusable snapshot of selected settings:

- **Banners:** banner definitions, pools, rates, prices, active banners and rotation settings.
- **Quests:** definitions, rewards, pools and schedules.
- **Shop:** custom offers and Auto Shop settings.
- **Templates:** shared machine template definitions.

Capture includes the whole selected section, not just one selected banner or offer. Machine templates do not place cabinets or copy player items, Pokemon, stock, pending prizes or collected payments. Uploaded background images are referenced by the saved banners; preserve the background library separately when moving an event between installations.

### Prepare and save

1. Configure the source settings in their normal editors. Those editors still apply changes normally; use your test server or an appropriate administration window when preparing a new bundle.
2. Open Event Manager, choose **New event**, and enter an ID such as `winter_festival` and a display name.
3. Choose which settings sections to capture, and set the duration in minutes.
4. Select **Capture settings** and confirm with the second click. On the web panel, review the capture and enter a reason.
5. Select the saved event and inspect **Preview**. It shows the sections, captured files, active banners and entry summaries.

Capture saves a bundle without activating it. **Save details** edits the name, start time and duration while preserving the captured settings. Capture again, with the event selected, to replace its saved settings. Active events must finish before their bundle can be replaced.

### Start, schedule and repeat

- **Start now** applies the captured settings for the chosen duration.
- In-game, enter a **start delay in minutes** and choose **Schedule**. On the web, choose a start date/time in your browser's local timezone.
- The server starts a due event and restores settings when its window ends. It resumes an active event after a restart.
- If the server was offline for an entire scheduled window, that event is marked **SKIPPED**. If the window is still open on restart, it starts for the remaining time.
- **Cancel schedule** returns a queued event to Draft. **Delete** removes a saved, inactive bundle.
- A finished event stays saved and can be started or scheduled again.

Only one event runs at a time. Overlapping schedules are refused. Durations range from one minute to one year. The library supports up to 64 events within an 8 MB combined bundle limit.

When banners are included, normal banner scheduling and automatic rotation pause. Previous active banner timers, future stored banner schedules and the automatic batch timer resume with their remaining time after restoration. Captured active banners stay available for the event window.

When the captured Event quest category is enabled, its start/end window follows the new event's actual window. Existing quest reset/claim markers are retained rather than replaced with older captured values. Normal quest-cycle behaviour still applies.

### Restoration and conflicts

Immediately before activation, the server writes a durable recovery journal containing the previous settings. It then applies the bundle. Player wallets, inventories, pity, pull history, quest progress files and placed-machine data are not part of the snapshot.

**Finish and restore** ends the event early. Automatic expiry uses the same restoration process.

If an administrator changed a managed file during the event, restoration preserves that newer file and marks the event **RECOVERY**. Unchanged files are restored. Review the listed conflicts, then either put the file back into the expected state and retry restoration, or choose **Keep newer edits** to finish while preserving those edits. Original settings remain archived in `event-history`.

## Local versus SQL scope

Event bundles and their schedules are **server-local**. A local event cannot manage a selected section that currently uses SQL settings synchronization. The preview explains the blocked section. Choose local sections or intentionally change their sync configuration before using them in an event.

This also applies to Shop bundles if either custom Shop or Auto Shop settings are shared. Shared machine templates are local definitions; physical machine inventories remain world data.

## Banner simulator

Select any saved active or inactive banner and choose **1,000**, **10,000** or **100,000** pulls. Batch sizes are **1**, **5** and **10**.

The simulator uses the server's saved rarity switches/weights, effective pity thresholds, reward pools, rate-up settings and supported per-Pokemon shiny overrides. Save editor changes before testing.

Options:

- Enter starting Epic, Ultra and Legendary pity, independently of your real player counters.
- Start with an existing featured guarantee.
- Supply a numeric seed to reproduce the same test against unchanged settings. Leave it blank for a fresh seed.

Results include rarity totals/percentages, pity triggers, ending simulated counters, item/Pokemon counts, shiny counts, featured rewards, 50/50 wins/losses, guaranteed featured rewards and quantities per prize. Scroll through the reward list; up to 200 entries are displayed while totals cover every draw. The web panel can export the report as JSON.

Disabled tiers do not roll or gain pity. A disabled Rare tier also suppresses the multi-pull Rare guarantee. Enabled zero-weight tiers still need prizes if reachable through pity or a multi-pull guarantee.

The simulator validates enabled prize pools. Missing species, unavailable mod items or invalid quantities produce warnings instead of fabricated results. Empty inherited pools with runtime fallback chains are flagged for explicit configuration; those fallback chains are not estimated. This is a configuration model, so third-party reward callbacks are not executed.

Simulation uses independent counters and a separate random generator on a bounded worker queue. It does not spend wishes, grant rewards, change real pity/guarantees/history, complete quests, alter rankings or create Pokemon. Observed percentages vary with sample size and include the configured pity/guarantee effects.

## Permissions

New nodes:

- `cobblegacha.events.manage`
- `cobblegacha.banners.simulate`

Event mutations additionally require the management permissions for each included section. Banner bundles require banner create/edit/delete/rotation/balance permissions; Shop requires `shop.edit`, Quests requires `quests.edit`, and Templates requires `machines.manage`. An event grant cannot bypass those boundaries.

Existing permission files are preserved. Grant the new nodes to existing roles/players explicitly, for example:

```mcfunction
/cobblegacha permissions grant PlayerName cobblegacha.banners.simulate
/cobblegacha permissions grant PlayerName cobblegacha.events.manage
```

Level-2 operator defaults and level-4 recovery access remain unchanged. Fresh configuration files include simulation in the Banner Editor role and both features in Manager. Web accounts remain separate full-administration accounts.

## Files and backup

Under `config/cobblegacha/`:

| File/folder | Purpose |
| --- | --- |
| `events.json` | Saved bundles, metadata and schedules |
| `event-runtime.json` | Active event and recovery journal; normally removed after a clean finish |
| `event-history/` | Archived restoration snapshots |

Back up the configuration folder and world before upgrading. Preserve an active recovery journal when restarting or recovering a server. Avoid deleting it to clear an event: use the manager's restoration/recovery controls.
