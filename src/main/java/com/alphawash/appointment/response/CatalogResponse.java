package com.alphawash.appointment.response;

import com.alphawash.entity.ServiceCatalog;
import java.math.BigDecimal;

public record CatalogResponse(
        String code, String serviceCode, String serviceName, String size, BigDecimal price, String duration) {
    public static CatalogResponse from(ServiceCatalog c) {
        return new CatalogResponse(
                c.getCode(),
                c.getService().getCode(),
                c.getService().getServiceName(),
                c.getSize() == null ? null : c.getSize().getValue(),
                c.getPrice(),
                c.getService().getDuration());
    }
}
