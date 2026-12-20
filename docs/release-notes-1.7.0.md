# Cortés Combat 1.7.0

A pair of gauntlets for both hands, a Larvikita laser drill that unearths something old, a
crossbow you build piece by piece, and a Warden that no longer waits for you to shout. This is
the largest update the mod has shipped: five new systems, a survival rework, a rebuilt Warden and
a deeper list of things to do with the off hand.

Two downloads, one per version:

- **1.20.1** — `cortescombat-1.7.0-1.20.1.jar` (Forge 47.4.28)
- **1.21.1** — `cortescombat-1.7.0-1.21.1.jar` (NeoForge 21.1.250)

## Dreadlens — the Larvikita drill

The Colimador (called **Dreadlens** in English) is no longer a light machine gun. It is a
**two-handed Larvikita laser drill** that cuts blocks and bodies with the same beam, and it runs
on replaceable lenses.

- **Trigger:** hold the attack button to charge the beam; crouch and attack to install a fresh
  lens. The old right-click trigger is gone so it no longer opens chests by accident.
- **Beam:** after a short wind-up it ramps up over two seconds and reaches **24 blocks**
  (**36** with Horizon). It damages enemies in pulses while carving the first block it touches
  and a **cross of five** around it. Containers, ores, interactables and machinery only break
  when aimed at directly, and they never leave residue.
- **Amethyst Lens:** 800 uses per lens, one lens is spent over time as the beam fires. Craft with
  **4 gold nuggets + 5 amethyst shards = 2 lenses**. The tooltip shows `Lens: x / 800` or
  `No lens`, and the weapon model loses its crystal when empty.
- **Craft:** Larvikita + lens + 3 copper ingots + block of redstone (comes with a full lens).
- **Larvikita:** found in dungeon, abandoned mineshaft, stronghold and woodland mansion chests,
  with a rare chance on a legendary zombie wearing full enchanted netherite. Its name stays the
  same in every language.
- **Astral Phase:** a debuff that adds **+10% damage taken per level, up to 5 levels (+50%)**.
  The beam applies the first level on contact and one more every 2.5 seconds (2 seconds with
  Drift); it lasts 5 seconds and refreshes on the next level. The marked body shows echoes of
  itself and sounds when the mark lands.
- **Astral Residue:** roughly 5% of mined blocks leave an unstable residue nearby. It fades in
  40 seconds and every pulse can spawn an endermite or break a neighbouring block. Standing on or
  inside it grants **astral vision**, an oppressive ambience, confusion and damage over time.
  Sink two layers into it and **the Manyfold claims the body**, ignoring armour and shields; a
  book and quill carried into it becomes the Manyfold's written book.
- **Four enchantments:** **Cascade** (wider cross, then a second layer), **Drift** (Astral Phase
  rises faster), **Polish** (lenses last longer), **Horizon** (+6 blocks of beam per level).
- Full set of its own sounds, particles, first-person and third-person animations, and the
  End-portal-style shader for the beam, the crystal and the residue.

## The Warden hunts

The Warden is now a two-phase boss with a real behavior loop: it wakes up, stalks, hears you,
listens to sculk, digs to reach you and only becomes the boss bar fight once it is truly angry.

- **One per area:** a second Warden will not spawn within 100 blocks of an existing one.
- **Wider ears:** the Warden hears noise from **30% farther** (41.6 blocks by default), and every
  sculk listener hears 30% farther too — sculk sensors and shriekers from 8 to 11 blocks,
  calibrated sensors, catalysts and the Warden's own vibration sense from 16 to 21.
- **Phase 1:** no boss bar. **Aggro** rises with noise, hits, sculk sensors and shriekers, decays
  when you go quiet or leave, and is heard through its **heartbeat**: the faster it pounds, the
  closer it is to waking. Moving close counts — even without making a sound.
- **Phase 2:** when aggro fills, the Warden awakens with its own layered music, boss bar and
  seven telegraphed abilities that grow with its lost health.
- **Abilities:**
  - **Sonic Lance** — a long aimed beam that pierces cover rules with line of sight; caught
    players are briefly controlled, dragged in and resisted by moving against it and freed by
    taking damage or parrying.
  - **Claw Leap** — a telegraphed jump that ends in a claw strike or closes the gap.
  - **Sculk Tendrils** — walls of tendrils that erupt in rows; they inflict **Thrombosis**, which
    hurts when you run or jump.
  - **Stomp Wave** — a ground slam with a growing ring; jump over it, block it or stay out.
  - **Horde Call** — a shriek that stuns, blinds and raises infested mobs; then the Warden is
    exposed while it recovers.
  - **Charge** — a steerable rush that breaks blocks, knocks you down and slows you, ending exposed.
  - **Sculk Vomit** — arcing globs that leave poison clouds and sprout tendrils on impact.
- **Infested mobs:** nearby creatures can turn into the Warden's horde with their own jobs —
  bats detect and glow, pigs call, pillagers shoot, creepers swell and seed sculk, endermen carry
  blocks — and they stop fighting each other.
- **Allies:** groups of three or more illagers fight the Warden, evokers protect nearby raiders
  and cure the infested, and iron golems join in. Most other mobs flee the area.
- **Underground:** the Warden digs through earth to reach targets that escape or hide, emerges
  with a warning, and retreats for good after a stretch with nobody to hunt.
- **Death:** a longer requiem with souls that seed sculk and 320 experience. It drops its usual
  loot and has a **35% chance to drop a Warden Core**, the material for the Warden Gauntlets.
- **Boss targeting:** the Warden chooses targets through a shared threat table — damage, pets,
  noise and taunts all count, with a short target lock so it does not flip every hit — shown on
  a boss bar. Every number lives in the server config (`wardenRework`, health, damage, speeds,
  digging, control, targeting), and `wardenRework = false` returns the vanilla Warden.

## Crossbow 2.0 — ten modules and four tiers

The vanilla crossbow becomes a modular pistol: quicker to load, lighter on its feet, and upgraded
at the smithing table instead of the enchanting table (it takes no enchantments).

- **Crafting:** put a crossbow in the base slot and an **Upgrade Kit** in the addition slot.
  Optionally put a **Reinforcement Template** in the template slot to raise its tier at the same
  time. Installed modules replace the previous one; durability, name and prior upgrades are kept.
- **Reinforcement:** levels 1 through 4, each giving **+1 bolt damage and +5% bolt speed**. A
  template only applies if it is higher than the current tier. Illagers drop them (rarer tiers from
  rarer illagers; raid captains double the chance and can add a level). Upgrade kits drop from
  illagers too.
- **The ten modules** (each changes how the crossbow is used, not just numbers):
  - **Repetition** — loads one bolt and fires a fast burst; cannot reload until the burst ends.
  - **Heavy Bolt** — pierces several bodies; every body struck raises the damage of the next.
  - **Harpoon** — a visible rope reels the target in; stuck in a block, crouching pulls you and
    releasing the crouch snaps the rope.
  - **Detonator** — bursts on impact without breaking blocks; shoves the shooter and hurts them
    a little if nearby.
  - **Stealth** — silent, no trail, ambush bonus on targets not aiming at you, and crouching adds
    damage and accuracy; mobs notice you 5% later per level.
  - **Ricochet** — bounces off blocks and hops between entities with slight aim assist, keeping
    the bolt's speed.
  - **Evoker's Bait** — a wave of Evoker Fangs hurts nearby foes without touching the shooter and
    heals the shooter.
  - **Shackle** — roots the target (bosses are only slowed), then leaves lingering slowness.
  - **Bait Call** — lures game animals to a wide point and deals bonus damage to them; does not
    affect monsters or players.
  - **Totem** — kills with the crossbow can drop a floating totem that gives the shooter
    Resistance and Haste when picked up.
- The crossbow's charge time, bolt speed, damage and movement penalty are all in the server
  config (`crossbowRework`, `crossbowChargeTicks`, `crossbowBoltSpeed`, `crossbowBoltDamage`,
  `crossbowMoveFactor`), and `crossbowRework = false` returns the vanilla crossbow.

## Gauntlets — the 32nd weapon family

A pair of gauntlets for both hands, in wood, iron, gold, diamond, netherite and **Warden** tiers.

- **Two hands, two fists:** gauntlets stack to two and are worn in both hands. Every hit
  alternates hands, and both mouse buttons throw the same punch. Pressing the swap-off-hand key
  (`F`) splits a stack so you can put on the pair.
- **Combo of four:** land four hits within three seconds and the fourth is a **finisher** — double
  damage, critical effects, slowness, weakness and a knockback that knocks the target down.
- **Fast and short:** five ticks between hits, 2.8 blocks of reach, 30°/25° cone; no charge, no
  guard and no special move, just the fastest hands in the mod.
- **Renders as a worn gauntlet**, replacing the hand model and following its animations.
- **Warden Gauntlets:** hold **both attack buttons together** for five seconds while slowed; the
  chest then fires a **sonic beam** for five seconds that ignores armour, protection and shields,
  followed by a 30-second cooldown. Craft with a **Warden Core** plus the previous tier; the core
  drops from the Warden 35% of the time.

## Dual wielding and two-handed weapons

- **Hand rules for every weapon:** one-handed, dual or two-handed. Two-handed weapons claim both
  hands — you cannot hold a second weapon — and the game shows a red subtitle if you try.
- **The duel:** with a weapon in each hand, the left button swings the **main hand** and the use
  button (right click or its key) swings the **offhand**. Both weapons are slower while you fight
  with two, the offhand gets its own small cooldown bar under the crosshair, only one weapon
  charges at a time, and the offhand has no special or guard while the duel is on.
- **Offhand food has priority:** if your offhand carries food and your main hand does not, the
  use button eats from the offhand instead of being stolen by a trident or a shield.
- **A gauntlets pair** is its own case: both buttons punch and the hands take turns.

## Fighting feels different

- **Halberd stances:** the halberd has two modes, **cut** and **spear**, toggled with the use
  button. Switching costs a moment of speed and prevents an attack, so you commit to the stance.
  Both stances have their own reach, cone and swing, and packs can define stances for other weapons.
- **Hoes are weapons now:** every tier has a real attack speed and damage (from wood/gold up to
  netherite), hits everything in front of it, and no longer has a right-click sweep; it also has
  its own two-handed scything animation and swings.
- **Axe:** a diagonal chop that recoils when it lands.
- **Shields:** recover guard 50% faster, and a shield plus a sword in the other hand add their
  guard points together. A shield in the off hand always works, even with a two-handed weapon or
  an empty main hand.
- **Trident:** charging a trident throw no longer slows you down, and the trident is carried in
  one hand with its own aimed poses.
- **Every weapon reacts to its own hits** in first person, and third-person animations now include
  look pitch, weapon-specific swings for each family, two-handed grips and aimed poses for guns
  and bows. Mining and interacting keep vanilla's animations.
- **In combat:** an empty hand only shows fighting poses while a fight is live.

## Crosshairs, arrows and the projectile preview

- **Reactive crosshair:** the crosshair and bars appear when you aim at a target, attack or mine,
  and stay longer after real combat hits. Mining alone does not keep them up. Client config key:
  `hud.reactiveCrosshair`.
- **Bow rework (on by default):** a shorter 16-tick draw, faster arrows, less slowdown while
  drawing, and taking a combat hit interrupts the draw. It has its own switch and numbers in the
  server config (`bowRework`, `bowDrawTicks`, `bowArrowSpeed`, `bowArrowDamage`, `bowMoveFactor`).
- **Projectile preview:** a thin line from the weapon to where the shot will land, with a ring on
  the target. Green when the path is clear, orange when it crosses a body, and grey for another
  player's line. It only appears when you have ammo in hand, fades near the weapon, and can be
  tuned or switched off in the client config (`hud.projectilePreview*`).

## Survival: food, drink and healing

`survivalRework` (on by default; `false` restores vanilla hunger exactly) changes what eating
means.

- **Eating no longer fills the hunger bar directly.** Food now gives **satiety** — a digestion
  timer shown as a silver underline under the hunger bar — and **saturation**, extra points that
  speed up the refill while they last.
- **Digestion:** while satiety lasts, the food bar refills four times faster (one point every half
  second) and saturation adds a bonus point at each pulse. Without digestion it refills slowly,
  one point every two seconds. A full bar rests until it drops; the Hunger effect disables
  digestion and drains saturation twice as fast.
- **Healing:** natural healing runs at 2 HP per second and spends one food point per HP, but stops
  at a floor of six food points. Food is now a resource you spend in a fight.
- **Drinking:** potions stack to eight, heal 6/12 and drink in half a second; honey takes three
  seconds and milk two. Drinks are no longer interrupted by damage. Meals are interrupted by
  damage only if you are not guarding, and you can guard and eat at the same time.
- **Meal pacing:** chewing is 20% longer for every course, each meal type has a short use cooldown
  (2, 6 or 10 seconds; potions 3 seconds) and its own stack size (snacks 24, meals 16, feasts 6).
- **Special foods:** golden carrot grants Night Vision (45 s), pumpkin pie grants Absorption I
  (20 s), rabbit stew grants Regeneration I (5 s). A normal golden apple is a regular meal; the
  enchanted one is a fast battle snack with no digestion.
- **Pocket meals:** food in the offhand wins the use button over the main hand.

## For mod and modpack authors

- **Weapon packs** live in `config/cortescombat/weapons/` as `.yaml` files. The mod writes
  `balance_<group>.yaml` for its own weapons (rewritten only when its balance changes) and
  `auto-<modid>.yaml` for weapons detected from other mods; your own files win over both. The
  first launch writes an annotated `ejemplo.yaml.example` and a ready resource-pack folder. See
  `docs/custom-weapons.md` (English) / `docs/custom-weapons.es.md` (Spanish).
- **Stances and modes** are part of the YAML (`modes` / `stances`): a weapon can define several
  stances with their own verbs and numbers; the halberd's built-in `corte` / `lanza` entries are
  the reference example.
- **Tags and data:** item tags still pull other mods' weapons into the combat families, and the
  `cortescombat:no_digestion` item tag opts a food out of the digestion system on both sides.
- **Server config:** `cortescombat-server.toml` holds the master switches `combatRework`,
  `survivalRework`, `bowRework`, `crossbowRework`, `wardenRework`, `particles`, the warhammer
  cap/penetration, all bow/crossbow numbers, the Warden and shared boss-targeting values, and
  `debug`. The server sends the relevant values to clients on join, so tooltips and HUD match
  what the server will charge.
- **Commands:** `/cc stats` prints the resolved numbers of the item in your hand and where each
  value came from; `/cc export weapons` writes a timestamped copy of the current balance;
  `/cc reload` reloads the weapon packs; `/cc packs` lists what loaded; `/cc warden` toggles a
  debug overlay for the nearest Warden (path, target, threat table, aggro, allies).
- **World rule:** `doCortesReworkCombat` still toggles the combat rework per world.

## Fixed along the way

- A shield alone in the off hand now guards; it used to lose to an empty main hand.
- Golden durability bars no longer overflow after 32 uses, and golden pickaxes now properly
  include iron, copper, lapis lazuli and redstone ores in stone and deepslate.
- A stuck arrow no longer shakes the camera.
- Offhand food is no longer blocked by a trident, shield or other usable main-hand item.
- Gauntlet stacks split cleanly with the off-hand swap key so a pair can be equipped.
- A loaded Arcabuz no longer loses its loaded pose when you switch items and come back.
- Aiming a loaded crossbow no longer keeps the targeting clock and crosshair lit forever; the
  preview line now only appears in combat or with a nearby target (or a bolt passing close).
- The crossbow preview's orange warning margin was wider than a player (1.5 blocks); it is now
  0.15, so the warning colour matches whether the bolt actually crosses a body.
- The Arcabuz's orange target squares now scale to the target's body instead of drawing a fixed
  box (a large slime finally gets a box that fits it).
- The trident and spear are held and scaled correctly in third person again.
- Mungus and Fly Lord can no longer be stacked on the same Arcabuz.
- Single-clicking a block in creative breaks it immediately again, as in vanilla; mining no
  longer waits for the attack cooldown or a raised guard to clear.
- Client startup through the Kilt (Fabric) compatibility layer no longer crashes: the crossbow
  sprint redirect is now optional when `aiStep` lacks NeoForge's extra `isUsingItem` call.
- Forge 1.20.1 clients no longer crash at startup on the third-person gauntlet layer: its
  redirect handler is an instance method now, as Mixin 0.8.5 requires for instance targets.
- Forge 1.20.1 clients no longer crash when the Dreadlens beam or a projectile trail is drawn:
  their quads now fill vertex elements in the format's order (UV before colour).
- Forge 1.20.1 servers no longer crash when a player lands a hit: the copper-weapon check asked
  the gauntlet family (which has no copper tier) for an item name on every hit.
- On Forge 1.20.1 the Dreadlens beam and projectile trails now render: their shader descriptors
  now list the vertex attributes (1.20.1 only binds them when present), and the beam follows the
  1.20.1 camera axes instead of spawning behind the player.
- The Halberd switches between cut and spear stance with right click on Forge 1.20.1 again: the
  stance message and server handler were already there, the 1.20.1 client input never sent it.
- Crossbow module and reinforcement layers no longer draw on a plain crossbow on Forge 1.20.1,
  whose item renderer ignores tint alpha.

## Under the hood

- Networking stays tolerant of optional messages: a client with a different version ignores messages it does not know instead of being disconnected or crashing.
