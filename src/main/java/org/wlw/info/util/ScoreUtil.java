package org.wlw.info.util;

/**
 * 合规检查评分工具类
 *
 * <p>评分规则：基础 100 分，按规则逐条扣分（必填缺失扣 15、格式错误扣 8）。</p>
 * <p>定级规则：≥90 合格；70~89 预警；&lt;70 不合格（阈值可配置，此处写死便于课设）。</p>
 */
public final class ScoreUtil {

    private ScoreUtil() {
    }

    /** 基础分 */
    public static final int BASE_SCORE = 100;

    /** 必填缺失单次扣分 */
    public static final int REQUIRED_MISS_DEDUCT = 15;

    /** 格式错误单次扣分 */
    public static final int FORMAT_ERROR_DEDUCT = 8;

    /** 结果等级：合格 */
    public static final int STATUS_PASS = 1;

    /** 结果等级：预警 */
    public static final int STATUS_WARN = 2;

    /** 结果等级：不合格 */
    public static final int STATUS_FAIL = 3;

    /** 合格阈值（>=90 合格） */
    public static final int PASS_THRESHOLD = 90;

    /** 预警阈值（70~89 预警，<70 不合格） */
    public static final int WARN_THRESHOLD = 70;

    /**
     * 按得分定级
     */
    public static int level(int score) {
        if (score >= PASS_THRESHOLD) {
            return STATUS_PASS;
        }
        if (score >= WARN_THRESHOLD) {
            return STATUS_WARN;
        }
        return STATUS_FAIL;
    }

    /** 等级文案 */
    public static String levelLabel(int status) {
        return switch (status) {
            case STATUS_PASS -> "合格";
            case STATUS_WARN -> "预警";
            default -> "不合格";
        };
    }

    /** 得分收敛到 [0, 100] */
    public static int clamp(int score) {
        return Math.max(0, Math.min(BASE_SCORE, score));
    }
}
