package sf.bridge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import sf.bridge.client.model.BossModel;
import sf.bridge.entity.boss.SfBossEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * 九位守护者的渲染器：同一套 geo，按 profile 换贴图与体型。
 *
 * <p>体型不能用 {@code scale()}（GeckoLib 渲染器继承的是 EntityRenderer，没有该方法），
 * 所以放在 {@code preRender} 里对 PoseStack 做缩放。</p>
 */
public class BossRenderer extends GeoEntityRenderer<SfBossEntity> {

    public BossRenderer(EntityRendererProvider.Context context) {
        super(context, new BossModel());
    }

    @Override
    public ResourceLocation getTextureLocation(SfBossEntity animatable) {
        return animatable.profile().texture();
    }

    @Override
    public void preRender(PoseStack poseStack, SfBossEntity animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay, int colour) {
        float s = animatable.profile().scale();
        if (Math.abs(s - 1.0F) > 1.0E-4F) {
            poseStack.scale(s, s, s);
        }
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender,
                partialTick, packedLight, packedOverlay, colour);
    }
}
