package sf.bridge.client.model;

import net.minecraft.resources.ResourceLocation;
import sf.bridge.SFBridge;
import sf.bridge.client.SfAnimVariants;
import sf.bridge.entity.BanditEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * 盗匪 GeckoLib geo 模型。
 *
 * 模型资源：assets/sfbridge/geo/entity/bandit.geo.json
 * 贴图资源：assets/sfbridge/textures/entity/bandit.png
 * （DefaultedEntityGeoModel 按实体 id 推导标准 entity 路径）
 */
public class BanditModel extends DefaultedEntityGeoModel<BanditEntity> {

    public BanditModel() {
        super(ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, "bandit"));
    }

    /** 按画质档换动作文件：低画质 _lo，中画质标准，高画质 _hi。 */
    @Override
    public ResourceLocation getAnimationResource(BanditEntity animatable) {
        return buildFormattedAnimationPath(ResourceLocation.fromNamespaceAndPath(
                SFBridge.MODID, "bandit" + SfAnimVariants.suffix()));
    }
}
