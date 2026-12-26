package com.elcrack.shop.ordering.adapter.out.persistence;

import com.elcrack.shop.ordering.domain.ShippingAddress;
import com.elcrack.shop.shared.adapter.crypto.EncryptedStringConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Embeddable;

@Embeddable
class AddressEmbeddable {

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "recipient_cipher", nullable = false)
    String recipient;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "street_cipher", nullable = false)
    String street;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "city_cipher", nullable = false)
    String city;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "postal_code_cipher", nullable = false)
    String postalCode;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "country_cipher", nullable = false)
    String country;

    protected AddressEmbeddable() {
    }

    AddressEmbeddable(ShippingAddress address) {
        recipient = address.recipient();
        street = address.street();
        city = address.city();
        postalCode = address.postalCode();
        country = address.country();
    }

    ShippingAddress toDomain() {
        return new ShippingAddress(recipient, street, city, postalCode, country);
    }
}
