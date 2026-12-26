package sf.bridge.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import sf.bridge.client.model.GuardianModel;
import sf.bridge.entity.RuinGuardianEntity;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 遗迹守卫渲染器：GeckoLib geo 模型 + 专属贴图。
 */
public class GuardianRenderer extends GeoEntityRenderer<RuinGuardianEntity> {

    public GuardianRenderer(EntityRendererProvider.Context context) {
        super(context, new GuardianModel());
    }
}
