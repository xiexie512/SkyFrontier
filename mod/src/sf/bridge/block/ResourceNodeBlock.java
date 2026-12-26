package sf.bridge.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import sf.bridge.dimension.ResourceNodes;

import java.util.List;

/**
 * 18.5 资源点：每过 24000 tick（一个游戏日）在门后世界的新位置生成，
 * 周围站着怪；把怪清掉之后右键才能开启，开出材料后方块消失。
 *
 * <p>「清怪」判定：16 格内没有 {@link Mob} 且是敌对生物（{@code Monster} 的子类）才放行。
 * 不开战就当不了矿工，这是设计要求，不是 bug。</p>
 */
public class ResourceNodeBlock extends Block {

    private static final double GUARD_RADIUS = 16.0;

    public ResourceNodeBlock() {
        super(Block.Properties.of()
                .strength(2.5f)
                .lightLevel(state -> 6)
                .sound(SoundType.AMETHYST));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        List<net.minecraft.world.entity.monster.Monster> guards = level.getEntitiesOfClass(
                net.minecraft.world.entity.monster.Monster.class,
                new AABB(pos).inflate(GUARD_RADIUS));
        if (!guards.isEmpty()) {
            player.displayClientMessage(Component.literal(
                    "周围还有 " + guards.size() + " 个东西在动。先把它们处理掉。"), true);
            return InteractionResult.CONSUME;
        }
        if (level instanceof ServerLevel serverLevel) {
            for (ItemStack stack : ResourceNodes.roll(serverLevel.random)) {
                Block.popResource(serverLevel, pos, stack);
            }
            serverLevel.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.6,
                    pos.getZ() + 0.5, 24, 0.3, 0.4, 0.3, 0.05);
            serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 1.1f);
            serverLevel.removeBlock(pos, false);
            ResourceNodes.markOpened(serverLevel, pos);
        }
        return InteractionResult.CONSUME;
    }

    /** 资源点的产出表：轻材料为主，偶尔有值钱的东西。 */
    public static ItemStack sampleOne(net.minecraft.util.RandomSource random) {
        int roll = random.nextInt(100);
        Item item;
        int count;
        if (roll < 34) {
            item = Items.RAW_IRON;
            count = 2 + random.nextInt(3);
        } else if (roll < 56) {
            item = Items.RAW_COPPER;
            count = 3 + random.nextInt(4);
        } else if (roll < 72) {
            item = Items.COAL;
            count = 2 + random.nextInt(4);
        } else if (roll < 84) {
            item = Items.REDSTONE;
            count = 2 + random.nextInt(4);
        } else if (roll < 92) {
            item = Items.AMETHYST_SHARD;
            count = 1 + random.nextInt(3);
        } else if (roll < 97) {
            item = Items.EMERALD;
            count = 1 + random.nextInt(2);
        } else {
            item = Items.DIAMOND;
            count = 1;
        }
        return new ItemStack(item, count);
    }

    /** 给调度器留的占位：方块本体不存状态，位置记在 {@link ResourceNodes}。 */
    public static Item itemIcon() {
        return Items.AMETHYST_BLOCK;
    }
}
