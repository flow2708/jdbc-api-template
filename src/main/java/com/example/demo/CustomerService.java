package com.example.demo;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
@SuppressWarnings({"SqlNoDataSourceInspection", "SqlResolve"})
@Service
public class CustomerService {

    private final JdbcTemplate jdbcTemplate;

    public CustomerService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public void transferMoney(long fromCustomerId, long toCustomerId, double amount) {
        logInfo("Начало перевода: с клиента {} клиенту {} сумма {}",
                fromCustomerId, toCustomerId, amount);

        // Проверяем существование клиентов
        if (!customerExists(fromCustomerId)) {
            throw new IllegalArgumentException("Клиент-отправитель не найден: " + fromCustomerId);
        }
        if (!customerExists(toCustomerId)) {
            throw new IllegalArgumentException("Клиент-получатель не найден: " + toCustomerId);
        }

        // Проверяем достаточность средств
        Double currentBalance = jdbcTemplate.queryForObject(
                "SELECT balance FROM accounts WHERE customer_id = ?",
                Double.class,
                fromCustomerId);

        if (currentBalance == null) {
            throw new IllegalArgumentException("Счет клиента-отправителя не найден");
        }

        if (currentBalance < amount) {
            throw new IllegalStateException(
                    String.format("Недостаточно средств: баланс %.2f, требуется %.2f",
                            currentBalance, amount));
        }

        // Снимаем деньги у отправителя
        int updatedFrom = jdbcTemplate.update(
                "UPDATE accounts SET balance = balance - ? WHERE customer_id = ?",
                amount, fromCustomerId);

        // Добавляем деньги получателю
        int updatedTo = jdbcTemplate.update(
                "UPDATE accounts SET balance = balance + ? WHERE customer_id = ?",
                amount, toCustomerId);

        logInfo("Перевод выполнен. Обновлено счетов: отправитель={}, получатель={}",
                updatedFrom, updatedTo);

        // Логируем итоговые балансы
        Double newBalanceFrom = jdbcTemplate.queryForObject(
                "SELECT balance FROM accounts WHERE customer_id = ?",
                Double.class,
                fromCustomerId);

        Double newBalanceTo = jdbcTemplate.queryForObject(
                "SELECT balance FROM accounts WHERE customer_id = ?",
                Double.class,
                toCustomerId);

        logInfo("Итоговые балансы: клиент {} = {}, клиент {} = {}",
                fromCustomerId, newBalanceFrom, toCustomerId, newBalanceTo);
    }

    private boolean customerExists(long customerId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM customers WHERE id = ?",
                Integer.class,
                customerId);
        return count != null && count > 0;
    }

    // 1. Получить всех клиентов
    public List<Customer> findAll() {
        logInfo("Получение всех клиентов");
        return jdbcTemplate.query(
                "SELECT id, first_name, last_name FROM customers ORDER BY id",
                (rs, rowNum) -> new Customer(
                        rs.getLong("id"),
                        rs.getString("first_name"),
                        rs.getString("last_name")
                )
        );
    }

    // 2. Найти по ID
    public Customer findById(long id) {
        logInfo("Поиск клиента по ID: {}", id);
        return jdbcTemplate.queryForObject(
                "SELECT id, first_name, last_name FROM customers WHERE id = ?",
                (rs, rowNum) -> new Customer(
                        rs.getLong("id"),
                        rs.getString("first_name"),
                        rs.getString("last_name")
                ),
                id
        );
    }

    // 3. Добавить нового клиента
    public Customer addCustomer(String firstName, String lastName) {
        logInfo("Добавление нового клиента: {} {}", firstName, lastName);

        jdbcTemplate.update(
                "INSERT INTO customers(first_name, last_name) VALUES (?, ?)",
                firstName, lastName
        );

        // Получаем ID созданной записи (для H2)
        Long newId = jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM customers", Long.class);

        logInfo("Клиент добавлен с ID: {}", newId);
        return new Customer(newId, firstName, lastName);
    }

    // 4. Удалить клиента
    public boolean deleteCustomer(long id) {
        logInfo("Удаление клиента с ID: {}", id);

        // Сначала удаляем связанный счет (если есть)
        jdbcTemplate.update("DELETE FROM accounts WHERE customer_id = ?", id);

        // Затем удаляем клиента
        int deleted = jdbcTemplate.update(
                "DELETE FROM customers WHERE id = ?",
                id
        );

        boolean success = deleted > 0;
        logInfo("Клиент удален: {}", success);
        return success;
    }

    // 5. Обновить данные клиента
    public boolean updateCustomer(long id, String firstName, String lastName) {
        logInfo("Обновление клиента ID {}: {} {}", id, firstName, lastName);

        int updated = jdbcTemplate.update(
                "UPDATE customers SET first_name = ?, last_name = ? WHERE id = ?",
                firstName, lastName, id
        );

        boolean success = updated > 0;
        logInfo("Клиент обновлен: {}", success);
        return success;
    }

    // 6. Получить баланс счета
    public Double getBalance(long customerId) {
        return jdbcTemplate.queryForObject(
                "SELECT balance FROM accounts WHERE customer_id = ?",
                Double.class,
                customerId);
    }

    // 7. Положить деньги на счет
    @Transactional
    public void deposit(long customerId, double amount) {
        logInfo("Пополнение счета клиента {} на сумму {}", customerId, amount);

        int updated = jdbcTemplate.update(
                "UPDATE accounts SET balance = balance + ? WHERE customer_id = ?",
                amount, customerId
        );

        if (updated == 0) {
            // Если счета нет, создаем его
            jdbcTemplate.update(
                    "INSERT INTO accounts(customer_id, balance) VALUES (?, ?)",
                    customerId, amount
            );
            logInfo("Создан новый счет для клиента {}", customerId);
        }

        Double newBalance = getBalance(customerId);
        logInfo("Новый баланс клиента {}: {}", customerId, newBalance);
    }

    // 8. Снять деньги со счета
    @Transactional
    public void withdraw(long customerId, double amount) {
        logInfo("Снятие со счета клиента {} суммы {}", customerId, amount);

        Double currentBalance = getBalance(customerId);
        if (currentBalance == null) {
            throw new IllegalArgumentException("Счет не найден");
        }

        if (currentBalance < amount) {
            throw new IllegalStateException("Недостаточно средств");
        }

        jdbcTemplate.update(
                "UPDATE accounts SET balance = balance - ? WHERE customer_id = ?",
                amount, customerId
        );

        Double newBalance = getBalance(customerId);
        logInfo("Снятие выполнено. Новый баланс: {}", newBalance);
    }

    private void logInfo(String message, Object... args) {
        System.out.println("[CustomerService] " + String.format(message, args));
    }
}