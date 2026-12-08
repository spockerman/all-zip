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
 * @param cnefeZipCodes      cria os CEPs que só existem nos endereços do CNEFE. Sem valor: roda depois de
 *                           carregar endereços do CNEFE. {@code true}: roda mesmo sem arquivos (usa os
 *                           endereços já carregados). {@code false}: nunca
 */
@ConfigurationProperties("all-zip.import")
public record ImportProperties(boolean ibgeMunicipalities, List<Path> cnefeFiles, Boolean cnefeAddresses,
                               Charset cnefeCharset, int viacepLimit, Boolean cnefeZipCodes) {

    public ImportProperties {
        cnefeFiles = cnefeFiles == null ? List.of() : List.copyOf(cnefeFiles);
        cnefeAddresses = cnefeAddresses == null || cnefeAddresses;
        cnefeCharset = cnefeCharset == null ? Charset.forName("UTF-8") : cnefeCharset;
    }

    public boolean anyRequested() {
        return ibgeMunicipalities || !cnefeFiles.isEmpty() || viacepLimit > 0 || Boolean.TRUE.equals(cnefeZipCodes);
    }

    /** Criar os CEPs do CNEFE nesta execução? */
    public boolean createZipCodesFromCnefe() {
        if (cnefeZipCodes != null) {
            return cnefeZipCodes;
        }
        return cnefeAddresses && !cnefeFiles.isEmpty();
    }
}
