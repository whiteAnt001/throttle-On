package org.whiteant.throttleon.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.whiteant.throttleon.member.MemberRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "DB_URL=jdbc:h2:mem:devloginprod;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
        "DB_USERNAME=sa",
        "DB_PASSWORD=",
        "KAKAO_CLIENT_ID=test",
        "KAKAO_CLIENT_SECRET=test",
        "APP_WEB_ORIGINS=https://example.com",
        "APP_LOGIN_REDIRECT_URIS=https://example.com/login/callback",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class DevLoginProdTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ApplicationContext context;
    @Autowired
    MemberRepository memberRepository;

    @Test
    void prod에서는_테스트_로그인이_막힌다() throws Exception {
        assertThat(context.getEnvironment().getActiveProfiles()).containsExactly("prod");

        mockMvc.perform(post("/api/dev/login/1")).andExpect(status().isUnauthorized());
        assertThat(memberRepository.count()).isZero();
    }

    @Test
    void prod에는_로그인한_사람에게도_테스트_로그인이_없다() throws Exception {
        mockMvc.perform(post("/api/dev/login/1")
                        .with(authentication(UsernamePasswordAuthenticationToken.authenticated(1L, null, List.of()))))
                .andExpect(status().isNotFound());
        assertThat(context.getBeansOfType(DevLoginController.class)).isEmpty();
        assertThat(context.containsBean("devLoginFilterChain")).isFalse();
    }
}
