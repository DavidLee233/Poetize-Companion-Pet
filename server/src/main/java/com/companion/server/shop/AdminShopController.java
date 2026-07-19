package com.companion.server.shop;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.AuthContext;
import com.companion.server.auth.RequireAdmin;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RequireAdmin
@RestController
@RequestMapping("/api/admin/shop")
public class AdminShopController {
    public record CardImportRequest(Long productId,Long ownerUserId,@NotEmpty List<String> lines){}
    private final AdminShopRepository repository;
    private final ShopAssetService assetService;
    public AdminShopController(AdminShopRepository repository,ShopAssetService assetService){this.repository=repository;this.assetService=assetService;}
    @GetMapping("/dashboard") public ApiResponse<Map<String,Object>> dashboard(){return ApiResponse.ok(repository.dashboard());}
    @GetMapping("/{resource}") public ApiResponse<Map<String,Object>> list(@PathVariable String resource,
      @RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="20") int size,@RequestParam(required=false) String search){
        return ApiResponse.ok(repository.list(resource,page,size,search));
    }
    @PostMapping("/{resource}") public ApiResponse<Object> create(@PathVariable String resource,@RequestBody Map<String,Object> body){return ApiResponse.ok(repository.save(resource,null,body));}
    @PutMapping("/{resource}/{id}") public ApiResponse<Object> update(@PathVariable String resource,@PathVariable String id,@RequestBody Map<String,Object> body){return ApiResponse.ok(repository.save(resource,id,body));}
    @DeleteMapping("/{resource}/{id}") public ApiResponse<Void> delete(@PathVariable String resource,@PathVariable String id){repository.delete(resource,id);return ApiResponse.ok();}
    @PostMapping("/cards/import") public ApiResponse<Map<String,Integer>> importCards(@RequestBody CardImportRequest body){
        return ApiResponse.ok(Map.of("imported",repository.importCards(body.productId(),body.lines(),body.ownerUserId())));
    }
    @PostMapping("/assets/images") public ApiResponse<Map<String,String>> uploadImage(@RequestParam("file") MultipartFile file){
        return ApiResponse.ok(Map.of("url",assetService.saveImage(file)));
    }
}
