package org.estudos.ticket_sales_platform_services.catalog.adapter.out;

import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.CheckProducerExistsOutPort;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.EventDetailsOutPort;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.OrganizerLookupOutPort;
import org.estudos.ticket_sales_platform_services.identity.api.CheckUserExistsInPort;
import org.estudos.ticket_sales_platform_services.identity.api.FindByProducerIdInPort;
import org.estudos.ticket_sales_platform_services.identity.api.OrganizerDetailsOutPut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class IdentityModuleAdapter implements CheckProducerExistsOutPort, OrganizerLookupOutPort {

    private static final Logger log = LoggerFactory.getLogger(IdentityModuleAdapter.class);

    private final CheckUserExistsInPort checkUserExistsInPort;
    private final FindByProducerIdInPort findByProducerIdInPort;

    public IdentityModuleAdapter(CheckUserExistsInPort checkUserExistsInPort, FindByProducerIdInPort findByProducerIdInPort) {
        this.checkUserExistsInPort = checkUserExistsInPort;
        this.findByProducerIdInPort = findByProducerIdInPort;
    }

    @Override
    public boolean existsByProducerId(UUID id) {
        log.debug("Verificando existência de produtor via módulo identity: producerId={}", id);
        boolean exists = checkUserExistsInPort.existsByUserId(id);
        log.debug("Resultado da verificação de existência de produtor: producerId={}, exists={}", id, exists);
        return exists;
    }

    @Override
    public Optional<OrganizerSnapshot> findByProducerId(UUID producerId) {

        OrganizerDetailsOutPut organizer = findByProducerIdInPort.findByProducerId(producerId);

        return Optional.of(new OrganizerSnapshot(organizer.name(), organizer.document(), organizer.supportEmail()));
    }
}
