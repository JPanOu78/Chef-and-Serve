package com.mrzero784.chefandserve.common.event;

import com.mrzero784.chefandserve.common.entity.ChefCustomerEntity;
import com.mrzero784.chefandserve.common.entity.ModEntities;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

public class CommonModEvents {

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.CHEF_CUSTOMER.get(), ChefCustomerEntity.createAttributes().build());
    }
}

