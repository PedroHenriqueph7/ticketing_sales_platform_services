package org.estudos.ticket_sales_platform_services.identity.api;

import java.util.UUID;

public interface CheckUserExistsInPort {

    boolean existsByUserId(UUID id);
}
