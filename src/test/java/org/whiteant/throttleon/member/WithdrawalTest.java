package org.whiteant.throttleon.member;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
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
        "spring.datasource.url=jdbc:h2:mem:withdrawal;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE",
        "app.admin-ids=1"})
@AutoConfigureMockMvc
class WithdrawalTest {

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
    void 탈퇴하면_개인정보를_지우고_로그아웃된다() throws Exception {
        Long hosted = ride(user, 1);
        Long joined = ride(admin, 1);
        Long past = ride(user, -1);
        call(post("/api/v1/rides/{id}/join", joined), userToken).andExpect(status().isOk());
        comment();
        report(ReportTarget.MEMBER, user.getId(), 10);
        call(put("/api/v1/me/blocks/{id}", user.getId()), adminToken).andExpect(status().isNoContent());

        call(delete("/api/v1/me"), userToken).andExpect(status().isNoContent());

        call(get("/api/v1/me"), userToken).andExpect(status().isUnauthorized());
        Member withdrawn = memberRepository.findById(user.getId()).orElseThrow();
        assertThat(withdrawn.getKakaoId()).doesNotContain("test-2");
        assertThat(withdrawn.getNickname()).isEqualTo("탈퇴한 회원");
        assertThat(withdrawn.getBike()).isEmpty();
        assertThat(rideRepository.findById(hosted).orElseThrow().isCanceled()).isTrue();
        assertThat(rideRepository.findById(past).orElseThrow().isCanceled()).isFalse();
        call(get("/api/v1/rides/{id}/guests", joined), adminToken).andExpect(jsonPath("$.length()").value(0));
        call(get("/api/v1/members/{id}", user.getId()), adminToken).andExpect(status().isNotFound());
        call(get("/api/v1/me/blocks"), adminToken).andExpect(jsonPath("$.length()").value(0));
        call(get("/api/v1/admin/reports"), adminToken).andExpect(jsonPath("$.length()").value(0));
        comments().andExpect(jsonPath("$.count").value(1)).andExpect(jsonPath("$.comments.length()").value(1));
    }

    @Test
    void 다시_가입하면_새_회원이_된다() throws Exception {
        call(delete("/api/v1/me"), userToken).andExpect(status().isNoContent());

        login(2);

        assertThat(memberRepository.findByKakaoId("test-2").orElseThrow().getId()).isNotEqualTo(user.getId());
    }

    @Test
    void 로그인해야_탈퇴할_수_있고_정지되면_탈퇴할_수_없다() throws Exception {
        mockMvc.perform(delete("/api/v1/me")).andExpect(status().isUnauthorized());
        report(ReportTarget.MEMBER, user.getId(), 10);
        resolve(ReportTarget.MEMBER, user.getId(), "SUSPEND").andExpect(status().isNoContent());

        call(delete("/api/v1/me"), userToken).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/dev/login/2")).andExpect(status().isForbidden());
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
