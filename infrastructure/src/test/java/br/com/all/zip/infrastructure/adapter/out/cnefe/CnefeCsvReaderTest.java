package br.com.all.zip.infrastructure.adapter.out.cnefe;

import br.com.all.zip.application.zipcode.CnefeStreetRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CnefeCsvReaderTest {

    private static final String CSV = """
            ﻿COD_UNICO_ENDERECO;CEP;NOM_TIPO_SEGLOGR;NOM_TITULO_SEGLOGR;NOM_SEGLOGR;NUM_ENDERECO
            1;06010030;RUA;;ANTÔNIO AGÚ;10
            2;01001000;PRAÇA;;DA SÉ;1
            3;20040002;AVENIDA;PRESIDENTE;"VARGAS; CENTRO";5
            4;99999999
            """;

    @TempDir
    Path dir;

    private final CnefeCsvReader reader = new CnefeCsvReader(StandardCharsets.UTF_8);

    @Test
    void readsCsvJoiningTypeTitleAndName() throws IOException {
        var file = Files.writeString(dir.resolve("SP.csv"), CSV);

        try (var records = reader.read(file)) {
            assertThat(records.toList()).containsExactly(
                    new CnefeStreetRecord("06010030", "RUA ANTÔNIO AGÚ"),
                    new CnefeStreetRecord("01001000", "PRAÇA DA SÉ"),
                    new CnefeStreetRecord("20040002", "AVENIDA PRESIDENTE VARGAS; CENTRO"));
        }
    }

    @Test
    void readsCsvInsideZip() throws IOException {
        var file = dir.resolve("SP.zip");
        try (var zip = new ZipOutputStream(Files.newOutputStream(file))) {
            zip.putNextEntry(new ZipEntry("docs/"));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("leia-me.txt"));
            zip.write("x".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("35_SP.csv"));
            zip.write(CSV.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }

        try (var records = reader.read(file)) {
            assertThat(records).hasSize(3);
        }
    }

    @Test
    void zipWithoutCsvIsRejected() throws IOException {
        var file = dir.resolve("vazio.zip");
        try (var zip = new ZipOutputStream(Files.newOutputStream(file))) {
            zip.putNextEntry(new ZipEntry("leia-me.txt"));
            zip.closeEntry();
        }

        assertThatThrownBy(() -> reader.read(file)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void readsOtherCharsets() throws IOException {
        var latin1 = Charset.forName("ISO-8859-1");
        var file = Files.write(dir.resolve("RJ.csv"),
                "cep;nom_seglogr\n20040002;RUA SÃO JOSÉ\n".getBytes(latin1));

        try (var records = new CnefeCsvReader(latin1).read(file)) {
            assertThat(records.toList()).containsExactly(new CnefeStreetRecord("20040002", "RUA SÃO JOSÉ"));
        }
    }

    @Test
    void missingColumnIsRejected() throws IOException {
        var file = Files.writeString(dir.resolve("x.csv"), "CEP;OUTRA\n1;2\n");

        assertThatThrownBy(() -> reader.read(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("NOM_SEGLOGR");
    }

    @Test
    void emptyFileGivesNothing() throws IOException {
        var file = Files.writeString(dir.resolve("vazio.csv"), "");

        try (var records = reader.read(file)) {
            assertThat(records).isEmpty();
        }
    }

    @Test
    void missingFileIsAnIoError() {
        assertThatThrownBy(() -> reader.read(dir.resolve("nao-existe.csv")))
                .isInstanceOf(java.io.UncheckedIOException.class);
    }

    @Test
    void splitHandlesEscapedQuotes() {
        assertThat(CnefeCsvReader.split("a;\"b \"\"c\"\"\";;d"))
                .containsExactly("a", "b \"c\"", "", "d");
    }
}
