package org.whiteant.throttleon.admin;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.whiteant.throttleon.member.Member;
import org.whiteant.throttleon.member.MemberRepository;
import org.whiteant.throttleon.report.Report;
import org.whiteant.throttleon.report.ReportReason;
import org.whiteant.throttleon.report.ReportRepository;
import org.whiteant.throttleon.report.ReportTarget;
import org.whiteant.throttleon.review.Review;
import org.whiteant.throttleon.review.ReviewRepository;
import org.whiteant.throttleon.ride.CcLimit;
import org.whiteant.throttleon.ride.Pace;
import org.whiteant.throttleon.ride.Region;
import org.whiteant.throttleon.ride.Ride;
import org.whiteant.throttleon.ride.RideKind;
import org.whiteant.throttleon.ride.RideRepository;

import java.time.Clock;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 권한은 실제 토큰으로 확인한다. 테스트 회원 1번이 가장 먼저 가입해 회원 ID 1, 곧 운영자가 된다. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:admin;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
        "app.admin-ids=1"})
@AutoConfigureMockMvc
class AdminApiTest {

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
    Clock clock;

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
    void 운영자만_들어갈_수_있다() throws Exception {
        mockMvc.perform(get("/api/v1/admin/reports")).andExpect(status().isUnauthorized());
        call(get("/api/v1/admin/reports"), userToken).andExpect(status().isForbidden());
        call(delete("/api/v1/admin/suspended-members/2"), userToken).andExpect(status().isForbidden());
        call(get("/api/v1/admin/reports"), adminToken).andExpect(status().isOk());
        call(get("/api/v1/me"), adminToken).andExpect(jsonPath("$.isAdmin").value(true));
        call(get("/api/v1/me"), userToken).andExpect(jsonPath("$.isAdmin").value(false));
    }

    @Test
    void 같은_대상의_신고를_묶어_많은_것부터_보여준다() throws Exception {
        Long reviewId = comment();
        report(ReportTarget.MEMBER, user.getId(), 10);
        report(ReportTarget.REVIEW, reviewId, 10);
        report(ReportTarget.REVIEW, reviewId, 11);

        call(get("/api/v1/admin/reports"), adminToken)
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].targetType").value("REVIEW"))
                .andExpect(jsonPath("$[0].content").value("한줄평"))
                .andExpect(jsonPath("$[0].ownerNickname").value("테스트2"))
                .andExpect(jsonPath("$[0].reasons.length()").value(2))
                .andExpect(jsonPath("$[0].reasons[0].reason").value("광고"))
                .andExpect(jsonPath("$[1].canTakeDown").value(false));
    }

    @Test
    void 문제없다고_하면_숨겨진_한줄평이_다시_보인다() throws Exception {
        Long reviewId = comment();
        for (int reporter = 10; reporter < 13; reporter++) {
            report(ReportTarget.REVIEW, reviewId, reporter);
        }
        comments().andExpect(jsonPath("$.comments.length()").value(0));

        resolve(ReportTarget.REVIEW, reviewId, "DISMISS").andExpect(status().isNoContent());

        comments().andExpect(jsonPath("$.comments.length()").value(1));
        call(get("/api/v1/admin/reports"), adminToken).andExpect(jsonPath("$.length()").value(0));
        resolve(ReportTarget.REVIEW, reviewId, "TAKE_DOWN").andExpect(status().isNotFound());
    }

    @Test
    void 한줄평을_숨겨도_별점은_남는다() throws Exception {
        Long reviewId = comment();
        report(ReportTarget.REVIEW, reviewId, 10);

        resolve(ReportTarget.REVIEW, reviewId, "TAKE_DOWN").andExpect(status().isNoContent());

        comments().andExpect(jsonPath("$.count").value(1)).andExpect(jsonPath("$.comments.length()").value(0));
    }

    @Test
    void 벙을_취소하고_이미_출발한_벙은_취소하지_못한다() throws Exception {
        Long open = ride(user, 1);
        Long departed = ride(user, -1);
        report(ReportTarget.RIDE, open, 10);
        report(ReportTarget.RIDE, departed, 10);

        resolve(ReportTarget.RIDE, open, "TAKE_DOWN").andExpect(status().isNoContent());
        resolve(ReportTarget.RIDE, departed, "TAKE_DOWN").andExpect(status().isConflict());

        assertThat(rideRepository.findById(open).orElseThrow().isCanceled()).isTrue();
        call(get("/api/v1/admin/reports"), adminToken)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].canTakeDown").value(false));
    }

    @Test
    void 정지하면_로그아웃되고_벙에서_빠지며_해제하면_다시_로그인된다() throws Exception {
        Long hosted = ride(user, 1);
        Long joined = ride(admin, 1);
        Long past = ride(user, -1);
        call(post("/api/v1/rides/{id}/join", joined), userToken).andExpect(status().isOk());
        report(ReportTarget.MEMBER, user.getId(), 10);

        resolve(ReportTarget.MEMBER, user.getId(), "SUSPEND").andExpect(status().isNoContent());

        call(get("/api/v1/me"), userToken).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/dev/login/2")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("이용이 정지된 계정이에요."));
        assertThat(rideRepository.findById(hosted).orElseThrow().isCanceled()).isTrue();
        assertThat(rideRepository.findById(past).orElseThrow().isCanceled()).isFalse();
        call(get("/api/v1/rides/{id}/guests", joined), adminToken).andExpect(jsonPath("$.length()").value(0));

        call(get("/api/v1/admin/suspended-members"), adminToken)
                .andExpect(jsonPath("$[0].nickname").value("테스트2"));
        call(delete("/api/v1/admin/suspended-members/{id}", user.getId()), adminToken)
                .andExpect(status().isNoContent());
        login(2);
    }

    @Test
    void 운영자는_정지할_수_없다() throws Exception {
        report(ReportTarget.MEMBER, admin.getId(), 10);
        resolve(ReportTarget.MEMBER, admin.getId(), "SUSPEND").andExpect(status().isBadRequest());
        call(get("/api/v1/admin/reports"), adminToken).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void 욕설은_저장하지_않는다() throws Exception {
        call(put("/api/v1/me")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nickname": "병신", "bike": "바이크", "intro": ""}
                        """), userToken).andExpect(status().is(422));
        assertThat(memberRepository.findById(user.getId()).orElseThrow().getNickname()).isEqualTo("테스트2");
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

    private ResultActions comments() throws Exception {
        return call(get("/api/v1/members/{id}/reviews", admin.getId()), adminToken);
    }

    private void report(ReportTarget targetType, Long targetId, long reporterId) {
        reportRepository.save(Report.builder().reporterId(reporterId).targetType(targetType).targetId(targetId)
                .reason(ReportReason.ADVERTISEMENT).detail("").createdAt(LocalDateTime.now(clock)).build());
    }

    private Long comment() {
        return reviewRepository.save(Review.builder().rideId(1L).reviewerId(user.getId()).revieweeId(admin.getId())
                .punctuality(5).safety(5).manner(5).comment("한줄평").build()).getId();
    }

    private Long ride(Member host, int hoursFromNow) {
        return rideRepository.save(Ride.builder().kind(RideKind.values()[0]).region(Region.values()[0])
                .departureAt(LocalDateTime.now(clock).plusHours(hoursFromNow)).destination("목적지")
                .meetingPoint("집결지").cc(CcLimit.values()[0]).pace(Pace.values()[0]).capacity(4).comment("")
                .host(host).build()).getId();
    }
}
