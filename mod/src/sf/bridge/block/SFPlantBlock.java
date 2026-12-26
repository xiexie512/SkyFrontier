package sf.bridge.block;

import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import com.mojang.serialization.MapCodec;

import java.util.List;
import java.util.function.Supplier;

/**
 * 野外可采集草药 / 啤酒花植株。
 *
 * 继承原版草丛判定：只能扎根在草方块 / 泥土 / 灰土 / 苔藓等松软地表；
 * 破坏时固定掉落绑定的采集物品（内置掉落，不依赖方块战利品表）。
 * 物品用 Supplier 延迟取值，规避方块先于物品注册导致的空引用。
 */
public class SFPlantBlock extends BushBlock {

    /** 数据包反序列化用 codec；工厂不绑定掉落物，实际注册实例携带真实 Supplier。 */
    public static final MapCodec<SFPlantBlock> CODEC = BlockBehaviour.simpleCodec(
            props -> new SFPlantBlock(() -> null, props));

    private final Supplier<Item> dropSupplier;

    public SFPlantBlock(Supplier<Item> dropSupplier, BlockBehaviour.Properties properties) {
        super(properties);
        this.dropSupplier = dropSupplier;
    }

    @Override
    public MapCodec<SFPlantBlock> codec() {
        return CODEC;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        Item item = this.dropSupplier.get();
        return item == null ? List.of() : List.of(new ItemStack(item));
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.MOSS_BLOCK)
                || state.is(Blocks.ROOTED_DIRT);
    }
}
