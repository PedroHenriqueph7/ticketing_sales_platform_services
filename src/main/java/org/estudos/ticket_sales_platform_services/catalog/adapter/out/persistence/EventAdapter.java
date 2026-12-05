package org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence;

import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.repository.TicketBatchRepository;
import org.estudos.ticket_sales_platform_services.catalog.application.core.models.EventCard;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.entities.CategoryEntity;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.entities.EventEntity;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.mappers.EventMapper;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.mappers.EventDetailsMapper;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.repository.CategoryRepository;
import org.estudos.ticket_sales_platform_services.catalog.adapter.out.persistence.repository.EventRepository;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.EventDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.EventDetailsOutPort;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.EventOutPort;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.OrganizerLookupOutPort;
import org.estudos.ticket_sales_platform_services.catalog.config.cacheconfig.RedisCacheConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Component
public class EventAdapter implements EventOutPort, EventDetailsOutPort {

    private static final Logger log = LoggerFactory.getLogger(EventAdapter.class);

    private final EventRepository repository;
    private final CategoryRepository categoryRepository;
    private final OrganizerLookupOutPort organizerLookupApi;
    private final TicketBatchRepository batchRepository;

    public EventAdapter(EventRepository repository, CategoryRepository categoryRepository, OrganizerLookupOutPort organizerLookupApi, TicketBatchRepository batchRepository) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
        this.organizerLookupApi = organizerLookupApi;
        this.batchRepository = batchRepository;
    }

    @Transactional
    @Override
    public UUID register(EventDomain eventDomain) {

        CategoryEntity categoryProxy = categoryRepository.getReferenceById(eventDomain.getCategoryId());

        log.debug("Convertendo EventDomain para EventEntity: categoryId={}", eventDomain.getCategoryId());
        EventEntity eventEntity = EventMapper.toNewEntity(eventDomain, categoryProxy);

        repository.save(eventEntity);

        log.info("Evento persistido com sucesso no banco de dados: eventId={}", eventEntity.getId());

        return eventEntity.getId();
    }

    @Transactional(readOnly = true)
    @Override
    public Optional<EventDomain> findByEventId(UUID id) {

        return repository.findById(id).map(EventMapper::toDomain);
    }

    @Override
    public Optional<EventDomain> findByIdWithLock(UUID eventId) {
        return repository.findByIdWithLock(eventId).map(EventMapper::toDomain);
    }

    @Override
    public Page<EventCard> listCardEvents(String city, Long categoryId, String q, Pageable pageable) {
        log.debug("Consultando eventos da vitrine no banco de dados");
        String normalizedCity = city == null ? null : city.toLowerCase(Locale.ROOT);
        return repository.findPublishedEventsForCatalog(normalizedCity, categoryId, q, pageable);
    }

    @Transactional
    @Override
    public void update(EventDomain eventDomain) {

        CategoryEntity categoryProxy = categoryRepository.getReferenceById(eventDomain.getCategoryId());

        EventEntity entity = EventMapper.toExistingEntity(eventDomain, categoryProxy);

        repository.save(entity);
    }

    @Transactional(readOnly = true)
    @Override
    @Cacheable(value = RedisCacheConfig.EVENT_DETAILS_CACHE, key = "#eventId", sync = true)
    public Optional<EventDetailsOutPort.EventRawDetailsSnapshot> findByEventDetails(UUID eventId, OffsetDateTime now) {

        return repository.findByIdWithCategory(eventId)
                .map(event -> {
                    var organizer = organizerLookupApi.findByProducerId(event.getProducerId())
                            .orElseThrow(() -> new IllegalStateException("Organizador não encontrado"));
                    var batch = batchRepository.findFirstByEventEntityIdAndAvailableQuantityGreaterThanAndEndsAtAfterOrderByStartsAtAscIdAsc(
                            eventId, 0, now);

                    return EventDetailsMapper.toSnapshot(event, organizer, batch);
                });
    }
}
