package org.estudos.ticket_sales_platform_services.catalog.adapter.out;

import jakarta.persistence.EntityNotFoundException;
import org.estudos.ticket_sales_platform_services.catalog.EventRegistrationFixtures;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.EventAdapter;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.entities.CategoryEntity;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.entities.EventEntity;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.entities.TicketBatchEntity;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.mappers.EventMapper;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.repository.CategoryRepository;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.repository.EventRepository;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.repository.TicketBatchRepository;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.EventDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.enums.EventStatus;
import org.estudos.ticket_sales_platform_services.catalog.application.core.models.EventCard;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.OrganizerLookupOutPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
@ExtendWith(MockitoExtension.class)
class EventAdapterTest {

    @Mock
    private EventRepository eventRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private OrganizerLookupOutPort organizerLookup;
    @Mock
    private TicketBatchRepository batchRepository;
    private final OffsetDateTime now = OffsetDateTime.parse("2026-01-01T10:00:00Z");
    @InjectMocks
    private EventAdapter adapter;

    @Test
    void listCardEventsDelegatesFiltersAndPagination() {
        Long categoryId = 42L;
        PageRequest pageable = PageRequest.of(1, 12);
        Page<EventCard> expected = Page.empty(pageable);
        when(eventRepository.findPublishedEventsForCatalog("são paulo", categoryId, "festival", pageable)).thenReturn(expected);

        assertSame(expected, adapter.listCardEvents("São Paulo", categoryId, "festival", pageable));
        verify(eventRepository).findPublishedEventsForCatalog("são paulo", categoryId, "festival", pageable);
    }

    @Test
    void registerAssignsCategoryProxyPersistsAndReturnsGeneratedId() {
        EventDomain domain = EventRegistrationFixtures.validDraft();
        CategoryEntity categoryProxy = org.mockito.Mockito.mock(CategoryEntity.class);
        UUID generatedId = UUID.randomUUID();
        when(categoryRepository.getReferenceById(domain.getCategoryId())).thenReturn(categoryProxy);
        when(eventRepository.save(any(EventEntity.class))).thenAnswer(invocation -> {
            EventEntity entity = invocation.getArgument(0);
            ReflectionTestUtils.setField(entity, "id", generatedId);
            return entity;
        });
        UUID result = adapter.register(domain);
        ArgumentCaptor<EventEntity> captor = ArgumentCaptor.forClass(EventEntity.class);
        verify(eventRepository).save(captor.capture());
        assertSame(categoryProxy, captor.getValue().getCategory());
        assertEquals(EventStatus.DRAFT, captor.getValue().getStatus());
        assertEquals(generatedId, result);
    }

    @Test
    void registerDoesNotPersistWhenCategoryReferenceCannotBeResolved() {
        EventDomain domain = EventRegistrationFixtures.validDraft();
        when(categoryRepository.getReferenceById(domain.getCategoryId()))
                .thenThrow(new EntityNotFoundException("Category not found"));
        assertThrows(EntityNotFoundException.class, () -> adapter.register(domain));
        verify(eventRepository, never()).save(any());
    }

    @Test
    void findByEventDetailsMapsEventCategoryOrganizerAndSelectedBatch() {
        EventDomain domain = EventRegistrationFixtures.validDraft();
        UUID eventId = UUID.randomUUID();
        CategoryEntity category = org.mockito.Mockito.mock(CategoryEntity.class);
        when(category.getId()).thenReturn(domain.getCategoryId());
        when(category.getName()).thenReturn("Música");
        EventEntity event = EventMapper.toExistingEntity(domain, category);
        ReflectionTestUtils.setField(event, "id", eventId);
        var organizer = new OrganizerLookupOutPort.OrganizerSnapshot("Organizador", "123", "test@example.com");
        TicketBatchEntity batch = new TicketBatchEntity(UUID.randomUUID(), event, "Segundo",
                BigDecimal.ONE, 10, 5, domain.getStartsAt(), domain.getEndsAt());
        when(eventRepository.findByIdWithCategory(eventId)).thenReturn(Optional.of(event));
        when(organizerLookup.findByProducerId(domain.getProducerId())).thenReturn(Optional.of(organizer));
        when(batchRepository.findFirstByEventEntityIdAndAvailableQuantityGreaterThanAndEndsAtAfterOrderByStartsAtAscIdAsc(
                eventId, 0, now)).thenReturn(Optional.of(batch));

        var snapshot = adapter.findByEventDetails(eventId, now).orElseThrow();

        assertEquals(eventId, snapshot.eventDomain().getId());
        assertEquals(domain.getTitle(), snapshot.eventDomain().getTitle());
        assertEquals(domain.getAddress(), snapshot.eventDomain().getAddress());
        assertEquals(domain.getVenueName(), snapshot.eventDomain().getVenueName());
        assertEquals(domain.getEventPolicies(), snapshot.eventDomain().getEventPolicies());
        assertEquals(domain.getCategoryId(), snapshot.category().getId());
        assertEquals("Música", snapshot.category().getName());
        assertEquals(organizer, snapshot.organizer());
        var mappedBatch = snapshot.batch().orElseThrow();
        assertEquals(batch.getId(), mappedBatch.getId());
        assertEquals(5, mappedBatch.getAvailableQuantity());
        assertEquals(eventId, mappedBatch.getEventId());
    }

    @Test
    void findByEventDetailsReturnsEmptyWhenEventIsMissing() {
        UUID eventId = UUID.randomUUID();
        when(eventRepository.findByIdWithCategory(eventId)).thenReturn(Optional.empty());

        assertTrue(adapter.findByEventDetails(eventId, now).isEmpty());
        verify(organizerLookup, never()).findByProducerId(any());
        verify(batchRepository, never()).findFirstByEventEntityIdAndAvailableQuantityGreaterThanAndEndsAtAfterOrderByStartsAtAscIdAsc(any(), org.mockito.ArgumentMatchers.anyInt(), any());
    }

    @Test
    void findByEventDetailsAllowsAnEventWithoutBatches() {
        EventDomain domain = EventRegistrationFixtures.validDraft();
        UUID eventId = UUID.randomUUID();
        CategoryEntity category = org.mockito.Mockito.mock(CategoryEntity.class);
        when(category.getId()).thenReturn(domain.getCategoryId());
        EventEntity event = EventMapper.toExistingEntity(domain, category);
        when(eventRepository.findByIdWithCategory(eventId)).thenReturn(Optional.of(event));
        when(organizerLookup.findByProducerId(domain.getProducerId()))
                .thenReturn(Optional.of(new OrganizerLookupOutPort.OrganizerSnapshot("Nome", "123", "test@example.com")));
        when(batchRepository.findFirstByEventEntityIdAndAvailableQuantityGreaterThanAndEndsAtAfterOrderByStartsAtAscIdAsc(
                eventId, 0, now)).thenReturn(Optional.empty());

        assertTrue(adapter.findByEventDetails(eventId, now).orElseThrow().batch().isEmpty());
    }

    @Test
    void findByEventDetailsFailsWhenOrganizerIsMissing() {
        UUID eventId = UUID.randomUUID();
        EventEntity event = org.mockito.Mockito.mock(EventEntity.class);
        UUID producerId = UUID.randomUUID();
        when(event.getProducerId()).thenReturn(producerId);
        when(eventRepository.findByIdWithCategory(eventId)).thenReturn(Optional.of(event));
        when(organizerLookup.findByProducerId(producerId)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> adapter.findByEventDetails(eventId, now));
        verify(batchRepository, never()).findFirstByEventEntityIdAndAvailableQuantityGreaterThanAndEndsAtAfterOrderByStartsAtAscIdAsc(any(), org.mockito.ArgumentMatchers.anyInt(), any());
    }
}