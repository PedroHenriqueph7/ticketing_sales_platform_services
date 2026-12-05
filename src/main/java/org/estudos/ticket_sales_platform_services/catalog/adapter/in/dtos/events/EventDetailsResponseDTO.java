package org.estudos.ticket_sales_platform_services.catalog.adapter.in.dtos.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;


public record EventDetailsResponseDTO(
        UUID id,
        String title,
        String description,
        String status,
        String salesStatus,
        Instant startsAt,
        Instant endsAt,
        String coverImageUrl,
        CategoryResponse category,
        OrganizerResponse organizer,
        LocationResponse location,
        PoliciesResponse policies,
        CurrentBatchResponse currentBatch
) {

    public record CategoryResponse(
            Long id,
            String name
    ) {}

    public record OrganizerResponse(
            String name,
            String document,
            String supportEmail
    ) {}

    public record LocationResponse(
            String venueName,
            String street,
            String number,
            String neighborhood,
            String city,
            String zipcode
    ) {}

    public record PoliciesResponse(
            String ageRating,
            String ageRatingDetails,
            String halfPriceRules,
            String validationRules
    ) {}

    public record CurrentBatchResponse(
            UUID id,
            String name,
            BigDecimal fullPrice,
            BigDecimal halfPrice,
            Integer availableQuantity,
            Instant startsAt,
            Instant endsAt
    ) {}
}
