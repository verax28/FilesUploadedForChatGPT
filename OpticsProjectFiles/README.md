# Thaumic Optics

A mirror-optics addon for **Thaumaturge** on **Minecraft 1.21.1 / NeoForge 21.1.x**, built from
`Thaumic_Optics_дизайн-документ.pdf` (v0.2).

Thaumaturge already has paired mirrors, mirrored glass and the canonical right-click linking gesture.
Thaumic Optics builds upwards from that base instead of beside it: magic observation, stitched mirror
walls, a bird's-eye farseer table, and a silver call network.

## Content

| Object | Type | Purpose |
| --- | --- | --- |
| Mirror Eye (`mirror_eye`) | camera pane | Sight source: panorama ±360° in 45° steps, tilt ±45° in 15° steps, zoom 1–8×, range from config |
| Revelation Display (`revelation_display`) | monitor pane | Receives up to 4 channels, stitches with neighbours, pairs for transport and passage |
| Spider Eye (`spider_eye`) | early camera pane | Wide cold panorama, dazzled in light above the configured level, fed with spider eyes |
| Farseer Table (`farseer_table`) | block | Top-down view, radius 16–512 in 16-block steps, map and hologram modes, drinks vis |
| Call Mirror (`call_mirror`) | display upgrade | Member of a silver call network: rings, answers, shared calls |
| Call Hand Mirror (`call_hand_mirror`) | item | Pocket member of a network: trembles when it rings, answers from anywhere |
| Navigator Tablet (`navigator_tablet`) | item | Bound to a farseer table; shows the same map in the hand |

## Mechanics

**Attunement.** A wand (`#thaumicoptics:wands`, which is `#thaumaturge:wands`)
right-click turns a mirror eye; sneak-right-click tilts it; an empty-hand right-click cycles zoom.

**Meeting an eye.** Right-click a camera while holding a display item: the item remembers that camera.
Placing the display creates the channel. Sneak-right-click an already placed display with another
bound display item to add a second/third/fourth channel.

**Stitching.** No multiblock exists. Neighbouring displays that share a plane, a facing and an owner are
one sheet; the renderer gives each block its own cell of the sheet's picture, so 2×2, 4×4, 5×5, 1×8 and
the full-height 2×1 mirror all work from the same rule. Sneak-right-click with a wand switches between
one whole picture and mosaic; a redstone signal silences the display.

**Pairing, transport and passage.** Sneak-right-click a display with Thaumaturge's *hand mirror* to
remember it, then sneak-right-click its partner: the two sheets are a pair. Right-click a paired sheet
with an item in hand to send part of the stack through (4 items per mirrored block, 16 items per vis).
Right-click it with an empty hand to walk through: 1×1 slots need you to crawl, full-height mirrors and
2×2 sheets are doorways. Passage is teleportation on the server, never a through-rendered portal, and
costs vis.

**Farseer table.** Wand right-click changes the radius and reports it in the action bar. Ctrl-right-click
toggles map/hologram, Ctrl-Shift-right-click links the table to its nearest neighbour (16 blocks) or
unlinks it. A hologram is capped at 256 blocks plus 64 per linked table, and linked tables share one
picture, one radius and one relief: each table carries its own 16 × 16 columns of the shared heightmap, so
a 2 × 2 cluster holds a single 32 × 32 relief. Upkeep drains vis proportional to the radius; without vis the
picture freezes.

**Calls.** Sneak-right-click a call mirror with a hand mirror to enrol the pocket mirror in its network.
Empty-hand right-click a call mirror to ring the network; the called mirrors ripple until someone
right-clicks them to answer, and up to four participants share the call. During a call the mirrors show
the view out of each other's faces. A pocket mirror in a network rings with a chime and can answer from
anywhere.

**Research.** Five entries hang off `thaumaturge:mirror` in the Artifice category: Sight Through Silver,
Eyes of the Weaver, Stitching Mirrors, The Farseer's Table and The Silver Call. Recipes are Thaumaturge
infusion and arcane-workbench recipes, with the aspects from the design document (Sensus, Auram, Vitreus,
Lux, Vacuos, Motus, Cognitio, Bestia, Tenebrae, Vinculum).

## How sight is drawn

A channel picture is composed on the CPU (`client/vision/AuraSight`) into a small dynamic texture per
channel: a bounded ray march for camera eyes, a colder wide panorama with a vignette for spider eyes, and
a surface sample for farseer maps. Pictures refresh at `channelRefreshPerSecond`, never per frame, and the
client keeps at most `maxActiveChannelsPerClient` channels busy. Camera panes that are unloaded, out of
sight or unfed show the muted ripple instead of a black square.

This is the one deliberate divergence from chapter 7 of the design document, which specifies off-screen
`RenderTarget` capture with a virtual camera. The capture path is isolated behind
`ChannelTextures`/`AuraSight` and can be replaced by an FBO capture without touching linking, stitching,
calls or transport — but it must be replaced by something that has actually been run in a client, which
this CPU sampler has the advantage of being.

## Other decisions worth knowing

* Cross-dimension passage, transport and calls are refused with a message. The document's "Ender echo"
  upgrade item is not implemented; `mirror_call_network` recipes are the place to add it later.
* Call addressing is network-wide ("everyone in the network rings") rather than per-addressee cycling;
  the first four who answer share the call.
* Painter's `required_knowledge` uses Thaumaturge's `theory`/`observation` knowledge types against the
  Artifice category.
* All numbers live in `TOConfig` (COMMON config), including passage/transport toggles.

## Build

```
./gradlew build
```

Built against NeoForge 21.1.268. Thaumaturge is an `implementation` dependency from CurseMaven
(`curse.maven:thaumaturge-1628024:9452543`, Thaumaturge 1.1.0 for 1.21.1) so that the dev runs load it;
the only direct API use is `AuraHelper` for vis, funnelled through `compat/ThaumaturgeCompat`. Its own
mandatory dependencies, Lithostitched and Curios, are `runtimeOnly` entries in `gradle.properties` so
`runClient`/`runServer` keep working. `./gradlew runClient -PquickPlayWorld="Mirror Test"` drops the
dev client straight into a world instead of the title screen.

Resources under `src/main/resources` are generated by `tools/generate_assets.py` (blockstates, models,
recipes, research entries, loot tables, localisation and textures). Edit the script and re-run it, or edit
the JSON directly and keep the script in step.

## Status

First playable slice: registries, linking, channels, stitching, transport/passage, farseer table with
navigator tablet, call network with pocket mirrors, recipes, research and both localisations are in
place.

Verified in a dedicated dev server (NeoForge 21.1.268, Thaumaturge 1.1.0, Lithostitched 1.8.1, Curios
9.6.1): the mod loads, all five research entries and every recipe, loot table and tag parse cleanly, the
panes place and tile a 4x4 sheet, their block entities tick (0.2 ms/tick), survive `/reload` and a save,
the farseer table and displays come up, Thaumaturge's aspect index picks up all seven of our items, and
breaking a pane's support block removes the pane.

Not verified: everything that needs a player — wand gestures, introducing an eye to a display, the
stitched picture on screen, transport, passage, calls and the navigator tablet — is compile-verified
only and needs hands-on time in a client.
