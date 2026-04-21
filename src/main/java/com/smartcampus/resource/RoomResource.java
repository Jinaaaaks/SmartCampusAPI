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
import com.smartcampus.exception.RoomNotEmptyException;
import com.smartcampus.model.Room;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;

@Path("/rooms")
@Produces(MediaType.APPLICATION_JSON)
public class RoomResource {

    // GET /api/v1/rooms — returns all rooms
    @GET
    public Response getAllRooms() {
        return Response.ok(DataStore.rooms.values()).build();
    }

    // GET /api/v1/rooms/{roomId} — returns one specific room
    @GET
    @Path("/{roomId}")
    public Response getRoomById(@PathParam("roomId") String roomId) {
        Room room = DataStore.rooms.get(roomId);

        if (room == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", 404);
            error.put("error", "Not Found");
            error.put("message", "Room '" + roomId + "' does not exist.");
            return Response.status(404).entity(error).build();
        }

        return Response.ok(room).build();
    }

    // POST /api/v1/rooms — creates a new room
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response createRoom(Room room) {

        // check if room with this ID already exists
        if (DataStore.rooms.containsKey(room.getId())) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", 409);
            error.put("error", "Conflict");
            error.put("message", "Room '" + room.getId() + "' already exists.");
            return Response.status(409).entity(error).build();
        }

        // save the room to DataStore
        DataStore.rooms.put(room.getId(), room);

        // 201 Created + Location header pointing to the new room URL
        URI location = URI.create("/api/v1/rooms/" + room.getId());
        return Response.created(location).entity(room).build();
    }

    // DELETE /api/v1/rooms/{roomId} — deletes a room if no sensors attached
    @DELETE
    @Path("/{roomId}")
    public Response deleteRoom(@PathParam("roomId") String roomId) {
        Room room = DataStore.rooms.get(roomId);

        // 404 if room doesn't exist
        if (room == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("status", 404);
            error.put("error", "Not Found");
            error.put("message", "Room '" + roomId + "' does not exist.");
            return Response.status(404).entity(error).build();
        }

        // SAFETY CHECK — block deletion if room still has sensors assigned
        if (!room.getSensorIds().isEmpty()) {
            throw new RoomNotEmptyException(roomId);
        }

        // remove the room
        DataStore.rooms.remove(roomId);

        // 204 No Content = deleted successfully, nothing to return
        return Response.noContent().build();
    }
}