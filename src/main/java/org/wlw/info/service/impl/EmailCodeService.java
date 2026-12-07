package org.wlw.info.service.impl;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.wlw.info.common.BusinessException;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 邮箱验证码服务（课设简化实现）
 *
 * <p>验证码：6 位随机数字，有效期 5 分钟，内存存储（邮箱 -> 验证码 + 过期时间），一次性使用。</p>
 * <p>邮件发送：Mock 实现（仅打印日志 + 接口返回验证码便于测试）；
 * 真实环境可替换为 {@code JavaMailSender.send(...)}，本类逻辑（生成/存储/校验）保持不变。</p>
 */
@Slf4j
@Component
public class EmailCodeService {

    /** 验证码有效期：5 分钟 */
    private static final long TTL_MILLIS = 5 * 60 * 1000L;

    /** 同邮箱发送冷却：60 秒（防刷） */
    private static final long COOLDOWN_MILLIS = 60 * 1000L;

    private final Map<String, CodeEntry> store = new ConcurrentHashMap<>();

    /** 各邮箱最近一次发送时间（防刷） */
    private final Map<String, Long> lastSendAt = new ConcurrentHashMap<>();

    @Data
    @AllArgsConstructor
    private static class CodeEntry {
        private String code;
        private long expireAt;
    }

    /**
     * 生成验证码并「发送」（Mock）。
     *
     * @return 验证码（课设 Mock 下返回给前端方便测试）
     */
    public String generateAndSend(String email) {
        // 防刷：同邮箱 60 秒内仅可发送一次
        Long last = lastSendAt.get(email);
        if (last != null && System.currentTimeMillis() - last < COOLDOWN_MILLIS) {
            throw new BusinessException(400, "验证码发送过于频繁，请稍后再试");
        }
        String code = String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));
        store.put(email, new CodeEntry(code, System.currentTimeMillis() + TTL_MILLIS));
        lastSendAt.put(email, System.currentTimeMillis());
        mockSend(email, code);
        return code;
    }

    /**
     * 校验邮箱验证码（一次性，校验通过或过期即移除）。
     */
    public boolean verify(String email, String code) {
        if (email == null || code == null) {
            return false;
        }
        CodeEntry entry = store.get(email);
        if (entry == null) {
            return false;
        }
        if (System.currentTimeMillis() > entry.getExpireAt()) {
            store.remove(email);
            return false;
        }
        boolean ok = entry.getCode().equals(code);
        store.remove(email);
        return ok;
    }

    /** Mock 邮件发送：真实环境替换为 JavaMailSender 发送文本邮件 */
    private void mockSend(String email, String code) {
        log.info("[MockMail] 向邮箱 {} 发送验证码：{}（5 分钟内有效）", email, code);
    }
}
