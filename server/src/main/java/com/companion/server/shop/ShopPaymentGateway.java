package com.companion.server.shop;

import com.companion.server.api.ApiException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ShopPaymentGateway {
    private final ObjectMapper mapper;
    public ShopPaymentGateway(ObjectMapper mapper){this.mapper=mapper;}

    public String createPayUrl(Map<String,Object> payment,String tradeNo,String productName,BigDecimal amount,String baseUrl){
        if(!"EPAY".equalsIgnoreCase(String.valueOf(payment.get("handler"))))return null;
        Map<String,String> config=config(payment.get("plugin_config"));
        require(config,"gateway","pid","key");
        Map<String,String> values=new LinkedHashMap<>();
        values.put("pid",config.get("pid"));values.put("type",config.getOrDefault("type",String.valueOf(payment.get("code"))));
        values.put("out_trade_no",tradeNo);values.put("notify_url",baseUrl+"/api/app/shop/payments/epay/notify");
        values.put("return_url",baseUrl+"/shop?tradeNo="+encode(tradeNo));values.put("name",productName);
        values.put("money",amount.toPlainString());values.put("sign",sign(values,config.get("key")));values.put("sign_type","MD5");
        String query=values.entrySet().stream().map(e->encode(e.getKey())+"="+encode(e.getValue())).reduce((a,b)->a+"&"+b).orElse("");
        return trimSlash(config.get("gateway"))+"/submit.php?"+query;
    }

    public boolean verify(Map<String,String> request,Map<String,Object> payment){
        Map<String,String> config=config(payment.get("plugin_config")); require(config,"key","pid");
        if(!config.get("pid").equals(request.get("pid"))||!"TRADE_SUCCESS".equalsIgnoreCase(request.get("trade_status")))return false;
        String expectedType=config.getOrDefault("type",String.valueOf(payment.get("code")));
        if(request.containsKey("type")&&!expectedType.equalsIgnoreCase(request.get("type")))return false;
        String expected=sign(request,config.get("key"));String actual=request.getOrDefault("sign","");
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),actual.toLowerCase().getBytes(StandardCharsets.US_ASCII));
    }

    private Map<String,String> config(Object raw){
        if(raw==null)throw new ApiException("支付插件尚未配置");
        try{return mapper.readValue(String.valueOf(raw),new TypeReference<>(){});}catch(Exception e){throw new ApiException("支付插件配置不是有效 JSON");}
    }
    private static String sign(Map<String,String> values,String key){
        List<Map.Entry<String,String>> entries=new ArrayList<>(values.entrySet());entries.removeIf(e->e.getValue()==null||e.getValue().isBlank()||"sign".equals(e.getKey())||"sign_type".equals(e.getKey()));
        entries.sort(Comparator.comparing(Map.Entry::getKey));String source=entries.stream().map(e->e.getKey()+"="+e.getValue()).reduce((a,b)->a+"&"+b).orElse("")+key;
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(source.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}
    }
    private static void require(Map<String,String> config,String... keys){for(String key:keys)if(config.get(key)==null||config.get(key).isBlank())throw new ApiException("支付插件缺少配置："+key);}
    private static String encode(String value){return URLEncoder.encode(value,StandardCharsets.UTF_8);}
    private static String trimSlash(String value){return value.endsWith("/")?value.substring(0,value.length()-1):value;}
}
