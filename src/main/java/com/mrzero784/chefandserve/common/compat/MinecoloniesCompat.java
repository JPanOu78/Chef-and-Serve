package com.mrzero784.chefandserve.common.compat;

import com.minecolonies.api.colony.ICitizenData;
import com.minecolonies.api.colony.jobs.IJob;
import com.minecolonies.api.entity.ai.statemachine.AIEventTarget;
import com.minecolonies.api.entity.ai.statemachine.states.AIBlockingEventType;
import com.minecolonies.api.entity.ai.statemachine.states.IState;
import com.minecolonies.api.entity.citizen.AbstractEntityCitizen;
import com.minecolonies.api.entity.citizen.citizenhandlers.ICitizenFoodHandler;
import com.minecolonies.api.entity.citizen.happiness.ExpirationBasedHappinessModifier;
import com.minecolonies.api.entity.citizen.happiness.StaticHappinessSupplier;
import com.minecolonies.api.util.FoodUtils;
import com.minecolonies.core.entity.citizen.EntityCitizen;
import com.minecolonies.core.entity.other.ICitizenJobMount;
import com.mrzero784.chefandserve.common.attachment.CustomerOrderData;
import com.mrzero784.chefandserve.common.attachment.ModAttachments;
import com.mrzero784.chefandserve.common.entity.InvisibleSeatEntity;
import com.mrzero784.chefandserve.common.tag.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public class MinecoloniesCompat {

    private static final Set<EntityCitizen> REGISTERED_CITIZEN_BLOCKERS =
            Collections.newSetFromMap(new WeakHashMap<>());

    /**
     * Subclass of {@link InvisibleSeatEntity} implementing MineColonies' {@link ICitizenJobMount}
     * so {@code AbstractCivilianEntity.startRiding} allows MineColonies & MCA x MineColonies Citizens
     * to sit on restaurant chairs on both server and client.
     */
    public static class CitizenSeatEntity extends InvisibleSeatEntity implements ICitizenJobMount {
        public CitizenSeatEntity(EntityType<? extends InvisibleSeatEntity> entityType, Level level) {
            super(entityType, level);
        }

        public CitizenSeatEntity(Level level, BlockPos pos, double cushionHeight) {
            super(level, pos, cushionHeight);
        }

        public CitizenSeatEntity(Level level, BlockPos pos, double cushionHeight, net.minecraft.core.Direction facing) {
            super(level, pos, cushionHeight, facing);
        }
    }

    public static InvisibleSeatEntity createSeat(EntityType<? extends InvisibleSeatEntity> entityType, Level level) {
        return new CitizenSeatEntity(entityType, level);
    }

    public static InvisibleSeatEntity createSeat(Level level, BlockPos pos, double cushionHeight) {
        return new CitizenSeatEntity(level, pos, cushionHeight);
    }

    public static InvisibleSeatEntity createSeat(Level level, BlockPos pos, double cushionHeight, net.minecraft.core.Direction facing) {
        return new CitizenSeatEntity(level, pos, cushionHeight, facing);
    }

    public static boolean isCitizen(Entity entity) {
        if (!(entity instanceof AbstractEntityCitizen citizen)) {
            return false;
        }
        if (citizen.getClass().getName().contains("Visitor")) {
            return false;
        }
        ICitizenData data = citizen.getCitizenData();
        if (data != null && data.getClass().getName().contains("Visitor")) {
            return false;
        }
        return true;
    }

    public static boolean isEligibleCitizenCustomer(PathfinderMob mob) {
        if (!isCitizen(mob)) {
            return false;
        }
        AbstractEntityCitizen citizen = (AbstractEntityCitizen) mob;
        if (citizen.isBaby() || citizen.isSleeping() || citizen.isPassenger()) {
            return false;
        }
        ICitizenData data = citizen.getCitizenData();
        if (data == null) {
            return false;
        }
        try {
            if (data.getCitizenDiseaseHandler() != null && data.getCitizenDiseaseHandler().isSick()) {
                return false;
            }
            if (data.getCitizenMournHandler() != null && data.getCitizenMournHandler().isMourning()) {
                return false;
            }
        } catch (Exception ignored) {}
        return true;
    }

    public static boolean isHungryCitizen(PathfinderMob mob) {
        if (!(mob instanceof AbstractEntityCitizen citizen)) {
            return false;
        }
        ICitizenData data = citizen.getCitizenData();
        return data != null && data.getSaturation() < 16.0;
    }

    public static void ensureDiningStateBlocker(PathfinderMob mob) {
        if (!(mob instanceof EntityCitizen citizen)) {
            return;
        }
        synchronized (REGISTERED_CITIZEN_BLOCKERS) {
            if (REGISTERED_CITIZEN_BLOCKERS.add(citizen)) {
                try {
                    citizen.getCitizenAI().addTransition(new AIEventTarget<IState>(
                            AIBlockingEventType.AI_BLOCKING,
                            () -> citizen.hasData(ModAttachments.CUSTOMER_ORDER)
                                    && citizen.getData(ModAttachments.CUSTOMER_ORDER).getState() != CustomerOrderData.STATE_IDLE,
                            () -> citizen.getCitizenAI().getState(),
                            1
                    ));
                } catch (Exception ignored) {}
            }
        }
    }

    public static void navigateCitizen(PathfinderMob mob, BlockPos targetPos, double speed, boolean forceReissue) {
        if (!(mob instanceof AbstractEntityCitizen citizen)) {
            return;
        }
        ensureDiningStateBlocker(mob);
        if (forceReissue || citizen.getNavigation().isDone() || citizen.tickCount % 40 == 0) {
            citizen.getNavigation().moveTo(
                    targetPos.getX() + 0.5,
                    targetPos.getY(),
                    targetPos.getZ() + 0.5,
                    speed
            );
        }
    }

    public static String getCitizenJobKey(LivingEntity entity) {
        if (!(entity instanceof AbstractEntityCitizen citizen)) {
            return "none";
        }
        try {
            ICitizenData data = citizen.getCitizenData();
            if (data != null && data.getJob() != null) {
                IJob<?> job = data.getJob();
                if (job.getJobRegistryEntry() != null && job.getJobRegistryEntry().getKey() != null) {
                    return job.getJobRegistryEntry().getKey().getPath().toLowerCase();
                }
            }
            String syncedJob = citizen.getEntityData().get(AbstractEntityCitizen.DATA_JOB);
            if (syncedJob != null && !syncedJob.isBlank()) {
                ResourceLocation parsed = ResourceLocation.tryParse(syncedJob);
                String raw = parsed != null ? parsed.getPath() : syncedJob;
                int dotIdx = raw.lastIndexOf('.');
                if (dotIdx >= 0 && dotIdx + 1 < raw.length()) {
                    raw = raw.substring(dotIdx + 1);
                }
                return raw.toLowerCase();
            }
        } catch (Exception ignored) {}
        return "none";
    }

    public static String getCitizenProfessionDisplayName(LivingEntity entity) {
        String key = getCitizenJobKey(entity);
        if (key.equals("none") || key.isEmpty()) {
            return "Citizen";
        }
        String clean = key.replace('_', ' ');
        return Character.toUpperCase(clean.charAt(0)) + clean.substring(1);
    }

    public static TagKey<Item> getCitizenProfessionMenuTag(LivingEntity entity) {
        String job = getCitizenJobKey(entity);
        return switch (job) {
            case "farmer", "composter", "planter", "florist", "lumberjack", "forester", "beekeeper", "orchardist" ->
                    ModTags.Items.PROFESSION_FARMER;
            case "fisherman" ->
                    ModTags.Items.PROFESSION_FISHERMAN;
            case "swineherder", "cowboy", "chickenherder", "butcher", "cook", "cookassistant", "baker" ->
                    ModTags.Items.PROFESSION_BUTCHER;
            case "shepherd", "dyer", "fletcher" ->
                    ModTags.Items.PROFESSION_SHEPHERD;
            case "healer", "undertaker", "druid", "enchanter", "netherworker", "mage", "irons_mage" ->
                    ModTags.Items.PROFESSION_CLERIC;
            case "knight", "ranger", "archer", "guard", "combat", "smelter", "blacksmith",
                 "stonesmelter", "stonemason", "miner", "quarrier", "crusher", "sifter",
                 "builder", "mechanic", "concrete", "carpenter", "gunner", "irons_gunner" ->
                    ModTags.Items.PROFESSION_SMITH_GUARD;
            case "researcher", "teacher", "pupil", "student", "alchemist", "glassblower",
                 "deliveryman", "courier", "fluid_manager" ->
                    ModTags.Items.PROFESSION_SCHOLAR;
            default -> ModTags.Items.MENU_ALL_DISHES;
        };
    }

    /**
     * Fills the MineColonies Citizen's food/saturation bar, records the meal in their food history,
     * grants a happiness boost for 3★+ meals, and syncs MCA x MineColonies hearts if present.
     */
    public static void onCitizenServedFood(LivingEntity entity, ServerPlayer player, ItemStack servedStack, int stars) {
        if (!(entity instanceof AbstractEntityCitizen citizen)) {
            return;
        }

        ICitizenData citizenData = citizen.getCitizenData();
        if (citizenData != null) {
            double baseFoodValue = 0.0;
            try {
                baseFoodValue = FoodUtils.getFoodValue(servedStack, citizen);
            } catch (Exception ignored) {}

            FoodProperties foodProps = servedStack.getFoodProperties(citizen);
            double nutritionFallback = (foodProps != null)
                    ? (foodProps.nutrition() + foodProps.saturation())
                    : 6.0;

            double rawRestore = Math.max(baseFoodValue, Math.max(6.0, nutritionFallback));
            double starMultiplier = 1.0 + (stars - 1) * 0.35;
            double totalSaturationGain = Math.max(6.0, rawRestore * starMultiplier);

            // Fill Citizen saturation bar (up to MAX_SATURATION = 20.0) and mark as just ate
            citizenData.increaseSaturation(totalSaturationGain);
            citizenData.setJustAte(true);

            // Record in Citizen Food Handler for MineColonies food diversity / menu satisfaction
            try {
                ICitizenFoodHandler foodHandler = citizenData.getCitizenFoodHandler();
                if (foodHandler != null) {
                    foodHandler.addLastEaten(servedStack.getItem());
                }
            } catch (Exception ignored) {}

            // Grant MineColonies "greatfood" happiness modifier for 3★+ chef dishes
            if (stars >= 3) {
                try {
                    if (citizenData.getCitizenHappinessHandler() != null) {
                        double happyBoost = (stars >= 5) ? 3.0 : 2.0;
                        citizenData.getCitizenHappinessHandler().addModifier(
                                new ExpirationBasedHappinessModifier(
                                        "greatfood",
                                        happyBoost,
                                        new StaticHappinessSupplier(happyBoost),
                                        5
                                )
                        );
                    }
                } catch (Exception ignored) {}
            }

            citizenData.markDirty(1);
        }

        // If MCA x MineColonies (mcaminecolonies) is installed, also sync CitizenMCAData hearts!
        if (ModList.get().isLoaded("mcaminecolonies")) {
            syncMcaMinecoloniesHearts(citizen, player, stars);
        }
    }

    private static void syncMcaMinecoloniesHearts(AbstractEntityCitizen citizen, ServerPlayer player, int stars) {
        try {
            // Citizen implements VillagerLike via mcaminecolonies mixin; update Memories hearts as well as CitizenMCAData
            Method getVillagerBrain = citizen.getClass().getMethod("getVillagerBrain");
            Object mcaBrain = getVillagerBrain.invoke(citizen);
            Integer updatedHearts = null;
            if (mcaBrain != null && player != null) {
                Method getMemoriesForPlayer = mcaBrain.getClass().getMethod("getMemoriesForPlayer", net.minecraft.world.entity.player.Player.class);
                Object memories = getMemoriesForPlayer.invoke(mcaBrain, player);
                if (memories != null) {
                    Method getHearts = memories.getClass().getMethod("getHearts");
                    Object h = getHearts.invoke(memories);
                    if (h instanceof Integer i) {
                        updatedHearts = i;
                    }
                }
            }

            Class<?> managerClass = Class.forName("com.mcaminecolonies.data.CitizenMCAManager");
            Method getData = managerClass.getMethod("getData", AbstractEntityCitizen.class);
            Object mcaData = getData.invoke(null, citizen);
            if (mcaData != null) {
                Method getHeartsData = mcaData.getClass().getMethod("getHearts");
                Method setHeartsData = mcaData.getClass().getMethod("setHearts", int.class);
                int currentDataHearts = (int) getHeartsData.invoke(mcaData);
                int targetHearts = (updatedHearts != null) ? updatedHearts : (currentDataHearts + stars * 2);
                setHeartsData.invoke(mcaData, targetHearts);

                Method saveData = managerClass.getMethod("saveData", AbstractEntityCitizen.class, mcaData.getClass());
                saveData.invoke(null, citizen, mcaData);
            }
        } catch (Exception ignored) {}
    }
}

