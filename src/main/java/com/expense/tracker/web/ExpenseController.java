package com.expense.tracker.web;

import com.expense.tracker.model.ExpenseEntry;
import com.expense.tracker.model.TransactionType;
import com.expense.tracker.service.ExpenseService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Controller
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        List<ExpenseEntry> allEntries = expenseService.searchEntries("", "", "");
        List<ExpenseService.CategorySummary> summaries = expenseService.getCategorySummaries();

        model.addAttribute("todayLabel", LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.ENGLISH)).toUpperCase(Locale.ROOT));
        model.addAttribute("totalSpent", expenseService.getTotalSpent());
        model.addAttribute("totalIncome", expenseService.getTotalIncome());
        model.addAttribute("netBalance", expenseService.getNetBalance());
        model.addAttribute("totalBudget", expenseService.getTotalBudget());
        model.addAttribute("remainingBudget", expenseService.getRemainingBudget());
        model.addAttribute("budgetPercent", expenseService.getBudgetUtilizationPercent());
        model.addAttribute("budgetBarPercent", expenseService.getBudgetBarPercent());
        model.addAttribute("expenseCount", expenseService.getExpenseCount());
        model.addAttribute("featuredBudgets", summaries.stream().limit(3).toList());
        model.addAttribute("recentEntries", allEntries.stream().limit(5).toList());
        return "dashboard";
    }

    @GetMapping("/expenses")
    public String expenses(@RequestParam(defaultValue = "") String q,
                           @RequestParam(defaultValue = "") String category,
                           @RequestParam(defaultValue = "") String type,
                           Model model) {
        List<ExpenseEntry> entries = expenseService.searchEntries(q, category, type);
        BigDecimal filteredExpenseTotal = entries.stream()
                .filter(entry -> entry.getType() == TransactionType.EXPENSE)
                .map(ExpenseEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal filteredIncomeTotal = entries.stream()
                .filter(entry -> entry.getType() == TransactionType.INCOME)
                .map(ExpenseEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("entries", entries);
        model.addAttribute("categories", expenseService.getCategories());
        model.addAttribute("q", q);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("selectedType", type);
        model.addAttribute("filteredExpenseTotal", filteredExpenseTotal);
        model.addAttribute("filteredIncomeTotal", filteredIncomeTotal);
        return "expenses";
    }

    @GetMapping("/add")
    public String addEntryForm(Model model) {
        model.addAttribute("categories", expenseService.getCategories());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("recentEntries", expenseService.searchEntries("", "", "").stream().limit(5).toList());
        return "add-expense";
    }

    @PostMapping("/expenses")
    public String createEntry(@RequestParam String title,
                              @RequestParam String category,
                              @RequestParam TransactionType type,
                              @RequestParam BigDecimal amount,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate entryDate,
                              @RequestParam(defaultValue = "") String merchant,
                              @RequestParam(defaultValue = "Card") String paymentMethod,
                              @RequestParam(defaultValue = "") String notes,
                              RedirectAttributes redirectAttributes) {
        ExpenseEntry created = expenseService.createEntry(title, category, type, amount, entryDate, merchant, paymentMethod, notes);
        redirectAttributes.addFlashAttribute("notice", "Recorded \"" + created.getTitle() + "\" in your ledger.");
        return "redirect:/expenses";
    }

    @GetMapping("/expenses/{id}")
    public String expenseDetails(@PathVariable Long id, Model model) {
        ExpenseEntry entry = expenseService.getEntry(id);
        ExpenseService.CategorySummary categorySummary = expenseService.getCategorySummaries().stream()
                .filter(summary -> summary.name().equalsIgnoreCase(entry.getCategory()))
                .findFirst()
                .orElse(null);

        model.addAttribute("entry", entry);
        model.addAttribute("categories", expenseService.getCategories());
        model.addAttribute("categorySummary", categorySummary);
        return "expense-details";
    }

    @PostMapping("/expenses/{id}/update")
    public String updateEntry(@PathVariable Long id,
                              @RequestParam String title,
                              @RequestParam String category,
                              @RequestParam TransactionType type,
                              @RequestParam BigDecimal amount,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate entryDate,
                              @RequestParam(defaultValue = "") String merchant,
                              @RequestParam(defaultValue = "Card") String paymentMethod,
                              @RequestParam(defaultValue = "") String notes,
                              RedirectAttributes redirectAttributes) {
        expenseService.updateEntry(id, title, category, type, amount, entryDate, merchant, paymentMethod, notes);
        redirectAttributes.addFlashAttribute("notice", "Entry updated.");
        return "redirect:/expenses/" + id;
    }

    @PostMapping("/expenses/{id}/delete")
    public String deleteEntry(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        expenseService.deleteEntry(id);
        redirectAttributes.addFlashAttribute("notice", "Entry removed from your ledger.");
        return "redirect:/expenses";
    }

    @GetMapping("/budgets")
    public String budgets(Model model) {
        model.addAttribute("summaries", expenseService.getCategorySummaries());
        model.addAttribute("totalBudget", expenseService.getTotalBudget());
        model.addAttribute("totalSpent", expenseService.getTotalSpent());
        return "budgets";
    }

    @PostMapping("/budgets")
    public String saveBudget(@RequestParam String name,
                             @RequestParam BigDecimal monthlyLimit,
                             @RequestParam(defaultValue = "") String description,
                             RedirectAttributes redirectAttributes) {
        expenseService.saveBudget(name, monthlyLimit, description);
        redirectAttributes.addFlashAttribute("notice", "Monthly budget saved for " + name.trim() + ".");
        return "redirect:/budgets";
    }

    @PostMapping("/budgets/{id}/delete")
    public String deleteBudget(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        expenseService.deleteBudget(id);
        redirectAttributes.addFlashAttribute("notice", "Budget category deleted.");
        return "redirect:/budgets";
    }
}
