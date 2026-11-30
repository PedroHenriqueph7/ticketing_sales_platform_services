package org.estudos.ticket_sales_platform_services.catalog.application.ports.out;

import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.CategoryDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.EventDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.TicketBatchDomain;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface EventDetailsOutPort {

    Optional<EventRawDetailsSnapshot> findByEventDetails(UUID eventId, OffsetDateTime now);

    record EventRawDetailsSnapshot(
            EventDomain eventDomain,
            CategoryDomain category,
            OrganizerLookupOutPort.OrganizerSnapshot organizer,
            Optional<TicketBatchDomain> batch
    ) {}
}
