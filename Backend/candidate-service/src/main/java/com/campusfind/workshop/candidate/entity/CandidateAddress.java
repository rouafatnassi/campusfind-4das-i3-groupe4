package com.campusfind.workshop.candidate.entity;

import jakarta.persistence.Embeddable;

@Embeddable
public class CandidateAddress {
    private String street;
    private String houseNumber;
    private String zipCode;

    protected CandidateAddress() {
    }

    public CandidateAddress(String street, String houseNumber, String zipCode) {
        this.street = street;
        this.houseNumber = houseNumber;
        this.zipCode = zipCode;
    }

    public String getStreet() {
        return street;
    }

    public String getHouseNumber() {
        return houseNumber;
    }

    public String getZipCode() {
        return zipCode;
    }
}
