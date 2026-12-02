package com.expense.tracker.repository;

import com.expense.tracker.model.ExpenseEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExpenseRepository extends JpaRepository<ExpenseEntry, Long> {

    List<ExpenseEntry> findAllByOrderByEntryDateDescIdDesc();
}
