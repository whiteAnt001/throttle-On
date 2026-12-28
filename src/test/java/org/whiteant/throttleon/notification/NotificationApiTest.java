package org.whiteant.throttleon.notification;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.whiteant.throttleon.auth.AuthService;
import org.whiteant.throttleon.member.Member;
import org.whiteant.throttleon.member.MemberRepository;
import org.whiteant.throttleon.ride.CcLimit;
import org.whiteant.throttleon.ride.Pace;
import org.whiteant.throttleon.ride.Region;
import org.whiteant.throttleon.ride.Ride;
import org.whiteant.throttleon.ride.RideKind;
import org.whiteant.throttleon.ride.RideRepository;
import org.whiteant.throttleon.ride.RideService;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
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

/** 푸시는 Expo 대신 테스트 안에서 띄운 서버로 받는다. */
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:notification;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE")
@AutoConfigureMockMvc
class NotificationApiTest {

    private static final String OK = "{\"data\": {\"status\": \"ok\", \"id\": \"1\"}}";

    static final BlockingQueue<String> pushes = new LinkedBlockingQueue<>();
    static volatile String pushResult = OK;
    static HttpServer expo;

    @Autowired
    MockMvc mockMvc;
    @Autowired
    NotificationRepository notificationRepository;
    @Autowired
    RideRepository rideRepository;
    @Autowired
    RideService rideService;
    @Autowired
    MemberRepository memberRepository;
    @Autowired
    AuthService authService;
    @Autowired
    Clock clock;

    String hostToken;
    String guestToken;
    Member host;
    Member guest;

    @DynamicPropertySource
    static void pushUrl(DynamicPropertyRegistry registry) throws IOException {
        expo = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        expo.createContext("/", exchange -> {
            pushes.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = pushResult.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        expo.start();
        registry.add("app.push-url", () -> "http://localhost:" + expo.getAddress().getPort());
    }

    @AfterAll
    static void stopExpo() {
        expo.stop(0);
    }

    @BeforeEach
    void setUp() throws Exception {
        notificationRepository.deleteAll();
        rideRepository.deleteAll();
        hostToken = login(1);
        guestToken = login(2);
        host = memberRepository.findByKakaoId("test-1").orElseThrow();
        guest = memberRepository.findByKakaoId("test-2").orElseThrow();
        authService.logoutAll(host.getId());
        authService.logoutAll(guest.getId());
        hostToken = login(1);
        guestToken = login(2);
        pushes.clear();
        pushResult = OK;
    }

    @Test
    void 참여하거나_빠지면_연_사람에게_알린다() throws Exception {
        Long id = ride(180);
        join(id);
        join(id);
        call(delete("/api/v1/rides/{id}/join", id), guestToken).andExpect(status().isOk());

        notifications(hostToken)
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].text").value("한 분이 참여를 취소했어요. 지금 1/4명이에요."))
                .andExpect(jsonPath("$[1].text").value("한 분이 참여했어요. 지금 2/4명이에요."))
                .andExpect(jsonPath("$[1].title").value("목적지"))
                .andExpect(jsonPath("$[1].path").value("/rides/" + id));
        notifications(guestToken).andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/v1/me/notifications")).andExpect(status().isUnauthorized());
    }

    @Test
    void 벙이_취소되면_참여자에게_알린다() throws Exception {
        Long id = ride(180);
        join(id);
        notificationRepository.deleteAll();
        call(delete("/api/v1/rides/{id}", id), hostToken).andExpect(status().isOk());

        notifications(guestToken).andExpect(jsonPath("$[0].text").value("벙이 취소됐어요."));
        notifications(hostToken).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 연_사람이_정지되거나_운영자가_취소해도_알린다() throws Exception {
        Long suspended = ride(180);
        join(suspended);
        Long byAdmin = ride(180);
        join(byAdmin);
        notificationRepository.deleteAll();

        rideService.removeFromUpcoming(host.getId());
        notifications(guestToken).andExpect(jsonPath("$.length()").value(2));
        notifications(hostToken).andExpect(jsonPath("$.length()").value(0));

        Long another = ride(180);
        rideService.cancelByAdmin(another);
        notifications(hostToken).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void 새_메시지는_읽을_때까지_한_번만_알린다() throws Exception {
        Long id = ride(180);
        join(id);
        notificationRepository.deleteAll();

        chat(id);
        chat(id);
        notifications(hostToken)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].path").value("/rides/" + id + "/chat"));
        notifications(guestToken).andExpect(jsonPath("$.length()").value(0));

        readAll(hostToken);
        chat(id);
        notifications(hostToken).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void 차단한_사람의_메시지는_알리지_않는다() throws Exception {
        Long id = ride(180);
        join(id);
        notificationRepository.deleteAll();
        call(put("/api/v1/me/blocks/{id}", guest.getId()), hostToken).andExpect(status().isNoContent());

        chat(id);
        notifications(hostToken).andExpect(jsonPath("$.length()").value(0));
        call(delete("/api/v1/me/blocks/{id}", guest.getId()), hostToken).andExpect(status().isNoContent());
    }

    @Test
    void 화면에_보인_알림까지만_읽음으로_바꾼다() throws Exception {
        Long id = ride(180);
        join(id);
        Long shownId = notificationRepository.findAll().getLast().getId();
        call(delete("/api/v1/rides/{id}/join", id), guestToken).andExpect(status().isOk());

        // 다른 사람이 요청해도 내 알림은 그대로다.
        read(guestToken, shownId);
        notifications(hostToken).andExpect(jsonPath("$[1].isRead").value(false));
        read(hostToken, shownId);
        notifications(hostToken)
                .andExpect(jsonPath("$[0].isRead").value(false))
                .andExpect(jsonPath("$[1].isRead").value(true));
    }

    @Test
    void 출발_한_시간_전에_한_번만_알린다() throws Exception {
        Long soon = ride(50);
        join(soon);
        Long canceled = ride(50);
        rideService.cancelByAdmin(canceled);
        ride(70);
        ride(-10);
        notificationRepository.deleteAll();

        rideService.remindDeparture();
        rideService.remindDeparture();

        List<Notification> sent = notificationRepository.findAll();
        assertThat(sent).extracting(Notification::getKind).containsOnly(NotificationKind.DEPARTURE_SOON);
        assertThat(sent).extracting(Notification::getRideId).containsOnly(soon);
        assertThat(sent).extracting(Notification::getMemberId)
                .containsExactlyInAnyOrder(host.getId(), guest.getId());
    }

    @Test
    void 로그인한_기기로_푸시를_보내고_로그아웃하면_멈춘다() throws Exception {
        registerPush(hostToken, "ExponentPushToken[host]").andExpect(status().isNoContent());
        registerPush(hostToken, "잘못된 값").andExpect(status().isBadRequest());
        Long id = ride(180);
        join(id);
        assertThat(pushes.poll(5, TimeUnit.SECONDS))
                .contains("ExponentPushToken[host]", "목적지", "한 분이 참여했어요.", "/rides/" + id);

        // 같은 기기에서 다른 사람이 로그인하면 전 사람의 알림은 가지 않는다.
        registerPush(guestToken, "ExponentPushToken[host]").andExpect(status().isNoContent());
        assertThat(authService.findPushTokens(List.of(host.getId()))).isEmpty();
        assertThat(authService.findPushTokens(List.of(guest.getId()))).hasSize(1);

        call(delete("/api/v1/auth/token"), guestToken).andExpect(status().isNoContent());
        assertThat(authService.findPushTokens(List.of(guest.getId()))).isEmpty();
    }

    @Test
    void 앱을_지운_기기에는_더_보내지_않는다() throws Exception {
        pushResult = "{\"data\": {\"status\": \"error\", \"message\": \"gone\", \"details\": {\"error\": \"DeviceNotRegistered\"}}}";
        registerPush(hostToken, "ExponentPushToken[gone]").andExpect(status().isNoContent());
        join(ride(180));
        assertThat(pushes.poll(5, TimeUnit.SECONDS)).isNotNull();

        long deadline = System.currentTimeMillis() + 5_000;
        while (!authService.findPushTokens(List.of(host.getId())).isEmpty() && System.currentTimeMillis() < deadline) {
            Thread.sleep(20);
        }
        assertThat(authService.findPushTokens(List.of(host.getId()))).isEmpty();
    }

    @Test
    void 탈퇴하면_알림도_지운다() throws Exception {
        Long id = ride(180);
        join(id);
        call(delete("/api/v1/rides/{id}", id), hostToken).andExpect(status().isOk());
        call(delete("/api/v1/me"), guestToken).andExpect(status().isNoContent());
        assertThat(notificationRepository.findAll()).extracting(Notification::getMemberId)
                .isNotEmpty().containsOnly(host.getId());
    }

    private void join(Long rideId) throws Exception {
        call(post("/api/v1/rides/{id}/join", rideId), guestToken).andExpect(status().isOk());
    }

    private void chat(Long rideId) throws Exception {
        call(post("/api/v1/rides/{id}/messages", rideId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\": \"안녕하세요\"}"), guestToken).andExpect(status().isNoContent());
    }

    private void readAll(String token) throws Exception {
        read(token, notificationRepository.findAll().getLast().getId());
    }

    private void read(String token, Long lastId) throws Exception {
        call(put("/api/v1/me/notifications/read").param("lastId", lastId.toString()), token)
                .andExpect(status().isNoContent());
    }

    private ResultActions notifications(String token) throws Exception {
        return call(get("/api/v1/me/notifications"), token).andExpect(status().isOk());
    }

    private ResultActions registerPush(String token, String pushToken) throws Exception {
        return call(put("/api/v1/auth/token/push").contentType(MediaType.APPLICATION_JSON)
                .content("{\"pushToken\": \"%s\"}".formatted(pushToken)), token);
    }

    private String login(int number) throws Exception {
        String body = mockMvc.perform(post("/api/dev/login/{number}", number)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return body.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
    }

    private ResultActions call(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mockMvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private Long ride(int minutesFromNow) {
        return rideRepository.save(Ride.builder().kind(RideKind.CAFE).region(Region.SEOUL)
                .departureAt(LocalDateTime.now(clock).plusMinutes(minutesFromNow)).destination("목적지")
                .meetingPoint("집결지").cc(CcLimit.ANY).pace(Pace.NORMAL).capacity(4).comment("")
                .host(host).build()).getId();
    }
}
