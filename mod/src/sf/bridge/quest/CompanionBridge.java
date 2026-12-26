package sf.bridge.quest;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import sf.bridge.entity.ChildEntity;

/**
 * 同伴招募 / 升级 / 复活数据桥接。
 *
 * 对接既有声望记分板（sf_rep_village / sf_rep_town）与玩家持久化 NBT：
 *  - 与村民 / 我方孩子交互时，按声望门槛判定是否招募；
 *  - 已招募同伴等级随声望档位提升（1 → 2 → 3）；
 *  - 交互对象为 {@link ChildEntity} 时，同步把该实体绑定为玩家同伴并跟随；
 *  - 复活就绪状态位 companion:revive_ready 由任务命令 / 后续复活祭坛写入，本类只读写状态。
 *
 * 存储 key（见 {@link SfQuestCounter}）：
 *  companion:recruited   0/1 是否已招募
 *  companion:level       同伴等级 1–3
 *  companion:type       同伴对应的实体类型 id
 *  companion:revive_ready 0/1 复活就绪
 *
 * 说明：本类不取消原版交互（村民交易照常进行）；复活实体实体化后置。
 */
public final class CompanionBridge {

    /** 招募所需合计声望。 */
    private static final int RECRUIT_REP = 5;
    /** 升到 2 级所需合计声望。 */
    private static final int LEVEL2_REP = 10;
    /** 升到 3 级所需合计声望。 */
    private static final int LEVEL3_REP = 20;

    private CompanionBridge() {
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (player == null || player.level().isClientSide) {
            return;
        }
        Entity target = event.getTarget();
        if (!(target instanceof Villager) && !(target instanceof ChildEntity)) {
            return;
        }

        int rep = reputationTotal(player);
        int recruited = SfQuestCounter.get(player, "companion:recruited");
        int level = SfQuestCounter.get(player, "companion:level");

        if (recruited == 0) {
            if (rep >= RECRUIT_REP) {
                SfQuestCounter.setInt(player, "companion:recruited", 1);
                SfQuestCounter.setInt(player, "companion:level", 1);
                SfQuestCounter.setString(player, "companion:type",
                        EntityType.getKey(target.getType()).toString());
                if (target instanceof ChildEntity child) {
                    child.setCompanion(player, 1);
                }
                player.displayClientMessage(Component.literal("同伴已招募，将跟随你行动。"), true);
            }
            return;
        }

        int targetLevel = rep >= LEVEL3_REP ? 3 : rep >= LEVEL2_REP ? 2 : 1;
        if (targetLevel > level) {
            SfQuestCounter.setInt(player, "companion:level", targetLevel);
            if (target instanceof ChildEntity child) {
                child.setCompanion(player, targetLevel);
            }
            player.displayClientMessage(
                    Component.literal("同伴升至 " + targetLevel + " 级。"), true);
        }
    }

    /** 合计村庄 / 城镇两路声望；记分板不存在时按 0 处理。 */
    private static int reputationTotal(Player player) {
        Scoreboard board = player.getScoreboard();
        return readScore(board, player, "sf_rep_village") + readScore(board, player, "sf_rep_town");
    }

    private static int readScore(Scoreboard board, Player player, String objectiveName) {
        Objective objective = board.getObjective(objectiveName);
        if (objective == null) {
            return 0;
        }
        ReadOnlyScoreInfo info = board.getPlayerScoreInfo(player, objective);
        return info == null ? 0 : info.value();
    }
}
