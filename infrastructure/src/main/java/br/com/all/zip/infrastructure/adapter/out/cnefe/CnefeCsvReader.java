package br.com.all.zip.infrastructure.adapter.out.cnefe;

import br.com.all.zip.application.zipcode.CnefeStreetRecord;
import br.com.all.zip.domain.addressnumber.CnefeAddress;
import br.com.all.zip.domain.addressnumber.NumberInterpolation;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.InvalidZipCodeException;
import br.com.all.zip.domain.zipcode.ZipCode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipInputStream;

/**
 * Lê os arquivos do CNEFE 2022 (CSV separado por ponto e vírgula, ou o ZIP publicado pelo IBGE
 * com um CSV dentro). As colunas são achadas pelo cabeçalho, sem depender da ordem.
 */
public class CnefeCsvReader {

    private final Charset charset;

    public CnefeCsvReader(Charset charset) {
        this.charset = charset;
    }

    /** CEP e nome completo do logradouro (tipo + título + nome), para a correção dos nomes. */
    public Stream<CnefeStreetRecord> read(Path file) {
        try {
            return read(open(file));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Endereços com número e coordenada; linhas sem id, CEP, coordenada ou nível válidos são ignoradas. */
    public Stream<CnefeAddress> readAddresses(Path file) {
        try {
            return readAddresses(open(file));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    Stream<CnefeStreetRecord> read(BufferedReader reader) throws IOException {
        var columns = header(reader);
        if (columns == null) {
            return Stream.empty();
        }
        int cep = required(columns, "CEP");
        int type = columns.indexOf("NOM_TIPO_SEGLOGR");
        int title = columns.indexOf("NOM_TITULO_SEGLOGR");
        int name = required(columns, "NOM_SEGLOGR");
        return lines(reader)
                .map(CnefeCsvReader::split)
                .filter(values -> values.size() > Math.max(cep, name))
                .map(values -> new CnefeStreetRecord(values.get(cep),
                        Stream.of(get(values, type), get(values, title), get(values, name))
                                .filter(v -> !v.isBlank())
                                .collect(Collectors.joining(" "))));
    }

    Stream<CnefeAddress> readAddresses(BufferedReader reader) throws IOException {
        var columns = header(reader);
        if (columns == null) {
            return Stream.empty();
        }
        var c = new Columns(required(columns, "COD_UNICO_ENDERECO"), columns.indexOf("COD_MUNICIPIO"),
                required(columns, "CEP"), columns.indexOf("NOM_TIPO_SEGLOGR"), columns.indexOf("NOM_TITULO_SEGLOGR"),
                required(columns, "NOM_SEGLOGR"), columns.indexOf("NUM_ENDERECO"), columns.indexOf("DSC_MODIFICADOR"),
                required(columns, "LATITUDE"), required(columns, "LONGITUDE"), required(columns, "NV_GEO_COORD"));
        return lines(reader)
                .map(CnefeCsvReader::split)
                .map(values -> toAddress(values, c))
                .flatMap(Optional::stream);
    }

    private record Columns(int id, int municipality, int cep, int type, int title, int name, int number,
                           int modifier, int latitude, int longitude, int level) {
    }

    private static Optional<CnefeAddress> toAddress(List<String> v, Columns c) {
        try {
            var point = GeoPoint.parse(get(v, c.latitude()).replace(',', '.'), get(v, c.longitude()).replace(',', '.'));
            if (point.isEmpty()) {
                return Optional.empty();
            }
            var municipalityCode = get(v, c.municipality());
            return Optional.of(new CnefeAddress(Long.parseLong(get(v, c.id())), ZipCode.of(get(v, c.cep())),
                    municipalityCode.length() == 7 ? municipalityCode : null,
                    blankToNull(get(v, c.type())), blankToNull(get(v, c.title())), blankToNull(get(v, c.name())),
                    NumberInterpolation.parseNumber(get(v, c.number())), blankToNull(get(v, c.modifier())),
                    point.get(), Integer.parseInt(get(v, c.level()))));
        } catch (IllegalArgumentException | InvalidZipCodeException e) {
            return Optional.empty();
        }
    }

    private BufferedReader open(Path file) throws IOException {
        InputStream input = Files.newInputStream(file);
        if (file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".zip")) {
            var zip = new ZipInputStream(input);
            var entry = zip.getNextEntry();
            while (entry != null && (entry.isDirectory()
                    || !entry.getName().toLowerCase(Locale.ROOT).endsWith(".csv"))) {
                entry = zip.getNextEntry();
            }
            if (entry == null) {
                zip.close();
                throw new IllegalArgumentException("No CSV inside " + file);
            }
            input = zip;
        }
        return new BufferedReader(new InputStreamReader(input, charset));
    }

    private static List<String> header(BufferedReader reader) throws IOException {
        var header = reader.readLine();
        if (header == null) {
            reader.close();
            return null;
        }
        if (header.startsWith("﻿")) {
            header = header.substring(1);
        }
        return split(header).stream().map(col -> col.strip().toUpperCase(Locale.ROOT)).toList();
    }

    private static Stream<String> lines(BufferedReader reader) {
        return reader.lines().onClose(() -> {
            try {
                reader.close();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    private static int required(List<String> columns, String name) {
        var index = columns.indexOf(name);
        if (index < 0) {
            throw new IllegalArgumentException("CNEFE file without column " + name + ". Columns: " + columns);
        }
        return index;
    }

    private static String get(List<String> values, int index) {
        return index < 0 || index >= values.size() ? "" : values.get(index).strip();
    }

    private static String blankToNull(String value) {
        return value.isBlank() ? null : value;
    }

    /** Separa por ponto e vírgula, respeitando aspas duplas. */
    static List<String> split(String line) {
        var values = new ArrayList<String>();
        var current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (ch == ';' && !quoted) {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        values.add(current.toString());
        return values;
    }
}
