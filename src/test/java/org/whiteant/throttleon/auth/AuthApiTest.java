package org.whiteant.throttleon.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.whiteant.throttleon.member.MemberRepository;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:auth;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE")
@AutoConfigureMockMvc
class AuthApiTest {

    private static final String VERIFIER = "test-verifier";
    private static final String CHALLENGE = AuthService.hash(VERIFIER);

    @Autowired
    MockMvc mockMvc;
    @Autowired
    AuthService authService;
    @Autowired
    LoginCodeRepository loginCodeRepository;
    @Autowired
    AuthTokenRepository authTokenRepository;
    @Autowired
    MemberRepository memberRepository;

    @BeforeEach
    void setUp() {
        loginCodeRepository.deleteAll();
        authTokenRepository.deleteAll();
        memberRepository.deleteAll();
    }

    @Test
    void 같은_카카오_계정은_한_번만_가입한다() {
        authService.issueCode("1", CHALLENGE);
        authService.issueCode("1", CHALLENGE);
        assertThat(memberRepository.count()).isEqualTo(1);
    }

    @Test
    void 코드는_한_번만_쓸_수_있다() throws Exception {
        String code = authService.issueCode("1", CHALLENGE);
        exchange(code, VERIFIER).andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
        exchange(code, VERIFIER).andExpect(status().isBadRequest());
    }

    @Test
    void verifier가_틀리면_코드를_버린다() throws Exception {
        String code = authService.issueCode("1", CHALLENGE);
        exchange(code, "wrong").andExpect(status().isBadRequest());
        exchange(code, VERIFIER).andExpect(status().isBadRequest());
    }

    @Test
    void 만료된_코드와_토큰은_쓸_수_없다() throws Exception {
        LocalDateTime past = LocalDateTime.now().minusDays(1);
        loginCodeRepository.save(new LoginCode(AuthService.hash("code"), CHALLENGE, 1L, past));
        authTokenRepository.save(new AuthToken(AuthService.hash("token"), 1L, past));

        exchange("code", VERIFIER).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/me").header("Authorization", "Bearer token")).andExpect(status().isUnauthorized());
    }

    @Test
    void 프로필을_적고_로그아웃하면_토큰이_막힌다() throws Exception {
        String bearer = "Bearer " + authService.exchange(authService.issueCode("1", CHALLENGE), VERIFIER);

        mockMvc.perform(put("/api/v1/me").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\": \" 밤바리 \", \"bike\": \"T100\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("밤바리"));
        mockMvc.perform(get("/api/v1/me").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bike").value("T100"))
                .andExpect(jsonPath("$.kakaoId").doesNotExist());

        mockMvc.perform(delete("/api/v1/auth/token").header("Authorization", bearer)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/me").header("Authorization", bearer)).andExpect(status().isUnauthorized());
    }

    @Test
    void 허용한_주소로만_로그인을_시작할_수_있다() throws Exception {
        mockMvc.perform(get("/login/start").param("challenge", CHALLENGE)
                        .param("redirectUri", "http://localhost:8081/login/callback"))
                .andExpect(redirectedUrl("/oauth2/authorization/kakao"));
        mockMvc.perform(get("/login/start").param("challenge", CHALLENGE)
                        .param("redirectUri", "exp://192.168.0.5:8081/--/login/callback"))
                .andExpect(redirectedUrl("/oauth2/authorization/kakao"));
        mockMvc.perform(get("/login/start").param("challenge", CHALLENGE)
                        .param("redirectUri", "https://evil.example/login/callback"))
                .andExpect(status().isBadRequest());
    }

    private ResultActions exchange(String code, String verifier) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\": \"%s\", \"verifier\": \"%s\"}".formatted(code, verifier)));
    }
}
