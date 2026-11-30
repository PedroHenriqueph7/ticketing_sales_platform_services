package org.estudos.ticket_sales_platform_services.catalog.adapter.in.mappers;

import org.estudos.ticket_sales_platform_services.catalog.adapter.in.dtos.events.RegisterEventRequestDTO;
import org.estudos.ticket_sales_platform_services.catalog.adapter.in.dtos.events.EventCardResponseDTO;
import org.estudos.ticket_sales_platform_services.catalog.adapter.in.dtos.events.EventDetailsResponseDTO;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.GetEventDetailsDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.models.Address;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.EventDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.models.EventPolicies;
import org.estudos.ticket_sales_platform_services.catalog.application.core.exceptions.InputObjectInvalidException;
import org.estudos.ticket_sales_platform_services.catalog.application.core.models.EventCard;

public final class EventMapper {

    private EventMapper(){}

    public static EventCardResponseDTO toCardResponse(EventCard event, boolean includeCity) {
        return new EventCardResponseDTO(
                event.id(),
                event.title(),
                event.coverImageUrl(),
                event.startsAt(),
                event.endsAt(),
                includeCity ? event.addressCity() : null,
                event.venueName()
        );
    }

    public static EventDetailsResponseDTO toResponseDetails(GetEventDetailsDomain event) {
        var category = event.category();
        var organizer = event.organizer();
        var location = event.location();
        var policies = event.policies();
        var batch = event.currentBatch();

        return new EventDetailsResponseDTO(
                event.id(),
                event.title(),
                event.description(),
                event.status(),
                event.salesStatus() != null ? event.salesStatus().name() : null,
                event.startsAt(),
                event.endsAt(),
                event.coverImageUrl(),
                category == null ? null
                        : new EventDetailsResponseDTO.CategoryResponse(category.getId(), category.getName()),
                organizer == null ? null
                        : new EventDetailsResponseDTO.OrganizerResponse(
                                organizer.name(), organizer.document(), organizer.supportEmail()),
                location == null ? null
                        : new EventDetailsResponseDTO.LocationResponse(
                                location.venueName(), location.street(), location.number(),
                                location.neighborhood(), location.city(), location.zipcode()),
                policies == null ? null
                        : new EventDetailsResponseDTO.PoliciesResponse(
                                policies.ageRating(), policies.ageRatingDetails(),
                                policies.halfPriceRules(), policies.validationRules()),
                batch == null ? null
                        : new EventDetailsResponseDTO.CurrentBatchResponse(
                                batch.id(), batch.name(), batch.fullPrice(), batch.halfPrice(),
                                batch.availableQuantity(), batch.startsAt(), batch.endsAt())
        );
    }

    public static EventDomain toDomain(RegisterEventRequestDTO eventRequestDTO) {

        if (eventRequestDTO == null) {
            throw new InputObjectInvalidException("Null event registration payload");
        }
        if (eventRequestDTO.address() == null || eventRequestDTO.policies() == null) {
            throw new InputObjectInvalidException("Event address and policies are required");
        }

        return EventDomain.createDraft(
                        eventRequestDTO.producerId(),
                        eventRequestDTO.categoryId(),
                        eventRequestDTO.title(),
                        eventRequestDTO.description(),
                        eventRequestDTO.startsAt(),
                        eventRequestDTO.endsAt(),
                        new Address(
                                eventRequestDTO.address().zipcode(),
                                eventRequestDTO.address().street(),
                                eventRequestDTO.address().number(),
                                eventRequestDTO.address().city(),
                                eventRequestDTO.address().neighborhood()
                        ),
                        eventRequestDTO.venueName(),
                        new EventPolicies(
                                eventRequestDTO.policies().ageRating(),
                                eventRequestDTO.policies().ageRatingDetails(),
                                eventRequestDTO.policies().halfPriceRules(),
                                eventRequestDTO.policies().validationRules()
                        )
        );
    }
}
