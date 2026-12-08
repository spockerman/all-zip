package br.com.all.zip.infrastructure.adapter.out.cnefe;

import br.com.all.zip.application.zipcode.CnefeStreetRecord;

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
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipInputStream;

/**
 * Lê os arquivos do CNEFE 2022 (CSV separado por ponto e vírgula, ou o ZIP publicado pelo IBGE
 * com um CSV dentro) e devolve CEP e nome completo do logradouro (tipo + título + nome).
 * As colunas são achadas pelo cabeçalho, sem depender da ordem.
 */
public class CnefeCsvReader {

    private final Charset charset;

    public CnefeCsvReader(Charset charset) {
        this.charset = charset;
    }

    public Stream<CnefeStreetRecord> read(Path file) {
        try {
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
            return read(new BufferedReader(new InputStreamReader(input, charset)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    Stream<CnefeStreetRecord> read(BufferedReader reader) throws IOException {
        var header = reader.readLine();
        if (header == null) {
            reader.close();
            return Stream.empty();
        }
        if (header.startsWith("﻿")) {
            header = header.substring(1);
        }
        var columns = split(header).stream().map(c -> c.strip().toUpperCase(Locale.ROOT)).toList();
        int cep = required(columns, "CEP");
        int type = columns.indexOf("NOM_TIPO_SEGLOGR");
        int title = columns.indexOf("NOM_TITULO_SEGLOGR");
        int name = required(columns, "NOM_SEGLOGR");

        return reader.lines()
                .onClose(() -> {
                    try {
                        reader.close();
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                })
                .map(CnefeCsvReader::split)
                .filter(values -> values.size() > Math.max(cep, name))
                .map(values -> new CnefeStreetRecord(values.get(cep),
                        Stream.of(get(values, type), get(values, title), get(values, name))
                                .filter(v -> !v.isBlank())
                                .collect(Collectors.joining(" "))));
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

    /** Separa por ponto e vírgula, respeitando aspas duplas. */
    static List<String> split(String line) {
        var values = new ArrayList<String>();
        var current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (c == ';' && !quoted) {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        values.add(current.toString());
        return values;
    }
}
