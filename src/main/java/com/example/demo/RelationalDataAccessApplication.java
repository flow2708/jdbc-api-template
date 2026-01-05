package com.example.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@SuppressWarnings({"SqlNoDataSourceInspection", "SqlResolve"})
@SpringBootApplication
public class RelationalDataAccessApplication implements CommandLineRunner {

	private final JdbcTemplate jdbcTemplate;
	private static final Logger log = LoggerFactory.getLogger(RelationalDataAccessApplication.class);

	public RelationalDataAccessApplication(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public static void main(String[] args) {
		SpringApplication.run(RelationalDataAccessApplication.class, args);
	}

	@Override
	public void run(String... strings) throws Exception {
		log.info("=== Начало работы приложения ===");

		// 1. Создание таблиц
		createTables();

		// 2. Вставка тестовых данных
		insertTestData();

		// 3. Тестирование запросов
		testQueries();

		// 4. Тестирование CustomerService
		testCustomerService();

		log.info("=== Завершение работы приложения ===");
	}

	private void createTables() {
		log.info("Создание таблиц...");

		// Удаляем таблицы если существуют
		jdbcTemplate.execute("DROP TABLE IF EXISTS customers");
		jdbcTemplate.execute("DROP TABLE IF EXISTS accounts");

		// Создаем таблицу customers
		jdbcTemplate.execute("CREATE TABLE customers(" +
				"id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
				"first_name VARCHAR(255), " +
				"last_name VARCHAR(255))");

		// Создаем таблицу accounts (для метода transferMoney)
		jdbcTemplate.execute("CREATE TABLE accounts(" +
				"id BIGINT AUTO_INCREMENT PRIMARY KEY, " +
				"customer_id BIGINT, " +
				"balance DECIMAL(10, 2), " +
				"FOREIGN KEY (customer_id) REFERENCES customers(id))");

		log.info("Таблицы созданы успешно");
	}

	private void insertTestData() {
		log.info("Вставка тестовых данных...");

		// Подготовка данных для customers
		List<Object[]> splitUpNames = Stream.of("John Woo", "Jeff Dean", "Josh Bloch", "Josh Long")
				.map(name -> name.split(" "))
				.collect(Collectors.toList());

		// Логирование
		splitUpNames.forEach(name ->
				log.info("Вставляем запись клиента: {} {}", name[0], name[1]));

		// Пакетная вставка в customers
		jdbcTemplate.batchUpdate(
				"INSERT INTO customers(first_name, last_name) VALUES (?,?)",
				splitUpNames);

		// Вставка тестовых данных в accounts
		jdbcTemplate.update("INSERT INTO accounts(customer_id, balance) VALUES (1, 1000.00)");
		jdbcTemplate.update("INSERT INTO accounts(customer_id, balance) VALUES (2, 500.00)");
		jdbcTemplate.update("INSERT INTO accounts(customer_id, balance) VALUES (3, 1500.00)");
		jdbcTemplate.update("INSERT INTO accounts(customer_id, balance) VALUES (4, 2000.00)");

		log.info("Тестовые данные вставлены успешно");
	}

	private void testQueries() {
		log.info("Тестирование запросов...");

		// Поиск всех Josh
		log.info("Поиск всех клиентов с именем 'Josh':");
		jdbcTemplate.query(
				"SELECT id, first_name, last_name FROM customers WHERE first_name = ?",
				(rs, rowNum) -> new Customer(
						rs.getLong("id"),
						rs.getString("first_name"),
						rs.getString("last_name")
				),
				"Josh"
		).forEach(customer -> log.info("Найден: {}", customer));

		// Подсчет всех клиентов
		Integer count = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM customers", Integer.class);
		log.info("Всего клиентов в базе: {}", count);
	}

	private void testCustomerService() {
		log.info("Тестирование CustomerService...");

		// Для тестирования CustomerService нам нужен его экземпляр
		// Но так как мы в main классе, проще протестировать напрямую

		// Пример: получить всех клиентов
		List<Customer> allCustomers = jdbcTemplate.query(
				"SELECT id, first_name, last_name FROM customers",
				(rs, rowNum) -> new Customer(
						rs.getLong("id"),
						rs.getString("first_name"),
						rs.getString("last_name")
				)
		);

		log.info("Все клиенты ({} записей):", allCustomers.size());
		allCustomers.forEach(customer -> log.info("  {}", customer));
	}
}