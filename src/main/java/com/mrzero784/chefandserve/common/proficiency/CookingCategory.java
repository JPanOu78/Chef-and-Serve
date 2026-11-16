package com.mrzero784.chefandserve.common.proficiency;

import net.minecraft.util.StringRepresentable;

public enum CookingCategory implements StringRepresentable {
    ROASTING_SMOKING("roasting_smoking", "Roasting & Smoking"),
    STEWING_BOILING("stewing_boiling", "Stewing & Boiling"),
    BAKING_PASTRY("baking_pastry", "Baking & Pastry"),
    GOLDEN_ALCHEMY("golden_alchemy", "Golden Culinary");

    private final String id;
    private final String displayName;

    CookingCategory(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}

