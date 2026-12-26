package sf.bridge.client.model;

import net.minecraft.resources.ResourceLocation;
import sf.bridge.SFBridge;
import sf.bridge.client.SfAnimVariants;
import sf.bridge.entity.boss.SfBossEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

/**
 * 九位守护者的 GeckoLib 模型。
 *
 * <p>每个人一套 geo（{@code geo/entity/<id>.geo.json}），骨架名一致、比例与挂件不同；
 * 动画仍共用 {@code ruin_guardian.animation.json}，只要骨骼名对得上就能驱动。
 * 贴图由 {@code BossRenderer#getTextureLocation} 按 profile 切换。</p>
 */
public class BossModel extends DefaultedEntityGeoModel<SfBossEntity> {

    /** 动画骨架：所有守护者共用这一套动画。 */
    private static final ResourceLocation ANIM_ROOT =
            ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, "ruin_guardian");

    public BossModel() {
        super(ANIM_ROOT);
    }

    @Override
    public ResourceLocation getModelResource(SfBossEntity animatable) {
        return buildFormattedModelPath(
                ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, animatable.profile().id()));
    }

    /**
     * 每位守护者一套动画文件：{@code animations/entity/<id>.animation.json}，
     * 骨架名一致，但专属技（skill_a / skill_b）与武器动作各不相同。
     */
    @Override
    public ResourceLocation getAnimationResource(SfBossEntity animatable) {
        return buildFormattedAnimationPath(ResourceLocation.fromNamespaceAndPath(
                SFBridge.MODID, animatable.profile().id() + SfAnimVariants.suffix()));
    }
}
