# Clash Timers

An Android home-screen widget that shows your Clash of Clans builder, lab, pet and Builder Base
upgrades counting down live, using the game's own village export.

Needs Android 12 or later. It is not available for iPhone.

## Install

1. On your phone, open the [latest release](../../releases/latest) and download the `.apk` file.
2. Open the downloaded file and tap **Install**. If your phone blocks it, allow
   "Install unknown apps" for your browser or file manager and try again.

To update, install the newer `.apk` the same way. Your imported village is kept. From 1.3 on, the
widget shows **Update 2.1 ›** (or whichever is newest) at the bottom when a new version is out.
Tap it to go to the download. From 1.7 on, opening the app after an update shows what it added,
and **What's new** further down lists every version.

## Set up (once)

1. **Add the widget.** Long-press an empty spot on your home screen, tap **Widgets**, find
   **Clash Timers** and drag it onto the screen. Make it as tall as you can. If it still doesn't
   all fit, tap a section title (for example **BUILDER BASE**) to fold that section to one line.
   Tap it again to open it. For just the next upgrade to finish, there's also a small
   one-line widget called **Next to finish**.
2. **Add the import tile (recommended).** Pull the notification shade all the way down, tap the
   edit button (a pencil, or ⋮ then Edit), and drag **Import my village** into your active tiles.
3. **Stop the phone pausing it.** Open your phone's Settings > Apps > Clash Timers > Battery and
   choose **Unrestricted** (on some phones: "Don't optimise" or "No restrictions"). Without this
   the widget can be slow to update.
4. **Allow notifications** when asked (on your first import, or when you open the app). You'll get
   a notification each time an upgrade finishes, such as "Bomb Tower → 11 finished · A builder is
   free". Tap it to open Clash.
5. **Optional: set your name.** Tap the name at the top of the widget to open the app, tap the
   gear at the top right, type the name you want shown under **Name on the widget** and tap
   **Save name**. Each account has its
   own name.

## The main screen

Tap the widget (anywhere but its buttons and section titles) to open the app on that account. It
shows your Town Hall, what's idle, your helpers, and every upgrade counting down, however little
of the widget fits on your home screen.

## Import your village

1. In Clash of Clans: **Settings > More Settings > Data Export > Copy**.
2. Pull down the notification shade and tap **Import my village**. You stay in the game.
   (Or go to your home screen and tap **Import** on the widget, or **Import my village** in the app.)
3. You'll see **Village imported**.

**Import again whenever things change:** you start an upgrade, finish one early with gems or a
book, or use a potion. The widget only knows what was true when you last copied the export.

## More than one account

Export and import each account the same way: switch account in Clash, copy its Data Export, tap
**Import my village**. The app reads the player tag in the export, so each account is added by itself,
with its own timers, boost answers and notifications. Once there's more than one, the import says
which account it was, such as **Main imported** (or the tag, until you name it).

- **Widgets:** one widget covers every account. Tap the account name at the top of the big
  widget, or the name chip on the small one (both have a ⇄). With two accounts the tap swaps
  them. With three or more it opens a list, and you tap the one you want. Each widget switches on
  its own, so you can still keep one per account if you'd rather.
  When you place a widget it asks which account to show first (only if you have more than one).
- **The Accounts widget** (Widgets, Clash Timers, Accounts) lists every account at once: its Town
  Hall, what's idle and its next finish. Accounts with something idle come first, then whichever
  finishes soonest. With many accounts the list scrolls, and its times update each minute. A tap
  on an account opens the app on it. Its colours are in the widget's settings.
- **In the app:** tap an account's chip at the top of the main screen to see it. Time to max,
  the name and **Remove this account** in Settings all follow the chip you picked. Tapping a widget
  anywhere else opens the app on the account it's showing.
- **Notifications** carry the account's name when you have more than one.

## During Hammer Jam

Nothing to switch on. The app knows Hammer Jam's dates (the same ones its reminders use), so
while it runs, upgrades you start get the right progress bar, and Time to max and Bedtime count
upgrades not started yet at half time and half cost. Supercharges, crafted defences and the
Builder Base aren't discounted, so the app keeps those at full time.

Timers and notifications are right either way: they use the real time left from your export.

## Gold Pass boost

The export doesn't say whether an account has the Gold Pass, so pick its boost on Time to max:
**Off**, **10%**, **15%** or **20%**. Each account has its own, and it goes back to Off when the
season ends. Time to max and Bedtime then count builder and lab upgrades not started yet at
that much less time and cost (after Hammer Jam's half, when both apply), and builder and lab
upgrades you start with it get the right progress bar. Pets and equipment stay at full price.
Pick it before you import, so the upgrades in that import are counted with it.

## Notifications

You're told when an upgrade finishes. **Settings > Notifications** has a switch for each of these too:

| Notification | When | Starts |
|---|---|---|
| Helpers ready | The Apprentice and Assistant can take a new job | On |
| Clock Tower ready | It can be used again, if the Builder Base still has an upgrade running | On |
| Boosts ended | A potion, a snack or the Clock Tower runs out | Off |
| Import reminder | Once, a day after something finishes, if you haven't imported since | On |

Each comes at most once per import, as the export only holds the next time for each. Importing again
clears the old ones for that account. **Quiet nights** holds them until you wake, like finished upgrades.

## Event countdowns and reminders

The **Events** card on the main screen counts down to each game event, soonest first: when the next
one starts, or when the one that's on ends. Tap **Show all** for the rest.

The app can also send a notification when events are due. Tap **Reminders** on that card, or open
**Settings**, and use the switches under **Event reminders**. Each one shows when its next reminder
goes off, in your own time.

| Event | You're told | Starts |
|---|---|---|
| Clan Games | When it starts, the day before it ends, and when it ends so you collect your rewards | On |
| Clan War League sign-up | When sign-up opens | On |
| Gold Pass season | A week before the season ends, and the day before | On |
| Hammer Jam | When it starts, and the day before it ends | On |
| Raid Weekend | Every week when it starts | Off |
| Ranked battles | Every week when battles open | Off |
| Legend League I reset | When a new Tournament starts | Off |

You don't need a widget or an imported village. Supercell can move dates, and the app picks up
corrections by itself. The Event Hub in the game has the final word.

### The Events widget

There's also an **Events** widget with a live countdown for each event, soonest first: green while
an event is on, grey until it starts. Add it the same way as the others (long-press the home
screen, **Widgets**, **Clash Timers**, **Events**). It works without an imported village.

- Tap **Edit** to pick which events it shows. Untick the ones you don't need and tap **Done**.
- **Reset · 2 hidden** at the bottom shows every event again in one tap. It counts the hidden
  events that have a date coming up. **Reset** in the Edit list does the same.
- Each Events widget keeps its own list, and hiding an event here doesn't turn off its reminder.
- On a narrow widget the countdown sits under the event's name.
- A very short widget leaves out the title, **Edit** and **Reset** so a countdown still fits.
  Long-press it and open its settings to pick events.

## Reading the widget

- **BUILDERS 6/6** is builders busy out of builders you have. An orange **idle** means a free
  builder (or a free lab or pet house).
- **+ Goblin** and the Goblin's face on a row mark the extra upgrade run by the event Goblin.
- **×10 34:44** is a boost running and how long it has left. Timers already account for it.
- A helper's face on a row marks the upgrade your Builder's Apprentice or Lab Assistant is
  working on. Timers already account for the hour they're working.
- **Helpers ready in 19:56:32** at the bottom counts down to your helpers' next work day. It
  turns orange as **Helpers ready** when you can give them a new job.
- The **green bar** is how far through the upgrade you are. On a Sections or Pages widget you can
  pick **Thick** bars, which fill each row behind its text as the widget did before 3.0 (see
  [Customise the widget](#customise-the-widget)).
- The **timer** counts down live. **Done** means it has finished.
- **All upgrades ›** at the bottom opens the app, which lists everything, however little of the widget fits on your home screen.
- **▾** after a section title means it's open. **▸ 4** means it's folded, with 4 upgrades hidden.
  Tap the title to switch.
- **HOME**, **BUILDER BASE** and **ALL** under the title fold several sections in one tap: HOME
  shows builders, lab and pets, BUILDER BASE shows only the Builder Base, and ALL opens
  everything. The one in use has a gold outline. They appear whenever you have a Builder Base.
- **Update 2.1 ›** in small grey text at the bottom means a new version is out. Tap it to
  download.
- **Exported 13:44** at the bottom is when you last copied the export. It turns **orange** when
  an upgrade has finished since then, or the export is over a day old. That's your cue to import
  again, because you've probably started something new that the widget can't see yet.

The small **Next to finish** widget shows the one upgrade that finishes first, from any section,
with its countdown. Under it, in orange, anything idle (**2 builders idle · Lab idle**), or in
gold **All 6 builders busy** when nothing is. The Builder Base never counts as idle there. Tap it
to open the app.

The game shows upgrade times as if no potion were running, so while a boost is active the widget
shows shorter times than the game does. The widget's times are when the upgrades really finish.

## Customise the widget

Open the app, tap the gear at the top right and pick a widget under **Widgets**. Every widget on
your home screen is listed there, big and small. The widget shows at the top as it looks now, and
each change shows there and on your home screen straight away.

For the big widget:

- **Layout**: Sections, Timeline or Pages.
- **Bars**: Thin, or Thick, which fills each row behind its text as before 3.0. Sections and Pages
  only, as Timeline rows already fill.
- **Colours**: Classic, Dark, Light or Material You.
- **Buttons and strips**: switch any of them off, move them up or down, or move one to another part
  of the widget (header, under the header, under the upgrades, footer). **Open** or **All upgrades**
  always stays, so there's always a way into the app.
- **Classic with thick bars** sets the pre-3.0 look in one tap. **Reset buttons and strips** puts
  them back where they started. **Use this look on every widget** copies it to your other big
  widgets, and each keeps its own account.

The other widgets have **Colours** and an on/off switch for each of their parts:

- **Next to finish**: What's idle, Potions, The three after (the next three to finish, on the wide
  size) and Finish times (above the timer, on the wide size). The one-line size always shows the
  next to finish and what's idle.
- **Events**: the Title, Edit and Show hidden buttons. **Pick events** below the switches picks the
  events, as Edit does.
- **Accounts**: the Title and the Open button. A tap anywhere on the widget still opens the app.

**Use this look on every widget** copies to the other widgets of the same kind only.

## Time to max

Open the app and tap **Time to max** to see what's left before everything your Town Hall allows
is maxed. It uses your last import, so import first for an up-to-date answer.

- **Builders** is the soonest your builders could finish it all, if none of them is ever idle.
  It can't be shorter than the longest run of upgrades on one thing, such as a hero's levels.
- **Lab** and **Pets** are the research and pet upgrades left, one after another.
- Each group (Defences, Heroes, Walls and so on) shows how much is done, the time left and what
  it costs. Tap a group to see each building or troop in it, with its picture.
- Under each one, chips show how many copies sit on each level: **Lv 2 ×3** means three of them
  are on level 2. Maxed copies get a tick, and one being upgraded shows where it's going, such
  as **Lv 10 → 11**. **Max 6** on the right is the highest level your Town Hall allows.
- Times are at normal speed, without potions, helpers or the Goblin. An upgrade that's already
  running counts the time it has left, and not its cost, which you've paid.
- During Hammer Jam, upgrades you haven't started are counted at half time and half cost, and the
  Gold Pass boost you pick takes its share off builder and lab upgrades.
- Buildings that merge (two Cannons into a Ricochet Cannon, for example) count as the merged
  building. The copies still to be merged only need the level the merge asks for.
- At Town Hall 19 only 150 Walls can go to level 20, so the rest are counted to level 19. Once
  150 are at 20, the Walls at 19 get a tick too.

- From Town Hall 18, buildings on their final level also count the supercharges left, shown as
  a chip such as **+2 supercharges**. Each supercharge opens at a Town Hall set in the game data
  (TH18 for all of them since TH19), so below it they aren't counted.
- **Hero equipment** lists the Shiny, Glowy and Starry Ore left to max each piece. Equipment
  upgrades are instant, so it adds no time, and events don't discount it. The export lists
  pieces you don't own at level 1. Common pieces come from the Blacksmith, so those count once
  your Blacksmith and the hero are there. Epic pieces at level 1 are left out, since the app
  can't tell whether you own them, and the screen says how many.

Not counted yet: the Builder Base, Crafted Defences, and the gear-ups some TH17 and TH18 merges
need.

## Progress

Every import is kept, so the app can show how an account moves. Under the summary on Time to
max, a card gives the share of upgrade time done at your Town Hall and how much it moved since
the first import in the last 30 days (or the one before, if none is that recent). Tap it for the
Progress page:

- **Summary:** the share done, the change, and time to max then and now.
- **Over time:** a line with one point a day, switchable between % done and time to max. A new
  Town Hall starts a new stretch, labelled where it starts. Tap or drag to pick a day.
- **Finished since:** every upgrade done between the earlier import and the latest, by group.
- **Upgrades per week:** levels finished each week, walls and equipment left out, counted in
  the week of the import that first shows them.
- **Idle time per week:** about how long builders sat with nothing to do, added up over every
  builder, worked out from each two imports in a row. Upgrades are taken at normal speed, so
  potions, helpers and the Gold Pass make it read lower than it was, never higher. Picking a
  week on either chart picks it on both, with the lab and pets in the line above.

History starts with the first import on a version that has it (an account's last import from
before then is kept too). Imports are kept gzipped, about 1.5 KB each, and go with the account
when you remove it.

## Bedtime planner

Open the app and tap **Bedtime planner** to see which upgrade to start so it finishes while
you're awake, and no builder sits idle overnight.

- Set when you sleep at the top (11pm to 7am to begin with). Tap a time to change it.
- **Builders**, **Lab** and **Pets** each say when they're next free. If that's while you're
  asleep, the planner works from when you wake up.
- Below that are the upgrades you could start, soonest finish first, with how long each takes,
  when it would be done and what it costs. Ones that would finish while you're asleep are left
  out and just counted.
- Like Time to max, it works from your last import at normal speed, without potions, helpers or the
  Goblin. It only lists levels your Lab, Pet House and Hero Hall are high enough for.

## Potions

Open the app and tap **Potions** to see whether now is a good time for a Builder Potion, Builder
Bite, Research Potion, Study Soup or Pet Potion. Each lasts an hour and speeds up every slot it
covers, so it's fully used when every slot stays busy for the whole hour.

- **Use it now** means nothing goes to waste. **Mostly used** means at least three quarters of
  the possible saving. **Better to wait** means a lot would be wasted.
- It says why: an idle builder (start something first), or an upgrade that would finish partway
  through the hour, leaving its slot idle unless you start something new straight away.
- If a boost is already running, it says how long is left instead.
- It works from your last import, so import first. Helpers and the event Goblin aren't counted.

## Guide

The Guide button on the main screen works with or without an imported village.

- **Town Halls** (TH3 up): what the upgrade costs, what it adds, hero and pet level caps, and popular
  attacks with the army, steps and rough difficulty.
- **Troops and spells**: tap any troop or spell in an attack, or browse them all, for charts of how its
  damage and health grow by level, its abilities and what it summons, such as the Ruin Witch's Ruin Knights.
  Tap or drag along a chart to pick a level. With an imported village, a ring marks your level and grey is out of
  reach at your Town Hall.
- **Defences and traps**: tap one from a Town Hall's new list, or browse them all, for the same level charts, how many
  each Town Hall allows, range, modes, merges and supercharges.
- **Heroes and Pets**: how each one moves and hits, what it unlocks at, its stats, and good pairings.
- **Best pets for each hero**: picks with reasons, and a set for your Town Hall that uses each pet
  once. A pet can only go with one hero at a time.

With an imported village it marks your Town Hall and shows your hero and pet levels against the cap.

Levels and stats come from the game data. Attack and pet picks are opinions from community guides,
which often disagree, so each screen says when they were last checked and the sources are listed.

### My bases

Guide > My bases keeps your own base links, for the account picked on the main screen.

1. Share a base link to Clash Timers from the game, Discord or anywhere else (pick "Save to My bases"),
   or copy the link and tap Add a base, then Paste.
2. Give it a name and a type (War, CWL, Farming or Legends) if you like.
3. Add a screenshot so you can tell your bases apart. Sharing a screenshot to Clash Timers works too.
4. Tap Open in game on any saved base.
5. Tap a base's screenshot to see it whole. Pinch or double-tap to zoom.

With more than one account, pick which one the base is for. A base for a higher Town Hall than that
account's is flagged when saved and asks first when opened. Bases and screenshots stay on the phone,
and removing an account removes its bases.

### Find bases online

Guide > Find bases online, or the Base layouts button on any Town Hall's page.

1. Pick a Town Hall at the top. With an imported village it starts on yours.
2. Pick a site: ClashCodes or CoC Layouts. The app remembers which.
3. Browse the site as normal and tap a base's link. Clash of Clans opens with that base, ready to copy.

If a base is for a higher Town Hall than your village, the app asks first, as the game may not let
you use it. Links that leave the site, such as adverts, open in your browser.

The bases, pictures and adverts belong to the sites. The app shows their pages as they are and keeps
nothing from them. Layout links stop working once nobody has used them for a while, so an old base may
not open.

## Themes

Open the app, tap the gear at the top right and pick a look under **Theme**:

- **Widget**: brown and gold, like the widget.
- **Clean**: dark grey with gold, the default.
- **Game**: chunky buttons, thick bars and a game-style font.

It only changes the app's own screens. The widget keeps its look.

## Questions and answers

The same answers are in the app: tap the gear at the top right, then **Questions and answers**.

### Why doesn't it update by itself when I start an upgrade?

Clash of Clans doesn't share live data with other apps. The only way in is the game's Data
Export, so Clash Timers knows what was true when you last copied it. Import again whenever you
start an upgrade, finish one early with gems or a book, use a potion or give your helpers a job.

### Can it use my player tag, or log in, instead?

No. Supercell's public data has no upgrade timers, and Clash Timers never asks for your login.

### Is it safe for my account?

It never touches the game or your account. It only reads the export text you copy yourself.

### A time shows below zero, such as 5d -17:08, the widget looks frozen, or notifications arrive late

Your phone is pausing Clash Timers to save battery. Do Set up, step 3. On a Samsung, also open
Settings > Battery > Background usage limits and take Clash Timers out of **Sleeping apps** and
**Deep sleeping apps** (add it to **Never sleeping apps**).

### It says a builder or my helpers are free, but in the game they're busy (or a timer looks wrong)

Something started, sped up or finished after your last export. Import again.

### My helpers are kept assigned, but only one hour is counted

If you've ticked "Keep assigned until upgrade is complete" for a helper, the widget counts only
the hour they're working at your export, not the ones on later days. Import after each new work
day starts to pick up the next hour.

### Why are its times shorter than the game's?

While a potion runs, the game shows upgrade times as if it weren't running. Clash Timers shows
when the upgrades really finish.

### Why can't it show my gold, elixir, dark elixir, Clan Capital or the Forge?

The export doesn't include them, so Clash Timers can't either.

### Why isn't the Builder Base in Time to max?

It isn't counted yet, and nor are Crafted Defences or the gear-ups some TH17+ merges need.

### Will an update lose my villages or bases?

No. An update installs over the old version and keeps everything. Uninstalling deletes your
imported villages and saved bases for good.

### Some pictures are blank

Pictures download the first time your phone is online, and a placeholder shows until then.

### "The clipboard doesn't hold a village export"

Copy the export in Clash again, then import straight away. Some phones clear the clipboard after
about an hour.

### No notifications

Settings > Apps > Clash Timers > Notifications, and switch them on.

### Is there an iPhone version?

No. It needs Android 12 or later.

Still stuck? Tap the gear at the top right of the app, then **Report a problem** under **Get help**. It opens a
short form on GitHub with your app version and phone already filled in (you need a free GitHub
account). Or [report it here](https://github.com/Moneymania758/CocWidget/issues/new?template=bug.yml).

No GitHub account? Email **clashtimers@proton.me**, or tap **Email the developer** in the app,
which fills in your version and phone the same way.

Want to help test against more villages? Use **Share your export** in the app's Settings (the gear at the top right). Your email
app opens with the selected account's export and details filled in, so you just press send. Your player
tag is taken out first. It's kept private and only used for testing.

For updates, questions and chat with other players, join the
[Clash Timers Discord](https://discord.gg/XZ6bA7wCbr).

---

## For developers

### How it works

- Sync reads the clipboard from a tiny invisible screen, because Android only lets the focused app
  read it. The widget button and the Quick Settings tile both open that screen.
- Every entry with a `timer` anywhere in the export becomes a row. `timer` is seconds left at the
  export's `timestamp`, `lvl` is the current level, `extra: true` is the Goblin's slot. Known
  sections (`buildings`, `units`, `heroes`, `pets`, the `2` Builder Base variants and so on) map
  to their widget section. Anything in a section the parser doesn't know, or nested inside a
  building, is placed by the game data's kind: troops and spells to Lab, pets to Pets, the rest
  to Builders. Guardians (TH18) were missed before this.
- Timers are Android `Chronometer`s. Rows are added to a plain `LinearLayout`, not a scrolling
  `ListView`: on One UI, Chronometers inside a widget `ListView` stop ticking between redraws.
  Sections fold instead of scrolling. Whole days sit in a separate label because a Chronometer
  can't show them, and an alarm redraws the widget when a day rolls over, an upgrade finishes or
  a boost ends, and at least every 15 minutes.
- The big widget's movable parts (Import, Open, the idle chips, Home / Builder Base / All, potions,
  helpers, All upgrades, Clear, the export line and finish times on rows) are listed in
  `app/src/main/assets/widget_parts.json`: the slots each may go in (header, top, bottom, footer,
  or row for a detail on every upgrade row), where it starts and whether it starts on, in the order
  they start in. Each widget saves its own placement (`WidgetLayout`). A part added later joins a
  saved layout where the file says, and Open or All upgrades always stays on. To add a part: an
  entry in the file and in `WidgetPart`, a `wpart_<key>.xml` layout, and what it draws in
  `WidgetRenderer.drawPart`. The tests fail if any of those is missing. The same file lists the
  small, Events and Accounts widgets' parts, under their own keys. Those parts don't move: each has
  the one slot `fixed`, no layout of its own, and is drawn on or off by its widget's build function
  in `WidgetRenderer`.
- Boosts: the export's `boosts` block gives seconds left. `builder_boost`, `lab_boost` and
  `pet_boost` are the potions (Builder 10x, Research 24x, Pet 24x). `builder_consumable` is a
  Builder Bite (2x) and `lab_consumable` a Study Soup (4x, for the lab and the Pet House). Work
  done during a boost runs at that rate and the rest at normal speed. A potion and a snack run on
  their own clocks and add up (10x plus 2x makes 11x, 24x plus 4x makes 27x), with a chip each
  on the widget showing the item's picture (bundled from ClashKing).
- Helpers: `helpers[]` gives each helper's level and `helper_cooldown`, the seconds left in the
  23-hour work day they share (missing when none is running). `helper_timer` on an upgrade is
  the real seconds left of a helper's one-hour shift on it, and `helper_recurrent` marks "Keep
  assigned". During a shift the timer runs at the boost's rate (or 1x) plus the helper's level:
  the game's own text says potions don't affect helpers, and its data gives the Apprentice and
  Lab Assistant a `boost_multiplier` equal to their level. A level 12 Assistant during a
  Research Potion is 24 + 12 = 36x. Later shifts from "Keep assigned" aren't counted, because
  whether they start by themselves at the reset isn't known yet.
- Notifications: a separate wake-up alarm fires at the next finish time (the redraw alarm doesn't
  wake the phone). Upgrades that finished more than two hours ago, for example while the phone
  was off, stay quiet.
- Alerts (`widget/Alerts`): helpers and Clock Tower ready, boosts over and the import reminder, all
  worked out from one export. `clocktower_cooldown` is the seconds until the tower is ready, boost
  included. They use the finish alarm, the two-hour limit and quiet nights. Each is remembered by
  export time and kind, so it comes once an import, and a newer import takes the old ones down.
  They count upgrades cleared from the widget, as clearing doesn't make the export newer.
- Update check: at most every 12 hours from the widget, or every minute when the app is opened,
  the app reads GitHub's `releases/latest`, which skips pre-releases, and compares its tag with
  the installed `versionName`.
- Event discount: each upgrade gets an id that carries over between syncs, matched by predicting
  its time left from the previous export (time left only ever goes down). Unmatched upgrades are
  new, and their progress bar total is cut to what they'd have cost when started: half while
  Hammer Jam's dates say it's on, less the account's Gold Pass boost for builder and lab
  upgrades. One with more time left than that total keeps the full time. The percent is kept
  with each upgrade's id (`discounted_upgrades`, "id=percent", an id alone being Hammer Jam's
  half from before).
- History: `ImportHistory` keeps each export at `files/history/<account>/<timestamp>.json.gz`.
  `ProgressHistory` works out each import's figures once (share done, groups, time to max at
  full price, and `Between` against the import before it) and keeps them in `progress.json`
  beside them, worked out again when the app's versionCode changes, as the game data may have.
- Progress bars use per-level upgrade times bundled in `app/src/main/assets/coc_data.json`.
- App screens (not the widget) are built in code by `Ui` in the chosen `Skin`, because the three
  looks differ in borders, raised edges and fonts, not only colours. The Game look uses the Lilita
  One font (SIL Open Font License 1.1, see `licenses/`). Planner pictures come from the same
  ClashKing icon cache as the widget, fetched in the background when the planner opens.
- Planner: the same bundled data also holds per-level costs, each Town Hall's unlocks (how many
  of each building it allows) and merge requirements. Missing copies count from level 1. When
  buildings merge, the lowest copies are the ones merged, so they only need the merge level.
  The builder estimate is the larger of the longest single item and total builder time divided
  by builders.
- Icons download from ClashKing's asset host on first sync and are cached.
- Guide: `guide_facts.json` is generated with `coc_data.json`. `guide_content.json` is written by
  hand, in our own words, with its sources (research in `docs/guide-research.md`). `GuideTest` fails if a
  strategy uses a troop, hero, pet or piece of equipment that doesn't exist or isn't open at that Town Hall.
  A new Town Hall shows its facts straight away, and a "not checked yet" note until content is added.
- Guide troops, spells, defences, heroes and equipment: `guide_units.json` comes from `tools/build-guide-units.js`, which merges ClashKing with
  [clash-of-clans-data](https://www.npmjs.com/package/clash-of-clans-data) (MIT, see `licenses/`). ClashKing wins on
  health and damage, as it has been the newer of the two. Charts are drawn by `LevelChart` on a fixed dark panel, in
  three colours checked for colour blindness and contrast against it.
- Accounts: each export is filed under its `tag` in its own preferences file
  (`account_<tag>`), holding the export, boost answers, name, folded sections and notification
  record, and the Gold Pass boost with the season it was picked in. Theme and update check stay
  app-wide in `village`. Each widget's account
  is stored by widget id, and a widget with none (or a removed one) shows the first account
  synced. Up to 1.9.1 the single account lived in `village`. It's moved on first use after the
  update (`Store.migrate`, tested in `AccountsTest`).

### Code layout

Under `app/src/main/java/com/cocwidget/`, with tests in matching folders:

| Package | What's in it |
|---|---|
| `com.cocwidget` | Everything named in the manifest: activities, the widget, the Quick Settings tile |
| `game` | The export parser, village model, boost and helper pace, bundled game data, event discount |
| `plan` | The time-to-max planner, bedtime planner and their text formatting |
| `store` | Saved accounts and settings, the icon cache, the update check |
| `widget` | Widget drawing, its quick views, countdown refresh times, finish notifications and alerts |
| `ui` | The in-code view toolkit, themes, shared screen base, Settings screen cards, contact details |
| `bases` | The base layout sites, how links tapped inside them are routed, and saved bases with their screenshots |

Manifest classes stay in `com.cocwidget`. Android remembers placed widgets, Quick Settings tiles
and launcher icons by class name, so moving one would remove it from people's phones on update.
`game` and `plan` hold no Android views and are where most tests point.

### Building

Needs JDK 17 or later and the Android SDK (Android Studio bundles both). Built with AGP 9.5 and
Gradle 9.6, which AGP 9.5 requires.

- Android Studio: File > Open > this folder, plug the phone in with USB debugging on, Run.
- Command line: `gradlew assembleDebug`, then install `app/build/outputs/apk/debug/app-debug.apk`.

### Tests

```
gradlew testDebugUnitTest
```

Run before every release. The tests cover export parsing against two real exports, TH16 and
TH18 (`app/src/test/resources/village_export*.json`, player tags replaced), potion and helper
maths, day rollover, notification decisions, version comparison and the time-to-max planner
(checked against Clash Ninja's figures). One test also fails if the widget
layouts gain a `ListView` or other collection view, where countdowns stop ticking on One UI.
Widget rendering itself can only be checked on a phone.

Tests in the `acceptance` package open the real screens and widget views with Robolectric, without a phone:
every guide, troop and spell page in every theme, taps, level picking, rotation and a synced village. They cover
what happens, not how it looks, so layout on a device and launchers still need a person. The one exception is
`WidgetLookTest`, which writes down where each view of a widget sits, its size, text, colour and bar, for the big
widget in every layout and theme and for the small, Events and Accounts widgets, and compares it with the copies in `app/src/test/resources/widget_look`. To accept a
change to the widget's look on purpose, delete the copies it names, run it once to write new ones, and read them. Robolectric downloads its
Android runtime on the first run, which takes a few minutes.

### Release signing

Releases are built with `gradlew assembleRelease` and signed by a key that is not in this repo.
Gradle reads it from `keystore.properties` in the repo root (gitignored):

```
storeFile=C:/path/to/clash-timers.jks
storePassword=...
keyAlias=clash-timers
keyPassword=...
```

Every release must be signed with this same key, or phones refuse to install it over the
previous version and people have to uninstall first. Losing the key means that for everyone.

### Refreshing game data

After a game update adds buildings, troops or levels:

```
node tools/build-coc-data.js
```

It also refreshes the list of pictures ClashKing has. Then run the tests: `IconCoverageTest` names
any item, at any level, that has no picture anywhere, and the PNG file name to bundle in
`app/src/main/assets/icons` for it.

### Event dates

`app/src/main/assets/events.json` ships in the app, and the app also downloads it from `main`
every 12 hours when a reminder is on, so pushing a change corrects dates without a release. Bump
`updated` with every change, or phones keep the copy they have. It holds kinds and dates only.
The words are in `strings.xml`.

- Add Hammer Jam and any extra event as a new entry. Legend I needs a new entry every 4 weeks.
- Move a regular event by using its rule's id, such as `clan_games:2026-12`, `cwl:2026-12`,
  `gold_pass:2026-12`, `raid_weekend:2026-11-13` or `ranked:2026-11-16`.
- Cancel one with `"cancelled": true` in place of the dates.
- Take dates from Supercell's own post for the event where there is one. The season calendar's
  end dates can be a day out: it gave Hammer Jam 2026 as 1 to 15 November, and the post gave
  08:00 UTC on the 16th.

## Credit

Game data and icons from [ClashKing](https://github.com/ClashKingInc/ClashKingAssets)
(`assets.clashk.ing`). Pictures ClashKing doesn't have (the Helper Hut, Crafting Station, B.O.B's
Hut, and the Builder Base Army Camp and hero altars) come from
[clash-of-clans-data](https://www.npmjs.com/package/clash-of-clans-data), MIT
([licenses/clash-of-clans-data-MIT.txt](licenses/clash-of-clans-data-MIT.txt)).

The Game look's font is [Lilita One](https://fonts.google.com/specimen/Lilita+One) by Juan
Montoreano, under the SIL Open Font License 1.1 ([licences/LilitaOne-OFL.txt](licenses/LilitaOne-OFL.txt)).

This material is unofficial and is not endorsed by Supercell. For more information see Supercell's
Fan Content Policy: www.supercell.com/fan-content-policy.

## Licence

GPL-3.0, matching the ClashKing data the app bundles. See [LICENSE](LICENSE).
