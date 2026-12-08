package br.com.all.zip.infrastructure.configuration;

import br.com.all.zip.application.addressnumber.AddressNumberApplicationService;
import br.com.all.zip.application.addresspoint.AddressPointApplicationService;
import br.com.all.zip.application.geocoding.GeocodingApplicationService;
import br.com.all.zip.application.city.CityApplicationService;
import br.com.all.zip.application.state.StateApplicationService;
import br.com.all.zip.application.zipcode.Pause;
import br.com.all.zip.application.zipcode.ZipCodeApplicationService;
import br.com.all.zip.domain.addressnumber.AddressNumberRepository;
import br.com.all.zip.domain.addresspoint.AddressPointRepository;
import br.com.all.zip.domain.cities.CityRepository;
import br.com.all.zip.domain.cities.MunicipalityCatalogPort;
import br.com.all.zip.domain.states.StateRepository;
import br.com.all.zip.domain.viaCep.ViaCepLookupPort;
import br.com.all.zip.domain.zipcode.StreetNameRepair;
import br.com.all.zip.domain.zipcode.StreetReconciliationPolicy;
import br.com.all.zip.domain.zipcode.ZipCodeRepository;
import br.com.all.zip.infrastructure.adapter.in.cli.ImportProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Composition root: domínio e aplicação não conhecem o Spring.
 */
@Configuration
@EnableConfigurationProperties(ImportProperties.class)
public class ApplicationConfig {

    @Bean
    public ZipCodeApplicationService zipCodeApplicationService(ZipCodeRepository repository, ViaCepLookupPort viaCep,
                                                               @Value("${all-zip.viacep.batch-pause}") Duration pause) {
        return new ZipCodeApplicationService(repository, viaCep, new StreetReconciliationPolicy(),
                new StreetNameRepair(), sleeper(pause));
    }

    @Bean
    public CityApplicationService cityApplicationService(CityRepository repository, MunicipalityCatalogPort catalog) {
        return new CityApplicationService(repository, catalog);
    }

    @Bean
    public StateApplicationService stateApplicationService(StateRepository repository) {
        return new StateApplicationService(repository);
    }

    @Bean
    public AddressPointApplicationService addressPointApplicationService(AddressPointRepository repository,
                                                                         ZipCodeRepository zipCodes) {
        return new AddressPointApplicationService(repository, zipCodes);
    }

    @Bean
    public AddressNumberApplicationService addressNumberApplicationService(AddressNumberRepository repository,
                                                                           ZipCodeRepository zipCodes) {
        return new AddressNumberApplicationService(repository, zipCodes, new StreetNameRepair());
    }

    @Bean
    public GeocodingApplicationService geocodingApplicationService(ZipCodeRepository zipCodes,
                                                                   AddressNumberRepository addressNumbers,
                                                                   AddressPointRepository addressPoints) {
        return new GeocodingApplicationService(zipCodes, addressNumbers, addressPoints);
    }

    static Pause sleeper(Duration pause) {
        return () -> {
            try {
                Thread.sleep(pause);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };
    }
}
