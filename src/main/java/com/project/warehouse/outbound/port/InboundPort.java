package com.project.warehouse.outbound.port;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

// what we need from the inbound module (task 3)
public interface InboundPort {

    Optional<AppointmentInfo> findAppointment(UUID appointmentId);

    record AppointmentInfo(UUID id, UUID clientId, AppointmentType type, LocalDateTime start) {
    }

    enum AppointmentType {
        IN,
        OUT
    }
}
