package org.whiteant.throttleon.ride;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class RideController {

    private final RideService rideService;

    @GetMapping("/rides")
    public List<RideResponse> findToday(@AuthenticationPrincipal Long memberId) {
        return rideService.findToday(memberId);
    }

    @GetMapping("/rides/{id}")
    public RideResponse find(@PathVariable Long id,
                             @AuthenticationPrincipal Long memberId) {
        return rideService.find(id, memberId);
    }

    @GetMapping("/rides/{id}/guests")
    public List<MemberResponse> findGuests(@PathVariable Long id, @AuthenticationPrincipal Long memberId) {
        return rideService.findGuests(id, memberId);
    }

    @PostMapping("/rides")
    @ResponseStatus(HttpStatus.CREATED)
    public RideResponse create(@Valid @RequestBody RideCreateRequest request,
                               @AuthenticationPrincipal Long memberId) {
        return rideService.create(request, memberId);
    }

    @GetMapping("/me/upcoming-rides")
    public List<RideResponse> findUpcoming(@AuthenticationPrincipal Long memberId) {
        return rideService.findUpcoming(memberId);
    }

    @DeleteMapping("/rides/{id}")
    public RideResponse cancel(@PathVariable Long id, @AuthenticationPrincipal Long memberId) {
        return rideService.cancel(id, memberId);
    }

    @DeleteMapping("/rides/{id}/join")
    public RideResponse leave(@PathVariable Long id, @AuthenticationPrincipal Long memberId) {
        return rideService.leave(id, memberId);
    }

    @PostMapping("/rides/{id}/join")
    public RideResponse join(@PathVariable Long id,
                             @AuthenticationPrincipal Long memberId) {
        return rideService.join(id, memberId);
    }
}
