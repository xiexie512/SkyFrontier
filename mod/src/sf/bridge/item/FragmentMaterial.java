package sf.bridge.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * 小数材料数据组件（11.8 + 11.12）。
 *
 * <p>玩家背包里的材料不是整块，而是一份「材料量 + 硬度 + 破损等级」：
 * 挖下来的碎块、黏合成的整块、拆开的加固岩，全都用同一个组件表达。
 * 材料量允许大于 1（例如 1.36 份），整数与小数不拆开保存。</p>
 *
 * @param amount        材料量，0.15 起
 * @param hardness      该份材料的硬度
 * @param fractureLevel 破损等级 0..4
 */
public record FragmentMaterial(float amount, float hardness, int fractureLevel) {

    public static final FragmentMaterial EMPTY = new FragmentMaterial(0.0f, 0.0f, 0);

    public static final Codec<FragmentMaterial> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("amount").forGetter(FragmentMaterial::amount),
            Codec.FLOAT.fieldOf("hardness").forGetter(FragmentMaterial::hardness),
            Codec.INT.optionalFieldOf("fracture", 0).forGetter(FragmentMaterial::fractureLevel)
    ).apply(instance, FragmentMaterial::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FragmentMaterial> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, FragmentMaterial::amount,
            ByteBufCodecs.FLOAT, FragmentMaterial::hardness,
            ByteBufCodecs.VAR_INT, FragmentMaterial::fractureLevel,
            FragmentMaterial::new);

    public FragmentMaterial {
        amount = Math.max(0.0f, Float.isFinite(amount) ? amount : 0.0f);
        hardness = Math.max(0.0f, Float.isFinite(hardness) ? hardness : 0.0f);
        fractureLevel = Math.max(0, Math.min(4, fractureLevel));
    }

    public boolean isEmpty() {
        return amount <= 0.0f;
    }

    /** 叠加两份材料：同一物品合并时用，整数部分不会被拆出去。 */
    public FragmentMaterial merge(FragmentMaterial other) {
        if (other == null || other.isEmpty()) {
            return this;
        }
        float total = amount + other.amount;
        if (total <= 0.0f) {
            return EMPTY;
        }
        float weightedHardness = (amount * hardness + other.amount * other.hardness) / total;
        int worse = Math.max(fractureLevel, other.fractureLevel);
        return new FragmentMaterial(total, weightedHardness, worse);
    }

    /** 取走一部分材料后剩下的那份。 */
    public FragmentMaterial split(float take) {
        float taken = Math.max(0.0f, Math.min(amount, take));
        return new FragmentMaterial(amount - taken, hardness, fractureLevel);
    }
}
