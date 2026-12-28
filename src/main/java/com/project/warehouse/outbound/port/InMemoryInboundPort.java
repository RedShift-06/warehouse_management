package com.project.warehouse.outbound.port;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// TODO: fake appointments until task 3 is merged
@Component
public class InMemoryInboundPort implements InboundPort {

    private final Map<UUID, AppointmentInfo> appointments = new ConcurrentHashMap<>();

    public void addAppointment(AppointmentInfo appointment) {
        appointments.put(appointment.id(), appointment);
    }

    @Override
    public Optional<AppointmentInfo> findAppointment(UUID appointmentId) {
        return Optional.ofNullable(appointments.get(appointmentId));
    }
}
