package org.estudos.ticket_sales_platform_services.catalog.application.core.usecases.eventshowcase;

import org.estudos.ticket_sales_platform_services.catalog.application.core.exceptions.EventNotFoundException;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.EventDetailsOutPort;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GetEventDetailsUseCaseTest {

    @Test
    void passesClockTimeToDetailsPortAndThrowsWhenEventIsMissing() {
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC);
        EventDetailsOutPort outPort = mock(EventDetailsOutPort.class);
        UUID eventId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now(clock);
        when(outPort.findByEventDetails(eventId, now)).thenReturn(Optional.empty());

        assertThrows(EventNotFoundException.class,
                () -> new GetEventDetailsUseCase(outPort, clock).execute(eventId));

        verify(outPort).findByEventDetails(eventId, now);
    }
}
