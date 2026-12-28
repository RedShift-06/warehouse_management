package com.project.warehouse.outbound.dto;

import java.util.UUID;

// BF-51: exit request linked to an OUT appointment and a truck
public record LinkAppointmentRequest(UUID appointmentId, UUID truckId) {
}
