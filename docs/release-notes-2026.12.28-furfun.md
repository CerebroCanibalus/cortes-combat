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
affection events. Defence still matters: shields, guard and armour resolve before the conversion,
so protective gear reduces how much affection a hit delivers instead of subtracting a health
pool. When Love reaches capacity, the player undergoes a safe-release event: hearts and milk
buckets are scattered into the world, a dedicated message announces the occasion, and the player
returns with Love reset.

Supporting policy changes:

- **Nutrition simplified.** The hunger bar and its related indicators are decommissioned. The
  player is kept comfortably fed at all times.
- **Love attrition.** Every mob defeated now reduces Love by 1 heart, and Love drains 1 heart
  every 10 seconds, keeping the resource a continuously managed metric rather than a static
  meter.
- **Anti-Love Balm** remains available through official channels for controlled reductions.

## Companion Programme

Every hostile and ambient mob is now a **Kissy Furry**. Existing worlds are migrated
automatically, and all future arrivals are intercepted so the roster remains consistent. Kissy
Furries use the standard melee attack, which is routed through the Love conversion layer; an
ambient programme maintains a small population of nearby companions over time. Each companion
receives its own colour tint and a dedicated voice profile.

## Onboarding and Class Framework

New players are no longer dropped into the world without guidance. On first entry a selection
screen presents four approved profiles — **Chud**, **Bogus**, **Pingus** and **Tripalopus** —
each with tuned attributes, an affinity bonus and a dedicated service weapon. The chosen class
persists across death; Love does not. This gives every session a defined role and a reason to
return to the field.

## New Field Units

Two complementary units expand the encounter roster:

- **Napoleoco** — an orbital saturation platform. It circles its target like a conventional squad
  skirmisher for five seconds, then plants for 1.5 seconds and releases a rapid barrage of arrows
  from a deliberately slow-tracking aim vector. After the volley it resumes orbital movement. It
  carries its own voice profile and yields RAM when decommissioned.
- **Antonieta** — a pressure-release unit. It pursues, fully immobilises itself and expands
  during a 1.5-second fuse; on detonation it launches itself away from the target without being
  destroyed and can repeat the cycle after a short cooldown. Its own idle and detonation
  recordings are now its official acoustic signature.

## Commerce Platform 2.0

The AI Vendor has been fully re-platformed. It is now a **next-generation experimental AI unit
from AliBaBa**, powered by the QwenAI reasoning core: a four-legged mechanical agent whose
chassis supports a borosilicate glass chamber containing a floating, rotating QwenAI emblem.
The unit ships with a full animated 3D model, articulated legs, a camera-head that follows the
player, a status antenna and a complete mechanical sound suite (idle, servo, confirmation beep,
boot, purchase and step). Fourteen localised engagement lines covering QwenAI and AliBaBa are
delivered through chat at regular intervals.

The vendor interface has been redesigned around a live animated close-up of the camera head with
pointer tracking, a rotating dialogue panel and a real-time RAM counter. The catalogue is now
paginated at 16 items per page across three pages, with page controls and mouse-wheel
navigation. Each entry shows the actual item, including enchantments, potion effects and the
effective price. When the **AliBaBa Hat** is carried in the inventory, all prices are reduced by
25% automatically.

### Catalogue expansion

- **Enchanted tools and weapons (7):** diamond pickaxe, axe, shovel, sword, bow, diamond ropera
  and netherite ropera with curated enchantment sets.
- **Potions (7):** strong healing, strong swiftness, strong strength, strong regeneration, long
  night vision, long fire resistance and splash harming.
- **Exclusive products (5):**
  - **AliBaBa Hat** — permanent 25% store-wide discount while carried.
  - **Napoleoco Microphone** — a portable rapid-arrow burst.
  - **Antonieta Fuse** — a localised plush detonation that shakes non-player mobs, breaks no
    blocks, harms no players and launches the user forward.
  - **Vendor Remote** — opens the commerce interface without requiring the unit on site.
  - **Mystery Parcel** — eight randomised outcomes ranging from diamonds and RAM to a
    complimentary companion.
- **Helluva Bunny Summoner** — 300 RAM. Using it calls the Helluva Bunny directly to the
  player's location and freezes the End countdown.

Every offer is delivered fully formed: enchanted gear arrives with its enchantments applied and
potions arrive with their effects prepared.

## End-of-Cycle Event: Helluva Bunny

The 30-minute End cycle remains active and now follows a single unified termination path. The
Helluva Bunny — a Minecraft rabbit wearing a modelled witch hat, rendered at triple scale — is no
longer summoned by kill counts. A countdown notifies participants at 10 and 20 minutes, and the
boss can also be summoned early through the vendor. On termination, the epic decommission
sequence runs regardless of what defeated it: visual lightning, totems, hearts, dragon death
audio and an explosion finale. The final statement and the credits (all roles credited to
**Mateo O Algo**) are rendered centred on a dedicated credits screen; closing it exits the world.
When the credits open, all mod creatures are cleared and the player is placed under protection
until departure.

## Throughput and Polish

- **Arcabuz doubled throughput:** reload reduced to 1.25 seconds and fuse delay reduced to half a
  second, with the Mecha Corta enchantment scaling proportionally and the model animation
  resynchronised to the shorter fuse.
- **Credits and dialogues:** the full epic sequence and credits now trigger regardless of what
  defeated the Helluva Bunny; the vendor's dialogue appears in chat; the vendor interface is
  crisp and free of background blur.

Feliz día de los Inocentes