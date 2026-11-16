# Changelog - Chef and Serve

All notable changes to the **Chef and Serve: The Culinary Exchange** mod are documented in this file.

---

## [1.0.1] - 2026-11-16

### Added
- **Dedicated Custom Loot Configuration (`customlootconfig.toml`)**:
  - Registered as `customlootconfig.toml` in `.minecraft/config/` for easy modpack and server customization.
  - Added master `enabled` boolean switch: when set to `true`, customer loot drops are drawn strictly from user-defined 5-tier loot lists rather than the default dynamic scanner.
  - Flexible syntax supporting `"modid:item_name"`, `"modid:item_name:count"`, `"modid:item_name:min-max"`, and `"modid:item_name:min-max:weight"`.
  - Configurable `rolls` count per Customer Tier.

### Changed & Improved
- **5-Rarity Dynamic Reward System (Option A)**:
  - Re-architected dynamic reward distribution into 5 distinct rarities: `COMMON`, `UNCOMMON`, `RARE`, `EPIC`, and `LEGENDARY`.
  - Implemented exact customer tier weighted roll probabilities:
    - **Customer Tier 1 (1★)**: Common **70%** | Uncommon **20%** | Rare **10%** | Epic 0% | Legendary 0%
    - **Customer Tier 2 (2★)**: Common **60%** | Uncommon **30%** | Rare **10%** | Epic 0% | Legendary 0%
    - **Customer Tier 3 (3★)**: Common **50%** | Uncommon **30%** | Rare **20%** | Epic 0% | Legendary 0%
    - **Customer Tier 4 (4★)**: Common **20%** | Uncommon **40%** | Rare **30%** | Epic **8%** | Legendary **2%**
    - **Customer Tier 5 (5★)**: Common **10%** | Uncommon **20%** | Rare **35%** | Epic **25%** | Legendary **10%**

### Fixed
- **Strict BlockItem Exclusion (Basalt & Stones)**:
  - Blocked all placeable block items (`item instanceof BlockItem`) from ever dropping as customer rewards, permanently preventing building stones (Basalt, Deepslate, Stone, Tuff, Blackstone, Granite, Diorite, Andesite, etc.) and unmined ore blocks from dropping as restaurant loot. Preserved `minecraft:obsidian` as the sole high-tier mineral block.
  - Fixed false-positive indexing caused by NeoForge `c:ores_in_ground/*` carrier tags matching vanilla Basalt blocks.
- **Yellow Hover Name (`Rarity.UNCOMMON`) Fix & Tier 1–2 Sanitizer**:
  - Resolved an issue where items with yellow hover names (`Rarity.UNCOMMON` in vanilla and mods) were previously mapped to Tier 2. All `Rarity.UNCOMMON` items are now properly mapped to **Tier 4 (Yellow Tier)**.
  - Enforced strict sanitizer ensuring Customer Tier 1 and Tier 2 only drop `Rarity.COMMON` items (white hover names).
  - Removed `minecraft:enchanted_book` (yellow hover name) from `customer_rewards/tier_2.json`.
- **Boss & Machinery Core Rebalancing**:
  - All core items are strictly locked to **Epic** and **Legendary**; legendary boss cores (such as Cataclysm's `volcano_core`, `ignis_core`, `void_core`, `ancient_core`, and `burning_ashes`) are locked to **Tier 5 Customers**, preventing low-tier drops.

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

#### 5. Dynamic Reward Scanner & Gem Economy
- **Universal Cross-Mod Mineral Scanner**:
  - Scans and indexes ingots, gems, ores, and raw materials from Vanilla Minecraft and ANY installed mod at runtime into 5 distinct reward tiers.
- **Gem Economy (3★+ Rule)**:
  - All Gems (Diamonds, Quartz, Certus Quartz, Amethyst, Rubies, Sapphires, Topaz, Fluorite, etc.) strictly drop from **3-star customers and higher**.
  - Tier 1 and Tier 2 customers drop utility resources (Coal, Copper, Iron, Redstone, Tin, Zinc, Aluminum, Lead, Osmium, Silver, Nickel) with zero gems.
- **Yellow / Gold Tier (4★+ Rule)**:
  - Gold Ingots, Raw Gold, and yellow-grade modded minerals drop strictly from **4-star and 5-star customers**.
  - Tier 3 customers drop Diamonds (1-2), Eye of Ender, Ghast Tears, Lapis, Amethyst, and Enchanted Books.
  - Tier 5 VIPs drop Netherite Scraps, Netherite Ingots, God-tier mod minerals (Vibranium, Unobtainium, Draconium, Calorite, Ignitium, Void Cores).

#### 6. Smart Pathfinding & Collision Improvements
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
