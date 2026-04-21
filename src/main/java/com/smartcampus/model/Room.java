/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.smartcampus.model;

/**
 *
 * @author Jinalee Kavindya
 */

import java.util.ArrayList;
import java.util.List;

public class Room {
    private String id;
    private String name;
    private int capacity;
    private List<String> sensorIds = new ArrayList<>();

    // empty constructor — Jackson needs this to convert incoming JSON into a Room object
    public Room() {}

    public Room(String id, String name, int capacity) {
        this.id = id;
        this.name = name;
        this.capacity = capacity;
    }

    // getters — Jackson uses these to convert Room object → JSON
    public String getId() { return id; }
    public String getName() { return name; }
    public int getCapacity() { return capacity; }
    public List<String> getSensorIds() { return sensorIds; }

    // setters — Jackson uses these to convert JSON → Room object
    public void setId(String id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public void setSensorIds(List<String> sensorIds) { this.sensorIds = sensorIds; }
}
