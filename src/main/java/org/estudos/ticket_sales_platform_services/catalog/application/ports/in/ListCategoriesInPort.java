package org.estudos.ticket_sales_platform_services.catalog.application.ports.in;

import org.estudos.ticket_sales_platform_services.catalog.application.core.domain.CategoryDomain;

import java.util.List;

public interface ListCategoriesInPort {

    List<CategoryDomain> execute();
}
