package com.alphawash.request;

import com.alphawash.constant.CustomerGender;
import com.alphawash.constant.CustomerStatus;
import com.fasterxml.jackson.annotation.JsonAlias;
import java.time.LocalDate;

public record CustomerUpdateRequest(
        @JsonAlias("customerName") String name,
        String phone,
        String zaloName,
        String zaloContact,
        String email,
        CustomerGender gender,
        LocalDate birthday,
        String address,
        String note,
        CustomerStatus status) {}
