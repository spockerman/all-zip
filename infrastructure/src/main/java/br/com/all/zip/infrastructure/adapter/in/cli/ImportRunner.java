package br.com.all.zip.infrastructure.adapter.in.cli;

import br.com.all.zip.application.addressnumber.port.in.CreateZipCodesFromCnefeUseCase;
import br.com.all.zip.application.addressnumber.port.in.ImportCnefeAddressesUseCase;
import br.com.all.zip.application.city.port.in.ImportMunicipalityCodesUseCase;
import br.com.all.zip.application.zipcode.port.in.ReconcileLegacyStreetsWithViaCepUseCase;
import br.com.all.zip.application.zipcode.port.in.RepairStreetsFromCnefeUseCase;
import br.com.all.zip.infrastructure.adapter.out.cnefe.CnefeCsvReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

/**
 * Roda as importações pedidas por propriedade (all-zip.import.*) e encerra a aplicação.
 * Ordem: municípios do IBGE, logradouros e endereços do CNEFE, CEPs que só existem no CNEFE,
 * ViaCEP para o que sobrar.
 */
@Component
public class ImportRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ImportRunner.class);

    private final ImportProperties properties;
    private final ImportMunicipalityCodesUseCase importMunicipalityCodes;
    private final RepairStreetsFromCnefeUseCase repairStreets;
    private final ReconcileLegacyStreetsWithViaCepUseCase reconcileWithViaCep;
    private final ImportCnefeAddressesUseCase importAddresses;
    private final CreateZipCodesFromCnefeUseCase createZipCodes;
    private final ConfigurableApplicationContext context;
    private final Runnable exit;

    @Autowired
    public ImportRunner(ImportProperties properties, ImportMunicipalityCodesUseCase importMunicipalityCodes,
                        RepairStreetsFromCnefeUseCase repairStreets,
                        ReconcileLegacyStreetsWithViaCepUseCase reconcileWithViaCep,
                        ImportCnefeAddressesUseCase importAddresses, CreateZipCodesFromCnefeUseCase createZipCodes,
                        ConfigurableApplicationContext context) {
        this(properties, importMunicipalityCodes, repairStreets, reconcileWithViaCep, importAddresses, createZipCodes,
                context,
                () -> System.exit(SpringApplication.exit(context, () -> 0)));
    }

    ImportRunner(ImportProperties properties, ImportMunicipalityCodesUseCase importMunicipalityCodes,
                 RepairStreetsFromCnefeUseCase repairStreets,
                 ReconcileLegacyStreetsWithViaCepUseCase reconcileWithViaCep,
                 ImportCnefeAddressesUseCase importAddresses, CreateZipCodesFromCnefeUseCase createZipCodes,
                 ConfigurableApplicationContext context, Runnable exit) {
        this.properties = properties;
        this.importMunicipalityCodes = importMunicipalityCodes;
        this.repairStreets = repairStreets;
        this.reconcileWithViaCep = reconcileWithViaCep;
        this.importAddresses = importAddresses;
        this.createZipCodes = createZipCodes;
        this.context = context;
        this.exit = exit;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.anyRequested()) {
            return;
        }
        if (properties.ibgeMunicipalities()) {
            var report = importMunicipalityCodes.importCodes();
            log.info("IBGE: {} municípios, {} cidades ligadas, {} municípios sem cidade na base",
                    report.municipalities(), report.matched(), report.municipalitiesWithoutCity().size());
            report.municipalitiesWithoutCity().forEach(m -> log.info("IBGE sem cidade na base: {}", m));
        }
        var reader = new CnefeCsvReader(properties.cnefeCharset());
        for (var file : properties.cnefeFiles()) {
            log.info("CNEFE: lendo {}", file);
            try (var records = reader.read(file)) {
                var report = repairStreets.repair(records);
                log.info("CNEFE {}: {} CEPs no arquivo, {} fora da base, {} já corrigidos, {} confirmados, "
                                + "{} completados, {} sem nome compatível", file.getFileName(),
                        report.zipCodesInFile(), report.notInBase(), report.alreadyFixed(), report.confirmed(),
                        report.fixed(), report.noMatch());
            }
            if (properties.cnefeAddresses()) {
                try (var addresses = reader.readAddresses(file)) {
                    var report = importAddresses.importAddresses(addresses);
                    log.info("CNEFE {}: {} endereços gravados, {} com ponto do imóvel, {} com número",
                            file.getFileName(), report.saved(), report.atBuilding(), report.withNumber());
                }
            }
        }
        if (properties.createZipCodesFromCnefe()) {
            var report = createZipCodes.createMissingZipCodes();
            log.info("CNEFE: {} CEPs fora da base, {} criados, {} sem cidade ligada, {} sem logradouro",
                    report.missing(), report.created(), report.withoutCity(), report.withoutStreet());
        }
        if (properties.viacepLimit() > 0) {
            var report = reconcileWithViaCep.reconcile(properties.viacepLimit());
            log.info("ViaCEP: {} consultados, {} atualizados, {} confirmados, {} desconhecidos, {} sem resposta",
                    report.checked(), report.updated(), report.confirmed(), report.unknown(), report.failed());
        }
        log.info("Importação concluída; encerrando.");
        if (context.isActive()) {
            exit.run();
        }
    }
}
