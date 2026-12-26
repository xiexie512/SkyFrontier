package sf.bridge.client.model;

import net.minecraft.resources.ResourceLocation;
import sf.bridge.SFBridge;
import sf.bridge.entity.RuinGuardianEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * 遗迹守卫 GeckoLib geo 模型。
 *
 * 模型资源：assets/sfbridge/geo/entity/ruin_guardian.geo.json
 * 贴图资源：assets/sfbridge/textures/entity/ruin_guardian.png
 */
public class GuardianModel extends DefaultedEntityGeoModel<RuinGuardianEntity> {

    public GuardianModel() {
        super(ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, "ruin_guardian"));
    }
}
