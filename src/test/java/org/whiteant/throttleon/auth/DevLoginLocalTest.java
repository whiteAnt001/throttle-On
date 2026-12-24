package org.whiteant.throttleon.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.whiteant.throttleon.member.MemberRepository;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:devlogin;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE")
@AutoConfigureMockMvc
@ActiveProfiles("local")
class DevLoginLocalTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    MemberRepository memberRepository;
    @Autowired
    JsonMapper jsonMapper;

    @Test
    void 테스트_회원은_처음에만_만들고_받은_토큰으로_API를_쓸_수_있다() throws Exception {
        for (int number = 1; number <= 5; number++) {
            login(number);
            mockMvc.perform(get("/api/v1/me").header("Authorization", "Bearer " + login(number)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nickname").value("테스트" + number));
        }
        assertThat(memberRepository.count()).isEqualTo(5);
    }

    @Test
    void 없는_번호로는_로그인할_수_없다() throws Exception {
        mockMvc.perform(post("/api/dev/login/0")).andExpect(status().isNotFound());
        mockMvc.perform(post("/api/dev/login/6")).andExpect(status().isNotFound());
    }

    private String login(int number) throws Exception {
        String body = mockMvc.perform(post("/api/dev/login/{number}", number))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return jsonMapper.readTree(body).get("token").asString();
    }
}
