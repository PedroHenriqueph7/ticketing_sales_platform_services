package org.estudos.ticket_sales_platform_services.catalog.application.core.domain;

import lombok.Getter;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.enums.SalesStatus;
import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.models.EventPolicies;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public record GetEventDetailsDomain(
        UUID id,
        String title,
        String description,
        String status,
        SalesStatus salesStatus,
        Instant startsAt,
        Instant endsAt,
        String coverImageUrl,
        CategoryDomain category,
        Organizer organizer,
        Location location,
        EventPolicies policies,
        CurrentBatch currentBatch
) {

    public static GetEventDetailsDomain create(
            UUID id,
            String title,
            String description,
            String status,
            Instant startsAt,
            Instant endsAt,
            String coverImageUrl,
            CategoryDomain category,
            Organizer organizer,
            Location location,
            EventPolicies policies,
            Optional<TicketBatchDomain> currentBatch,
            OffsetDateTime now
    ) {
        boolean hasHalfPrice = policies != null
                && policies.halfPriceRules() != null
                && !policies.halfPriceRules().isBlank();

        return currentBatch
                .map(batch -> {
                    SalesStatus salesStatus = !now.isBefore(batch.getStartsAt()) && !now.isAfter(batch.getEndsAt())
                            ? SalesStatus.ON_SALE
                            : SalesStatus.COMING_SOON;

                    CurrentBatch mappedBatch = new CurrentBatch(
                            batch.getId(),
                            batch.getName(),
                            batch.getFullPrice(),
                            batch.addAHalfPriceTicket(hasHalfPrice),
                            batch.getAvailableQuantity(),
                            batch.getStartsAt().toInstant(),
                            batch.getEndsAt().toInstant()
                    );

                    return new GetEventDetailsDomain(
                            id, title, description, status, salesStatus,
                            startsAt, endsAt, coverImageUrl, category, organizer, location, policies,
                            mappedBatch
                    );
                })
                .orElseGet(() -> new GetEventDetailsDomain(
                        id, title, description, status, SalesStatus.UNAVAILABLE,
                        startsAt, endsAt, coverImageUrl, category, organizer, location, policies,
                        null
                ));
    }

    public record Organizer(String name, String document, String supportEmail) {}

    public record Location(
            String venueName,
            String street,
            String number,
            String neighborhood,
            String city,
            String zipcode
    ) {}

    public record CurrentBatch(
            UUID id,
            String name,
            BigDecimal fullPrice,
            BigDecimal halfPrice,
            Integer availableQuantity,
            Instant startsAt,
            Instant endsAt
    ) {}
}
