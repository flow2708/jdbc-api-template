package com.example.demo;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {
   private final CustomerService customerService;
   public CustomerController(CustomerService customerService) {
       this.customerService = customerService;
   }
    @GetMapping
    public List<Customer> getAllCustomers() {
        return customerService.findAll();
    }

    @GetMapping("/{id}")
    public Customer getCustomerById(@PathVariable Long id) {
        return customerService.findById(id);
    }

    @PostMapping
    public Customer createCustomer(@RequestParam String firstName,
                                   @RequestParam String lastName) {
        return customerService.addCustomer(firstName, lastName);
    }

    @PutMapping("/{id}")
    public boolean updateCustomer(@PathVariable Long id,
                                  @RequestParam String firstName,
                                  @RequestParam String lastName) {
        return customerService.updateCustomer(id, firstName, lastName);
    }

    @DeleteMapping("/{id}")
    public boolean deleteCustomer(@PathVariable Long id) {
        return customerService.deleteCustomer(id);
    }

    @PostMapping("/transfer")
    public String transferMoney(@RequestParam Long fromId,
                                @RequestParam Long toId,
                                @RequestParam Double amount) {
        try {
            customerService.transferMoney(fromId, toId, amount);
            return "Перевод выполнен успешно";
        } catch (Exception e) {
            return "Ошибка перевода: " + e.getMessage();
        }
    }

    @GetMapping("/{id}/balance")
    public Double getBalance(@PathVariable Long id) {
        return customerService.getBalance(id);
    }

    @PostMapping("/{id}/deposit")
    public String deposit(@PathVariable Long id, @RequestParam Double amount) {
        try {
            customerService.deposit(id, amount);
            return "Счет пополнен";
        } catch (Exception e) {
            return "Ошибка: " + e.getMessage();
        }
    }

    @PostMapping("/{id}/withdraw")
    public String withdraw(@PathVariable Long id, @RequestParam Double amount) {
        try {
            customerService.withdraw(id, amount);
            return "Снятие выполнено";
        } catch (Exception e) {
            return "Ошибка: " + e.getMessage();
        }
    }
}
