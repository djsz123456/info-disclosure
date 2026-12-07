package org.wlw.info.util;

import org.wlw.info.common.BusinessException;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

/**
 * 机构信息随机生成工具类
 *
 * <p>统一社会信用代码生成规则（18 位）：前 4 位为字母/数字，后 14 位为数字。</p>
 * <p>信用代码由系统后台在「监管员同意入驻 / 新增机构」时自动生成，前端不允许输入。</p>
 */
public class CodeGenerator {

    /** 统一社会信用代码正则：18 位，前 4 位字母/数字 + 后 14 位数字 */
    public static final String CREDIT_CODE_REGEX = "^[A-Za-z0-9]{4}\\d{14}$";

    /** 前 4 位字符集（大写字母 + 数字） */
    private static final String PREFIX_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    /** 唯一性重试次数 */
    private static final int MAX_RETRY = 3;

    private CodeGenerator() {
    }

    /**
     * 生成统一社会信用代码：前 4 位字母/数字 + 后 14 位数字，共 18 位。
     */
    public static String generateCreditCode() {
        StringBuilder sb = new StringBuilder(18);
        for (int i = 0; i < 4; i++) {
            sb.append(PREFIX_CHARS.charAt(ThreadLocalRandom.current().nextInt(PREFIX_CHARS.length())));
        }
        for (int i = 0; i < 14; i++) {
            sb.append(ThreadLocalRandom.current().nextInt(10));
        }
        return sb.toString();
    }

    /**
     * 生成唯一统一社会信用代码（重试 {@value MAX_RETRY} 次，仍冲突则抛异常）。
     *
     * @param exists 唯一性校验函数，返回 true 表示该代码已存在
     */
    public static String generateUniqueCreditCode(Function<String, Boolean> exists) {
        for (int i = 0; i < MAX_RETRY; i++) {
            String code = generateCreditCode();
            if (!exists.apply(code)) {
                return code;
            }
        }
        throw new BusinessException(500, "统一社会信用代码生成失败，请重试");
    }

    /**
     * 生成联系人编号：随机 6 位数字。
     */
    public static String generateContactPerson() {
        StringBuilder sb = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            sb.append(ThreadLocalRandom.current().nextInt(10));
        }
        return sb.toString();
    }
}
