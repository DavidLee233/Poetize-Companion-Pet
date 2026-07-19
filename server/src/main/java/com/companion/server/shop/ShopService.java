package com.companion.server.shop;

import com.companion.server.api.ApiException;
import com.companion.server.auth.AuthContext;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShopService {
    private final ShopRepository repository;
    private final ShopPaymentGateway paymentGateway;
    private final ShopOrderNoticeService noticeService;

    public ShopService(ShopRepository repository,ShopPaymentGateway paymentGateway,ShopOrderNoticeService noticeService) { this.repository = repository;this.paymentGateway=paymentGateway;this.noticeService=noticeService; }

    public Map<String, Object> storefront() { repository.releaseExpiredOrders();return repository.storefront(); }

    @Transactional
    public Map<String, Object> createOrder(ShopOrderRequest request, String ip, String device,String baseUrl) {
        repository.releaseExpiredOrders();
        Map<String, Object> product = repository.product(request.productId()).orElseThrow(() -> new ApiException("商品不存在"));
        if (!"ON_SALE".equals(text(product, "status")) || bool(product, "hidden")) throw new ApiException("商品已下架");
        Long buyerId = AuthContext.getCurrentUserId();
        if (buyerId == null) throw new ApiException("请先登录后购买，以便接收支付、卡密邮件和互动消息");
        if (bool(product, "login_required") && buyerId == null) throw new ApiException("该商品需要登录后购买");
        int minimum = number(product, "minimum").intValue();
        int maximum = number(product, "maximum").intValue();
        if (request.quantity() < minimum || (maximum > 0 && request.quantity() > maximum)) throw new ApiException("购买数量不在允许范围内");
        validateContact(text(product, "contact_type"), request.contact());
        if (bool(product, "query_password_required") && (request.queryPassword() == null || request.queryPassword().isBlank())) {
            throw new ApiException("该商品要求设置订单查询密码");
        }
        LocalDateTime now = LocalDateTime.now();
        if (bool(product, "seckill_enabled")) {
            LocalDateTime start = time(product.get("seckill_start"));
            LocalDateTime end = time(product.get("seckill_end"));
            if ((start != null && now.isBefore(start)) || (end != null && now.isAfter(end))) throw new ApiException("不在秒杀活动时间内");
        }
        Map<String, Object> payment = repository.payment(request.paymentMethodId()).orElseThrow(() -> new ApiException("支付方式不可用"));
        List<Map<String, Object>> cards = repository.lockCards(request.productId(), request.quantity(), request.preselectedCardId());
        if ("AUTO".equals(text(product, "delivery_way")) && cards.size() < request.quantity()) throw new ApiException("商品库存不足");

        BigDecimal unitPrice = buyerId != null && product.get("member_price") != null
                ? decimal(product, "member_price") : decimal(product, "price");
        BigDecimal productAmount = unitPrice.multiply(BigDecimal.valueOf(request.quantity())).setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = BigDecimal.ZERO;
        Long couponId = null;
        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            if (!bool(product, "coupon_enabled")) throw new ApiException("该商品不支持优惠券");
            Map<String, Object> coupon = repository.coupon(request.couponCode().trim()).orElseThrow(() -> new ApiException("优惠券不存在"));
            validateCoupon(coupon, product, now);
            couponId = number(coupon, "id").longValue();
            BigDecimal value = decimal(coupon, "money");
            discount = "PERCENT".equals(text(coupon, "mode"))
                    ? productAmount.multiply(value).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP) : value;
            if (discount.compareTo(productAmount) > 0) discount = productAmount;
        }
        BigDecimal subtotal = productAmount.subtract(discount);
        BigDecimal feeBase = decimal(payment, "cost");
        BigDecimal fee = "PERCENT".equals(text(payment, "cost_type"))
                ? subtotal.multiply(feeBase).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP) : feeBase.setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(fee).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        String tradeNo = tradeNo();
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("tradeNo", tradeNo).addValue("buyerId", buyerId).addValue("merchantId", product.get("owner_user_id"))
                .addValue("productId", request.productId()).addValue("productName", text(product, "name"))
                .addValue("quantity", request.quantity()).addValue("productAmount", productAmount).addValue("discount", discount)
                .addValue("fee", fee).addValue("premium", product.get("shared_premium")).addValue("total", total)
                .addValue("rent", decimal(product, "factory_price").multiply(BigDecimal.valueOf(request.quantity())))
                .addValue("paymentId", request.paymentMethodId()).addValue("couponId", couponId)
                .addValue("cardId", request.preselectedCardId()).addValue("password", blankToNull(request.queryPassword()))
                .addValue("contact", request.contact().trim()).addValue("widgets", repository.json(request.widgets()))
                .addValue("promoterId", request.promoterUserId()).addValue("ip", ip).addValue("device", device)
                .addValue("now", now).addValue("expireTime", now.plusMinutes(15));
        long orderId = repository.insertOrder(params);
        try {
            if ("AUTO".equals(text(product, "delivery_way"))) repository.reserveCards(orderId,cards);
            if (couponId != null) repository.reserveCoupon(couponId,tradeNo);
        } catch (IllegalStateException e) {
            throw new ApiException(e.getMessage());
        }

        String paymentCode = text(payment, "code");
        if ("balance".equals(paymentCode)) {
            if (buyerId == null) throw new ApiException("余额支付需要登录");
            repository.lockBalance(buyerId);
            try { repository.debit(buyerId, total, tradeNo); }
            catch (IllegalStateException e) { throw new ApiException(e.getMessage()); }
            if (couponId != null) repository.useCoupon(couponId,tradeNo);
            if ("AUTO".equals(text(product, "delivery_way"))) repository.deliver(orderId, tradeNo, cards);
            else repository.markPaid(orderId);
            settle(params.getValue("merchantId") instanceof Number n?n.longValue():null,buyerId,total,fee,tradeNo);
            notifyPaid(orderId);
        } else if ("EPAY".equalsIgnoreCase(text(payment,"handler"))) {
            String payUrl=paymentGateway.createPayUrl(payment,tradeNo,text(product,"name"),total,baseUrl);
            repository.updatePayUrl(orderId,payUrl);
        }
        return repository.order(tradeNo, request.contact().trim(), request.queryPassword(), buyerId).orElseThrow();
    }

    @Transactional
    public boolean completeEpay(Map<String,String> parameters){
        String tradeNo=parameters.get("out_trade_no");if(tradeNo==null||tradeNo.isBlank())return false;
        Map<String,Object> order=repository.paymentOrder(tradeNo).orElse(null);if(order==null)return false;
        if("PAID".equals(text(order,"status")))return true;
        Map<String,Object> payment=new HashMap<>();payment.put("handler",order.get("payment_handler"));payment.put("plugin_config",order.get("plugin_config"));payment.put("code",order.get("payment_code"));
        if(!paymentGateway.verify(parameters,payment))return false;
        BigDecimal notified;
        try{notified=new BigDecimal(parameters.getOrDefault("money","-1"));}catch(NumberFormatException e){return false;}
        if(notified.compareTo(decimal(order,"total_amount"))!=0)return false;
        long orderId=number(order,"id").longValue();Long couponId=nullableLong(order.get("coupon_id"));
        if(couponId!=null)repository.useCoupon(couponId,tradeNo);
        if("AUTO".equals(text(order,"delivery_way")))repository.deliver(orderId,tradeNo,repository.reservedCards(orderId));else repository.markPaid(orderId);
        settle(nullableLong(order.get("merchant_user_id")),nullableLong(order.get("buyer_user_id")),decimal(order,"total_amount"),decimal(order,"fee"),tradeNo);
        notifyPaid(orderId);
        return true;
    }

    private void notifyPaid(long orderId){repository.notificationOrder(orderId).ifPresent(noticeService::recordPaid);}

    public Map<String,Object> accountCenter(){Long id=AuthContext.getCurrentUserId();if(id==null)throw new ApiException("请先登录");return repository.accountCenter(id);}

    @Transactional
    public Map<String,Object> requestCash(BigDecimal amount,String channel,String account){
        Long id=AuthContext.getCurrentUserId();if(id==null)throw new ApiException("请先登录");
        if(amount==null||amount.compareTo(new BigDecimal("1.00"))<0)throw new ApiException("提现金额不能少于 1 元");
        if(!List.of("ALIPAY","WECHAT").contains(channel)||account==null||account.isBlank())throw new ApiException("请填写正确的提现方式和收款账户");
        try{repository.requestCash(id,amount.setScale(2,RoundingMode.DOWN),channel,account.trim());}catch(IllegalStateException e){throw new ApiException(e.getMessage());}
        return repository.accountCenter(id);
    }

    private void settle(Long merchantId,Long buyerId,BigDecimal total,BigDecimal fee,String tradeNo){
        if(merchantId!=null)repository.credit(merchantId,total.subtract(fee).max(BigDecimal.ZERO),"SALE",tradeNo,"商品销售收入");
        Long child=buyerId;
        for(int level=1;level<=3&&child!=null;level++){
            Long parent=repository.parentUserId(child);if(parent==null)break;
            BigDecimal rate=repository.settingDecimal("rebate_level_"+level);
            BigDecimal rebate=total.multiply(rate).divide(BigDecimal.valueOf(100),2,RoundingMode.DOWN);
            repository.credit(parent,rebate,"REBATE",tradeNo,level+"级推广返利");child=parent;
        }
    }

    public Map<String, Object> queryOrder(String tradeNo, String contact, String password) {
        return repository.order(tradeNo, contact, password, AuthContext.getCurrentUserId())
                .orElseThrow(() -> new ApiException("未找到订单，或查询凭据不正确"));
    }

    public List<Map<String, Object>> myOrders() {
        Long userId = AuthContext.getCurrentUserId();
        if (userId == null) throw new ApiException("请先登录");
        return repository.myOrders(userId);
    }

    private void validateCoupon(Map<String, Object> coupon, Map<String, Object> product, LocalDateTime now) {
        if (!"AVAILABLE".equals(text(coupon, "status"))) throw new ApiException("优惠券不可用");
        LocalDateTime expire = time(coupon.get("expire_time"));
        if (expire != null && now.isAfter(expire)) throw new ApiException("优惠券已过期");
        if (number(coupon, "use_life").intValue() >= number(coupon, "life").intValue()) throw new ApiException("优惠券使用次数已耗尽");
        Long productScope = nullableLong(coupon.get("product_id"));
        Long categoryScope = nullableLong(coupon.get("category_id"));
        if (productScope != null && productScope > 0 && productScope.longValue() != number(product, "id").longValue()) throw new ApiException("优惠券不适用于该商品");
        if (categoryScope != null && categoryScope > 0 && categoryScope.longValue() != number(product, "category_id").longValue()) throw new ApiException("优惠券不适用于该分类");
    }

    private static void validateContact(String type, String contact) {
        if (contact == null || contact.isBlank()) throw new ApiException("请填写接收订单和卡密的邮箱");
        String value = contact.trim();
        if (!value.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new ApiException("请填写正确的接收邮箱，支付和卡密信息将发送到该邮箱");
    }

    private static String tradeNo() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + ThreadLocalRandom.current().nextInt(100000, 999999);
    }
    private static String text(Map<String,Object> row,String key){ Object v=row.get(key); return v==null?"":String.valueOf(v); }
    private static Number number(Map<String,Object> row,String key){ Object v=row.get(key); return v instanceof Number n?n:0; }
    private static BigDecimal decimal(Map<String,Object> row,String key){ Object v=row.get(key); return v==null?BigDecimal.ZERO:new BigDecimal(String.valueOf(v)); }
    private static boolean bool(Map<String,Object> row,String key){ Object v=row.get(key); return Boolean.TRUE.equals(v)||(v instanceof Number n&&n.intValue()!=0); }
    private static LocalDateTime time(Object value){ return value instanceof LocalDateTime t?t:null; }
    private static Long nullableLong(Object value){ return value instanceof Number n?n.longValue():null; }
    private static String blankToNull(String value){ return value==null||value.isBlank()?null:value.trim(); }
}
