package org.estudos.ticket_sales_platform_services.catalog.application.core.usecases.eventshowcase;

import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.GetEventDetailsDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.core.exceptions.EventNotFoundException;
import org.estudos.ticket_sales_platform_services.catalog.application.core.mappers.GetEventDetailsMapper;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.in.EventByIdInPort;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.EventDetailsOutPort;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;

public class GetEventDetailsUseCase implements EventByIdInPort {

    private final EventDetailsOutPort eventDetailsOutPort;
    private final Clock clock;

    public GetEventDetailsUseCase(EventDetailsOutPort eventDetailsOutPort, Clock clock) {
        this.eventDetailsOutPort = eventDetailsOutPort;
        this.clock = clock;
    }

    @Override
    public GetEventDetailsDomain execute(UUID eventID) {

        OffsetDateTime now = OffsetDateTime.now(clock);

        EventDetailsOutPort.EventRawDetailsSnapshot eventDetails = eventDetailsOutPort.findByEventDetails(eventID, now)
                .orElseThrow(EventNotFoundException::new);

        return GetEventDetailsMapper.toDomain(eventDetails, now);
    }
}
