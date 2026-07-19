package com.companion.server.shop;

import com.companion.server.api.ApiException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ShopAssetService {
    private static final Set<String> EXTENSIONS=Set.of("jpg","jpeg","png","gif","webp");
    private final Path uploadDir;
    public ShopAssetService(@Value("${app.upload-dir:./uploads}") String uploadDir){this.uploadDir=Path.of(uploadDir).toAbsolutePath().normalize();}
    public String saveImage(MultipartFile file){
        if(file==null||file.isEmpty())throw new ApiException("请选择商品图片");
        if(file.getSize()>10*1024*1024)throw new ApiException("商品图片不能超过 10MB");
        String original=file.getOriginalFilename()==null?"":file.getOriginalFilename();int dot=original.lastIndexOf('.');
        String extension=dot<0?"":original.substring(dot+1).toLowerCase(Locale.ROOT);
        if(!EXTENSIONS.contains(extension))throw new ApiException("仅支持 JPG、PNG、GIF 或 WebP 图片");
        Path directory=uploadDir.resolve("shop").resolve(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMM"))).normalize();
        Path target=directory.resolve(UUID.randomUUID()+"."+extension).normalize();
        if(!target.startsWith(uploadDir))throw new ApiException("非法上传路径");
        try{Files.createDirectories(directory);Files.copy(file.getInputStream(),target,StandardCopyOption.REPLACE_EXISTING);}
        catch(IOException e){throw new ApiException("商品图片保存失败");}
        return "/uploads/"+uploadDir.relativize(target).toString().replace('\\','/');
    }
}
