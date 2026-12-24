package org.whiteant.throttleon.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;

public interface LoginCodeRepository extends JpaRepository<LoginCode, String> {

    /** 지운 개수를 돌려준다. 동시에 들어와도 한 요청만 1을 받는다. */
    @Modifying
    @Query("delete from LoginCode c where c.codeHash = :codeHash")
    int deleteByCodeHash(String codeHash);

    @Modifying
    @Query("delete from LoginCode c where c.expiresAt <= :now")
    void deleteExpired(LocalDateTime now);

    @Modifying
    @Query("delete from LoginCode c where c.memberId = :memberId")
    void deleteByMemberId(Long memberId);
}
