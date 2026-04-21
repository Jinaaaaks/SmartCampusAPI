/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.smartcampus.resource;

/**
 *
 * @author Jinalee Kavindya
 */
import com.smartcampus.DataStore;
import com.smartcampus.exception.SensorUnavailableException;
import com.smartcampus.model.Sensor;
import com.smartcampus.model.SensorReading;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Produces(MediaType.APPLICATION_JSON)
public class SensorReadingResource {

    // which sensor are we managing readings for
    private final String sensorId;

    // constructor receives sensorId from the locator in SensorResource
    public SensorReadingResource(String sensorId) {
        this.sensorId = sensorId;
    }

    // GET /api/v1/sensors/{sensorId}/readings — get all readings for this sensor
    @GET
    public Response getReadings() {
        Sensor sensor = DataStore.sensors.get(sensorId);

        if (sensor == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", 404);
            error.put("error", "Not Found");
            error.put("message", "Sensor '" + sensorId + "' does not exist.");
            return Response.status(404).entity(error).build();
        }

        // getReadingsForSensor returns empty list if no readings yet — never null
        List<SensorReading> sensorReadings = DataStore.getReadingsForSensor(sensorId);
        return Response.ok(sensorReadings).build();
    }

    // POST /api/v1/sensors/{sensorId}/readings — add a new reading
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response addReading(SensorReading reading) {
        Sensor sensor = DataStore.sensors.get(sensorId);

        if (sensor == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", 404);
            error.put("error", "Not Found");
            error.put("message", "Sensor '" + sensorId + "' does not exist.");
            return Response.status(404).entity(error).build();
        }

        // MAINTENANCE CHECK — sensor under maintenance cannot accept readings
        if ("MAINTENANCE".equalsIgnoreCase(sensor.getStatus())) {
            throw new SensorUnavailableException(sensorId);
        }

        // generate a unique ID for this reading
        reading.setId(UUID.randomUUID().toString());

        // set timestamp to right now if client didn't provide one
        if (reading.getTimestamp() == 0) {
            reading.setTimestamp(System.currentTimeMillis());
        }

        // save the reading under this sensor
        DataStore.getReadingsForSensor(sensorId).add(reading);

        // SIDE EFFECT — update parent sensor's currentValue with this new reading
        // this keeps sensor data consistent across the API
        sensor.setCurrentValue(reading.getValue());

        return Response.status(Response.Status.CREATED)
                .entity(reading)
                .build();
    }
}