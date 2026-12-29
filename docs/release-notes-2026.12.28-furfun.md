# Cortes Combat — UltraHotMaximusFurFun2026 (2026.12.28-furfun)

Release channel: **1.21.1** (NeoForge 21.1.250) · Build `2026.12.28-furfun`

## A change of course

After a full review of the combat-first roadmap, the team reached a clear conclusion: the
weapon-driven direction has run its course. Effective immediately, Cortes Combat pivots to an
**affection-and-wellbeing framework** where every interaction feeds a single measured resource:
love. This release is the first complete implementation of that strategy. It is not a preview,
not an option, and not a side mode: it is what the mod is now. Existing systems have been
reclassified, every hostile encounter has been reassigned, and the commercial layer has been
rebuilt around a new service model.

## Unified Affection Health

The traditional health bar is retired. Player vitality is now represented exclusively by
**Love Hearts**, which begin empty and fill in response to incoming damage, kisses and other
affection events. Damage mitigation remains meaningful: shields, guard and armour resolve before
the conversion, so defensive gear still matters — it simply converts pain into affection instead
of subtracting a pool. When Love reaches capacity the player undergoes a safe-release event:
hearts and milk buckets are dispersed into the world, the custom `love_explosion` damage type
produces the appropriate message, and the player returns with Love reset. All incoming damage is
intercepted at `LivingDamageEvent.Pre` so the shield/armour order is preserved.

Supporting policy changes:

- **Nutrition simplified.** The hunger bar, exhaustion path and digestion underline are
  decommissioned. Satiety and saturation are held at maintenance level every tick.
- **Love attrition.** Every mob kill now reduces Love by 1 heart, and Love drains 1 heart every
  10 seconds, keeping the resource a continuously managed metric rather than a static meter.
- **Anti-Love Balm** remains available through official channels for controlled reductions.

## Companion Programme

Every hostile and ambient mob is now a **Kissy Furry** (`cortescombat:furro`). Existing worlds are
migrated within a 48-block radius on a one-second cadence, and `EntityJoinLevelEvent` intercepts
all future arrivals so the roster remains consistent. Kissy Furries use the standard melee
attack, which is routed through the Love conversion layer; an ambient spawner maintains up to
eight nearby companions at ten-second intervals. Each companion receives a deterministic hue
derived from its UUID and a dedicated voice profile.

## Onboarding and Class Framework

New players are no longer dropped into the world without guidance. On first entry a selection
screen presents four approved profiles — **Chud**, **Bogus**, **Pingus** and **Tripalopus** —
each with tuned attribute modifiers, an affinity bonus and a dedicated service weapon. The chosen
class persists across death; Love does not. This gives every session a defined role and a reason
to return to the field.

## New Field Units

Two complementary units expand the encounter roster:

- **Napoleoco** (`cortescombat:napoleoco`) — an orbital saturation platform. It circles the
  target like a conventional squad skirmisher for five seconds, then plants for 1.5 seconds at
  its current position and releases a 16-arrow-per-second burst from a deliberately slow-tracking
  aim vector. After the volley it resumes orbital movement. It carries its own voice profile and
  drops RAM on decommission.
- **Antonieta** (`cortescombat:antonieta`) — a pressure-release unit. It pursues, fully
  immobilises itself and expands during a 1.5-second fuse; on detonation it launches itself away
  from the target without being destroyed and can repeat the cycle after a short cooldown. Its
  idle and detonation recordings are now its official acoustic signature.

## Commerce Platform 2.0

The **AI Vendor** has been fully re-platformed. It is now a four-legged mechanical agent whose
chassis supports a borosilicate glass chamber containing a floating, rotating **QwenAI** emblem.
The unit ships with a full 3D model, articulated leg animation, camera-head tracking, an antenna
status light and a complete synthesized mechanical sound suite (idle, servo, confirmation beep,
boot, purchase and step) produced with ffmpeg. Fourteen localised engagement lines covering
QwenAI and AliBaBa are delivered through chat at regular intervals.

The vendor interface has been redesigned around a live animated close-up of the camera head with
pointer tracking, a rotating dialogue panel and a real-time RAM counter. The catalogue is now
paginated at 16 items per page across three pages, with `<` / `>` controls and mouse-wheel
navigation. Each row renders the actual item stack, including enchantments and potion contents,
plus the effective price. When the **AliBaBa Hat** is carried in the inventory, all prices are
reduced by 25% automatically.

### Catalogue expansion

- **Enchanted tools and weapons (7):** diamond pickaxe, axe, shovel, sword, bow, diamond ropera
  and netherite ropera with curated enchantment sets.
- **Potions (7):** strong healing, strong swiftness, strong strength, strong regeneration, long
  night vision, long fire resistance and splash harming.
- **Exclusive products (5):**
  - **AliBaBa Hat** — permanent 25% store-wide discount while carried.
  - **Napoleoco Microphone** — a portable 16-arrow saturation burst.
  - **Antonieta Fuse** — localised plush detonation: shakes non-player mobs, breaks no blocks,
    harms no players, and launches the user forward.
  - **Vendor Remote** — opens the commerce interface without requiring the unit on site.
  - **Mystery Parcel** — eight randomised outcomes ranging from diamonds and RAM to a
    complimentary companion.
- **Helluva Bunny Summoner** — 300 RAM. Using it calls the Helluva Bunny directly to the
  player's location and freezes the End countdown.

All offers are materialised as real item stacks through a shared stack builder, so enchantments
and potion effects behave exactly as if obtained elsewhere.

## End-of-Cycle Event: Helluva Bunny

The 30-minute End cycle remains active and now respects a single unified termination path. The
Helluva Bunny — a Minecraft rabbit with a modelled witch hat, rendered at triple scale with a
dedicated nameplate anchor — is no longer summoned by kill counts. A countdown notifies
participants at 10 and 20 minutes, and the boss can also be summoned early through the vendor.
On termination, the epic decommission sequence runs regardless of the damage source: visual
lightning, totems, hearts, dragon death audio and an explosion finale. The final statement and
the credits (all roles credited to **Mateo O Algo**) are rendered centred on a dedicated credits
screen; closing it exits the world. At the moment credits open, all mod entities are cleared and
the player is placed under protection until departure.

## Throughput and Reliability

- **Arcabuz doubled throughput:** base reload reduced from 50 to 25 ticks and fuse delay from 20
  to 10 ticks. Mecha Corta now scales proportionally (8 and 5 ticks); the model's fuse strip
  timing was resynchronised to the new fuse length.
- **Punchy removed from the development client** so the official viewmodel and body-pose
  pipeline is the single source of truth.
- **Credits lifecycle fixes:** non-player kills now trigger the full epic sequence and credits;
  robot dialogue is delivered through chat rather than action-bar subtitles; the vendor screen no
  longer applies the vanilla menu blur over the panel.
- **Quality gate:** 1,056 automated tests pass; build produces
  `Cortes-combat-2026.12.28-furfun-1.21.1.jar`.

Feliz día de los Inocentes