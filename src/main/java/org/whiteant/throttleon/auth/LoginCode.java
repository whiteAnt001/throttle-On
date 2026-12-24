package org.whiteant.throttleon.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 카카오 로그인 직후 앱에 넘기는 일회용 코드. 원문 대신 해시만 저장한다. */
@Entity
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoginCode {

    @Id
    @Column(length = 43)
    private String codeHash;

    /** 로그인을 시작한 앱만 코드를 쓸 수 있게 하는 값. 앱이 가진 verifier의 해시다. */
    @Column(nullable = false, length = 43)
    private String challenge;

    @Column(nullable = false)
    private Long memberId;

    @Column(nullable = false)
    private LocalDateTime expiresAt;
}
