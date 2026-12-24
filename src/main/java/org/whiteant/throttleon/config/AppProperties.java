package org.whiteant.throttleon.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

/**
 * @param webOrigins        API를 호출할 수 있는 웹 주소 패턴
 * @param loginRedirectUris 로그인 후 돌아갈 수 있는 앱 주소. *를 쓸 수 있다
 * @param adminIds          운영자의 회원 ID
 */
@ConfigurationProperties("app")
public record AppProperties(List<String> webOrigins, List<String> loginRedirectUris,
                            @DefaultValue List<Long> adminIds) {

    public boolean isAdmin(Long memberId) {
        return adminIds.contains(memberId);
    }
}
