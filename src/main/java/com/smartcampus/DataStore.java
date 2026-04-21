/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.smartcampus;

/**
 *
 * @author Jinalee Kavindya
 */

import com.smartcampus.model.Room;
import com.smartcampus.model.Sensor;
import com.smartcampus.model.SensorReading;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DataStore {

    // ConcurrentHashMap is thread-safe — handles multiple requests at the same time safely
    
    // all rooms — key: roomId, value: Room object
    public static Map<String, Room> rooms = new ConcurrentHashMap<>();

    // all sensors — key: sensorId, value: Sensor object
    public static Map<String, Sensor> sensors = new ConcurrentHashMap<>();

    // all readings per sensor — key: sensorId, value: list of readings for that sensor
    public static Map<String, List<SensorReading>> readings = new ConcurrentHashMap<>();

    // helper method — gets readings list for a sensor, creates empty list if none yet
    public static List<SensorReading> getReadingsForSensor(String sensorId) {
        return readings.computeIfAbsent(sensorId, k -> new ArrayList<>());
    }
}