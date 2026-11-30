package org.estudos.ticket_sales_platform_services.identity.application.core.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class UserDomain {

    private UUID id;
    private String name;
    private String email;
    private String role;
    private String documentCpf;
    private String documentCnpj;
    private int age;
}
