# Starhaven

A lone-astronaut space-survival mod for Minecraft: build a Fabricator, a spacesuit and a small shuttle, fly to the
Moon, survive on limited oxygen, scan what you find and build a bright, pressurised habitat that feels like home.
Inspired by the atmosphere of Subnautica; all content is original.

**Version** 0.1.0-stage1 (first playable build) · **Minecraft** 1.21.1 · **Fabric Loader** ≥ 0.16 ·
**Requires** Fabric API (0.116.x for 1.21.1) · **Java** 21 · singleplayer first.

## Install
1. Install Minecraft 1.21.1 with the Fabric Loader (fabricmc.net installer).
2. Put `starhaven-0.1.0-stage1.jar` and Fabric API for 1.21.1 into `.minecraft/mods/`.
3. Start the Fabric 1.21.1 profile and create a new **Survival** world (any settings).

## Your first session
1. **Welcome.** You start with a PDA. Right-click it any time: the Guide tab explains everything, hints you have seen
   are kept there.
2. **Gather.** Iron, copper, redstone, a little gold, sand (glass), wool, plus coal. A furnace and a bucket help.
3. **Fabricator.** At a crafting table: iron – copper – iron / glass – crafting table – glass / iron – redstone – iron.
   Place it and right-click. Categories on the left, blueprints in the middle, ingredients (have / need) on the right.
4. **Equipment.** Fabricate the four Spacesuit pieces and wear them, an Oxygen Tank (keep it in your inventory), the
   Scanner and the Habitat Builder. The suit holds 45 s of air; every tank adds 90 s.
5. **Power and fuel.** Fabricate 2–3 Solar Panels, a Battery and a Fuel Refinery and place them touching each other
   in daylight. Put coal or charcoal in the refinery: 2 coal = 1 Fuel Canister. You need **6 canisters** for the
   Moon (600 fuel). Right-click any power block to see power made / used.
6. **Shuttle.** Fabricate Circuit Boards, Structural Panels, a Rocket Engine, Fuel Tank, Cockpit Module and 2 Landing
   Gear, then the **Skylark Kit**. Right-click flat ground with 5×5 free space to assemble the Skylark.
7. **Pack.** Right-click the Skylark to sit in the cockpit. Put the canisters in the fuel slot (top right). Put
   habitat supplies in the cargo hold: 16 Structural Panels, 6 glass, 4 copper, 2–3 solar panels, a battery, an
   Oxygen Generator, a Fuel Refinery. Bring spare oxygen tanks.
8. **Launch.** The cockpit shows the Moon, the fuel it costs and what you will have left. Press **Launch**. Jump
   reopens the console while seated; sneak climbs out when landed.
9. **The Moon.** You land automatically. Outside is vacuum: watch the O₂ bar next to your hotbar. Gravity is 1/6 —
   jump high, fall softly. Climb back into the shuttle at any time: the cabin has air and refills your suit.
10. **Scan.** Hold right-click with the Scanner on regolith, ilmenite (dark ore in the rock) and lunar ice (bluish,
    in crater floors). Discoveries go to the PDA and unlock titanium blueprints and fuel from ice.
11. **Build a home.** Hold the Habitat Builder, right-click the air and choose **Habitat Room**. Aim at flat ground: a
    green box shows where it will go (red explains what is wrong). Right-click to build. Then choose **Airlock** and
    aim at one of the room's round ports to snap it on.
12. **Air.** Place solar panels on the ground touching the outside wall (the hull carries power), then a Battery and an
    Oxygen Generator inside the room. The room fills with air in seconds. Enter through the airlock: close the outer
    door behind you, wait for the 3 s cycle, then open the inner door. Inside, your suit and tanks refill.
13. **Fuel for home.** The trip back costs 300. Mine lunar ice with a pickaxe, feed the crystals to a Fuel Refinery
    inside your base, and pour 3 canisters into the shuttle. Launch to Earth: you land back on your launch pad.
14. **Stranded?** An Emergency Recovery Beacon (Fabricator → Survival) channels for 5 s and brings you home; your
    shuttle stays where it is.

Saving and quitting is safe at any point, even mid-flight (you finish the landing when you return).

## Developing
See `CLAUDE.md` for build and test commands and `docs/` for design, architecture, progress and test results.
