package org.whiteant.throttleon.chat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.whiteant.throttleon.member.Member;
import org.whiteant.throttleon.member.MemberRepository;
import org.whiteant.throttleon.report.ReportRepository;
import org.whiteant.throttleon.report.ReportTarget;
import org.whiteant.throttleon.review.ReviewRepository;
import org.whiteant.throttleon.ride.CcLimit;
import org.whiteant.throttleon.ride.Pace;
import org.whiteant.throttleon.ride.Region;
import org.whiteant.throttleon.ride.Ride;
import org.whiteant.throttleon.ride.RideKind;
import org.whiteant.throttleon.ride.RideRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 권한은 실제 토큰으로 확인한다. 테스트 회원 1번이 가장 먼저 가입해 회원 ID 1, 곧 운영자가 된다. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:chat;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
        "app.admin-ids=1"})
@AutoConfigureMockMvc
class ChatApiTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ReportRepository reportRepository;
    @Autowired
    ReviewRepository reviewRepository;
    @Autowired
    RideRepository rideRepository;
    @Autowired
    MemberRepository memberRepository;
    @Autowired
    ChatMessageRepository chatMessageRepository;
    @Autowired
    Clock clock;
    @Value("${local.server.port}")
    int port;

    String adminToken;
    String userToken;
    Member admin;
    Member user;

    @BeforeEach
    void setUp() throws Exception {
        reportRepository.deleteAll();
        reviewRepository.deleteAll();
        rideRepository.deleteAll();
        memberRepository.findAll().forEach(member -> {
            member.unsuspend();
            memberRepository.save(member);
        });
        adminToken = login(1);
        userToken = login(2);
        admin = memberRepository.findByKakaoId("test-1").orElseThrow();
        user = memberRepository.findByKakaoId("test-2").orElseThrow();
        assertThat(admin.getId()).isEqualTo(1L);
    }

    @Test
    void 참여한_사람끼리만_대화한다() throws Exception {
        Long id = ride(admin, 1);
        send(id, userToken, "안녕하세요").andExpect(status().isConflict());
        messages(id, userToken).andExpect(status().isConflict());
        mockMvc.perform(get("/api/v1/rides/{id}/messages", id)).andExpect(status().isUnauthorized());

        join(id);
        send(id, userToken, " 안녕하세요 ").andExpect(status().isNoContent());
        send(id, adminToken, "반가워요").andExpect(status().isNoContent());
        messages(id, adminToken)
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].text").value("안녕하세요"))
                .andExpect(jsonPath("$[0].nickname").value("테스트2"))
                .andExpect(jsonPath("$[0].isMine").value(false))
                .andExpect(jsonPath("$[1].isMine").value(true));

        call(delete("/api/v1/rides/{id}/join", id), userToken).andExpect(status().isOk());
        messages(id, userToken).andExpect(status().isConflict());
    }

    @Test
    void 출발하고_하루가_지나면_닫힌다() throws Exception {
        Long open = ride(admin, -23);
        Long closed = ride(admin, -25);

        send(open, adminToken, "잘 들어가셨나요").andExpect(status().isNoContent());
        send(closed, adminToken, "잘 들어가셨나요").andExpect(status().isConflict());
        messages(closed, adminToken).andExpect(status().isConflict());
        call(get("/api/v1/rides/{id}", open), adminToken).andExpect(jsonPath("$.isChatOpen").value(true));
        call(get("/api/v1/rides/{id}", open), userToken).andExpect(jsonPath("$.isChatOpen").value(false));
        call(get("/api/v1/rides/{id}", closed), adminToken).andExpect(jsonPath("$.isChatOpen").value(false));
    }

    @Test
    void 욕설과_빈_메시지는_보내지_못한다() throws Exception {
        Long id = ride(admin, 1);
        send(id, adminToken, "씨발").andExpect(status().is(422));
        send(id, adminToken, "  ").andExpect(status().isBadRequest());
        messages(id, adminToken).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 차단한_사람의_메시지는_나에게만_안_보인다() throws Exception {
        Long id = ride(admin, 1);
        join(id);
        send(id, userToken, "안녕하세요");
        call(put("/api/v1/me/blocks/{id}", user.getId()), adminToken).andExpect(status().isNoContent());

        messages(id, adminToken).andExpect(jsonPath("$.length()").value(0));
        messages(id, userToken).andExpect(jsonPath("$.length()").value(1));
        call(delete("/api/v1/me/blocks/{id}", user.getId()), adminToken).andExpect(status().isNoContent());
    }

    @Test
    void 메시지를_신고하고_운영자가_숨긴다() throws Exception {
        Long id = ride(user, 1);
        send(id, userToken, "신고될 말");
        Long messageId = chatMessageRepository.findAll().getLast().getId();
        reportMessage(messageId).andExpect(status().isNotFound());

        call(post("/api/v1/rides/{id}/join", id), adminToken).andExpect(status().isOk());
        reportMessage(messageId).andExpect(status().isNoContent());
        messages(id, adminToken).andExpect(jsonPath("$.length()").value(0));
        messages(id, userToken).andExpect(jsonPath("$.length()").value(1));

        call(get("/api/v1/admin/reports"), adminToken).andExpect(jsonPath("$[0].content").value("신고될 말"));
        resolve(ReportTarget.MESSAGE, messageId, "TAKE_DOWN").andExpect(status().isNoContent());
        messages(id, userToken).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 참여한_사람에게만_새_메시지를_알린다() throws Exception {
        Long id = ride(admin, 1);
        BlockingQueue<String> events = new LinkedBlockingQueue<>();

        connect(events, userToken, id);
        assertThat(events.poll(5, TimeUnit.SECONDS)).isEqualTo("closed 1008");
        connect(events, "wrong", id);
        assertThat(events.poll(5, TimeUnit.SECONDS)).isEqualTo("closed 1008");

        WebSocketSession session = connect(events, adminToken, id);
        assertThat(events.poll(5, TimeUnit.SECONDS)).isEqualTo("changed");
        send(id, adminToken, "안녕하세요").andExpect(status().isNoContent());
        assertThat(events.poll(5, TimeUnit.SECONDS)).isEqualTo("changed");
        session.close();
    }

    private WebSocketSession connect(BlockingQueue<String> events, String token, Long rideId) throws Exception {
        WebSocketSession session = new StandardWebSocketClient().execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession session, TextMessage message) {
                events.add(message.getPayload());
            }

            @Override
            public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
                if (status.getCode() != CloseStatus.NORMAL.getCode()) {
                    events.add("closed " + status.getCode());
                }
            }
        }, "ws://localhost:" + port + "/ws/chat").get(5, TimeUnit.SECONDS);
        session.sendMessage(new TextMessage("{\"token\": \"%s\", \"rideId\": %d}".formatted(token, rideId)));
        return session;
    }

    private void join(Long rideId) throws Exception {
        call(post("/api/v1/rides/{id}/join", rideId), userToken).andExpect(status().isOk());
    }

    private ResultActions messages(Long rideId, String token) throws Exception {
        return call(get("/api/v1/rides/{id}/messages", rideId), token);
    }

    private ResultActions send(Long rideId, String token, String text) throws Exception {
        return call(post("/api/v1/rides/{id}/messages", rideId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\": \"%s\"}".formatted(text)), token);
    }

    private ResultActions reportMessage(Long messageId) throws Exception {
        return call(post("/api/v1/reports").contentType(MediaType.APPLICATION_JSON).content("""
                {"targetType": "MESSAGE", "targetId": %d, "reason": "기타", "detail": ""}
                """.formatted(messageId)), adminToken);
    }

    private String login(int number) throws Exception {
        String body = mockMvc.perform(post("/api/dev/login/{number}", number)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return body.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }

    private ResultActions call(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mockMvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private ResultActions resolve(ReportTarget targetType, Long targetId, String action) throws Exception {
        return call(post("/api/v1/admin/reports/resolve").contentType(MediaType.APPLICATION_JSON).content("""
                {"targetType": "%s", "targetId": %d, "action": "%s"}
                """.formatted(targetType, targetId, action)), adminToken);
    }

    private Long ride(Member host, int hoursFromNow) {
        return rideRepository.save(Ride.builder().kind(RideKind.values()[0]).region(Region.values()[0])
                .departureAt(LocalDateTime.now(clock).plusHours(hoursFromNow)).destination("목적지")
                .meetingPoint("집결지").cc(CcLimit.values()[0]).pace(Pace.values()[0]).capacity(4).comment("")
                .host(host).build()).getId();
    }
}
