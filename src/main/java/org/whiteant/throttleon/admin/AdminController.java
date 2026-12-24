package org.whiteant.throttleon.admin;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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

/** 운영자만 호출할 수 있다. SecurityConfig에서 막는다. */
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/reports")
    public List<ReportedResponse> findReported() {
        return adminService.findReported();
    }

    @PostMapping("/reports/resolve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resolve(@Valid @RequestBody ResolveRequest request) {
        adminService.resolve(request);
    }

    @GetMapping("/suspended-members")
    public List<MemberResponse> findSuspended() {
        return adminService.findSuspended();
    }

    @DeleteMapping("/suspended-members/{memberId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsuspend(@PathVariable Long memberId) {
        adminService.unsuspend(memberId);
    }
}
