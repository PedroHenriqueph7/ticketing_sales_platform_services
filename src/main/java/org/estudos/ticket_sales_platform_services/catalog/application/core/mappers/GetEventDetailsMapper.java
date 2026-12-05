package org.estudos.ticket_sales_platform_services.catalog.application.core.mappers;

import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.EventDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.GetEventDetailsDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.models.Address;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.EventDetailsOutPort.EventRawDetailsSnapshot;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.OrganizerLookupOutPort.OrganizerSnapshot;

import java.time.OffsetDateTime;

public final class GetEventDetailsMapper {

    private GetEventDetailsMapper() {
    }

    public static GetEventDetailsDomain toDomain(EventRawDetailsSnapshot snapshot, OffsetDateTime now) {
        EventDomain event = snapshot.eventDomain();

        return GetEventDetailsDomain.create(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getStatus() != null ? event.getStatus().name() : null,
                event.getStartsAt() != null ? event.getStartsAt().toInstant() : null,
                event.getEndsAt() != null ? event.getEndsAt().toInstant() : null,
                event.getCoverImageUrl(),
                snapshot.category(),
                toOrganizer(snapshot.organizer()),
                toLocation(event),
                event.getEventPolicies(),
                snapshot.batch(),
                now
        );
    }

    private static GetEventDetailsDomain.Organizer toOrganizer(OrganizerSnapshot organizer) {
        if (organizer == null) {
            return null;
        }
        return new GetEventDetailsDomain.Organizer(
                organizer.name(), organizer.document(), organizer.supportEmail());
    }

    private static GetEventDetailsDomain.Location toLocation(EventDomain event) {
        Address address = event.getAddress();
        return new GetEventDetailsDomain.Location(
                event.getVenueName(),
                address.street(),
                address.number(),
                address.neighborhood(),
                address.city(),
                address.zipcode()
        );
    }
}
