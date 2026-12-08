package br.com.all.zip.infrastructure.adapter.in.cli;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.List;

/**
 * Importações pedidas na linha de comando. Ver README.
 *
 * @param ibgeMunicipalities preenche o código IBGE das cidades pela API do IBGE
 * @param cnefeFiles         arquivos do CNEFE (CSV ou ZIP): corrigem os logradouros e carregam os endereços
 * @param cnefeAddresses     carrega os endereços por número dos arquivos do CNEFE (padrão: sim)
 * @param cnefeCharset       codificação dos arquivos do CNEFE
 * @param viacepLimit        quantos CEPs ainda com logradouro antigo consultar no ViaCEP
 */
@ConfigurationProperties("all-zip.import")
public record ImportProperties(boolean ibgeMunicipalities, List<Path> cnefeFiles, Boolean cnefeAddresses,
                               Charset cnefeCharset, int viacepLimit) {

    public ImportProperties {
        cnefeFiles = cnefeFiles == null ? List.of() : List.copyOf(cnefeFiles);
        cnefeAddresses = cnefeAddresses == null || cnefeAddresses;
        cnefeCharset = cnefeCharset == null ? Charset.forName("UTF-8") : cnefeCharset;
    }

    public boolean anyRequested() {
        return ibgeMunicipalities || !cnefeFiles.isEmpty() || viacepLimit > 0;
    }
}
