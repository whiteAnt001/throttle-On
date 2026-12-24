package org.whiteant.throttleon.ride;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.whiteant.throttleon.member.MemberResponse;

import java.util.List;

@RestController
@RequestMapping("/api/v1/rides")
@RequiredArgsConstructor
public class RideController {

    private final RideService rideService;

    @GetMapping
    public List<RideResponse> findToday(@AuthenticationPrincipal Long memberId) {
        return rideService.findToday(memberId);
    }

    @GetMapping("/{id}")
    public RideResponse find(@PathVariable Long id,
                             @AuthenticationPrincipal Long memberId) {
        return rideService.find(id, memberId);
    }

    @GetMapping("/{id}/guests")
    public List<MemberResponse> findGuests(@PathVariable Long id) {
        return rideService.findGuests(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RideResponse create(@Valid @RequestBody RideCreateRequest request,
                               @AuthenticationPrincipal Long memberId) {
        return rideService.create(request, memberId);
    }

    @PostMapping("/{id}/join")
    public RideResponse join(@PathVariable Long id,
                             @AuthenticationPrincipal Long memberId) {
        return rideService.join(id, memberId);
    }
}
