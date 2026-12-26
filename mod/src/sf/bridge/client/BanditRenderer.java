package sf.bridge.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import sf.bridge.client.model.BanditModel;
import sf.bridge.entity.BanditEntity;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 盗匪渲染器：GeckoLib geo 模型 + 专属贴图。
 *
 * 纹理由 {@link BanditModel} 的默认推导（textures/entity/bandit.png）提供，
 * 此处无需覆写 getTextureLocation。
 */
public class BanditRenderer extends GeoEntityRenderer<BanditEntity> {

    public BanditRenderer(EntityRendererProvider.Context context) {
        super(context, new BanditModel());
    }
}
