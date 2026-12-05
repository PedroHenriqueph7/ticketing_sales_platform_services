package org.estudos.ticket_sales_platform_services.identity.adapter.out;

import org.estudos.ticket_sales_platform_services.identity.adapter.out.persistence.repository.UserRepository;
import org.estudos.ticket_sales_platform_services.identity.application.core.domain.UserDomain;
import org.estudos.ticket_sales_platform_services.identity.application.core.exceptions.UserNotFoundException;
import org.estudos.ticket_sales_platform_services.identity.application.ports.out.FindByUserIdOutPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
public class UserAdapter implements FindByUserIdOutPort {

    private final UserRepository repository;

    public UserAdapter(UserRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    @Override
    public boolean existsUserByID(UUID id) {
        return repository.existsById(id);
    }

    @Transactional(readOnly = true)
    @Override
    public UserDomain findByID(UUID id) {
        return repository.findById(id).map(userEntity -> new UserDomain(
                userEntity.getId(), userEntity.getName(),
                userEntity.getEmail(), userEntity.getRole(),
                userEntity.getDocumentCpf(), userEntity.getDocumentCnpj(), userEntity.getAge()
        )).orElseThrow(UserNotFoundException::new);
    }
}
