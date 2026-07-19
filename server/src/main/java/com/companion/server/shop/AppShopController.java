package com.companion.server.shop;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.RequireLogin;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.beans.factory.annotation.Value;

@RestController
@RequestMapping("/api/app/shop")
public class AppShopController {
    public record CashRequest(BigDecimal amount,String channel,String account){}
    private final ShopService service;
    private final String publicBaseUrl;
    public AppShopController(ShopService service,@Value("${app.public-base-url:http://localhost:8080}") String publicBaseUrl) { this.service = service;this.publicBaseUrl=publicBaseUrl.endsWith("/")?publicBaseUrl.substring(0,publicBaseUrl.length()-1):publicBaseUrl; }

    @GetMapping("/storefront")
    public ApiResponse<Map<String,Object>> storefront(){ return ApiResponse.ok(service.storefront()); }

    @PostMapping("/orders")
    public ApiResponse<Map<String,Object>> create(@Valid @RequestBody ShopOrderRequest body, HttpServletRequest request){
        String agent = request.getHeader("User-Agent");
        String device = agent != null && agent.matches("(?i).*(android|iphone|mobile).*") ? "MOBILE" : "DESKTOP";
        return ApiResponse.ok(service.createOrder(body, request.getRemoteAddr(), device,publicBaseUrl));
    }

    @GetMapping("/orders/query")
    public ApiResponse<Map<String,Object>> query(@RequestParam String tradeNo,@RequestParam String contact,
                                                  @RequestParam(required=false) String password){
        return ApiResponse.ok(service.queryOrder(tradeNo,contact,password));
    }

    @RequireLogin
    @GetMapping("/orders/mine")
    public ApiResponse<List<Map<String,Object>>> mine(){ return ApiResponse.ok(service.myOrders()); }

    @RequireLogin
    @GetMapping("/account") public ApiResponse<Map<String,Object>> account(){return ApiResponse.ok(service.accountCenter());}
    @RequireLogin
    @PostMapping("/account/cash") public ApiResponse<Map<String,Object>> cash(@RequestBody CashRequest body){return ApiResponse.ok(service.requestCash(body.amount(),body.channel(),body.account()));}

    @RequestMapping(value="/payments/epay/notify",method={RequestMethod.GET,RequestMethod.POST},produces="text/plain;charset=UTF-8")
    @ResponseBody
    public String epayNotify(@RequestParam Map<String,String> parameters){return service.completeEpay(parameters)?"success":"fail";}
}
