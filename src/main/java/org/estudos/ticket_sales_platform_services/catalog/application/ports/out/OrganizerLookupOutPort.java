package org.estudos.ticket_sales_platform_services.catalog.application.ports.out;

import java.util.Optional;
import java.util.UUID;

public interface OrganizerLookupOutPort {

    Optional<OrganizerSnapshot> findByProducerId(UUID producerId);

    record OrganizerSnapshot(String name, String document, String supportEmail) {}
}
