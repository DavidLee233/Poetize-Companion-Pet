package com.companion.server.category;

import com.companion.server.api.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app/categories")
public class PublicCategoryController {

    private final CategoryService categoryService;

    public PublicCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping("/sort-info")
    public ApiResponse<List<SortItem>> getSortInfo() {
        return ApiResponse.ok(categoryService.getSortInfo());
    }

    @GetMapping("/sorts")
    public ApiResponse<List<SortItem>> listSort() {
        return ApiResponse.ok(categoryService.listSort());
    }

    @GetMapping("/labels")
    public ApiResponse<List<LabelItem>> listLabel() {
        return ApiResponse.ok(categoryService.listLabel());
    }

    @GetMapping("/bundle")
    public ApiResponse<SortLabelBundle> listSortAndLabel() {
        return ApiResponse.ok(categoryService.listSortAndLabel());
    }
}
