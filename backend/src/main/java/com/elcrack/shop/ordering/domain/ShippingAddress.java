package com.elcrack.shop.ordering.domain;

public record ShippingAddress(String recipient, String street, String city, String postalCode, String country) {

    @Override
    public String toString() {
        return "ShippingAddress[protegida]";
    }
}
