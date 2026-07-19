package com.companion.server.oauth;

import com.companion.server.api.ApiResponse;
import com.companion.server.user.UserAuthView;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app/auth/oauth")
public class OAuthController {
    private final OAuthLoginService loginService;
    private final OAuthProviderConfigService configService;

    public OAuthController(OAuthLoginService loginService, OAuthProviderConfigService configService) {
        this.loginService = loginService;
        this.configService = configService;
    }

    @GetMapping("/providers")
    public ApiResponse<List<OAuthProviderView>> providers() { return ApiResponse.ok(configService.enabledViews()); }

    @PostMapping("/{provider}/start")
    public ApiResponse<OAuthStartView> start(@PathVariable String provider) {
        return ApiResponse.ok(loginService.start(OAuthProvider.parse(provider)));
    }

    @GetMapping("/{provider}/callback")
    public ResponseEntity<String> callback(@PathVariable String provider,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String error) {
        OAuthProvider parsed = OAuthProvider.parse(provider);
        try { loginService.callback(parsed, code, state, error); } catch (RuntimeException ignored) { }
        String safeState = state != null && state.matches("[A-Za-z0-9_-]{32,128}") ? state : "";
        String html = """
                <!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
                <title>第三方登录</title><style>body{display:grid;place-items:center;min-height:100vh;margin:0;font-family:system-ui;color:#35534c;background:#fff8f1}.card{padding:32px;border-radius:24px;background:white;box-shadow:0 18px 50px #5b493322;text-align:center}</style></head>
                <body><div class="card"><h2>授权处理完成</h2><p>正在返回登录窗口…</p></div><script>
                if(window.opener){window.opener.postMessage({type:'companion-oauth-complete',state:'%s'},'*');setTimeout(()=>window.close(),250)}
                </script></body></html>
                """.formatted(safeState);
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentType(new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8)).body(html);
    }

    @GetMapping("/result")
    public ApiResponse<OAuthResultView> result(@RequestParam String state) { return ApiResponse.ok(loginService.result(state)); }

    @PostMapping("/register")
    public ApiResponse<UserAuthView> register(@Valid @RequestBody OAuthCompleteRegistrationRequest request) {
        return ApiResponse.ok(loginService.completeRegistration(request));
    }
}
