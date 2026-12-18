package com.devsu.hackerearth.backend.account.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class Account extends Base {
    @Column(nullable = false, unique = true)
    private String number;
    private String type;
    private double initialAmount;
    private boolean isActive;
    @Column(name = "client_id", nullable = false)
    private Long clientId;
}
