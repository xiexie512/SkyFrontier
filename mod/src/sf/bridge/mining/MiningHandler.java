package sf.bridge.mining;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import sf.bridge.block.SFBlocks;
import sf.bridge.item.FragmentMaterial;
import sf.bridge.item.QuarryChiselItem;
import sf.bridge.item.SFDataComponents;
import sf.bridge.irregular.IrregularBlockBase;
import sf.bridge.irregular.IrregularRockBlock;
import sf.bridge.physics.IrregularBlockProps;
import sf.bridge.physics.MassDelegate;
import sf.bridge.physics.damage.DamageEvaluator;
import sf.bridge.physics.damage.DamageInput;
import sf.bridge.physics.damage.DamageResult;
import sf.bridge.physics.damage.FractureLevel;
import sf.bridge.physics.damage.HitContext;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 逐点挖掘（提示词 11.9 / 11.10 / 11.11）。
 *
 * <p>三条玩家可见规则：</p>
 * <ol>
 *   <li><b>不能整块秒破</b>：命中先按破损评估加裂纹，满了才会脱落 / 碎裂；</li>
 *   <li><b>优先挖「上一刻的材料」</b>：准星在相邻方块间抖动时，只要上一块还在
 *       {@link #CHAIN_RADIUS} 格内且是同种方块，就继续挖那一块，避免半个方块永远挖不掉；</li>
 *   <li><b>手持硬度够就能修正</b>：手持任意物品硬度大于目标方块时，普通石方块会被
 *       修正成不规则岩石；硬度不够时只按普通挖掘走，且不使用对应原版工具会再减速。</li>
 * </ol>
 *
 * <p>掉落不是整块，而是带 {@code sfbridge:fragment_material} 组件的小数材料。
 * 材料量不同的堆叠因为组件不同不会自动合并，需要玩家按 11.12 用黏合剂手动合并。</p>
 */
public final class MiningHandler {

    /** 可被逐点挖掘 / 修正的地形标签（数据包侧另有一份同名标签兜底）。 */
    public static final TagKey<Block> TERRAIN_IRREGULAR =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("sf", "terrain_irregular"));

    /** 「上一刻材料」的续挖半径（格）。 */
    public static final double CHAIN_RADIUS = 1.8;
    /** 修正普通方块时给出的材料量。 */
    public static final float CONVERT_MATERIAL = 0.12f;

    /** 不使用对应原版工具时的挖掘减速（11.9）。 */
    public static final float WRONG_TOOL_SPEED = 0.72f;
    /** 手持硬度不足时的挖掘减速。 */
    public static final float UNDER_HARDNESS_SPEED = 0.55f;
    /** 破损等级越高越好挖，避免逐级挖掘太拖。 */
    public static final float FRACTURE_SPEED_BONUS = 0.15f;

    /** 每个玩家上一刻挖的方块位置，用于「优先挖上一刻材料」。 */
    private static final Map<UUID, BlockPos> LAST_TARGET = new ConcurrentHashMap<>();

    private MiningHandler() {
    }

    /** 挖掘速度：硬度差 + 工具匹配 + 破损加成。 */
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        BlockState state = event.getState();
        if (!isTerrainCandidate(state)) {
            return;
        }
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        float blockHardness = effectiveHardness(state);
        float toolHardness = toolHardness(player, state);
        int fracture = fractureOf(state);

        float factor = 1.0f;
        if (toolHardness < blockHardness) {
            factor *= UNDER_HARDNESS_SPEED;
        }
        if (!player.hasCorrectToolForDrops(state)) {
            factor *= WRONG_TOOL_SPEED;
        }
        factor *= 1.0f + fracture * FRACTURE_SPEED_BONUS;

        event.setNewSpeed(Math.max(0.05f, event.getNewSpeed() * factor));
    }

    /** 破坏结算：加裂纹 / 修正成不规则方块 / 按小数材料掉落。 */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Player player = event.getPlayer();
        if (player.isCreative() || player.isSpectator()) {
            return;
        }

        BlockPos aimed = event.getPos();
        BlockPos target = resolveTarget(level, player, aimed);
        BlockState state = level.getBlockState(target);
        if (!isTerrainCandidate(state)) {
            return;
        }

        int fracture = fractureOf(state);
        float blockHardness = effectiveHardness(state);
        float toolHardness = toolHardness(player, state);
        boolean correctTool = player.hasCorrectToolForDrops(state);

        HitContext hit = new HitContext(
                horizontalSpeed(player),
                fallSpeed(player),
                toolHardness,
                correctTool,
                aimOffset(player, target),
                IrregularBlockProps.PLAYER_HARDNESS);

        DamageInput input = new DamageInput(blockHardness,
                (float) MassDelegate.massOf(blockHardness, fracture),
                brittlenessOf(state), toughnessOf(state),
                false, fracture, target.asLong(), hit);

        DamageResult result = DamageEvaluator.evaluate(input);

        boolean handled;
        if (state.getBlock() instanceof IrregularBlockBase) {
            handled = applyToIrregular(level, player, target, state, result);
        } else if (toolHardness >= blockHardness) {
            // 修正：普通石方块 → 不规则岩石（破损 1 级），给一点材料。
            convert(level, player, target, blockHardness);
            handled = true;
        } else {
            handled = false;
        }

        // 关键：已经被本模组接管（加裂纹 / 修正）时必须取消原版整块破坏，
        // 否则方块会被原版流程直接移除，逐级挖掘形同虚设。
        if (handled) {
            event.setCanceled(true);
        }
    }

    /** 不规则方块的逐级结算；返回 true 表示事件已被接管、需要取消原版破坏。 */
    private static boolean applyToIrregular(ServerLevel level, Player player, BlockPos pos,
                                            BlockState state, DamageResult result) {
        switch (result.outcome()) {
            case REJECTED -> {
                // 保护方块：不破坏，也不记录续挖目标。
                return true;
            }
            case CRACK -> {
                int next = Math.min(4, result.newFracture());
                level.setBlock(pos, state.setValue(IrregularBlockBase.FRACTURE, next), 3);
                LAST_TARGET.put(player.getUUID(), pos);
                return true;
            }
            case DISLODGE, BREAK -> {
                // 整体脱落或碎裂：给出小数材料，方块本身由原版流程移除（无战利品表）。
                int stacks = result.outcome() == DamageResult.Outcome.BREAK
                        ? Math.max(1, result.fragmentCount() - 1) : 1;
                float each = Math.max(0.05f, result.fragmentMaterial() / stacks);
                for (int i = 0; i < stacks; i++) {
                    giveMaterial(player, each, effectiveHardness(state), 4);
                }
                LAST_TARGET.remove(player.getUUID());
                return false;
            }
        }
        return true;
    }

    /** 修正普通地形方块：替换成 1 级破损的不规则岩石，并留下一点碎屑材料。 */
    private static void convert(ServerLevel level, Player player, BlockPos pos, float hardness) {
        BlockState replaced = SFBlocks.IRREGULAR_ROCK_BLOCK.defaultBlockState()
                .setValue(IrregularBlockBase.FRACTURE, 1);
        level.setBlock(pos, replaced, 3);
        giveMaterial(player, CONVERT_MATERIAL, hardness, 1);
        LAST_TARGET.put(player.getUUID(), pos);
    }

    /** 准星抖动时续挖上一刻的材料。 */
    private static BlockPos resolveTarget(Level level, Player player, BlockPos aimed) {
        BlockPos last = LAST_TARGET.get(player.getUUID());
        if (last == null || last.equals(aimed)) {
            return aimed;
        }
        if (last.distSqr(aimed) > CHAIN_RADIUS * CHAIN_RADIUS) {
            return aimed;
        }
        BlockState lastState = level.getBlockState(last);
        BlockState aimedState = level.getBlockState(aimed);
        if (lastState.getBlock() == aimedState.getBlock() && isTerrainCandidate(lastState)) {
            return last;
        }
        return aimed;
    }

    /** 给出带小数材料组件的掉落物；材料量不同不会自动合并。 */
    private static void giveMaterial(Player player, float amount, float hardness, int fracture) {
        if (SFDataComponents.FRAGMENT_MATERIAL == null || SFBlocks.IRREGULAR_ROCK_ITEM == null) {
            return;
        }
        ItemStack stack = new ItemStack(SFBlocks.IRREGULAR_ROCK_ITEM);
        stack.set(SFDataComponents.FRAGMENT_MATERIAL, new FragmentMaterial(amount, hardness, fracture));
        player.getInventory().placeItemBackInInventory(stack);
    }

    // —— 判定与取值 ——

    private static boolean isTerrainCandidate(BlockState state) {
        if (state.getBlock() instanceof IrregularBlockBase) {
            return true;
        }
        if (state.is(TERRAIN_IRREGULAR)) {
            return true;
        }
        // 数据标签未加载时的代码兜底，保证核心玩法不依赖数据包路径。
        Block block = state.getBlock();
        return block == Blocks.STONE || block == Blocks.COBBLESTONE || block == Blocks.DEEPSLATE
                || block == Blocks.GRANITE || block == Blocks.DIORITE || block == Blocks.ANDESITE
                || block == Blocks.TUFF || block == Blocks.CALCITE;
    }

    private static int fractureOf(BlockState state) {
        return state.hasProperty(IrregularBlockBase.FRACTURE)
                ? state.getValue(IrregularBlockBase.FRACTURE) : 0;
    }

    /** 当前有效硬度：基础硬度 × 破损强度系数。 */
    private static float effectiveHardness(BlockState state) {
        float base = IrregularBlockProps.hardnessOf(state.getBlock());
        return base * FractureLevel.byIndex(fractureOf(state)).strengthFactor();
    }

    /** 手持物硬度：用原版挖掘速度当代理值，空手为 1.0。 */
    private static float toolHardness(Player player, BlockState state) {
        ItemStack stack = player.getMainHandItem();
        float speed = stack.getDestroySpeed(state);
        if (!Float.isFinite(speed) || speed <= 0.0f) {
            return IrregularBlockProps.PLAYER_HARDNESS;
        }
        float hardness = Math.max(IrregularBlockProps.PLAYER_HARDNESS, speed * 1.2f);
        // 强化凿子：等效硬度按倍率抬高，能啃动加固岩（11.11）
        if (stack.getItem() instanceof QuarryChiselItem) {
            hardness *= QuarryChiselItem.HARDNESS_MULTIPLIER;
        }
        return hardness;
    }

    private static float brittlenessOf(BlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.CALCITE || block == Blocks.TUFF) {
            return 0.55f;
        }
        if (block == Blocks.DEEPSLATE) {
            return 0.25f;
        }
        return 0.15f;
    }

    private static float toughnessOf(BlockState state) {
        if (state.getBlock() instanceof IrregularBlockBase) {
            return state.getBlock() == SFBlocks.REINFORCED_ROCK_BLOCK ? 0.65f : 0.25f;
        }
        return 0.20f;
    }

    private static float horizontalSpeed(Player player) {
        Vec3 motion = player.getDeltaMovement();
        return (float) (Math.sqrt(motion.x * motion.x + motion.z * motion.z) * 20.0);
    }

    private static float fallSpeed(Player player) {
        return (float) Math.max(0.0, -player.getDeltaMovement().y * 20.0);
    }

    /** 视线落点与方块中心的偏移，0 = 正中，1 = 边角。 */
    private static float aimOffset(Player player, BlockPos pos) {
        Vec3 eye = player.getEyePosition();
        double dx = eye.x - (pos.getX() + 0.5);
        double dy = eye.y - (pos.getY() + 0.5);
        double dz = eye.z - (pos.getZ() + 0.5);
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        float offset = (float) ((dist - 0.5) / 1.0);
        return Math.max(0.0f, Math.min(1.0f, offset));
    }
}
