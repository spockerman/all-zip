package br.com.all.zip.infrastructure.persistence;

import br.com.all.zip.Main;
import br.com.all.zip.domain.address.Address;
import br.com.all.zip.domain.address.AddressRepository;
import br.com.all.zip.infrastructure.PostgisTestcontainer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = Main.class)
@Import(PostgisTestcontainer.class)
@Sql(scripts = "/seed-osasco.sql")
@Transactional
class AddressRepositoryIntegrationTest {

    @Autowired
    private AddressRepository repository;

    @Test
    void findsByIdAndConvertsDdd() {
        var address = repository.findById(44276).orElseThrow();
        assertThat(address.getDdd()).isEqualTo("11");
        assertThat(address.getCityId()).isEqualTo(9924);
    }

    @Test
    void savesUpdatedStreet() {
        var current = repository.findByZipCode("06010-010").orElseThrow();
        repository.save(Address.with(current.getId(), current.getCityId(), current.getCityName(),
                current.getDistrictId(), current.getDistrictName(), "Rua Felipe Antônio",
                current.getPostalCode(), current.getLatitude(), current.getLongitude(), current.getDdd()));

        assertThat(repository.findById(44276).orElseThrow().getAddress()).isEqualTo("Rua Felipe Antônio");
    }

    @Test
    void addressWithoutDistrictKeepsNullDistrict() {
        var address = repository.findByZipCode("06401-010").orElseThrow();
        assertThat(address.getDistrictId()).isNull();
        assertThat(address.getDistrictName()).isNull();
    }
}
