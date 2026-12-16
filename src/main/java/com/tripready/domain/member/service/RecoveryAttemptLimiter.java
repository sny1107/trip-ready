package com.tripready.domain.member.service;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 아이디·비밀번호 찾기에서 아무나 계속 맞혀 보는 걸 막습니다.
 * 같은 대상으로 5번 틀리면 5분 동안 막힘. (서버 메모리에만 저장: 서버를 다시 켜면 풀림)
 */
@Component
public class RecoveryAttemptLimiter {

    static final int MAX_FAILS = 5;
    static final Duration LOCK_TIME = Duration.ofMinutes(5);

    private record Attempt(int fails, Instant lockedUntil) {}

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public boolean isLocked(String key) {
        Attempt a = attempts.get(key);
        return a != null && a.lockedUntil() != null && Instant.now().isBefore(a.lockedUntil());
    }

    public void fail(String key) {
        attempts.compute(key, (k, a) -> {
            boolean expired = a == null || (a.lockedUntil() != null && !Instant.now().isBefore(a.lockedUntil()));
            int fails = expired ? 1 : a.fails() + 1;
            return new Attempt(fails, fails >= MAX_FAILS ? Instant.now().plus(LOCK_TIME) : null);
        });
    }

    public void success(String key) {
        attempts.remove(key);
    }

    /** 테스트용 */
    public void clear() {
        attempts.clear();
    }
}
