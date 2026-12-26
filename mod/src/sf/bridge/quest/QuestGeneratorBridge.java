package sf.bridge.quest;

/**
 * 与 JustQuests 生成器的桥。
 *
 * <p>用反射调 {@code com.erikedits.justquests.generator.GenV2.reroll()}：
 * 这样 sfbridge 在没装 JustQuests 的整合里也能正常加载（不会因为缺类炸掉启动），
 * 装了则借用它重掷一批日常委托。</p>
 *
 * <p>返回值约定：&gt;0 重掷成功且挂出 N 件；0 生成器认为无需换；
 * -1 未安装/不可用/调用失败。</p>
 */
public final class QuestGeneratorBridge {

    private static final String GEN_CLASS = "com.erikedits.justquests.generator.GenV2";

    private QuestGeneratorBridge() {
    }

    public static int rerollQuietly() {
        try {
            Class<?> gen = Class.forName(GEN_CLASS);
            Object result = gen.getMethod("reroll").invoke(null);
            return result instanceof Integer i ? i : -1;
        } catch (Throwable t) {
            System.out.println("[SFBridge] JustQuests 生成器不可用，跳过本轮轮换: " + t);
            return -1;
        }
    }
}
