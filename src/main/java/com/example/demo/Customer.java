package com.example.demo;

public record Customer(long id, String firstName, String lastName) {

    public String toString() {
        return String.format(
                "Customer[id=%d, firstName='%s' lastName='%s']", id, firstName, lastName);
    }
}
