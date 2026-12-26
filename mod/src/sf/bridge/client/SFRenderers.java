package sf.bridge.client;

import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import sf.bridge.entity.SFEntities;
import sf.bridge.entity.boss.SFBosses;

/**
 * 客户端渲染注册桥接。
 *
 * 仅在客户端加载；mod 总线 {@link EntityRenderersEvent.RegisterRenderers} 事件中，
 * 为自定义实体绑定渲染器。模型 / 贴图当前为原版占位，后续替换为专属素材。
 */
public final class SFRenderers {

    private SFRenderers() {
    }

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SFEntities.BANDIT_TYPE, BanditRenderer::new);
        event.registerEntityRenderer(SFEntities.CHILD_TYPE, ChildRenderer::new);
        event.registerEntityRenderer(SFEntities.GUARDIAN_TYPE, GuardianRenderer::new);
        // 18.3 九位守护者：同一渲染器，按 profile 换皮与体型
        for (var type : SFBosses.TYPES.values()) {
            event.registerEntityRenderer(type, BossRenderer::new);
        }
    }
}
