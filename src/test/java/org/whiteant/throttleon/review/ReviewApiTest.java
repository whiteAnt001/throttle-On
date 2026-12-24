package org.whiteant.throttleon.review;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.whiteant.throttleon.member.Member;
import org.whiteant.throttleon.member.MemberRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:review;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE")
@AutoConfigureMockMvc
class ReviewApiTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ReviewRepository reviewRepository;
    @Autowired
    RideRepository rideRepository;
    @Autowired
    MemberRepository memberRepository;
    @Autowired
    Clock clock;

    Member host;
    Member guest1;
    Member guest2;

    @BeforeEach
    void setUp() {
        reviewRepository.deleteAll();
        rideRepository.deleteAll();
        memberRepository.deleteAll();
        host = member("host");
        guest1 = member("guest1");
        guest2 = member("guest2");
    }

    @Test
    void 출발한_벙의_다른_참여자를_평가한다() throws Exception {
        Long id = ride(-1, guest1, guest2);

        targets(id, guest1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nickname").value("host"))
                .andExpect(jsonPath("$[0].isReviewed").value(false));
        review(id, guest1, host, 5, "").andExpect(status().isNoContent());
        targets(id, guest1)
                .andExpect(jsonPath("$[0].isReviewed").value(true))
                .andExpect(jsonPath("$[1].isReviewed").value(false));
    }

    @Test
    void 같은_사람을_두_번_평가할_수_없다() throws Exception {
        Long id = ride(-1, guest1);
        review(id, guest1, host, 5, "").andExpect(status().isNoContent());
        review(id, guest1, host, 1, "").andExpect(status().isConflict());
        assertThat(reviewRepository.count()).isEqualTo(1);
    }

    @Test
    void 평가할_수_없는_경우를_막는다() throws Exception {
        Long past = ride(-1, guest1);
        Long upcoming = ride(1, guest1);

        review(upcoming, guest1, host, 5, "")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("출발 시간이 지나면 평가할 수 있어요."));
        review(past, guest2, host, 5, "").andExpect(status().isConflict());
        targets(past, guest2).andExpect(status().isConflict());
        review(past, guest1, guest1, 5, "").andExpect(status().isBadRequest());
        review(past, guest1, guest2, 5, "").andExpect(status().isBadRequest());
        review(past, guest1, host, 0, "").andExpect(status().isBadRequest());
        review(past, guest1, host, 6, "").andExpect(status().isBadRequest());
        review(past, guest1, host, 5, "가".repeat(51)).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/rides/{id}/review-targets", past)).andExpect(status().isUnauthorized());
        assertThat(reviewRepository.count()).isZero();
    }

    @Test
    void 여는_사람이_받은_평가를_로그인_없이_볼_수_있다() throws Exception {
        Long id = ride(-1, guest1, guest2);
        hostReviews(id).andExpect(status().isOk()).andExpect(jsonPath("$.count").value(0));

        review(id, guest1, host, 5, "편하게 다녀왔어요");
        review(id, guest2, host, 2, "");
        review(id, host, guest1, 1, "host가 받은 평가가 아니다");

        hostReviews(ride(1))
                .andExpect(jsonPath("$.count").value(2))
                .andExpect(jsonPath("$.punctuality").value(3.5))
                .andExpect(jsonPath("$.safety").value(4.0))
                .andExpect(jsonPath("$.manner").value(4.0))
                .andExpect(jsonPath("$.comments.length()").value(1))
                .andExpect(jsonPath("$.comments[0].comment").value("편하게 다녀왔어요"));
    }

    @Test
    void 로그인하면_다른_회원의_프로필과_받은_평가를_볼_수_있다() throws Exception {
        review(ride(-1, guest1), host, guest1, 3, "다음에 또 타요");
        Long newMember = memberRepository.save(new Member("new")).getId();

        mockMvc.perform(get("/api/v1/members/{id}", guest1.getId())).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/members/{id}/reviews", guest1.getId())).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/members/{id}", guest1.getId()).with(login(guest2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("guest1"))
                .andExpect(jsonPath("$.intro").value(""));
        mockMvc.perform(get("/api/v1/members/{id}/reviews", guest1.getId()).with(login(guest2)))
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.comments[0].comment").value("다음에 또 타요"));
        mockMvc.perform(get("/api/v1/members/{id}", newMember).with(login(guest2))).andExpect(status().isNotFound());
    }

    @Test
    void 쓴_사람만_한줄평을_지울_수_있고_별점은_남는다() throws Exception {
        Long id = ride(-1, guest1);
        review(id, guest1, host, 5, "지울 한줄평");
        Long reviewId = reviewRepository.findAll().getFirst().getId();

        mockMvc.perform(get("/api/v1/rides/{id}/host-reviews", id).with(login(guest1)))
                .andExpect(jsonPath("$.comments[0].isMine").value(true));
        hostReviews(id).andExpect(jsonPath("$.comments[0].isMine").value(false));
        mockMvc.perform(delete("/api/v1/reviews/{id}/comment", reviewId)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/reviews/{id}/comment", reviewId).with(login(host)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/reviews/{id}/comment", reviewId).with(login(guest1)))
                .andExpect(status().isNoContent());

        hostReviews(id)
                .andExpect(jsonPath("$.count").value(1))
                .andExpect(jsonPath("$.comments.length()").value(0));
    }

    @Test
    void 취소된_벙은_평가할_수_없고_다녀온_벙에도_없다() throws Exception {
        Long id = ride(-1, guest1);
        Ride ride = rideRepository.findById(id).orElseThrow();
        ride.cancel(LocalDateTime.now(clock).minusHours(2));
        rideRepository.save(ride);

        review(id, guest1, host, 5, "").andExpect(status().isConflict());
        mockMvc.perform(get("/api/v1/me/past-rides").with(login(guest1)))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 다녀온_벙에서_평가할_사람이_남았는지_알려준다() throws Exception {
        Long old = ride(-3, guest1);
        Long recent = ride(-1, guest1, guest2);
        ride(1, guest1);
        ride(-2);
        review(old, guest1, host, 5, "");
        review(recent, guest1, host, 5, "");

        mockMvc.perform(get("/api/v1/me/past-rides").with(login(guest1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(recent))
                .andExpect(jsonPath("$[0].canReview").value(true))
                .andExpect(jsonPath("$[1].id").value(old))
                .andExpect(jsonPath("$[1].canReview").value(false));
    }

    private ResultActions targets(Long rideId, Member member) throws Exception {
        return mockMvc.perform(get("/api/v1/rides/{id}/review-targets", rideId).with(login(member)));
    }

    private ResultActions hostReviews(Long rideId) throws Exception {
        return mockMvc.perform(get("/api/v1/rides/{id}/host-reviews", rideId));
    }

    private ResultActions review(Long rideId, Member from, Member to, int punctuality, String comment) throws Exception {
        return mockMvc.perform(post("/api/v1/rides/{id}/reviews", rideId).with(login(from))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"revieweeId": %d, "punctuality": %d, "safety": 4, "manner": 4, "comment": "%s"}
                        """.formatted(to.getId(), punctuality, comment)));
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
                .departureAt(LocalDateTime.now(clock).plusHours(hoursFromNow))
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
