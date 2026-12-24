package org.whiteant.throttleon.ride;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.server.ResponseStatusException;
import org.whiteant.throttleon.member.Member;
import org.whiteant.throttleon.member.MemberRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE")
@AutoConfigureMockMvc
class RideApiTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 24, 18, 0);

    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        Clock fixedClock() {
            ZoneId seoul = ZoneId.of("Asia/Seoul");
            return Clock.fixed(NOW.atZone(seoul).toInstant(), seoul);
        }
    }

    @Autowired
    MockMvc mockMvc;
    @Autowired
    RideRepository rideRepository;
    @Autowired
    RideService rideService;
    @Autowired
    MemberRepository memberRepository;

    Member host;

    @BeforeEach
    void setUp() {
        rideRepository.deleteAll();
        memberRepository.deleteAll();
        host = member("host");
    }

    @Test
    void 벙을_만들면_만든_사람은_참여_상태다() throws Exception {
        create("19:30", 4)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.kind").value("야경"))
                .andExpect(jsonPath("$.region").value("서울"))
                .andExpect(jsonPath("$.departureTime").value("19:30"))
                .andExpect(jsonPath("$.cc").value("cc 무관"))
                .andExpect(jsonPath("$.pace").value("보통"))
                .andExpect(jsonPath("$.joined").value(1))
                .andExpect(jsonPath("$.hostName").value("host"))
                .andExpect(jsonPath("$.hostBike").value("CB125R"))
                .andExpect(jsonPath("$.isJoined").value(true));
    }

    @Test
    void 지난_시간이나_잘못된_값으로는_만들_수_없다() throws Exception {
        create("17:59", 4)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("이미 지난 시간이에요. 출발 시간을 바꿔주세요."));
        create("19:30", 1).andExpect(status().isBadRequest());
        create("25:00", 4).andExpect(status().isBadRequest());
        assertThat(rideRepository.count()).isZero();
    }

    @Test
    void 목록은_오늘_출발_전인_벙만_시간순으로_보여준다() throws Exception {
        save(NOW.plusHours(3), 4);
        save(NOW.plusHours(1), 4);
        save(NOW.minusMinutes(1), 4);
        save(NOW.plusDays(1), 4);

        mockMvc.perform(get("/api/v1/rides"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].departureTime").value("19:00"))
                .andExpect(jsonPath("$[1].departureTime").value("21:00"))
                .andExpect(jsonPath("$[0].isJoined").value(false));
    }

    @Test
    void 두_번_참여해도_한_명으로_센다() throws Exception {
        Long id = save(NOW.plusHours(1), 4).getId();

        Member guest = member("guest");
        join(id, guest).andExpect(status().isOk());
        join(id, guest)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.joined").value(2))
                .andExpect(jsonPath("$.isJoined").value(true));
    }

    @Test
    void 마감됐거나_출발했거나_없는_벙에는_참여할_수_없다() throws Exception {
        Long full = save(NOW.plusHours(1), 2).getId();
        Member guest1 = member("guest1");
        join(full, guest1).andExpect(status().isOk());
        join(full, member("guest2"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("자리가 모두 찼어요."));

        join(save(NOW.minusMinutes(1), 4).getId(), guest1).andExpect(status().isConflict());
        join(-1L, guest1).andExpect(status().isNotFound());
    }

    @Test
    void 로그인과_프로필이_있어야_참여할_수_있다() throws Exception {
        Long id = save(NOW.plusHours(1), 4).getId();
        mockMvc.perform(post("/api/v1/rides/{id}/join", id)).andExpect(status().isUnauthorized());
        join(id, memberRepository.save(new Member("new"))).andExpect(status().isForbidden());
    }

    @Test
    void 로그인하면_여는_사람을_뺀_참여자를_볼_수_있다() throws Exception {
        Long id = save(NOW.plusHours(1), 4).getId();
        Member guest = member("guest");
        join(id, guest).andExpect(jsonPath("$.hostId").value(host.getId()));

        mockMvc.perform(get("/api/v1/rides/{id}/guests", id)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/rides/{id}/guests", id).with(login(host)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nickname").value("guest"));
    }

    @Test
    void 참여를_취소하면_자리가_다시_난다() throws Exception {
        Long id = save(NOW.plusHours(1), 2).getId();
        Member guest = member("guest");
        join(id, guest).andExpect(status().isOk());

        leave(id, guest)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.joined").value(1))
                .andExpect(jsonPath("$.isJoined").value(false));
        leave(id, guest).andExpect(status().isOk());
        join(id, member("next")).andExpect(status().isOk());
    }

    @Test
    void 여는_사람만_벙을_취소할_수_있고_취소하면_참여자가_알_수_있다() throws Exception {
        Long id = save(NOW.plusHours(1), 4).getId();
        Member guest = member("guest");
        join(id, guest);

        leave(id, host).andExpect(status().isConflict());
        cancel(id, guest).andExpect(status().isConflict());
        mockMvc.perform(delete("/api/v1/rides/{id}", id)).andExpect(status().isUnauthorized());
        cancel(id, host).andExpect(status().isOk()).andExpect(jsonPath("$.isCanceled").value(true));

        mockMvc.perform(get("/api/v1/rides")).andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/v1/me/upcoming-rides").with(login(guest)))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].isCanceled").value(true));
        join(id, member("late"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("취소된 벙이에요."));
    }

    @Test
    void 출발한_뒤에는_취소할_수_없다() throws Exception {
        Member guest = member("guest");
        Ride ride = save(NOW.minusMinutes(1), 4);
        ride.join(guest.getId());
        rideRepository.save(ride);

        leave(ride.getId(), guest).andExpect(status().isConflict());
        cancel(ride.getId(), host).andExpect(status().isConflict());
    }

    @Test
    void 집결지는_로그인해야_보인다() throws Exception {
        Long id = save(NOW.plusHours(1), 4).getId();

        mockMvc.perform(get("/api/v1/rides"))
                .andExpect(jsonPath("$[0].region").value("서울"))
                .andExpect(jsonPath("$[0].meetingPoint").isEmpty());
        mockMvc.perform(get("/api/v1/rides/{id}", id)).andExpect(jsonPath("$.meetingPoint").isEmpty());
        mockMvc.perform(get("/api/v1/rides/{id}", id).with(login(host)))
                .andExpect(jsonPath("$.meetingPoint").value("잠수교 남단"));
    }

    @Test
    void 동시에_참여해도_정원을_넘지_않는다() throws Exception {
        Long id = save(NOW.plusHours(1), 3).getId();
        List<Callable<Boolean>> tasks = IntStream.range(0, 8)
                .mapToObj(i -> member("guest" + i).getId())
                .<Callable<Boolean>>map(guestId -> () -> {
                    try {
                        rideService.join(id, guestId);
                        return true;
                    } catch (ResponseStatusException e) {
                        return false;
                    }
                })
                .toList();

        int success = 0;
        try (var executor = Executors.newFixedThreadPool(8)) {
            for (Future<Boolean> result : executor.invokeAll(tasks)) {
                if (result.get()) success++;
            }
        }

        assertThat(success).isEqualTo(2);
        assertThat(rideService.find(id, null).joined()).isEqualTo(3);
    }

    private ResultActions create(String departureTime, int capacity) throws Exception {
        return mockMvc.perform(post("/api/v1/rides")
                .with(login(host))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"kind": "야경", "region": "서울", "departureTime": "%s", "destination": "북악스카이웨이",
                         "meetingPoint": "뚝섬한강공원", "cc": "cc 무관", "pace": "보통", "capacity": %d, "comment": ""}
                        """.formatted(departureTime, capacity)));
    }

    private ResultActions join(Long id, Member member) throws Exception {
        return mockMvc.perform(post("/api/v1/rides/{id}/join", id).with(login(member)));
    }

    private ResultActions leave(Long id, Member member) throws Exception {
        return mockMvc.perform(delete("/api/v1/rides/{id}/join", id).with(login(member)));
    }

    private ResultActions cancel(Long id, Member member) throws Exception {
        return mockMvc.perform(delete("/api/v1/rides/{id}", id).with(login(member)));
    }

    private RequestPostProcessor login(Member member) {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(member.getId(), null, List.of()));
    }

    private Member member(String name) {
        Member member = new Member(name);
        member.updateProfile(name, "CB125R", "");
        return memberRepository.save(member);
    }

    private Ride save(LocalDateTime departureAt, int capacity) {
        return rideRepository.save(Ride.builder()
                .kind(RideKind.CAFE)
                .region(Region.SEOUL)
                .departureAt(departureAt)
                .destination("양평")
                .meetingPoint("잠수교 남단")
                .cc(CcLimit.ANY)
                .pace(Pace.SLOW)
                .capacity(capacity)
                .comment("")
                .host(host)
                .build());
    }
}
