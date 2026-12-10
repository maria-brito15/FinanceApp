package com.financeapp.financeapp.controller;

import com.financeapp.financeapp.dto.CategoryResponse;
import com.financeapp.financeapp.repository.CategoryRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Read-only access to the shared category list. */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryRepository categoryRepository;

    public CategoryController(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    /** Lists all categories so clients never need to hard-code identifiers. */
    @GetMapping
    public List<CategoryResponse> list() {
        return categoryRepository.findAllByOrderByIdAsc().stream().map(CategoryResponse::from).toList();
    }
}
