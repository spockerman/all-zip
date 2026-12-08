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

    @Test
    void readsFullAddresses() throws IOException {
        var file = Files.writeString(dir.resolve("enderecos.csv"), """
                COD_UNICO_ENDERECO;COD_MUNICIPIO;CEP;NOM_TIPO_SEGLOGR;NOM_TITULO_SEGLOGR;NOM_SEGLOGR;NUM_ENDERECO;DSC_MODIFICADOR;LATITUDE;LONGITUDE;NV_GEO_COORD
                1;3534401;06010010;RUA;;ANTÔNIO AGÚ;120;;-23.5300000;-46.7760000;1
                2;35344;06010-010;AVENIDA;PRESIDENTE;VARGAS;0;SN;-23,53;-46,77;4
                3;3534401;06010010;RUA;;X;1;;;-46.7;1
                4;3534401;123;RUA;;X;1;;-23.5;-46.7;1
                5;3534401;06010010;RUA;;X;1;;-23.5;-46.7;9
                x;3534401;06010010;RUA;;X;1;;-23.5;-46.7;1
                """);

        try (var addresses = reader.readAddresses(file)) {
            var list = addresses.toList();
            assertThat(list).hasSize(2);
            var first = list.get(0);
            assertThat(first.cnefeId()).isEqualTo(1L);
            assertThat(first.municipalityCode()).isEqualTo("3534401");
            assertThat(first.streetFull()).isEqualTo("RUA ANTÔNIO AGÚ");
            assertThat(first.number()).isEqualTo(120);
            assertThat(first.location().latitude()).isEqualByComparingTo("-23.53");
            var second = list.get(1);
            assertThat(second.municipalityCode()).isNull();
            assertThat(second.number()).isNull();
            assertThat(second.numberModifier()).isEqualTo("SN");
            assertThat(second.streetFull()).isEqualTo("AVENIDA PRESIDENTE VARGAS");
            assertThat(second.geoLevel()).isEqualTo(4);
        }
    }

    @Test
    void addressesNeedCoordinatesColumns() throws IOException {
        var file = Files.writeString(dir.resolve("sem-coord.csv"), "COD_UNICO_ENDERECO;CEP;NOM_SEGLOGR\n1;2;3\n");

        assertThatThrownBy(() -> reader.readAddresses(file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("LATITUDE");
        try (var empty = reader.readAddresses(Files.writeString(dir.resolve("vazio2.csv"), ""))) {
            assertThat(empty).isEmpty();
        }
    }
}
