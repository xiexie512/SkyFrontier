package sf.bridge.client.model;

import net.minecraft.resources.ResourceLocation;
import sf.bridge.SFBridge;
import sf.bridge.entity.ChildEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * 孩子 GeckoLib geo 模型。
 *
 * 模型资源：assets/sfbridge/geo/entity/child.geo.json
 * 贴图资源：assets/sfbridge/textures/entity/child.png
 */
public class ChildModel extends DefaultedEntityGeoModel<ChildEntity> {

    public ChildModel() {
        super(ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, "child"));
    }
}
