# Changelog - Chef and Serve

All notable changes to the **Chef and Serve: The Culinary Exchange** mod are documented in this file.

---

## [1.0.0] - Official Release (2026-11-16)

### Major Highlights & New Features

#### 1. Restaurant Management & 5-Tier Progression
- **Interactive Shop Bell & Reception Stand**:
  - Full GUI for opening/closing restaurant, renaming your establishment, inspecting seating, menu diversity, customer satisfaction, and total served progress.
  - Multi-tier upgrade pathway from **Tier 1 (Local Eatery)** to **Tier 5 (Michelin 3-Star)**.
  - Upgrading requires meeting thresholds for dining seats, menu dishes of appropriate quality, total customers served, and customer satisfaction rates.
  - Progression requirement rebalanced to **50 customers served** for Tier 1 -> Tier 2, scaling proportionally to Tier 3 (125), Tier 4 (250), and Tier 5 (500).

#### 2. Customer Party Arrival & Outdoor Waiting Queue System
- **Group Arrival System (1–6 Diners)**:
  - Customers can now arrive as solo diners, couples, small trios, families, or large party banquets (1–6 people).
  - Smart Table Allocation: party members automatically seek and occupy dining spots around the same table.
  - Party Pacing / Breathing Buffer: each additional person in an arriving group extends the next spawn cooldown (+5 seconds per extra diner) so the chef has time to prepare multi-dish orders.
- **Outdoor Waiting Queue & Patience**:
  - When all restaurant tables are full, new arrivals wait patiently outside near the front entrance for up to 30 seconds.
  - Visual waiting progress indicator above waiting customers.
  - If a table frees up, waiting customers are promptly seated with pleasant chimes and happy particles.
  - If the wait timer expires, customers leave angrily, giving a Popularity penalty.

#### 3. Popularity & Spawn Frequency System
- **Balanced Popularity Bar (-100 to +100)**:
  - Popularity starts at 0% and directly drives customer arrival frequency and customer quality without gating restaurant upgrades.
  - Fast service (<30s) and favorite dishes award bonus popularity; timeouts and wrong orders penalize popularity.
  - Base customer arrival interval tuned to **30–45 seconds** (with a 15-second minimum floor), eliminating customer rushing and giving chefs breathing room.

#### 4. 5-Tier Gradient Star Quality & Palette Realignment
- **Food Quality Star Colors**:
  - **1★ (White):** Common home-cooked dishes.
  - **2★ (Green):** Well-prepared dishes with boosted nutrition.
  - **3★ (Aqua / Cyan):** Rare culinary specialties (matches item Rare tier like Mithril).
  - **4★ (Yellow / Gold):** Epic gourmet delicacies (Yellow tier starts here!).
  - **5★ (Red / Bold):** Masterpiece dishes with tier-III buffs and double rewards.
- **Pure Item Stacking**:
  - Meals stack cleanly up to 64 without intrusive perishable timers.

#### 5. Dynamic Reward Scanner & 5-Rarity Percentage System (Option A)
- **Universal Cross-Mod Mineral Scanner**:
  - Scans and indexes ingots, gems, ores, and raw materials from Vanilla Minecraft and ANY installed mod at runtime into 5 distinct Reward Rarities: `COMMON`, `UNCOMMON`, `RARE`, `EPIC`, and `LEGENDARY`.
- **Exact Customer Tier Weighted Roll Percentages (Option A)**:
  - **Tier 1 (1★)**: Common **70%** | Uncommon **20%** | Rare **10%** | Epic 0% | Legendary 0%
  - **Tier 2 (2★)**: Common **60%** | Uncommon **30%** | Rare **10%** | Epic 0% | Legendary 0%
  - **Tier 3 (3★)**: Common **50%** | Uncommon **30%** | Rare **20%** | Epic 0% | Legendary 0%
  - **Tier 4 (4★)**: Common **20%** | Uncommon **40%** | Rare **30%** | Epic **8%** | Legendary **2%**
  - **Tier 5 (5★ VIP)**: Common **10%** | Uncommon **20%** | Rare **35%** | Epic **25%** | Legendary **10%**
- **5-Rarity Classification**:
  - **Common**: Iron, Copper, Coal, Zinc, Tin, Aluminum, Flint, Nuggets (basic resources).
  - **Uncommon**: Gold, Redstone, Glowstone, Steel, Silver, Lead, Nickel, Osmium, Bronze, Brass (advanced metals & gold).
  - **Rare**: Diamond, Emerald, Lapis, Amethyst, Quartz, Rubies, Sapphires, Topaz, Fluorite, Evolution stones, Mithril (gems & rare metals).
  - **Epic**: Machinery/Magical Cores, Heavy Cores, Ghast Tears, Blaze Rods, EXP Bottles, Desh, Ostrum, Iridium, Obsidian (epic magic & space materials).
  - **Legendary**: Netherite Ingot/Scrap, Volcano Core, Ignis Core, Void Core, Ancient Core, Totem of Undying, Echo Shard, Vibranium, Unobtainium, Calorite, Ignitium, Awakened (boss & end-game god materials).
- **Stone & Ground Block Blacklist**:
  - Excluded plain building rocks and ground materials (Basalt, Deepslate, Tuff, Stone, Blackstone, Granite, Diorite, Andesite, Calcite, Sand, Gravel, etc.) and construction blocks (slabs, stairs, walls) from candidate reward pools.
  - **Universal `BlockItem` Exclusion**: Enforced that all placeable blocks (`item instanceof BlockItem`) are 100% blocked from dynamic reward scanning (with `minecraft:obsidian` preserved as the sole high-tier mineral block in Tier 4), permanently guaranteeing that stones like Basalt, Deepslate, or unmined ore blocks can never drop as restaurant loot.
  - Fixed false-positive indexing caused by NeoForge `c:ores_in_ground/*` carrier tags matching vanilla Basalt.
- **Loot Table Refinements**:
  - Removed `minecraft:enchanted_book` from `customer_rewards/tier_2.json` to preserve clean progression.

#### 6. Custom Loot Drop Configuration (`customlootconfig.toml`)
- **Dedicated Custom Loot Config**: Added `CustomLootConfig.java` registered as `customlootconfig.toml` in the global Minecraft config directory.
- **Enable/Disable Toggle**: When `enabled = true`, customer service rewards strictly use the 5-tier loot lists and roll counts configured in `customlootconfig.toml`. When `false`, the default dynamic scanner and loot tables operate normally.
- **Flexible Syntax**: Supports `"modid:item_name"`, `"modid:item_name:count"`, `"modid:item_name:min-max"`, and `"modid:item_name:min-max:weight"`.

#### 7. Smart Pathfinding & Collision Improvements
- Eliminated entity collision pushbacks against dining tables.
- Enhanced approach angle detection for chairs and sofas.
- Proximity stuck-detection auto-mount when within 2.5 blocks of the assigned chair.
- Support for carpeted and half-slab flooring up to 0.38m elevation difference.

#### 7. Mod Compatibility
- Seamless integration with **Kaleidoscope Cookery**, **Kaleidoscope Japanese Food**, **Farmer's Delight**, **MineColonies**, **MCA Reborn**, **Alex's Caves**, **Iron's Spells 'n Spellbooks**, and **Cataclysm**.

---

## [0.2.0] - Rebranding, 5-Tier Star Gradients & Pure Stacking Reliability (2026-11-14)

### Rebranding
- **Renamed to Chef and Serve:** The mod has been rebranded from *GourmetCraft* to **Chef and Serve**!
- Updated all in-game translation keys, display metadata, wand descriptions, and UI headers.

### Changed & Improved
- **Freshness System Deprecated & Removed:** Completely stripped out the time-decay freshness mechanic. Food items no longer store variable game timestamps, ensuring 100% item stacking reliability (up to stack of 64) for identical dishes of the same star quality tier.
- **5-Tier Gradient Star Quality Tooltips:**
  - Implemented progressive color gradient rendering on item tooltips.
  - Added clean numerical tier indicator with color highlighting to clearly convey food quality at a glance.

### Added
- **Addon Profession Dish Preferences:** Extended `MinecoloniesCompat.getCitizenProfessionMenuTag` to recognize custom professions from `MineColonies_Compatibility` and `minecolonies_irons`.
- **Citizen Nutrition & Saturation Integration:** Serving dishes to MineColonies citizens fills their colony food/saturation meter, logs meal history in `ICitizenFoodHandler` for food diversity satisfaction, and grants `greatfood` happiness modifiers for 3★+ meals.
- **Heart Synchronization:** If `mcaminecolonies` (MCA x Minecolonies) is loaded, dining interactions automatically synchronize hearts in MCA memory data.
- **90% Villager / 10% Special Mob Customer Spawning Anywhere:**
  - Restaurants built outside of villages reliably spawn **Villager** customers as the main guests (**90% chance**), while other humanoid mobs have a **10% chance** to visit.
- **Updated Custom Models & Textures:** Refreshed the 3D `shop_bell` block model and texture (`32x32`), along with item textures for `menu` and `shop_wand`.

### Fixed
- **Seating Posture & Riding Height Calibration:**
  - Implemented `shouldRiderSit() -> true` on `InvisibleSeatEntity` to enforce riding poses.
  - Adjusted humanoid pelvic sink offset (0.72) to accommodate Minecraft 1.21.1 entity riding pivot logic.
  - Added table-facing orientation offset to tuck customer entities neatly against the chair backrest.

### Compatibility & Standalone Safety
- **Zero Required Mod Dependencies:**
  - `Chef and Serve` does NOT declare required dependencies on `minecolonies`, `mca`, `mcaminecolonies`, or `minecolonies_compatibility`.
  - All MineColonies classes are encapsulated within `MinecoloniesCompat.java`.
