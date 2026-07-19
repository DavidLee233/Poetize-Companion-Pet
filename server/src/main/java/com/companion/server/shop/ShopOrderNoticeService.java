package com.companion.server.shop;

import com.companion.server.notification.NotificationRepository;
import com.companion.server.user.VerificationCodeDeliveryService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ShopOrderNoticeService {
    private static final Logger log = LoggerFactory.getLogger(ShopOrderNoticeService.class);
    private final NamedParameterJdbcTemplate jdbc;
    private final NotificationRepository notificationRepository;
    private final VerificationCodeDeliveryService emailDelivery;

    public ShopOrderNoticeService(NamedParameterJdbcTemplate jdbc, NotificationRepository notificationRepository,
            VerificationCodeDeliveryService emailDelivery) {
        this.jdbc = jdbc;
        this.notificationRepository = notificationRepository;
        this.emailDelivery = emailDelivery;
    }

    public void recordPaid(Map<String, Object> order) {
        long orderId = number(order.get("id"));
        Long buyerUserId = nullableLong(order.get("buyer_user_id"));
        String tradeNo = text(order.get("trade_no"));
        String productName = text(order.get("product_name"));
        String paymentName = text(order.get("payment_name"));
        String secret = text(order.get("delivered_secret"));
        String content = buildContent(tradeNo, productName, number(order.get("quantity")),
                decimal(order.get("total_amount")), paymentName, text(order.get("pay_time")), secret);
        notificationRepository.createSystem(buyerUserId, "SHOP_ORDER_PAID", "SHOP_ORDER", orderId,
                "订单 " + tradeNo + " · " + productName, content);

        String email = text(order.get("buyer_email"));
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) return;
        LocalDateTime now = LocalDateTime.now();
        jdbc.update("""
                insert into shop_order_notice_task(order_id,recipient,subject,content,status,attempts,next_attempt_at,create_time,update_time)
                values(:orderId,:recipient,:subject,:content,'PENDING',0,:now,:now,:now)
                on duplicate key update recipient=values(recipient),subject=values(subject),content=values(content),
                  status=case when status='SENT' then status else 'PENDING' end,next_attempt_at=values(next_attempt_at),update_time=values(update_time)
                """, new MapSqlParameterSource().addValue("orderId", orderId).addValue("recipient", email)
                .addValue("subject", "【小李 Pet】支付成功与卡密信息 - " + tradeNo)
                .addValue("content", content).addValue("now", now));
    }

    @Scheduled(fixedDelayString = "${app.shop.notice-queue-delay-ms:1000}")
    public void deliverPending() {
        List<Map<String, Object>> tasks = jdbc.queryForList("""
                select id,recipient,subject,content,attempts from shop_order_notice_task
                where status in ('PENDING','RETRY') and next_attempt_at<=:now order by id limit 10
                """, Map.of("now", LocalDateTime.now()));
        for (Map<String, Object> task : tasks) deliverOne(task);
    }

    private void deliverOne(Map<String, Object> task) {
        long id = number(task.get("id"));
        int attempts = (int) number(task.get("attempts"));
        int claimed = jdbc.update("update shop_order_notice_task set status='SENDING',attempts=attempts+1,update_time=:now where id=:id and status in ('PENDING','RETRY')",
                new MapSqlParameterSource().addValue("id", id).addValue("now", LocalDateTime.now()));
        if (claimed != 1) return;
        try {
            emailDelivery.deliverPlainEmail(text(task.get("recipient")), text(task.get("subject")), text(task.get("content")));
            jdbc.update("update shop_order_notice_task set status='SENT',last_error=null,update_time=:now where id=:id",
                    new MapSqlParameterSource().addValue("id", id).addValue("now", LocalDateTime.now()));
        } catch (RuntimeException exception) {
            boolean failed = attempts + 1 >= 5;
            jdbc.update("update shop_order_notice_task set status=:status,last_error=:error,next_attempt_at=:next,update_time=:now where id=:id",
                    new MapSqlParameterSource().addValue("id", id).addValue("status", failed ? "FAILED" : "RETRY")
                            .addValue("error", abbreviate(exception.getMessage(), 500))
                            .addValue("next", LocalDateTime.now().plusMinutes(Math.max(1, attempts + 1)))
                            .addValue("now", LocalDateTime.now()));
            log.warn("shop order email {}. taskId={}, attempt={}", failed ? "failed" : "will retry", id, attempts + 1);
        }
    }

    private static String buildContent(String tradeNo, String productName, long quantity, BigDecimal amount,
            String paymentName, String payTime, String secret) {
        StringBuilder content = new StringBuilder()
                .append("你的订单已经支付成功。\n\n")
                .append("订单号：").append(tradeNo).append('\n')
                .append("商品：").append(productName).append(" × ").append(quantity).append('\n')
                .append("支付方式：").append(paymentName).append('\n')
                .append("实付金额：¥").append(amount.setScale(2)).append('\n')
                .append("支付时间：").append(payTime).append('\n');
        if (StringUtils.hasText(secret)) content.append("\n卡密/发货信息：\n").append(secret).append('\n');
        else content.append("\n商品正在等待商家发货，发货后可在商城订单中查看。\n");
        return content.append("\n请妥善保存订单号与卡密信息。").toString();
    }

    private static String text(Object value) { return value == null ? "" : String.valueOf(value); }
    private static long number(Object value) { return value instanceof Number number ? number.longValue() : 0L; }
    private static Long nullableLong(Object value) { return value instanceof Number number ? number.longValue() : null; }
    private static BigDecimal decimal(Object value) { return value == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(value)); }
    private static String abbreviate(String value, int length) { return value == null || value.length() <= length ? value : value.substring(0, length); }
}
