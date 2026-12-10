package com.financeapp.financeapp.repository;

import com.financeapp.financeapp.models.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    /** @return every category in creation order, which keeps income and expense groups stable */
    List<Category> findAllByOrderByIdAsc();
}
