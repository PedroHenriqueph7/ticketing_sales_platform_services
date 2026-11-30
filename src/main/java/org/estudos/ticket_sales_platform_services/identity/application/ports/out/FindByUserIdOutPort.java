package org.estudos.ticket_sales_platform_services.identity.application.ports.out;

import org.estudos.ticket_sales_platform_services.identity.application.core.domain.UserDomain;

import java.util.UUID;

public interface FindByUserIdOutPort {

    boolean existsUserByID(UUID id);

    UserDomain findByID(UUID id);
}
