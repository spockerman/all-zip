package br.com.all.zip.infrastructure.persistence;

import br.com.all.zip.Main;
import br.com.all.zip.domain.AddressPoint.AddressPoint;
import br.com.all.zip.domain.cities.City;
import br.com.all.zip.domain.states.State;
import br.com.all.zip.infrastructure.PostgisTestcontainer;
import br.com.all.zip.infrastructure.adpter.outbound.persistence.entity.JpaDistrictEntity;
import br.com.all.zip.infrastructure.adpter.outbound.persistence.mapper.AddressPointMapper;
import br.com.all.zip.infrastructure.adpter.outbound.persistence.mapper.CityMapper;
import br.com.all.zip.infrastructure.adpter.outbound.persistence.mapper.StateMapper;
import br.com.all.zip.infrastructure.adpter.outbound.persistence.repository.JpaAddressPointRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = Main.class)
@Import(PostgisTestcontainer.class)
@Sql(scripts = "/seed-osasco.sql")
@Transactional
class PersistenceMapperIntegrationTest {

    @Autowired
    private CityMapper cityMapper;

    @Autowired
    private AddressPointMapper addressPointMapper;

    @Autowired
    private JpaAddressPointRepository addressPoints;

    @Autowired
    private EntityManager entityManager;

    @Test
    void stateRoundTrip() {
        var entity = new StateMapper().toEntity(State.with(26, "São Paulo", "SP"));
        assertThat(StateMapper.toDomain(entity))
                .extracting(State::getId, State::getName, State::getInitials)
                .containsExactly(26, "São Paulo", "SP");
    }

    @Test
    void cityRoundTripWithAndWithoutState() {
        var withState = cityMapper.toEntity(City.with(9924, "Osasco", 26, "São Paulo", "osasco"));
        assertThat(withState.getState().getId()).isEqualTo(26);
        assertThat(CityMapper.toDomain(withState).getSlug()).isEqualTo("osasco");

        var withoutState = cityMapper.toEntity(City.with(1, "Sem UF", null, null, "sem-uf"));
        assertThat(withoutState.getState()).isNull();
        assertThat(CityMapper.toDomain(withoutState).getStateId()).isNull();
        assertThat(CityMapper.toDomain(null)).isNull();
    }

    @Test
    void addressPointRoundTripThroughDatabase() {
        var now = new Date();
        var entity = addressPointMapper.toEntity(AddressPoint.with(null, 44276, "120", "Casa 2", "portão azul",
                "06010-010", "-23.529856", "-46.775200", now, now));
        var saved = addressPoints.saveAndFlush(entity);
        entityManager.clear();

        var point = addressPointMapper.toDomain(addressPoints.findById(saved.getId()).orElseThrow());

        assertThat(point.getAddressId()).isEqualTo(44276);
        assertThat(point.getNumber()).isEqualTo("120");
        assertThat(point.getComplement()).isEqualTo("Casa 2");
        assertThat(point.getReferenceNote()).isEqualTo("portão azul");
        assertThat(point.getPostalCode()).isEqualTo("06010-010");
        assertThat(point.getLatitude()).isEqualTo("-23.529856");
        assertThat(point.getLongitude()).isEqualTo("-46.775200");
        assertThat(point.getCreatedAt()).isNotNull();
        assertThat(point.getUpdatedAt()).isNotNull();
    }

    @Test
    void addressPointMapperHandlesNullsAndBlankCoordinates() {
        assertThat(addressPointMapper.toEntity(null)).isNull();
        assertThat(addressPointMapper.toDomain(null)).isNull();
        var entity = addressPointMapper.toEntity(AddressPoint.with(null, null, "1", null, null,
                "06010-010", " ", null, null, null));
        assertThat(entity.getAddress()).isNull();
        assertThat(entity.getLatitude()).isNull();
        assertThat(addressPointMapper.toDomain(entity).getAddressId()).isNull();
    }

    @Test
    void districtEntityExposesCityAndSlug() {
        var district = entityManager.find(JpaDistrictEntity.class, 39452);
        assertThat(district.getName()).isEqualTo("Centro");
        assertThat(district.getSlug()).isEqualTo("centro");
        assertThat(district.getCity().getName()).isEqualTo("Osasco");
    }
}
