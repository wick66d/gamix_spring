package com.wick66d.gamix_spring.store.listing.delivery;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class DeliverySecretConverter implements AttributeConverter<String, String> {
    private final DeliverySecretCipher cipher;

    public DeliverySecretConverter(DeliverySecretCipher cipher) {
        this.cipher = cipher;
    }

    @Override
    public String convertToDatabaseColumn(String plaintext) {
        return plaintext == null ? null : cipher.encrypt(plaintext);
    }

    @Override
    public String convertToEntityAttribute(String stored) {
        return stored == null ? null : cipher.decrypt(stored);
    }
}
