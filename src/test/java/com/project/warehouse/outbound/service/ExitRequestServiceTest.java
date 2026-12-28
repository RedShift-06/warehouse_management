package com.project.warehouse.outbound.service;

import com.project.warehouse.outbound.dto.CreateExitRequestRequest;
import com.project.warehouse.outbound.dto.CreateExitRequestRequest.LineRequest;
import com.project.warehouse.outbound.dto.ExitRequestResponse;
import com.project.warehouse.outbound.dto.ExitRequestResponse.PickingLineResponse;
import com.project.warehouse.outbound.dto.LinkAppointmentRequest;
import com.project.warehouse.outbound.dto.ReportAnomalyRequest;
import com.project.warehouse.outbound.port.InboundPort;
import com.project.warehouse.outbound.port.InboundPort.AppointmentInfo;
import com.project.warehouse.outbound.port.InboundPort.AppointmentType;
import com.project.warehouse.outbound.entity.ExitRequest;
import com.project.warehouse.outbound.entity.ExitRequestLine;
import com.project.warehouse.outbound.entity.ExitRequestStatus;
import com.project.warehouse.outbound.entity.PickingLine;
import com.project.warehouse.outbound.exception.BusinessRuleException;
import com.project.warehouse.outbound.exception.NotFoundException;
import com.project.warehouse.outbound.mapper.ExitRequestMapper;
import com.project.warehouse.outbound.port.StockPort;
import com.project.warehouse.outbound.repository.ExitRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExitRequestServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 26);
    private static final UUID CLIENT = UUID.randomUUID();
    private static final UUID WATER = UUID.randomUUID();
    private static final UUID SODA = UUID.randomUUID();

    @Mock
    private ExitRequestRepository repository;

    @Mock
    private StockPort stockPort;

    @Mock
    private InboundPort inboundPort;

    private ExitRequestService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new ExitRequestService(repository, stockPort, inboundPort, new FefoPicker(),
                new ExitRequestMapper(), clock);
    }

    private ExitRequest request(ExitRequestStatus status, ExitRequestLine... lines) {
        ExitRequest e = new ExitRequest();
        e.setId(UUID.randomUUID());
        e.setClientId(CLIENT);
        e.setRequestedDate(TODAY.plusDays(2));
        e.setStatus(status);
        for (ExitRequestLine line : lines) {
            e.addLine(line);
        }
        when(repository.findById(e.getId())).thenReturn(Optional.of(e));
        return e;
    }

    private static LotSnapshot lot(String number, int daysBeforeExpiry, int pallets) {
        return new LotSnapshot(UUID.randomUUID(), number, TODAY.plusDays(daysBeforeExpiry), pallets, "A-" + number);
    }

    private static PickingLine pickingLine(int pallets) {
        PickingLine p = new PickingLine();
        p.setId(UUID.randomUUID());
        p.setLotId(UUID.randomUUID());
        p.setLotNumber("L");
        p.setExpiryDate(TODAY.plusDays(10));
        p.setPallets(pallets);
        p.setProductId(WATER);
        return p;
    }

    // ---------- create ----------

    @Test
    void createSavesRequestWithItsLines() {
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ExitRequestResponse response = service.create(new CreateExitRequestRequest(
                CLIENT, TODAY.plusDays(3), "urgent", List.of(new LineRequest(WATER, 5), new LineRequest(SODA, 2))));

        assertThat(response.status()).isEqualTo(ExitRequestStatus.CREATED);
        assertThat(response.lines()).hasSize(2);
        assertThat(response.notes()).isEqualTo("urgent");
        verify(repository).save(any());
    }

    @Test
    void createRejectsRequestWithoutLines() {
        assertThatThrownBy(() -> service.create(new CreateExitRequestRequest(CLIENT, TODAY, null, List.of())))
                .isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void createRejectsZeroPallets() {
        assertThatThrownBy(() -> service.create(new CreateExitRequestRequest(
                CLIENT, TODAY, null, List.of(new LineRequest(WATER, 0)))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void createRejectsMissingClient() {
        assertThatThrownBy(() -> service.create(new CreateExitRequestRequest(
                null, TODAY, null, List.of(new LineRequest(WATER, 1)))))
                .isInstanceOf(BusinessRuleException.class);
    }

    // ---------- validate ----------

    @Test
    void validateBuildsPickingListWithFefo() {
        ExitRequest e = request(ExitRequestStatus.CREATED, new ExitRequestLine(WATER, 8));
        when(stockPort.findAvailableLots(CLIENT, WATER, TODAY))
                .thenReturn(List.of(lot("LATE", 60, 10), lot("SOON", 5, 6)));

        ExitRequestResponse response = service.validate(e.getId());

        assertThat(response.status()).isEqualTo(ExitRequestStatus.VALIDATED);
        assertThat(response.pickingLines())
                .extracting(PickingLineResponse::lotNumber, PickingLineResponse::pallets)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("SOON", 6),
                        org.assertj.core.groups.Tuple.tuple("LATE", 2));
    }

    @Test
    void validateMergesLinesOfTheSameProduct() {
        ExitRequest e = request(ExitRequestStatus.CREATED,
                new ExitRequestLine(WATER, 3), new ExitRequestLine(WATER, 4));
        when(stockPort.findAvailableLots(CLIENT, WATER, TODAY)).thenReturn(List.of(lot("L1", 10, 7)));

        ExitRequestResponse response = service.validate(e.getId());

        assertThat(response.pickingLines()).hasSize(1);
        assertThat(response.pickingLines().getFirst().pallets()).isEqualTo(7);
        verify(stockPort, times(1)).findAvailableLots(CLIENT, WATER, TODAY);
    }

    @Test
    void validateWithInsufficientStockChangesNothing() {
        ExitRequest e = request(ExitRequestStatus.CREATED,
                new ExitRequestLine(WATER, 2), new ExitRequestLine(SODA, 50));
        when(stockPort.findAvailableLots(CLIENT, WATER, TODAY)).thenReturn(List.of(lot("W1", 10, 5)));
        when(stockPort.findAvailableLots(CLIENT, SODA, TODAY)).thenReturn(List.of(lot("S1", 10, 3)));

        assertThatThrownBy(() -> service.validate(e.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Stock insuffisant")
                .hasMessageContaining("3 palettes disponibles sur 50");

        assertThat(e.getStatus()).isEqualTo(ExitRequestStatus.CREATED);
        assertThat(e.getPickingLines()).isEmpty();
    }

    @Test
    void validateTwiceIsRefused() {
        ExitRequest e = request(ExitRequestStatus.VALIDATED, new ExitRequestLine(WATER, 1));

        assertThatThrownBy(() -> service.validate(e.getId())).isInstanceOf(BusinessRuleException.class);
        verifyNoInteractions(stockPort);
    }

    // ---------- status changes ----------

    @Test
    void fullLifeCycle() {
        ExitRequest e = request(ExitRequestStatus.VALIDATED);

        assertThat(service.startPreparation(e.getId()).status()).isEqualTo(ExitRequestStatus.PREPARING);
        assertThat(service.markReady(e.getId()).status()).isEqualTo(ExitRequestStatus.READY);
        assertThat(service.ship(e.getId()).status()).isEqualTo(ExitRequestStatus.SHIPPED);
    }

    @Test
    void cannotCancelAShippedRequest() {
        ExitRequest e = request(ExitRequestStatus.SHIPPED);

        assertThatThrownBy(() -> service.cancel(e.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("SHIPPED -> CANCELLED");
    }

    @Test
    void cancelBeforeShipping() {
        ExitRequest e = request(ExitRequestStatus.PREPARING);

        assertThat(service.cancel(e.getId()).status()).isEqualTo(ExitRequestStatus.CANCELLED);
    }

    // ---------- ship ----------

    @Test
    void shipConsumesEveryPickingLine() {
        ExitRequest e = request(ExitRequestStatus.READY);
        PickingLine first = pickingLine(4);
        PickingLine second = pickingLine(2);
        e.addPickingLine(first);
        e.addPickingLine(second);

        service.ship(e.getId());

        verify(stockPort).consume(first.getLotId(), 4, "EXIT-" + e.getId());
        verify(stockPort).consume(second.getLotId(), 2, "EXIT-" + e.getId());
        assertThat(e.getStatus()).isEqualTo(ExitRequestStatus.SHIPPED);
    }

    @Test
    void shipStopsAndStaysReadyWhenOneLotFails() {
        ExitRequest e = request(ExitRequestStatus.READY);
        PickingLine ok = pickingLine(4);
        PickingLine broken = pickingLine(2);
        e.addPickingLine(ok);
        e.addPickingLine(broken);
        doNothing().when(stockPort).consume(eq(ok.getLotId()), anyInt(), anyString());
        doThrow(new BusinessRuleException("Stock insuffisant sur le lot L"))
                .when(stockPort).consume(eq(broken.getLotId()), anyInt(), anyString());

        assertThatThrownBy(() -> service.ship(e.getId())).isInstanceOf(BusinessRuleException.class);

        // the exception goes up -> @Transactional rolls back the first consume too
        assertThat(e.getStatus()).isEqualTo(ExitRequestStatus.READY);
    }

    @Test
    void cannotShipBeforeReady() {
        ExitRequest e = request(ExitRequestStatus.PREPARING);
        e.addPickingLine(pickingLine(1));

        assertThatThrownBy(() -> service.ship(e.getId())).isInstanceOf(BusinessRuleException.class);
        verifyNoInteractions(stockPort);
    }

    // ---------- other ----------

    @Test
    void unknownIdThrowsNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(id)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void linkAppointmentSetsAppointmentAndTruck() {
        ExitRequest e = request(ExitRequestStatus.VALIDATED);
        UUID appointment = UUID.randomUUID();
        UUID truck = UUID.randomUUID();
        when(inboundPort.findAppointment(appointment))
                .thenReturn(Optional.of(appointment(appointment, CLIENT, AppointmentType.OUT)));

        ExitRequestResponse response = service.linkAppointment(e.getId(), new LinkAppointmentRequest(appointment, truck));

        assertThat(response.appointmentId()).isEqualTo(appointment);
        assertThat(response.truckId()).isEqualTo(truck);
    }

    @Test
    void linkAppointmentRefusesAnInboundAppointment() {
        ExitRequest e = request(ExitRequestStatus.VALIDATED);
        UUID appointment = UUID.randomUUID();
        when(inboundPort.findAppointment(appointment))
                .thenReturn(Optional.of(appointment(appointment, CLIENT, AppointmentType.IN)));

        assertThatThrownBy(() -> service.linkAppointment(e.getId(), new LinkAppointmentRequest(appointment, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("sortie");
    }

    @Test
    void linkAppointmentRefusesAnotherClientsAppointment() {
        ExitRequest e = request(ExitRequestStatus.VALIDATED);
        UUID appointment = UUID.randomUUID();
        when(inboundPort.findAppointment(appointment))
                .thenReturn(Optional.of(appointment(appointment, UUID.randomUUID(), AppointmentType.OUT)));

        assertThatThrownBy(() -> service.linkAppointment(e.getId(), new LinkAppointmentRequest(appointment, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("autre client");
    }

    @Test
    void linkUnknownAppointmentThrowsNotFound() {
        ExitRequest e = request(ExitRequestStatus.VALIDATED);
        UUID appointment = UUID.randomUUID();
        when(inboundPort.findAppointment(appointment)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.linkAppointment(e.getId(), new LinkAppointmentRequest(appointment, null)))
                .isInstanceOf(NotFoundException.class);
    }

    private static AppointmentInfo appointment(UUID id, UUID client, AppointmentType type) {
        return new AppointmentInfo(id, client, type, TODAY.plusDays(1).atTime(10, 0));
    }

    // ---------- picking confirmation (BF-52) ----------

    @Test
    void confirmPickingMarksTheLineAsPicked() {
        ExitRequest e = request(ExitRequestStatus.PREPARING);
        PickingLine line = pickingLine(3);
        e.addPickingLine(line);

        service.confirmPicking(e.getId(), line.getId());

        assertThat(line.isPicked()).isTrue();
    }

    @Test
    void reportAnomalyKeepsTheLineNotPicked() {
        ExitRequest e = request(ExitRequestStatus.PREPARING);
        PickingLine line = pickingLine(3);
        line.setPicked(true);
        e.addPickingLine(line);

        service.reportAnomaly(e.getId(), line.getId(), new ReportAnomalyRequest("palette endommagée"));

        assertThat(line.isPicked()).isFalse();
        assertThat(line.getAnomaly()).isEqualTo("palette endommagée");
    }

    @Test
    void anomalyNeedsAReason() {
        assertThatThrownBy(() -> service.reportAnomaly(UUID.randomUUID(), UUID.randomUUID(),
                new ReportAnomalyRequest("  ")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void confirmPickingOnlyDuringPreparation() {
        ExitRequest e = request(ExitRequestStatus.VALIDATED);
        PickingLine line = pickingLine(3);
        e.addPickingLine(line);

        assertThatThrownBy(() -> service.confirmPicking(e.getId(), line.getId()))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cannotBeReadyWhileALineIsNotPicked() {
        ExitRequest e = request(ExitRequestStatus.PREPARING);
        PickingLine done = pickingLine(3);
        done.setPicked(true);
        e.addPickingLine(done);
        e.addPickingLine(pickingLine(2));

        assertThatThrownBy(() -> service.markReady(e.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("1 ligne");
        assertThat(e.getStatus()).isEqualTo(ExitRequestStatus.PREPARING);
    }

    @Test
    void readyOnceEveryLineIsConfirmed() {
        ExitRequest e = request(ExitRequestStatus.PREPARING);
        PickingLine a = pickingLine(3);
        PickingLine b = pickingLine(2);
        e.addPickingLine(a);
        e.addPickingLine(b);

        service.confirmPicking(e.getId(), a.getId());
        service.confirmPicking(e.getId(), b.getId());

        assertThat(service.markReady(e.getId()).status()).isEqualTo(ExitRequestStatus.READY);
    }

    @Test
    void cannotLinkAppointmentToAClosedRequest() {
        ExitRequest e = request(ExitRequestStatus.CANCELLED);

        assertThatThrownBy(() -> service.linkAppointment(e.getId(),
                new LinkAppointmentRequest(UUID.randomUUID(), UUID.randomUUID())))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void listFiltersByClientAndStatus() {
        when(repository.findByClientIdAndStatusOrderByRequestedDateDesc(CLIENT, ExitRequestStatus.READY))
                .thenReturn(List.of());

        assertThat(service.list(CLIENT, ExitRequestStatus.READY)).isEmpty();
        verify(repository).findByClientIdAndStatusOrderByRequestedDateDesc(CLIENT, ExitRequestStatus.READY);
    }
}
