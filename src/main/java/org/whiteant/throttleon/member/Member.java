package org.whiteant.throttleon.member;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String kakaoId;

    /** 첫 로그인 후 프로필을 적기 전까지는 비어 있다. */
    @Column(length = 12)
    private String nickname;

    @Column(length = 30)
    private String bike;

    @Column(length = 60)
    private String intro;

    /** 정지되지 않은 회원은 null */
    private LocalDateTime suspendedAt;

    public Member(String kakaoId) {
        this.kakaoId = kakaoId;
    }

    public void updateProfile(String nickname, String bike, String intro) {
        this.nickname = nickname;
        this.bike = bike;
        this.intro = intro;
    }

    public boolean hasProfile() {
        return nickname != null;
    }

    public boolean isSuspended() {
        return suspendedAt != null;
    }

    public void suspend(LocalDateTime now) {
        suspendedAt = now;
    }

    public void unsuspend() {
        suspendedAt = null;
    }
}
