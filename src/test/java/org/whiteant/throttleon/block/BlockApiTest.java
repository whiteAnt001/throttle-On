package org.whiteant.throttleon.block;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:block;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE")
@AutoConfigureMockMvc
class BlockApiTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    BlockRepository blockRepository;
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
        blockRepository.deleteAll();
        rideRepository.deleteAll();
        memberRepository.deleteAll();
        host = member("host");
        guest1 = member("guest1");
        guest2 = member("guest2");
    }

    @Test
    void 서로가_만든_벙은_서로에게_없는_벙이다() throws Exception {
        Long id = ride(0);
        block(host, guest1);
        block(guest2, host);

        for (Member member : List.of(guest1, guest2)) {
            list(member).andExpect(jsonPath("$.length()").value(0));
            detail(id, member).andExpect(status().isNotFound());
            guests(id, member).andExpect(status().isNotFound());
            join(id, member)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("찾으시는 벙이 없어요."));
        }
        list(host).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void 차단한_사람이_먼저_참여한_벙에는_차단당한_사람이_들어올_수_없다() throws Exception {
        Long id = ride(0, guest1);
        block(guest1, guest2);

        list(guest2).andExpect(jsonPath("$.length()").value(0));
        detail(id, guest2).andExpect(status().isNotFound());
        join(id, guest2).andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/rides/{id}/join", id).with(login(guest1))).andExpect(status().isOk());
        list(guest2).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void 차단당한_사람이_먼저_참여한_벙은_알려주되_들어갈_수_있다() throws Exception {
        Long id = ride(0, guest2);
        block(guest1, guest2);

        detail(id, guest1).andExpect(status().isOk()).andExpect(jsonPath("$.hasBlockedMember").value(true));
        detail(id, guest2).andExpect(jsonPath("$.hasBlockedMember").value(false));
        join(id, guest1).andExpect(status().isOk());
        detail(id, guest2).andExpect(status().isOk());
    }

    @Test
    void 이미_같이_참여한_벙은_차단해도_그대로_보인다() throws Exception {
        Long id = ride(0, guest1);
        block(host, guest1);

        list(guest1).andExpect(jsonPath("$.length()").value(1));
        detail(id, guest1).andExpect(status().isOk());
    }

    @Test
    void 차단하고_목록을_보고_해제한다() throws Exception {
        block(guest1, host);
        block(guest1, host);
        blocks(guest1).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].nickname").value("host"));
        blocks(host).andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(put("/api/v1/me/blocks/{id}", guest1.getId()).with(login(guest1)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/me/blocks/{id}", -1).with(login(guest1))).andExpect(status().isNotFound());
        mockMvc.perform(put("/api/v1/me/blocks/{id}", host.getId())).andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/v1/me/blocks/{id}", host.getId()).with(login(guest1)))
                .andExpect(status().isNoContent());
        blocks(guest1).andExpect(jsonPath("$.length()").value(0));
    }

    private void block(Member from, Member to) throws Exception {
        mockMvc.perform(put("/api/v1/me/blocks/{id}", to.getId()).with(login(from)))
                .andExpect(status().isNoContent());
    }

    private ResultActions blocks(Member member) throws Exception {
        return mockMvc.perform(get("/api/v1/me/blocks").with(login(member)));
    }

    private ResultActions list(Member member) throws Exception {
        return mockMvc.perform(get("/api/v1/rides").with(login(member)));
    }

    private ResultActions detail(Long id, Member member) throws Exception {
        return mockMvc.perform(get("/api/v1/rides/{id}", id).with(login(member)));
    }

    private ResultActions guests(Long id, Member member) throws Exception {
        return mockMvc.perform(get("/api/v1/rides/{id}/guests", id).with(login(member)));
    }

    private ResultActions join(Long id, Member member) throws Exception {
        return mockMvc.perform(post("/api/v1/rides/{id}/join", id).with(login(member)));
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
