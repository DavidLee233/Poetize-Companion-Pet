package com.companion.server.admin;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.RequireAdmin;
import com.companion.server.user.TestVerificationDeliveryRequest;
import com.companion.server.user.UpdateVerificationDeliveryConfigRequest;
import com.companion.server.user.VerificationDeliveryQueueService;
import com.companion.server.user.VerificationDeliveryConfigService;
import com.companion.server.user.VerificationDeliveryConfigView;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequireAdmin
@RestController
@RequestMapping("/api/admin/verification-delivery")
public class AdminVerificationDeliveryController {
    private final VerificationDeliveryConfigService configService;
    private final VerificationDeliveryQueueService deliveryQueueService;
    public AdminVerificationDeliveryController(VerificationDeliveryConfigService configService,VerificationDeliveryQueueService deliveryQueueService){this.configService=configService;this.deliveryQueueService=deliveryQueueService;}
    @GetMapping public ApiResponse<VerificationDeliveryConfigView> get(){return ApiResponse.ok(configService.view());}
    @PutMapping public ApiResponse<VerificationDeliveryConfigView> update(@Valid @RequestBody UpdateVerificationDeliveryConfigRequest request){return ApiResponse.ok(configService.update(request));}
    @PostMapping("/test") public ApiResponse<Void> test(@RequestBody TestVerificationDeliveryRequest request){deliveryQueueService.enqueueTest(request.type(),request.target());return ApiResponse.ok();}
}
