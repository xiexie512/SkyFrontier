package sf.bridge.irregular;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Sable 方块的反射工厂：只有确认装了 Sable 时，{@code SFBlocks} 才会通过
 * {@code Class.forName("sf.bridge.irregular.SableBlockFactory")} 调到这里。
 *
 * <p>为什么要单独一层：只要 {@code SFBlocks} 的方法体里出现对
 * {@link SableIrregularRockBlock} 的 {@code new}，JVM 在校验 {@code SFBlocks} 时
 * 就会去加载这个类，进而解析它 implements 的 {@code dev.ryanhcode.sable.*} 接口，
 * 未装 Sable 的实例必然在注册阶段抛 {@code NoClassDefFoundError}。
 * 所以这里改成「字符串反射调用」——常量池里只有一个字符串，不构成静态类型引用。</p>
 */
public final class SableBlockFactory {

    private SableBlockFactory() {
    }

    /** 普通不规则岩石（挂 Sable 子层级接口）。 */
    public static Block createIrregular(BlockBehaviour.Properties properties) {
        return new SableIrregularRockBlock(properties);
    }

    /** 加固不规则岩石（挂 Sable 子层级接口）。 */
    public static Block createReinforced(BlockBehaviour.Properties properties) {
        return new SableReinforcedRockBlock(properties);
    }
}
