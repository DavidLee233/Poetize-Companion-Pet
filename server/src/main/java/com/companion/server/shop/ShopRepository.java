package com.companion.server.shop;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class ShopRepository {
    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public ShopRepository(NamedParameterJdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> storefront() {
        Map<String, Object> result = new HashMap<>();
        Map<String, String> settings = new HashMap<>();
        jdbc.queryForList("select setting_key, setting_value from shop_setting", Map.of())
                .forEach(row -> settings.put(String.valueOf(row.get("setting_key")), String.valueOf(row.get("setting_value"))));
        result.put("settings", settings);
        result.put("categories", rows("select * from shop_category where enabled=true and hidden=false order by sort_order,id", Map.of()));
        result.put("products", rows("""
                select p.*, c.name category_name,
                  (select count(*) from shop_card sc where sc.product_id=p.id and sc.status='AVAILABLE') inventory
                from shop_product p join shop_category c on c.id=p.category_id
                where p.status='ON_SALE' and p.hidden=false and c.enabled=true and c.hidden=false
                order by p.recommended desc,p.sort_order,p.id desc
                """, Map.of()));
        result.put("paymentMethods", rows("select id,name,icon,code,sort_order,equipment,cost,cost_type from shop_payment_method where product_enabled=true order by sort_order,id", Map.of()));
        return result;
    }

    public void releaseExpiredOrders(){
        jdbc.update("update shop_card c join shop_order o on o.id=c.order_id set c.status='AVAILABLE',c.order_id=null where o.status='UNPAID' and o.expire_time<current_timestamp and c.status='LOCKED'",Map.of());
        jdbc.update("update shop_coupon c join shop_order o on o.trade_no=c.trade_no set c.status='AVAILABLE',c.trade_no=null where o.status='UNPAID' and o.expire_time<current_timestamp and c.status='LOCKED'",Map.of());
        jdbc.update("update shop_order set status='CANCELLED' where status='UNPAID' and expire_time<current_timestamp",Map.of());
    }

    public Optional<Map<String, Object>> product(long id) {
        List<Map<String, Object>> rows = rows("""
                select p.*,c.name category_name,
                  (select count(*) from shop_card sc where sc.product_id=p.id and sc.status='AVAILABLE') inventory
                from shop_product p join shop_category c on c.id=p.category_id where p.id=:id
                """, Map.of("id", id));
        return rows.stream().findFirst();
    }

    public Optional<Map<String, Object>> payment(long id) {
        return rows("select * from shop_payment_method where id=:id and product_enabled=true", Map.of("id", id)).stream().findFirst();
    }

    public Optional<Map<String, Object>> coupon(String code) {
        return rows("select * from shop_coupon where code=:code for update", Map.of("code", code)).stream().findFirst();
    }

    public List<Map<String, Object>> lockCards(long productId, int quantity, Long preselectedCardId) {
        MapSqlParameterSource params = new MapSqlParameterSource().addValue("productId", productId).addValue("quantity", quantity);
        String priority = "";
        if (preselectedCardId != null) {
            params.addValue("cardId", preselectedCardId);
            priority = "case when id=:cardId then 0 else 1 end,";
        }
        return jdbc.queryForList("select * from shop_card where product_id=:productId and status='AVAILABLE' order by " + priority
                + " id limit :quantity for update", params);
    }

    public long insertOrder(MapSqlParameterSource p) {
        GeneratedKeyHolder holder = new GeneratedKeyHolder();
        jdbc.update("""
                insert into shop_order(trade_no,buyer_user_id,merchant_user_id,product_id,product_name,quantity,
                  product_amount,discount_amount,fee,premium,total_amount,rent,payment_method_id,coupon_id,
                  preselected_card_id,status,delivery_status,query_password,contact,widgets,promoter_user_id,
                  create_ip,create_device,create_time,expire_time)
                values(:tradeNo,:buyerId,:merchantId,:productId,:productName,:quantity,:productAmount,:discount,
                  :fee,:premium,:total,:rent,:paymentId,:couponId,:cardId,'UNPAID','PENDING',:password,:contact,
                  :widgets,:promoterId,:ip,:device,:now,:expireTime)
                """, p, holder, new String[]{"id"});
        return holder.getKey().longValue();
    }

    public void deliver(long orderId, String tradeNo, List<Map<String, Object>> cards) {
        List<Long> ids = cards.stream().map(row -> ((Number) row.get("id")).longValue()).toList();
        if (!ids.isEmpty()) {
            jdbc.update("update shop_card set status='SOLD',order_id=:orderId,purchase_time=:now where id in (:ids)",
                    new MapSqlParameterSource().addValue("orderId", orderId).addValue("now", LocalDateTime.now()).addValue("ids", ids));
        }
        List<String> secrets = new ArrayList<>();
        for (Map<String, Object> card : cards) {
            String number = String.valueOf(card.getOrDefault("card_no", ""));
            String secret = String.valueOf(card.getOrDefault("secret", ""));
            secrets.add(number.isBlank() || "null".equals(number) ? secret : number + " " + secret);
        }
        jdbc.update("update shop_order set status='PAID',delivery_status='DELIVERED',delivered_secret=:secret,pay_time=:now where id=:id",
                new MapSqlParameterSource().addValue("secret", String.join("\n", secrets)).addValue("now", LocalDateTime.now()).addValue("id", orderId));
        jdbc.update("update shop_product set purchase_count=purchase_count+:count where id=(select product_id from shop_order where id=:id)",
                new MapSqlParameterSource().addValue("count", cards.size()).addValue("id", orderId));
    }

    public void reserveCards(long orderId,List<Map<String,Object>> cards){
        List<Long> ids=cards.stream().map(row->((Number)row.get("id")).longValue()).toList();
        if(ids.isEmpty())return;
        int changed=jdbc.update("update shop_card set status='LOCKED',order_id=:orderId where status='AVAILABLE' and id in (:ids)",
                new MapSqlParameterSource().addValue("orderId",orderId).addValue("ids",ids));
        if(changed!=ids.size())throw new IllegalStateException("卡密库存已发生变化，请重新下单");
    }

    public void markPaid(long orderId) {
        jdbc.update("update shop_order set status='PAID',pay_time=:now where id=:id",
                new MapSqlParameterSource().addValue("now", LocalDateTime.now()).addValue("id", orderId));
    }

    public void updatePayUrl(long orderId,String payUrl){jdbc.update("update shop_order set pay_url=:url where id=:id",new MapSqlParameterSource().addValue("url",payUrl).addValue("id",orderId));}

    public Optional<Map<String,Object>> paymentOrder(String tradeNo){
        return rows("""
          select o.*,p.delivery_way,pm.name payment_name,pm.code payment_code,pm.handler payment_handler,pm.plugin_config,
            coalesce(u.email,case when o.contact like '%@%' then o.contact else null end) buyer_email
          from shop_order o join shop_product p on p.id=o.product_id join shop_payment_method pm on pm.id=o.payment_method_id
          left join app_user u on u.id=o.buyer_user_id
          where o.trade_no=:tradeNo for update
          """,Map.of("tradeNo",tradeNo)).stream().findFirst();
    }

    public Optional<Map<String,Object>> notificationOrder(long orderId){
        return rows("""
          select o.*,pm.name payment_name,
            coalesce(u.email,case when o.contact like '%@%' then o.contact else null end) buyer_email
          from shop_order o join shop_payment_method pm on pm.id=o.payment_method_id
          left join app_user u on u.id=o.buyer_user_id where o.id=:id
          """,Map.of("id",orderId)).stream().findFirst();
    }

    public List<Map<String,Object>> reservedCards(long orderId){return rows("select * from shop_card where order_id=:id and status='LOCKED' order by id",Map.of("id",orderId));}

    public void createAccountIfMissing(long userId) {
        jdbc.update("insert ignore into shop_account(user_id,api_key) values(:id,replace(uuid(),'-',''))", Map.of("id", userId));
    }

    public BigDecimal lockBalance(long userId) {
        createAccountIfMissing(userId);
        return jdbc.queryForObject("select balance from shop_account where user_id=:id for update", Map.of("id", userId), BigDecimal.class);
    }

    public void debit(long userId, BigDecimal amount, String tradeNo) {
        int changed = jdbc.update("update shop_account set balance=balance-:amount where user_id=:id and balance>=:amount",
                new MapSqlParameterSource().addValue("id", userId).addValue("amount", amount));
        if (changed != 1) throw new IllegalStateException("余额不足");
        BigDecimal after = jdbc.queryForObject("select balance from shop_account where user_id=:id", Map.of("id", userId), BigDecimal.class);
        jdbc.update("insert into shop_bill(user_id,amount,balance_after,direction,type,trade_no,log) values(:id,:amount,:after,'OUT','PURCHASE',:tradeNo,'购买商品')",
                new MapSqlParameterSource().addValue("id", userId).addValue("amount", amount).addValue("after", after).addValue("tradeNo", tradeNo));
    }

    public Map<String,Object> accountCenter(long userId){
        createAccountIfMissing(userId);
        Map<String,Object> data=new HashMap<>();
        data.put("account",rows("""
          select a.*,g.name group_name,g.discount,b.name business_level_name from shop_account a
          left join shop_user_group g on g.id=a.user_group_id left join shop_business_level b on b.id=a.business_level_id
          where a.user_id=:id
          """,Map.of("id",userId)).stream().findFirst().orElse(Map.of()));
        data.put("business",rows("select * from shop_business where user_id=:id",Map.of("id",userId)).stream().findFirst().orElse(null));
        data.put("bills",rows("select * from shop_bill where user_id=:id order by id desc limit 50",Map.of("id",userId)));
        data.put("cash",rows("select * from shop_cash where user_id=:id order by id desc limit 20",Map.of("id",userId)));
        return data;
    }

    public void requestCash(long userId,BigDecimal amount,String channel,String account){
        createAccountIfMissing(userId);
        int changed=jdbc.update("update shop_account set balance=balance-:amount where user_id=:id and status='ACTIVE' and balance>=:amount",
                new MapSqlParameterSource().addValue("id",userId).addValue("amount",amount));
        if(changed!=1)throw new IllegalStateException("可提现余额不足或账户已冻结");
        BigDecimal after=jdbc.queryForObject("select balance from shop_account where user_id=:id",Map.of("id",userId),BigDecimal.class);
        jdbc.update("insert into shop_cash(user_id,amount,channel,account) values(:id,:amount,:channel,:account)",new MapSqlParameterSource().addValue("id",userId).addValue("amount",amount).addValue("channel",channel).addValue("account",account));
        jdbc.update("insert into shop_bill(user_id,amount,balance_after,direction,type,log) values(:id,:amount,:after,'OUT','CASH','申请提现')",
                new MapSqlParameterSource().addValue("id",userId).addValue("amount",amount).addValue("after",after));
    }

    public void credit(long userId,BigDecimal amount,String type,String tradeNo,String log){
        if(amount.compareTo(BigDecimal.ZERO)<=0)return;createAccountIfMissing(userId);
        jdbc.update("update shop_account set balance=balance+:amount where user_id=:id",new MapSqlParameterSource().addValue("amount",amount).addValue("id",userId));
        BigDecimal after=jdbc.queryForObject("select balance from shop_account where user_id=:id",Map.of("id",userId),BigDecimal.class);
        jdbc.update("insert into shop_bill(user_id,amount,balance_after,direction,type,trade_no,log) values(:id,:amount,:after,'IN',:type,:tradeNo,:log)",
                new MapSqlParameterSource().addValue("id",userId).addValue("amount",amount).addValue("after",after).addValue("type",type).addValue("tradeNo",tradeNo).addValue("log",log));
    }

    public Long parentUserId(long userId){return rows("select parent_user_id from shop_account where user_id=:id",Map.of("id",userId)).stream().map(r->r.get("parent_user_id")).filter(Number.class::isInstance).map(Number.class::cast).map(Number::longValue).findFirst().orElse(null);}
    public BigDecimal settingDecimal(String key){String value=jdbc.queryForObject("select setting_value from shop_setting where setting_key=:key",Map.of("key",key),String.class);try{return new BigDecimal(value);}catch(Exception e){return BigDecimal.ZERO;}}

    public void useCoupon(long id, String tradeNo) {
        jdbc.update("update shop_coupon set use_life=use_life+1,status=case when use_life+1>=life then 'USED' else 'AVAILABLE' end,used_time=:now,trade_no=:tradeNo where id=:id",
                new MapSqlParameterSource().addValue("id", id).addValue("tradeNo", tradeNo).addValue("now", LocalDateTime.now()));
    }

    public void reserveCoupon(long id,String tradeNo){
        int changed=jdbc.update("update shop_coupon set status='LOCKED',trade_no=:tradeNo where id=:id and status='AVAILABLE'",
                new MapSqlParameterSource().addValue("id",id).addValue("tradeNo",tradeNo));
        if(changed!=1)throw new IllegalStateException("优惠券已被其他订单使用");
    }

    public Optional<Map<String, Object>> order(String tradeNo, String contact, String password, Long currentUserId) {
        MapSqlParameterSource p = new MapSqlParameterSource().addValue("tradeNo", tradeNo).addValue("contact", contact)
                .addValue("password", password).addValue("userId", currentUserId);
        return rows("""
                select o.*,pm.name payment_name from shop_order o join shop_payment_method pm on pm.id=o.payment_method_id
                where o.trade_no=:tradeNo and ((:userId is not null and o.buyer_user_id=:userId)
                  or (o.contact=:contact and (o.query_password is null or o.query_password='' or o.query_password=:password)))
                """, p).stream().findFirst();
    }

    public List<Map<String, Object>> myOrders(long userId) {
        return rows("select * from shop_order where buyer_user_id=:id order by create_time desc", Map.of("id", userId));
    }

    public List<Map<String, Object>> rows(String sql, Map<String, ?> params) {
        return rows(sql, new MapSqlParameterSource(params));
    }

    public List<Map<String, Object>> rows(String sql, MapSqlParameterSource params) {
        return jdbc.query(sql, params, (rs, rowNum) -> {
            Map<String, Object> row = new HashMap<>();
            int count = rs.getMetaData().getColumnCount();
            for (int i = 1; i <= count; i++) {
                Object value = rs.getObject(i);
                if (value instanceof Timestamp timestamp) value = timestamp.toLocalDateTime();
                row.put(rs.getMetaData().getColumnLabel(i), value);
            }
            return row;
        });
    }

    public String json(Object value) {
        try { return objectMapper.writeValueAsString(value == null ? Map.of() : value); }
        catch (JsonProcessingException e) { throw new IllegalArgumentException("订单配置格式错误", e); }
    }
}
