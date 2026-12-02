package com.expense.tracker.service;

import com.expense.tracker.model.CategoryBudget;
import com.expense.tracker.model.ExpenseEntry;
import com.expense.tracker.model.TransactionType;
import com.expense.tracker.repository.CategoryBudgetRepository;
import com.expense.tracker.repository.ExpenseRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CategoryBudgetRepository budgetRepository;

    public ExpenseService(ExpenseRepository expenseRepository, CategoryBudgetRepository budgetRepository) {
        this.expenseRepository = expenseRepository;
        this.budgetRepository = budgetRepository;
    }

    public record CategorySummary(
            Long budgetId,
            String name,
            BigDecimal monthlyLimit,
            BigDecimal spent,
            BigDecimal remaining,
            int percent,
            int barPercent,
            long entryCount,
            String accent,
            String description,
            boolean overBudget
    ) {
    }

    public List<ExpenseEntry> searchEntries(String query, String category, String type) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        String normalizedCategory = category == null ? "" : category.trim();
        String normalizedType = type == null ? "" : type.trim().toUpperCase(Locale.ROOT);

        return expenseRepository.findAllByOrderByEntryDateDescIdDesc().stream()
                .filter(entry -> normalizedQuery.isEmpty()
                        || containsIgnoreCase(entry.getTitle(), normalizedQuery)
                        || containsIgnoreCase(entry.getMerchant(), normalizedQuery)
                        || containsIgnoreCase(entry.getNotes(), normalizedQuery)
                        || containsIgnoreCase(entry.getCategory(), normalizedQuery))
                .filter(entry -> normalizedCategory.isEmpty()
                        || entry.getCategory().equalsIgnoreCase(normalizedCategory))
                .filter(entry -> normalizedType.isEmpty()
                        || entry.getType().name().equals(normalizedType))
                .toList();
    }

    public List<String> getCategories() {
        TreeSet<String> categories = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        budgetRepository.findAll().stream()
                .map(CategoryBudget::getName)
                .forEach(categories::add);
        expenseRepository.findAll().stream()
                .map(ExpenseEntry::getCategory)
                .forEach(categories::add);
        return categories.stream().toList();
    }

    public ExpenseEntry getEntry(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional
    public ExpenseEntry createEntry(String title, String category, TransactionType type, BigDecimal amount,
                                    LocalDate entryDate, String merchant, String paymentMethod, String notes) {
        validateAmount(amount);
        String cleanCategory = normalizeCategory(category, type);
        LocalDate effectiveDate = entryDate == null ? LocalDate.now() : entryDate;
        ExpenseEntry entry = new ExpenseEntry(
                title.trim(),
                cleanCategory,
                type,
                amount.setScale(2, RoundingMode.HALF_UP),
                effectiveDate,
                safeTrim(merchant, "Direct"),
                safeTrim(paymentMethod, "Card"),
                safeTrim(notes, ""),
                accentFor(cleanCategory, type)
        );
        return expenseRepository.save(entry);
    }

    @Transactional
    public ExpenseEntry updateEntry(Long id, String title, String category, TransactionType type, BigDecimal amount,
                                    LocalDate entryDate, String merchant, String paymentMethod, String notes) {
        validateAmount(amount);
        ExpenseEntry entry = getEntry(id);
        String cleanCategory = normalizeCategory(category, type);
        entry.setTitle(title.trim());
        entry.setCategory(cleanCategory);
        entry.setType(type);
        entry.setAmount(amount.setScale(2, RoundingMode.HALF_UP));
        entry.setEntryDate(entryDate == null ? LocalDate.now() : entryDate);
        entry.setMerchant(safeTrim(merchant, "Direct"));
        entry.setPaymentMethod(safeTrim(paymentMethod, "Card"));
        entry.setNotes(safeTrim(notes, ""));
        entry.setAccent(accentFor(cleanCategory, type));
        return expenseRepository.save(entry);
    }

    @Transactional
    public void deleteEntry(Long id) {
        ExpenseEntry entry = getEntry(id);
        expenseRepository.delete(entry);
    }

    public BigDecimal getTotalSpent() {
        return expenseRepository.findAll().stream()
                .filter(entry -> entry.getType() == TransactionType.EXPENSE)
                .map(ExpenseEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTotalIncome() {
        return expenseRepository.findAll().stream()
                .filter(entry -> entry.getType() == TransactionType.INCOME)
                .map(ExpenseEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getNetBalance() {
        return getTotalIncome().subtract(getTotalSpent());
    }

    public BigDecimal getTotalBudget() {
        return budgetRepository.findAll().stream()
                .map(CategoryBudget::getMonthlyLimit)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getRemainingBudget() {
        return getTotalBudget().subtract(getTotalSpent());
    }

    public int getBudgetUtilizationPercent() {
        return computePercent(getTotalSpent(), getTotalBudget());
    }

    public int getBudgetBarPercent() {
        return Math.min(100, getBudgetUtilizationPercent());
    }

    public long getExpenseCount() {
        return expenseRepository.findAll().stream()
                .filter(entry -> entry.getType() == TransactionType.EXPENSE)
                .count();
    }

    public List<CategorySummary> getCategorySummaries() {
        List<ExpenseEntry> allEntries = expenseRepository.findAll();
        Map<String, List<ExpenseEntry>> expensesByCategory = allEntries.stream()
                .filter(entry -> entry.getType() == TransactionType.EXPENSE)
                .collect(Collectors.groupingBy(entry -> entry.getCategory().toLowerCase(Locale.ROOT)));

        return budgetRepository.findAllByOrderByNameAsc().stream()
                .map(budget -> {
                    List<ExpenseEntry> matches = expensesByCategory.getOrDefault(
                            budget.getName().toLowerCase(Locale.ROOT), List.of());
                    BigDecimal spent = matches.stream()
                            .map(ExpenseEntry::getAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal remaining = budget.getMonthlyLimit().subtract(spent);
                    int percent = computePercent(spent, budget.getMonthlyLimit());
                    return new CategorySummary(
                            budget.getId(),
                            budget.getName(),
                            budget.getMonthlyLimit(),
                            spent,
                            remaining,
                            percent,
                            Math.min(100, percent),
                            matches.size(),
                            budget.getAccent(),
                            budget.getDescription(),
                            spent.compareTo(budget.getMonthlyLimit()) > 0
                    );
                })
                .toList();
    }

    @Transactional
    public CategoryBudget saveBudget(String name, BigDecimal monthlyLimit, String description) {
        validateAmount(monthlyLimit);
        String cleanName = name.trim();
        CategoryBudget budget = budgetRepository.findByNameIgnoreCase(cleanName)
                .orElseGet(() -> new CategoryBudget(
                        cleanName,
                        monthlyLimit,
                        accentFor(cleanName, TransactionType.EXPENSE),
                        safeTrim(description, "Monthly spending target for " + cleanName + ".")
                ));
        budget.setName(cleanName);
        budget.setMonthlyLimit(monthlyLimit.setScale(2, RoundingMode.HALF_UP));
        budget.setAccent(accentFor(cleanName, TransactionType.EXPENSE));
        if (description != null && !description.isBlank()) {
            budget.setDescription(description.trim());
        }
        return budgetRepository.save(budget);
    }

    @Transactional
    public void deleteBudget(Long id) {
        CategoryBudget budget = budgetRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        budgetRepository.delete(budget);
    }

    public String accentFor(String category, TransactionType type) {
        if (type == TransactionType.INCOME) {
            return "income";
        }
        String key = category == null ? "" : category.toLowerCase(Locale.ROOT);
        if (key.contains("food") || key.contains("dining") || key.contains("grocer")) {
            return "food";
        }
        if (key.contains("hous") || key.contains("rent") || key.contains("home")) {
            return "housing";
        }
        if (key.contains("trans") || key.contains("travel") || key.contains("fuel")) {
            return "transport";
        }
        if (key.contains("util") || key.contains("bill") || key.contains("internet")) {
            return "utilities";
        }
        if (key.contains("entertain") || key.contains("media") || key.contains("sub")) {
            return "entertainment";
        }
        if (key.contains("health") || key.contains("fit") || key.contains("med")) {
            return "health";
        }
        return "general";
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be greater than zero.");
        }
    }

    private String normalizeCategory(String category, TransactionType type) {
        if (category == null || category.isBlank()) {
            return type == TransactionType.INCOME ? "Income" : "General";
        }
        return category.trim();
    }

    private String safeTrim(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private boolean containsIgnoreCase(String field, String normalizedQuery) {
        return field != null && field.toLowerCase(Locale.ROOT).contains(normalizedQuery);
    }

    private int computePercent(BigDecimal part, BigDecimal total) {
        if (total == null || total.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        return part.multiply(BigDecimal.valueOf(100))
                .divide(total, 0, RoundingMode.HALF_UP)
                .intValue();
    }
}
