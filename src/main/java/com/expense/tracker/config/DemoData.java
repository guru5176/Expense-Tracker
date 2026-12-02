package com.expense.tracker.config;

import com.expense.tracker.model.CategoryBudget;
import com.expense.tracker.model.ExpenseEntry;
import com.expense.tracker.model.TransactionType;
import com.expense.tracker.repository.CategoryBudgetRepository;
import com.expense.tracker.repository.ExpenseRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Configuration
public class DemoData {

    @Bean
    CommandLineRunner seedExpenses(ExpenseRepository expenseRepository, CategoryBudgetRepository budgetRepository) {
        return args -> {
            if (budgetRepository.count() == 0) {
                budgetRepository.saveAll(List.of(
                        new CategoryBudget("Food & Dining", new BigDecimal("600.00"), "food",
                                "Groceries, coffee runs, and weeknight dinners."),
                        new CategoryBudget("Housing & Rent", new BigDecimal("1400.00"), "housing",
                                "Monthly apartment rent and home upkeep."),
                        new CategoryBudget("Transport", new BigDecimal("250.00"), "transport",
                                "Transit passes, rideshares, and fuel."),
                        new CategoryBudget("Utilities", new BigDecimal("220.00"), "utilities",
                                "Electricity, fiber internet, and mobile plan."),
                        new CategoryBudget("Entertainment", new BigDecimal("180.00"), "entertainment",
                                "Books, streaming, concerts, and weekend outings."),
                        new CategoryBudget("Health", new BigDecimal("150.00"), "health",
                                "Gym membership, pharmacy, and wellness.")
                ));
            }

            if (expenseRepository.count() == 0) {
                LocalDate today = LocalDate.now();
                expenseRepository.saveAll(List.of(
                        new ExpenseEntry("Monthly Salary", "Income", TransactionType.INCOME,
                                new BigDecimal("4200.00"), today.minusDays(12),
                                "Northstar Studio", "Bank Transfer",
                                "Primary monthly paycheck deposited after tax.", "income"),
                        new ExpenseEntry("Apartment Rent", "Housing & Rent", TransactionType.EXPENSE,
                                new BigDecimal("1250.00"), today.minusDays(10),
                                "Oakwood Residences", "Bank Transfer",
                                "Monthly lease payment for unit 4B.", "housing"),
                        new ExpenseEntry("Weekly Groceries", "Food & Dining", TransactionType.EXPENSE,
                                new BigDecimal("142.80"), today.minusDays(6),
                                "Greenfield Market", "Card",
                                "Fresh produce, pantry staples, and coffee beans.", "food"),
                        new ExpenseEntry("Fiber Internet & Power", "Utilities", TransactionType.EXPENSE,
                                new BigDecimal("118.50"), today.minusDays(5),
                                "City Grid & Fiber", "UPI",
                                "Combined monthly broadband and electricity bill.", "utilities"),
                        new ExpenseEntry("Metro & Commuter Pass", "Transport", TransactionType.EXPENSE,
                                new BigDecimal("68.00"), today.minusDays(4),
                                "Metro Transit", "Card",
                                "30-day unlimited zone pass.", "transport"),
                        new ExpenseEntry("Dinner with Friends", "Food & Dining", TransactionType.EXPENSE,
                                new BigDecimal("54.25"), today.minusDays(2),
                                "Saffron Bistro", "UPI",
                                "Shared wood-fired flatbreads and sparkling water.", "food"),
                        new ExpenseEntry("Independent Bookstore", "Entertainment", TransactionType.EXPENSE,
                                new BigDecimal("36.90"), today.minusDays(1),
                                "Page & Pine", "Card",
                                "Two paperbacks on design and personal finance.", "entertainment"),
                        new ExpenseEntry("Climbing Gym Membership", "Health", TransactionType.EXPENSE,
                                new BigDecimal("72.00"), today,
                                "Summit Bouldering", "Card",
                                "Monthly pass including yoga studio access.", "health")
                ));
            }
        };
    }
}
