package com.expense.tracker;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.generate-unique-name=true",
        "spring.datasource.url="
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ExpenseTrackerApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void dashboardShowsSeededExpensesAndBudgets() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Budget pacing")))
                .andExpect(content().string(containsString("Climbing Gym Membership")));
    }

    @Test
    void expensesFilterByCategoryAndType() throws Exception {
        mockMvc.perform(get("/expenses").param("category", "Food & Dining"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Weekly Groceries")))
                .andExpect(content().string(not(containsString("Apartment Rent"))));

        mockMvc.perform(get("/expenses").param("type", "INCOME"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Monthly Salary")))
                .andExpect(content().string(not(containsString("Weekly Groceries"))));
    }

    @Test
    void createUpdateAndDeleteExpenseFlowWorks() throws Exception {
        mockMvc.perform(post("/expenses")
                        .param("title", "Espresso Beans")
                        .param("category", "Food & Dining")
                        .param("type", "EXPENSE")
                        .param("amount", "18.50")
                        .param("entryDate", "2026-12-02")
                        .param("merchant", "Roast House")
                        .param("paymentMethod", "Card")
                        .param("notes", "Single origin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/expenses"));

        mockMvc.perform(get("/expenses").param("q", "Espresso Beans"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Espresso Beans")))
                .andExpect(content().string(containsString("Roast House")));

        mockMvc.perform(post("/expenses/9/update")
                        .param("title", "Ethiopian Espresso Beans")
                        .param("category", "Food & Dining")
                        .param("type", "EXPENSE")
                        .param("amount", "21.00")
                        .param("entryDate", "2026-12-02")
                        .param("merchant", "Roast House")
                        .param("paymentMethod", "UPI")
                        .param("notes", "Updated roast"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/expenses/9"));

        mockMvc.perform(get("/expenses/9"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ethiopian Espresso Beans")));

        mockMvc.perform(post("/expenses/9/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/expenses"));

        mockMvc.perform(get("/expenses"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Ethiopian Espresso Beans"))));

        mockMvc.perform(get("/expenses").param("q", "Ethiopian Espresso Beans"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("0 entries")))
                .andExpect(content().string(containsString("No matching entries")));
    }

    @Test
    void addPageAndBudgetsPageRenderAndSaveBudget() throws Exception {
        mockMvc.perform(get("/add"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Entry details")));

        mockMvc.perform(get("/budgets"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Category budget")));

        mockMvc.perform(post("/budgets")
                        .param("name", "Travel")
                        .param("monthlyLimit", "350.00")
                        .param("description", "Weekend rail tickets"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/budgets"));

        mockMvc.perform(get("/budgets"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Travel")));
    }
}
