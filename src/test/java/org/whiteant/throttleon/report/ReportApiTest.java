package org.whiteant.throttleon.report;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.whiteant.throttleon.member.Member;
import org.whiteant.throttleon.member.MemberRepository;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:report;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE")
@AutoConfigureMockMvc
class ReportApiTest {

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
    JdbcTemplate jdbcTemplate;
    @Autowired
    Clock clock;

    Member host;
    Member guest1;
    Member guest2;

    @BeforeEach
    void setUp() {
        reportRepository.deleteAll();
        reviewRepository.deleteAll();
        rideRepository.deleteAll();
        memberRepository.deleteAll();
        host = member("host");
        guest1 = member("guest1");
        guest2 = member("guest2");
    }

    /** DB가 허용 값을 정해두면 종류를 늘렸을 때 이미 있는 DB에서 오류가 난다. */
    @Test
    void 종류_값은_DB에서_제한하지_않는다() {
        assertThat(jdbcTemplate.queryForList(
                "select column_name from information_schema.columns where table_schema = 'PUBLIC' and data_type = 'ENUM'",
                String.class)).isEmpty();
        assertThat(jdbcTemplate.queryForList(
                "select check_clause from information_schema.check_constraints", String.class)).isEmpty();
    }

    @Test
    void 신고한_한줄평은_신고한_사람에게만_바로_숨긴다() throws Exception {
        Long rideId = ride(1);
        Long reviewId = comment(guest1, host);

        report("REVIEW", reviewId, host).andExpect(status().isNoContent());

        comments(rideId, host).andExpect(jsonPath("$.comments.length()").value(0));
        comments(rideId, guest2).andExpect(jsonPath("$.comments.length()").value(1));
    }

    @Test
    void 세_명이_신고하면_모두에게_숨긴다() throws Exception {
        Long rideId = ride(1);
        Long reviewId = comment(guest1, host);

        report("REVIEW", reviewId, host);
        report("REVIEW", reviewId, guest2);
        mockMvc.perform(get("/api/v1/rides/{id}/host-reviews", rideId))
                .andExpect(jsonPath("$.comments.length()").value(1));
        report("REVIEW", reviewId, member("guest3"));
        mockMvc.perform(get("/api/v1/rides/{id}/host-reviews", rideId))
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.comments.length()").value(0));
    }

    @Test
    void 신고한_벙은_목록에서_빠진다() throws Exception {
        Long rideId = ride(0);
        report("RIDE", rideId, guest1).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/rides").with(login(guest1))).andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/v1/rides")).andExpect(jsonPath("$.length()").value(1));
        report("RIDE", rideId, guest2);
        report("RIDE", rideId, member("guest3"));
        mockMvc.perform(get("/api/v1/rides")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 신고할_수_없는_경우를_막는다() throws Exception {
        report("MEMBER", host.getId(), guest1).andExpect(status().isNoContent());
        report("MEMBER", host.getId(), guest1).andExpect(status().isConflict());
        report("MEMBER", guest1.getId(), guest1).andExpect(status().isBadRequest());
        report("RIDE", ride(1), host).andExpect(status().isBadRequest());
        report("REVIEW", comment(guest1, host), guest1).andExpect(status().isBadRequest());
        report("REVIEW", -1L, guest1).andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/reports").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        assertThat(reportRepository.count()).isEqualTo(1);
    }

    private ResultActions report(String targetType, Long targetId, Member reporter) throws Exception {
        return mockMvc.perform(post("/api/v1/reports").with(login(reporter))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"targetType": "%s", "targetId": %d, "reason": "욕설이나 비방", "detail": ""}
                        """.formatted(targetType, targetId)));
    }

    private ResultActions comments(Long rideId, Member viewer) throws Exception {
        return mockMvc.perform(get("/api/v1/rides/{id}/host-reviews", rideId).with(login(viewer)));
    }

    private Long comment(Member from, Member to) {
        return reviewRepository.save(Review.builder().rideId(1L).reviewerId(from.getId()).revieweeId(to.getId())
                .punctuality(1).safety(1).manner(1).comment("한줄평").build()).getId();
    }

    private RequestPostProcessor login(Member member) {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(member.getId(), null, List.of()));
    }

    private Member member(String name) {
        Member member = new Member(name);
        member.updateProfile(name, "CB125R", "");
        return memberRepository.save(member);
    }

    private Long ride(int hoursFromNow, Member... guests) {
        Ride ride = Ride.builder()
                .kind(RideKind.CAFE)
                .region(Region.SEOUL)
                .departureAt(hoursFromNow == 0
                        ? LocalDateTime.now(clock).toLocalDate().atTime(23, 59, 59)
                        : LocalDateTime.now(clock).plusHours(hoursFromNow))
                .destination("양평")
                .meetingPoint("잠수교 남단")
                .cc(CcLimit.ANY)
                .pace(Pace.SLOW)
                .capacity(4)
                .comment("")
                .host(host)
                .build();
        for (Member guest : guests) {
            ride.join(guest.getId());
        }
        return rideRepository.save(ride).getId();
    }
}
