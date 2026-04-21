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
import com.smartcampus.exception.LinkedResourceNotFoundException;
import com.smartcampus.model.Room;
import com.smartcampus.model.Sensor;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Path("/sensors")
@Produces(MediaType.APPLICATION_JSON)
public class SensorResource {

    // GET /api/v1/sensors — returns all sensors, optional ?type= filter
    @GET
    public Response getSensors(@QueryParam("type") String type) {

        var allSensors = DataStore.sensors.values();

        // no filter provided — return everything
        if (type == null || type.isEmpty()) {
            return Response.ok(allSensors).build();
        }

        // filter by type — case insensitive so "co2" and "CO2" both work
        List<Sensor> filtered = allSensors.stream()
                .filter(s -> s.getType().equalsIgnoreCase(type))
                .collect(Collectors.toList());

        return Response.ok(filtered).build();
    }

    // GET /api/v1/sensors/{sensorId} — returns one sensor
    @GET
    @Path("/{sensorId}")
    public Response getSensorById(@PathParam("sensorId") String sensorId) {
        Sensor sensor = DataStore.sensors.get(sensorId);

        if (sensor == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", 404);
            error.put("error", "Not Found");
            error.put("message", "Sensor '" + sensorId + "' does not exist.");
            return Response.status(404).entity(error).build();
        }

        return Response.ok(sensor).build();
    }

    // POST /api/v1/sensors — registers a new sensor
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response createSensor(Sensor sensor) {

        // VALIDATION — check the roomId actually exists before saving
        Room room = DataStore.rooms.get(sensor.getRoomId());
        if (room == null) {
            throw new LinkedResourceNotFoundException(sensor.getRoomId());
        }

        // check sensor ID doesn't already exist
        if (DataStore.sensors.containsKey(sensor.getId())) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", 409);
            error.put("error", "Conflict");
            error.put("message", "Sensor '" + sensor.getId() + "' already exists.");
            return Response.status(409).entity(error).build();
        }

        // save the sensor
        DataStore.sensors.put(sensor.getId(), sensor);

        // IMPORTANT — add sensorId to parent room's list to keep both sides in sync
        room.getSensorIds().add(sensor.getId());

        URI location = URI.create("/api/v1/sensors/" + sensor.getId());
        return Response.created(location).entity(sensor).build();
    }

    // SUB-RESOURCE LOCATOR — no HTTP verb annotation on purpose
    // delegates everything under /{sensorId}/readings to SensorReadingResource
    @Path("/{sensorId}/readings")
    public SensorReadingResource getReadingResource(
            @PathParam("sensorId") String sensorId) {
        return new SensorReadingResource(sensorId);
    }
}