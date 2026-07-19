package com.companion.server.config;

import com.companion.server.api.ApiException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SecretValueService {
    private static final SecureRandom RANDOM=new SecureRandom();
    private final SecretKey key;
    public SecretValueService(@Value("${app.log-dir:./logs}") String logDir){this.key=loadOrCreate(Path.of(logDir).toAbsolutePath().normalize().resolve("verification-config.key"));}
    public String encrypt(String value){
        if(value==null||value.isBlank())return null;
        try{byte[] iv=new byte[12];RANDOM.nextBytes(iv);Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key,new GCMParameterSpec(128,iv));byte[] encrypted=cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));byte[] all=new byte[iv.length+encrypted.length];System.arraycopy(iv,0,all,0,iv.length);System.arraycopy(encrypted,0,all,iv.length,encrypted.length);return "v1:"+Base64.getEncoder().encodeToString(all);}catch(Exception e){throw new ApiException("敏感配置加密失败");}
    }
    public String decrypt(String value){
        if(value==null||value.isBlank())return "";
        try{byte[] all=Base64.getDecoder().decode(value.startsWith("v1:")?value.substring(3):value);byte[] iv=java.util.Arrays.copyOfRange(all,0,12);byte[] encrypted=java.util.Arrays.copyOfRange(all,12,all.length);Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,iv));return new String(cipher.doFinal(encrypted),StandardCharsets.UTF_8);}catch(Exception e){throw new ApiException("敏感配置无法解密，请检查配置密钥文件是否完整");}
    }
    private static SecretKey loadOrCreate(Path file){
        try{Files.createDirectories(file.getParent());byte[] bytes;if(Files.exists(file)){bytes=Base64.getDecoder().decode(Files.readString(file,StandardCharsets.US_ASCII).trim());}else{bytes=new byte[32];RANDOM.nextBytes(bytes);Files.writeString(file,Base64.getEncoder().encodeToString(bytes),StandardCharsets.US_ASCII,StandardOpenOption.CREATE_NEW);}if(bytes.length!=32)throw new IllegalStateException("invalid key");return new SecretKeySpec(bytes,"AES");}catch(Exception e){throw new IllegalStateException("无法初始化验证码配置加密密钥："+file,e);}
    }
}
