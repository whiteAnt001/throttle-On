package org.whiteant.throttleon.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 앱이 API를 호출할 때 쓰는 토큰. 원문 대신 해시만 저장한다. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthToken {

    @Id
    @Column(length = 43)
    private String tokenHash;

    @Column(nullable = false)
    private Long memberId;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    /** 로그인한 기기로 푸시를 보낼 주소. 로그아웃하면 함께 지워진다. 알림을 켜지 않았으면 null */
    @Column(length = 200)
    private String pushToken;

    public AuthToken(String tokenHash, Long memberId, LocalDateTime expiresAt) {
        this.tokenHash = tokenHash;
        this.memberId = memberId;
        this.expiresAt = expiresAt;
    }
}
