package org.estudos.ticket_sales_platform_services.identity.application.core.usecases;

import org.estudos.ticket_sales_platform_services.identity.api.FindByProducerIdInPort;
import org.estudos.ticket_sales_platform_services.identity.api.OrganizerDetailsOutPut;
import org.estudos.ticket_sales_platform_services.identity.application.core.domain.UserDomain;
import org.estudos.ticket_sales_platform_services.identity.application.ports.out.FindByUserIdOutPort;

import java.util.UUID;

public class FindByUserIdUseCase implements FindByProducerIdInPort {

    private final FindByUserIdOutPort findByUserIdOutPort;

    public FindByUserIdUseCase(FindByUserIdOutPort findByUserIdOutPort) {
        this.findByUserIdOutPort = findByUserIdOutPort;
    }

    @Override
    public OrganizerDetailsOutPut findByProducerId(UUID producerId) {

        UserDomain producer = findByUserIdOutPort.findByID(producerId);

        return new OrganizerDetailsOutPut(producer.getName(), producer.getDocumentCnpj(), producer.getEmail());
    }
}
