# Decisions

1. **Restart as a standalone mod (Starhaven).** The Ad Astra addon (Starbound Frontier) is archived (branch
   `archive/starbound-frontier`, tag `starbound-frontier-final`, bundle in `/home/user/project-archives/`). A
   self-contained mod keeps the feel, balance and UI under our control and needs only Fabric API.
2. **Fabric 1.21.1 + Mojang mappings/Parchment**, Loom 1.13. Stable target with mature Fabric API (attachments with
   sync, data-driven dimensions).
3. **Oxygen lives in the suit (player attachment) and in tank items**, drained suit-first. No extra slots or keybinds:
   tanks just sit in the inventory.
4. **Breathable spaces are logical habitat modules**, not flood-filled air. Prefab modules with ports make sealing
   reliable, cheap to compute and easy to explain ("pressurised / breach / airlock open").
5. **Hull blocks are unbreakable, built and removed only by the Habitat Builder with a full refund.** No griefable
   seals, no duplication, no mystery leaks. A hull destroyed by other means (explosions, commands) marks a breach that
   the builder repairs.
6. **Power is a contact grid** (machines, batteries, cables and habitat hulls conduct). No voltage tiers, no
   per-cable throughput, numbers shown on every power block.
7. **One shuttle class, automatic flight.** No manual piloting or orbital mechanics (brief exclusions). Travel is a
   short, skippable-feeling sequence; fuel is the only resource that gates it.
8. **Moon gravity via vanilla attributes** (`gravity`, `fall_damage_multiplier`) — no mixins needed.
9. **Fabricator recipes are code-defined** so the screen can show categories, descriptions and unlock conditions.
   The Fabricator itself is a normal crafting-table recipe.
10. **No mixins in Stage 1.** Everything uses Fabric API events and vanilla extension points.
11. **Programmatic UI theme** (white frame, navy displays, teal/orange accents) instead of GUI textures: consistent and
    resolution-independent.
12. **Tests run the real game**: GameTests for units, a dedicated-server self-test for the whole loop plus a restart,
    and a real client under Xvfb for screenshots.
