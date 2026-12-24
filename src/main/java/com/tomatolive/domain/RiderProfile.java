package com.tomatolive.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "rider_profiles")
public class RiderProfile {
    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false)
    private int capacity;

    @Version
    private long version;

    protected RiderProfile() {}

    public RiderProfile(String id, int capacity) {
        this.id = id;
        this.capacity = capacity;
    }

    public String getId() { return id; }
    public int getCapacity() { return capacity; }
}
