package sf.bridge.anim;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;

/**
 * 动作同步通道：把服务端触发的单次动作（召唤 / 范围脉冲 / 专属技）广播到客户端。
 *
 * <p>只同步「当前单次动作 + 剩余 tick」，移动与受击仍由客户端按实体自身状态推导，
 * 不额外发包，避免每 tick 的流量。</p>
 *
 * <p>所有自定义实体在 {@code defineSynchedData} 里调用 {@link #define}，
 * 否则读取会抛异常。</p>
 */
public final class SfAnimData {

    /** 当前单次动作：{@link SfAnimState#code()}，0 表示无。 */
    public static final EntityDataAccessor<Integer> ONE_SHOT =
            SynchedEntityData.defineId(Entity.class, EntityDataSerializers.INT);

    /** 单次动作剩余 tick。 */
    public static final EntityDataAccessor<Integer> REMAIN =
            SynchedEntityData.defineId(Entity.class, EntityDataSerializers.INT);

    private SfAnimData() {
    }

    /** 在实体的 defineSynchedData 中登记两个字段。 */
    public static void define(SynchedEntityData.Builder builder) {
        builder.define(ONE_SHOT, 0);
        builder.define(REMAIN, 0);
    }
}
