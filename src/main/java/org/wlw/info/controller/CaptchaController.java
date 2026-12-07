package org.wlw.info.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.wlw.info.common.Result;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 无状态图形验证码。
 *
 * 原生实现把验证码放在 HttpSession 中，本地开发没问题；但线上是
 * 「Vercel 静态站点 -> ngrok 隧道 -> 本机 Spring Boot」的跨站结构，
 * 浏览器会把 JSESSIONID 当第三方 Cookie 拦截，登录时会一直提示“验证码错误”。
 *
 * 改造后：验证码保存在服务端内存（ConcurrentHashMap），接口额外返回 captchaId，
 * 前端登录时把 captchaId 一并回传，校验后立即作废，完全不依赖 Cookie。
 */
@RestController
@RequestMapping("/api/auth")
public class CaptchaController {

    /** 验证码有效期：5 分钟 */
    private static final long TTL_MILLIS = 5 * 60 * 1000L;
    /** 内存中最多保留的验证码条数，防止被刷爆内存 */
    private static final int MAX_ENTRIES = 20000;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final ConcurrentHashMap<String, Entry> STORE = new ConcurrentHashMap<>();

    /** 一条验证码：明文 + 过期时间戳 */
    private record Entry(String code, long expireAt) {
    }

    @GetMapping("/captcha")
    public Result<Map<String, String>> captcha() {
        purgeExpired();
        if (STORE.size() >= MAX_ENTRIES) {
            STORE.clear();
        }

        String code = String.format("%04d", RANDOM.nextInt(10000));
        String captchaId = UUID.randomUUID().toString().replace("-", "");
        STORE.put(captchaId, new Entry(code, System.currentTimeMillis() + TTL_MILLIS));

        Map<String, String> data = new HashMap<>(2);
        data.put("captchaId", captchaId);
        data.put("captcha", code);
        return Result.success(data);
    }

    /** 校验并立即作废；通过返回 true。captchaId 缺失或过期一律返回 false */
    public static boolean verifyAndRemove(String captchaId, String code) {
        if (captchaId == null || captchaId.isBlank() || code == null || code.isBlank()) {
            return false;
        }
        Entry entry = STORE.remove(captchaId);
        if (entry == null || entry.expireAt() < System.currentTimeMillis()) {
            return false;
        }
        return entry.code().equals(code.trim());
    }

    /** 只校验不作废（用于“发送邮箱验证码”这类需要先校验、后提交的场景） */
    public static boolean verify(String captchaId, String code) {
        if (captchaId == null || captchaId.isBlank() || code == null || code.isBlank()) {
            return false;
        }
        Entry entry = STORE.get(captchaId);
        if (entry == null || entry.expireAt() < System.currentTimeMillis()) {
            return false;
        }
        return entry.code().equals(code.trim());
    }

    /** 顺手清理过期验证码（数据量小，放在取码请求里做即可） */
    private static void purgeExpired() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, Entry>> it = STORE.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().expireAt() < now) {
                it.remove();
            }
        }
    }
}
