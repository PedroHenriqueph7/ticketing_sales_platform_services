package org.estudos.ticket_sales_platform_services.catalog.application.core.usecases.eventshowcase;

import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.EventDetailsOutPort;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class GetEventDetailsUseCaseTest {

    @Test
    void passesClockTimeToDetailsPort() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC);
        EventDetailsOutPort outPort = mock(EventDetailsOutPort.class);
        UUID eventId = UUID.randomUUID();

        new GetEventDetailsUseCase(outPort, clock).execute(eventId);

        verify(outPort).findByEventDetails(eventId, OffsetDateTime.now(clock));
    }
}
