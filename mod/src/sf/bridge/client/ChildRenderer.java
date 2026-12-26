package sf.bridge.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import sf.bridge.client.model.ChildModel;
import sf.bridge.entity.ChildEntity;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 孩子渲染器：GeckoLib geo 模型 + 专属贴图。
 *
 * 纹理由 {@link ChildModel} 的默认推导（textures/entity/child.png）提供。
 */
public class ChildRenderer extends GeoEntityRenderer<ChildEntity> {

    public ChildRenderer(EntityRendererProvider.Context context) {
        super(context, new ChildModel());
    }
}
