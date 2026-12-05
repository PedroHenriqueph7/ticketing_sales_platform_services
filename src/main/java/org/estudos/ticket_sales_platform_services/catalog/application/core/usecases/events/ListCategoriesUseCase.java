package org.estudos.ticket_sales_platform_services.catalog.application.core.usecases.events;

import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.CategoryDomain;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.in.ListCategoriesInPort;
import org.estudos.ticket_sales_platform_services.catalog.application.ports.out.ListCategoriesOutPort;

import java.util.List;

public class ListCategoriesUseCase implements ListCategoriesInPort {

    private final ListCategoriesOutPort listCategoriesOutPort;

    public ListCategoriesUseCase(ListCategoriesOutPort listCategoriesOutPort) {
        this.listCategoriesOutPort = listCategoriesOutPort;
    }

    @Override
    public List<CategoryDomain> execute() {
        return listCategoriesOutPort.findAll();
    }
}
