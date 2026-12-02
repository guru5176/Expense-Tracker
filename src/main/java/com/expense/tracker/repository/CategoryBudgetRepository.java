package com.expense.tracker.repository;

import com.expense.tracker.model.CategoryBudget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryBudgetRepository extends JpaRepository<CategoryBudget, Long> {

    Optional<CategoryBudget> findByNameIgnoreCase(String name);

    List<CategoryBudget> findAllByOrderByNameAsc();
}
