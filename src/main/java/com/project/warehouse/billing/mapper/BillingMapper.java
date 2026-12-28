package com.project.warehouse.billing.mapper;

import com.project.warehouse.billing.dto.InvoiceResponse;
import com.project.warehouse.billing.dto.TariffResponse;
import com.project.warehouse.billing.entity.Invoice;
import com.project.warehouse.billing.entity.InvoiceLine;
import com.project.warehouse.billing.entity.Tariff;
import org.springframework.stereotype.Component;

// TODO: replace with MapStruct once it is added to the pom
@Component
public class BillingMapper {

    public TariffResponse toResponse(Tariff t) {
        return new TariffResponse(t.getId(), t.getClientId(), t.getStorageRate(), t.getHandlingRate(), t.getValidFrom());
    }

    public InvoiceResponse toResponse(Invoice i) {
        return new InvoiceResponse(
                i.getId(),
                i.getClientId(),
                i.getPeriodYear(),
                i.getPeriodMonth(),
                i.getPalletDays(),
                i.getPalletsIn(),
                i.getPalletsOut(),
                i.getStorageTotal(),
                i.getHandlingTotal(),
                i.getGrandTotal(),
                i.getStatus(),
                i.getPaidAt(),
                i.getCreatedAt(),
                i.getLines().stream().map(this::toResponse).toList());
    }

    private InvoiceResponse.LineResponse toResponse(InvoiceLine l) {
        return new InvoiceResponse.LineResponse(l.getType(), l.getDescription(), l.getQuantity(),
                l.getUnitPrice(), l.getAmount());
    }
}
