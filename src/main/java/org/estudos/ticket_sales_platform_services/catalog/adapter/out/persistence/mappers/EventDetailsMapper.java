package org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.mappers;

import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.entities.EventEntity;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.entities.TicketBatchEntity;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.CategoryDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.EventDetailsOutPort.EventRawDetailsSnapshot;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.OrganizerLookupOutPort.OrganizerSnapshot;

import java.util.Optional;

public final class EventDetailsMapper {

    private EventDetailsMapper() {}

    public static EventRawDetailsSnapshot toSnapshot(
            EventEntity event, OrganizerSnapshot organizer, Optional<TicketBatchEntity> batch) {
        return new EventRawDetailsSnapshot(
                EventMapper.toDomain(event),
                new CategoryDomain(event.getCategory().getId(), event.getCategory().getName()),
                organizer,
                batch.map(TicketBatchMapperOut::toDomain)
        );
    }
}
