package com.pyding.vp.item.accessories;

import net.minecraft.world.item.Item;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public class RingOfWibest extends Item implements ICurioItem {
    public RingOfWibest() {
        super(com.pyding.vp.item.ModItems.properties("ring_of_wibest").stacksTo(1));
    }
    public RingOfWibest(Properties p_41383_) {
        super(p_41383_);
    }
}
