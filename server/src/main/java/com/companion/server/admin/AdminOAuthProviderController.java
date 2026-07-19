package com.companion.server.admin;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.RequireAdmin;
import com.companion.server.oauth.OAuthProvider;
import com.companion.server.oauth.OAuthProviderConfigService;
import com.companion.server.oauth.OAuthProviderView;
import com.companion.server.oauth.UpdateOAuthProviderRequest;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequireAdmin
@RequestMapping("/api/admin/oauth-providers")
public class AdminOAuthProviderController {
    private final OAuthProviderConfigService configService;
    public AdminOAuthProviderController(OAuthProviderConfigService configService) { this.configService = configService; }
    @GetMapping public ApiResponse<List<OAuthProviderView>> list() { return ApiResponse.ok(configService.views()); }
    @PutMapping("/{provider}")
    public ApiResponse<OAuthProviderView> update(@PathVariable String provider, @RequestBody UpdateOAuthProviderRequest request) {
        return ApiResponse.ok(configService.update(OAuthProvider.parse(provider), request));
    }
}
