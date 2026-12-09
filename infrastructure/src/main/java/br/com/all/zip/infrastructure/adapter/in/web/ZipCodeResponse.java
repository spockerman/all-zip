package br.com.all.zip.infrastructure.adapter.in.web;

import br.com.all.zip.domain.zipcode.LocationPrecision;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;

import java.math.BigDecimal;

public record ZipCodeResponse(
        String zipCode,
        String street,
        String streetDetail,
        String streetSource,
        IdName district,
        Place city,
        StateRef state,
        Integer ddd,
        Location location,
        boolean suspect
) {

    public record IdName(Integer id, String name) {
    }

    public record Place(Integer id, String ibgeCode, String name) {
    }

    public record StateRef(Integer id, String ibgeCode, String initials, String name) {
    }

    public record Location(BigDecimal latitude, BigDecimal longitude, String precision, String source) {
    }

    ZipCodeResponse withLocation(Location newLocation) {
        return new ZipCodeResponse(zipCode, street, streetDetail, streetSource, district, city, state, ddd,
                newLocation, suspect);
    }

    static ZipCodeResponse from(ZipCodeAddress a) {
        return new ZipCodeResponse(
                a.zipCode().formatted(),
                a.street(),
                a.streetDetail(),
                a.streetSource().name(),
                a.district() == null ? null : new IdName(a.district().id(), a.district().name()),
                new Place(a.city().id(), a.city().ibgeCode(), a.city().name()),
                a.state() == null ? null
                        : new StateRef(a.state().id(), a.state().ibgeCode(), a.state().initials(), a.state().name()),
                a.ddd(),
                a.location() == null ? null : new Location(a.location().latitude(), a.location().longitude(),
                        LocationPrecision.ZIP_CODE.name(), a.locationSource().name()),
                a.suspect());
    }
}
