package com.companion.server.category;

import com.companion.server.api.ApiException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<SortItem> getSortInfo() {
        List<SortItem> sorts = categoryRepository.listSorts();
        List<LabelItem> labels = categoryRepository.listLabels();
        List<SortItem> result = new ArrayList<>();
        for (SortItem sort : sorts) {
            List<LabelItem> sortLabels = labels.stream()
                    .filter(label -> label.sortId().equals(sort.id()))
                    .sorted(Comparator.comparing(LabelItem::id))
                    .toList();
            result.add(new SortItem(
                    sort.id(), sort.sortName(), sort.sortDescription(), sort.sortType(),
                    sort.priority(), sort.countOfSort(), sortLabels));
        }
        return result;
    }

    public List<SortItem> listSort() {
        return categoryRepository.listSorts();
    }

    public List<LabelItem> listLabel() {
        return categoryRepository.listLabels();
    }

    public SortLabelBundle listSortAndLabel() {
        return new SortLabelBundle(listSort(), listLabel());
    }

    @Transactional
    public SortItem saveSort(SaveSortRequest request) {
        Long id = categoryRepository.insertSort(request);
        return categoryRepository.findSortById(id).orElseThrow(() -> new ApiException("分类创建失败"));
    }

    @Transactional
    public SortItem updateSort(Long id, SaveSortRequest request) {
        ensureSortExists(id);
        categoryRepository.updateSort(id, request);
        return categoryRepository.findSortById(id).orElseThrow(() -> new ApiException("分类不存在"));
    }

    @Transactional
    public void deleteSort(Long id) {
        SortItem sort = categoryRepository.findSortById(id)
                .orElseThrow(() -> new ApiException("分类不存在"));
        if (sort.countOfSort() > 0) {
            throw new ApiException("该分类仍有关联文章，暂时不能删除");
        }
        if (categoryRepository.listLabels().stream().anyMatch(label -> label.sortId().equals(id))) {
            throw new ApiException("请先删除该分类下的标签");
        }
        categoryRepository.deleteSort(id);
    }

    @Transactional
    public LabelItem saveLabel(SaveLabelRequest request) {
        ensureSortExists(request.sortId());
        Long id = categoryRepository.insertLabel(request);
        return categoryRepository.findLabelById(id).orElseThrow(() -> new ApiException("标签创建失败"));
    }

    @Transactional
    public LabelItem updateLabel(Long id, SaveLabelRequest request) {
        ensureSortExists(request.sortId());
        if (categoryRepository.findLabelById(id).isEmpty()) {
            throw new ApiException("标签不存在");
        }
        categoryRepository.updateLabel(id, request);
        return categoryRepository.findLabelById(id).orElseThrow(() -> new ApiException("标签不存在"));
    }

    @Transactional
    public void deleteLabel(Long id) {
        LabelItem label = categoryRepository.findLabelById(id)
                .orElseThrow(() -> new ApiException("标签不存在"));
        if (label.countOfLabel() > 0) {
            throw new ApiException("该标签仍有关联文章，暂时不能删除");
        }
        categoryRepository.deleteLabel(id);
    }

    private void ensureSortExists(Long id) {
        if (categoryRepository.findSortById(id).isEmpty()) {
            throw new ApiException("分类不存在");
        }
    }
}
