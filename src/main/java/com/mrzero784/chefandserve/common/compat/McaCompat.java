package com.mrzero784.chefandserve.common.compat;

import net.conczin.mca.entity.VillagerEntityMCA;
import net.conczin.mca.entity.ai.relationship.AgeState;
import net.conczin.mca.entity.ai.relationship.Gender;
import net.conczin.mca.resources.data.skin.LayeredHair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.npc.VillagerProfession;

public class McaCompat {

    public static PathfinderMob spawnMcaVillager(ServerLevel serverLevel, BlockPos spawnPos, VillagerProfession defaultProfession) {
        boolean isMale = serverLevel.random.nextBoolean();
        Gender gender = isMale ? Gender.MALE : Gender.FEMALE;
        ResourceLocation mcaId = isMale
                ? ResourceLocation.fromNamespaceAndPath("mca", "male_villager")
                : ResourceLocation.fromNamespaceAndPath("mca", "female_villager");

        EntityType<?> mcaType = BuiltInRegistries.ENTITY_TYPE.get(mcaId);
        if (mcaType == null || mcaType == EntityType.PIG) {
            return null;
        }

        Entity created = mcaType.create(serverLevel);
        if (!(created instanceof VillagerEntityMCA mca)) {
            if (created != null) {
                created.discard();
            }
            return null;
        }

        mca.moveTo(
                spawnPos.getX() + 0.5,
                spawnPos.getY(),
                spawnPos.getZ() + 0.5,
                serverLevel.random.nextFloat() * 360.0F,
                0.0F
        );

        mca.getGenetics().setGender(gender);
        try {
            mca.finalizeSpawn(
                    serverLevel,
                    serverLevel.getCurrentDifficultyAt(spawnPos),
                    MobSpawnType.EVENT,
                    null
            );
        } catch (Exception ignored) {
        }

        mca.setBaby(false);
        mca.setAge(0);
        mca.setAgeState(AgeState.ADULT);
        mca.getGenetics().setGender(gender);

        VillagerProfession prof = mca.getProfession();
        if (prof == VillagerProfession.NONE || prof == VillagerProfession.NITWIT) {
            mca.setProfession(defaultProfession);
            mca.randomizeClothes();
        }

        ensureValidMcaAppearance(mca);
        return mca;
    }

    public static void ensureValidMcaAppearance(PathfinderMob mob) {
        if (!(mob instanceof VillagerEntityMCA mca)) {
            return;
        }
        try {
            if (!mca.isBaby() && mca.getAgeState() == AgeState.UNASSIGNED) {
                mca.setAgeState(AgeState.ADULT);
            }
            if (mca.getClothes().isEmpty()) {
                mca.randomizeClothes();
            }

            // Ensure gender is valid before checking hair
            Gender gender = mca.getGenetics().getGender();
            if (gender == Gender.UNASSIGNED) {
                gender = mca.getRandom().nextBoolean() ? Gender.MALE : Gender.FEMALE;
                mca.getGenetics().setGender(gender);
            }

            // Properly check whether modern layered hair or legacy hair exists before randomizing
            boolean hasHair = !mca.getHairStyleId().isEmpty() || !mca.getHair().isEmpty();
            if (!hasHair) {
                for (LayeredHair.Category cat : LayeredHair.Category.values()) {
                    String part = mca.getLayeredHair(cat);
                    if (part != null && !part.isBlank()) {
                        hasHair = true;
                        break;
                    }
                }
            }
            if (!hasHair) {
                try {
                    net.conczin.mca.resources.HairStyleList hsl = net.conczin.mca.resources.HairStyleList.getInstance();
                    if (hsl != null) {
                        net.conczin.mca.resources.data.skin.HairStyle picked = hsl.pick(gender);
                        if (picked != null) {
                            mca.setHairStyle(picked);
                            hasHair = true;
                        }
                    }
                } catch (Exception ignored) {
                }
                if (!hasHair) {
                    mca.randomizeHair();
                }
            }

            mca.validateClothes();
            mca.refreshDimensions();
        } catch (Exception ignored) {
        }
    }
}
