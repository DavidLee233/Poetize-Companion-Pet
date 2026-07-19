package com.companion.server.shop;

import com.companion.server.api.ApiException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class AdminShopRepository {
    private record Spec(String table,String key,Set<String> fields,List<String> search,String order){}
    private static final Map<String,Spec> SPECS = specs();
    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper mapper;
    public AdminShopRepository(NamedParameterJdbcTemplate jdbc,ObjectMapper mapper){this.jdbc=jdbc;this.mapper=mapper;}

    public Map<String,Object> dashboard(){
        Map<String,Object> data=new LinkedHashMap<>();
        data.put("productCount",scalar("select count(*) from shop_product"));
        data.put("availableCards",scalar("select count(*) from shop_card where status='AVAILABLE'"));
        data.put("todayOrders",scalar("select count(*) from shop_order where create_time>=current_date"));
        data.put("todayRevenue",scalar("select coalesce(sum(total_amount),0) from shop_order where status='PAID' and pay_time>=current_date"));
        data.put("pendingDelivery",scalar("select count(*) from shop_order where status='PAID' and delivery_status='PENDING'"));
        data.put("processingCash",scalar("select count(*) from shop_cash where status='PROCESSING'"));
        data.put("week",jdbc.queryForList("select date(create_time) day,count(*) orders,coalesce(sum(case when status='PAID' then total_amount else 0 end),0) revenue from shop_order where create_time>=current_date-interval 6 day group by date(create_time) order by day",Map.of()));
        return data;
    }

    public Map<String,Object> list(String resource,int page,int size,String search){
        Spec spec=spec(resource); int safeSize=Math.min(Math.max(size,1),100),safePage=Math.max(page,1);
        MapSqlParameterSource p=new MapSqlParameterSource().addValue("limit",safeSize).addValue("offset",(safePage-1)*safeSize);
        String where="";
        if(search!=null&&!search.isBlank()&&!spec.search.isEmpty()){
            p.addValue("search","%"+search.trim()+"%");
            where=" where "+spec.search.stream().map(c->"cast("+c+" as char) like :search").collect(Collectors.joining(" or "));
        }
        long total=((Number)jdbc.queryForObject("select count(*) from "+spec.table+where,p,Object.class)).longValue();
        List<Map<String,Object>> records=jdbc.queryForList("select * from "+spec.table+where+" order by "+spec.order+" limit :limit offset :offset",p);
        return Map.of("page",safePage,"size",safeSize,"total",total,"records",records);
    }

    public Object save(String resource,Object id,Map<String,Object> payload){
        Spec spec=spec(resource); validateReferences(resource,payload); Map<String,Object> values=clean(spec,payload);
        if(values.isEmpty()) throw new ApiException("没有可保存的字段");
        if(id==null){
            String cols=String.join(",",values.keySet()); String binds=values.keySet().stream().map(k->":"+k).collect(Collectors.joining(","));
            GeneratedKeyHolder holder=new GeneratedKeyHolder();
            jdbc.update("insert into "+spec.table+" ("+cols+") values ("+binds+")",new MapSqlParameterSource(values),holder,new String[]{spec.key});
            return holder.getKey()!=null?holder.getKey():payload.get(spec.key);
        }
        MapSqlParameterSource p=new MapSqlParameterSource(values).addValue("_id",id);
        String assignments=values.keySet().stream().map(k->k+"=:"+k).collect(Collectors.joining(","));
        if(jdbc.update("update "+spec.table+" set "+assignments+" where "+spec.key+"=:_id",p)!=1) throw new ApiException("数据不存在");
        return id;
    }

    public void delete(String resource,Object id){
        Spec spec=spec(resource);
        if("orders".equals(resource)) jdbc.update("update shop_card set order_id=null where order_id=:id",Map.of("id",id));
        if(jdbc.update("delete from "+spec.table+" where "+spec.key+"=:id",Map.of("id",id))!=1) throw new ApiException("数据不存在或已删除");
    }

    public int importCards(long productId,List<String> lines,Long ownerUserId){
        List<MapSqlParameterSource> batch=new ArrayList<>();
        for(String raw:lines){
            if(raw==null||raw.isBlank())continue;
            String line=raw.trim(); int split=line.indexOf("----");
            String cardNo=split>=0?line.substring(0,split).trim():null; String secret=split>=0?line.substring(split+4).trim():line;
            batch.add(new MapSqlParameterSource().addValue("productId",productId).addValue("owner",ownerUserId).addValue("cardNo",cardNo).addValue("secret",secret));
        }
        if(batch.isEmpty())return 0;
        jdbc.batchUpdate("insert into shop_card(product_id,owner_user_id,card_no,secret) values(:productId,:owner,:cardNo,:secret)",batch.toArray(MapSqlParameterSource[]::new));
        return batch.size();
    }

    private Map<String,Object> clean(Spec spec,Map<String,Object> payload){
        Map<String,Object> values=new LinkedHashMap<>();
        payload.forEach((key,value)->{if(spec.fields.contains(key))values.put(key,jsonValue(value));}); return values;
    }
    private Object jsonValue(Object value){
        if(!(value instanceof Map<?,?>)&&!(value instanceof List<?>))return value;
        try{return mapper.writeValueAsString(value);}catch(JsonProcessingException e){throw new ApiException("JSON 配置格式错误");}
    }
    private Object scalar(String sql){return jdbc.queryForObject(sql,Map.of(),Object.class);}
    private void validateReferences(String resource,Map<String,Object> payload){
        if("products".equals(resource)){
            Long categoryId=positiveLong(payload.get("category_id"));
            if(categoryId==null)throw new ApiException("请选择商品分类；如尚无分类，请先在“分类”页新增分类");
            if(!exists("shop_category",categoryId))throw new ApiException("所选商品分类不存在或已删除，请刷新后重新选择");
            if(payload.get("name")==null||String.valueOf(payload.get("name")).isBlank())throw new ApiException("请填写商品名称");
            if(payload.get("price")==null)throw new ApiException("请填写商品售价");
        }
        if("cards".equals(resource)){
            Long productId=positiveLong(payload.get("product_id"));
            if(productId==null||!exists("shop_product",productId))throw new ApiException("请选择有效的商品后再保存卡密");
        }
        if("coupons".equals(resource)){
            Long productId=positiveLong(payload.get("product_id"));
            Long categoryId=positiveLong(payload.get("category_id"));
            if(productId!=null&&!exists("shop_product",productId))throw new ApiException("优惠券限定的商品不存在");
            if(categoryId!=null&&!exists("shop_category",categoryId))throw new ApiException("优惠券限定的分类不存在");
        }
    }
    private boolean exists(String table,long id){Long count=jdbc.queryForObject("select count(*) from "+table+" where id=:id",Map.of("id",id),Long.class);return count!=null&&count>0;}
    private static Long positiveLong(Object value){if(value==null||String.valueOf(value).isBlank())return null;try{long id=Long.parseLong(String.valueOf(value));return id>0?id:null;}catch(NumberFormatException e){return null;}}
    private static Spec spec(String resource){Spec spec=SPECS.get(resource);if(spec==null)throw new ApiException("不支持的商城资源");return spec;}
    private static Set<String> set(String value){return Set.of(value.split(","));}
    private static Map<String,Spec> specs(){
        Map<String,Spec> m=new LinkedHashMap<>();
        m.put("categories",new Spec("shop_category","id",set("owner_user_id,name,icon,sort_order,enabled,hidden,user_level_config"),List.of("name"),"sort_order,id desc"));
        m.put("products",new Spec("shop_product","id",set("category_id,owner_user_id,name,description,cover_url,factory_price,price,member_price,status,sort_order,api_enabled,api_code,delivery_way,delivery_mode,delivery_message,contact_type,query_password_required,coupon_enabled,seckill_enabled,seckill_start,seckill_end,wholesale_enabled,wholesale_rules,inventory_hidden,leave_message,recommended,send_email,login_required,widgets,level_prices,level_disabled,minimum,maximum,shared_store_id,shared_code,shared_premium,shared_premium_type,shared_sync,hidden,config"),List.of("name","description","api_code"),"sort_order,id desc"));
        m.put("cards",new Spec("shop_card","id",set("owner_user_id,product_id,card_no,secret,status,note,race"),List.of("card_no","secret","note"),"id desc"));
        m.put("coupons",new Spec("shop_coupon","id",set("code,product_id,category_id,owner_user_id,money,mode,status,expire_time,note,life,race"),List.of("code","note","trade_no"),"id desc"));
        m.put("orders",new Spec("shop_order","id",set("status,delivery_status,delivered_secret,pay_url"),List.of("trade_no","product_name","contact"),"id desc"));
        m.put("payments",new Spec("shop_payment_method","id",set("name,icon,code,product_enabled,recharge_enabled,handler,plugin_config,sort_order,equipment,cost,cost_type"),List.of("name","code","handler"),"sort_order,id"));
        m.put("groups",new Spec("shop_user_group","id",set("name,icon,discount,cost,recharge_threshold,enabled"),List.of("name"),"id"));
        m.put("business-levels",new Spec("shop_business_level","id",set("name,icon,cost,accrual,substation,top_domain,supplier,price,enabled"),List.of("name"),"id"));
        m.put("businesses",new Spec("shop_business","id",set("user_id,shop_name,title,notice,service_qq,service_url,subdomain,top_domain,master_display,status"),List.of("shop_name","subdomain","top_domain"),"id desc"));
        m.put("accounts",new Spec("shop_account","user_id",set("balance,coin,integral,parent_user_id,user_group_id,business_level_id,real_name,alipay,wechat_qr,settlement_type,status"),List.of("user_id","real_name","alipay"),"user_id desc"));
        m.put("bills",new Spec("shop_bill","id",Set.of(),List.of("user_id","trade_no","log"),"id desc"));
        m.put("recharges",new Spec("shop_recharge","id",set("status,pay_url,pay_time"),List.of("trade_no","user_id"),"id desc"));
        m.put("cash",new Spec("shop_cash","id",set("status,message,arrive_time"),List.of("user_id","account","message"),"id desc"));
        m.put("shared-stores",new Spec("shop_shared_store","id",set("type,name,domain,app_id,app_key,balance,enabled"),List.of("name","domain","app_id"),"id desc"));
        m.put("logs",new Spec("shop_admin_log","id",Set.of(),List.of("module","action","target_id","detail"),"id desc"));
        m.put("settings",new Spec("shop_setting","setting_key",set("setting_value,description"),List.of("setting_key","description"),"setting_key"));
        return Map.copyOf(m);
    }
}
