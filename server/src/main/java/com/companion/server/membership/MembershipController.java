package com.companion.server.membership;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.AuthContext;
import com.companion.server.auth.RequireLogin;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app/memberships")
public class MembershipController {

    private final MembershipService service;

    public MembershipController(MembershipService service) {
        this.service = service;
    }

    @GetMapping("/plans")
    public ApiResponse<List<MembershipPlan>> listPlans() {
        return ApiResponse.ok(service.listPlans());
    }

    @RequireLogin
    @GetMapping("/me")
    public ApiResponse<MembershipOverview> me() {
        return ApiResponse.ok(service.getOverview(AuthContext.getCurrentUserId()));
    }
}
