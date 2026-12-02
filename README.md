# Expense-Tracker

A focused personal expense and budget tracker built with Spring Boot, Thymeleaf, Spring Data JPA, and H2.

## Run locally

Requirements: Java 21 or newer (Maven Wrapper included).

```powershell
.\mvnw.cmd spring-boot:run
```

Open `http://localhost:8080` in a browser. The app creates a local H2 database at `./data/expense-tracker` and seeds sample category budgets and transactions on first startup.

## Tech Stack

- **Spring Boot 3.5.8** (`spring-boot-starter-web`)
- **Thymeleaf** (`spring-boot-starter-thymeleaf`) with shared fragments and custom editorial CSS
- **Spring Data JPA** (`spring-boot-starter-data-jpa`)
- **H2 Database** (`com.h2database:h2`) with local file persistence and `/h2-console`
- **Spring Boot Test & MockMvc** (`spring-boot-starter-test`)

## Features

- **Dashboard (`/`)**: View monthly spending, income, remaining budget progress, and category breakdown cards.
- **Transactions (`/expenses`)**: Search by title, merchant, or note; filter by category and transaction type (`EXPENSE` / `INCOME`).
- **Transaction Details (`/expenses/{id}`)**: Inspect, edit, or delete an existing entry.
- **Add Entry (`/add`)**: Log a new expense or income item with category, payment method, date, merchant, and notes.
- **Budgets (`/budgets`)**: Manage monthly spending limits per category with live utilization tracking.
- **H2 Console (`/h2-console`)**: JDBC URL `jdbc:h2:file:./data/expense-tracker`, user `sa`, password blank.

Run the test suite with:

```powershell
.\mvnw.cmd test
```
