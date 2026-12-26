package sf.bridge.block;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.RegisterEvent;
import sf.bridge.SFBridge;
import sf.bridge.irregular.IrregularBlockEntity;

/**
 * 自定义方块实体类型注册。
 *
 * <p>沿用本工程一贯的 {@link RegisterEvent} 写法（不用 DeferredRegister），
 * 好处是注册顺序与静态字段赋值都在同一个事件回调里，离线打包也不需要
 * 额外的注册表注入代码。</p>
 *
 * <p>一个类型同时挂普通岩石与加固岩石：两者共享同一套 BE 数据与外形逻辑，
 * 只有方块属性不同，没必要拆成两个类型。</p>
 */
public final class SFBlockEntities {

    /** 不规则岩石的方块实体类型；注册事件里赋值，使用前一定已就绪。 */
    public static BlockEntityType<IrregularBlockEntity> IRREGULAR;

    private SFBlockEntities() {
    }

    public static void register(RegisterEvent event) {
        event.register(Registries.BLOCK_ENTITY_TYPE,
                ResourceLocation.fromNamespaceAndPath(SFBridge.MODID, "irregular_rock"), () -> {
                    IRREGULAR = BlockEntityType.Builder.of(IrregularBlockEntity::new,
                            SFBlocks.IRREGULAR_ROCK_BLOCK,
                            SFBlocks.REINFORCED_ROCK_BLOCK).build(null);
                    return IRREGULAR;
                });
    }
}
