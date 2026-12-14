
package com.example.freshcheck;

public class Food {

    private int id;
    private String name;
    private String category;
    private int quantity;
    private String expiryDate;

    public Food(int id, String name, String category,
                int quantity, String expiryDate) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.quantity = quantity;
        this.expiryDate = expiryDate;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public int getQuantity() {
        return quantity;
    }

    public String getExpiryDate() {
        return expiryDate;
    }
}
