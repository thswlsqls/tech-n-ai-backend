package com.tech.n.ai.datasource.saplab;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** 합성데이터 압축 파일을 읽어 MySQL에 넣는다. 값은 CSV의 글자 그대로 넘겨 금액이 부동소수점을 거치지 않게 한다. */
final class SyntheticData {

    /** 빈 값을 NULL로 바꾸는 열. 이유는 docs/data-model.md 1장에 있다. */
    static final Set<String> BLANK_AS_NULL = Set.of("DFKKOP.AUGBL", "DFKKOP.AUGDT", "ACDOCA.RASSC", "ACDOCA.AUGDT");

    private static final Pattern CSV_FIELD = Pattern.compile("(?:\"((?:[^\"]|\"\")*)\"|([^,]*)),");
    private static final int ROWS_PER_INSERT = 500;

    record Table(List<String> columns, List<List<String>> rows) {

        List<String> values(String column) {
            int index = columns.indexOf(column);
            return rows.stream().map(row -> row.get(index)).toList();
        }
    }

    private SyntheticData() {
    }

    static Map<String, Table> read(String zip) {
        Map<String, Table> tables = new HashMap<>();
        try (InputStream in = SyntheticData.class.getResourceAsStream("/sap-lab/data/" + zip);
             ZipInputStream entries = new ZipInputStream(in)) {
            for (ZipEntry entry = entries.getNextEntry(); entry != null; entry = entries.getNextEntry()) {
                List<List<String>> lines = new String(entries.readAllBytes(), StandardCharsets.UTF_8)
                    .lines().map(SyntheticData::fields).toList();
                tables.put(entry.getName().replace(".csv", ""), new Table(lines.getFirst(), lines.subList(1, lines.size())));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return tables;
    }

    /** 외래키를 켠 채로 넣을 수 있게 schema.sql에서 표를 만든 순서(부모 먼저)대로 넣는다. */
    static void load(Connection connection, Map<String, Table> tables) throws SQLException {
        connection.setAutoCommit(false);
        for (String name : SapLabDatabase.tablesInOrder()) {
            insert(connection, name, tables.get(name));
        }
        connection.commit();
        connection.setAutoCommit(true);
    }

    /** 한 행씩 넣으면 왕복이 6만 번 넘게 생기므로 여러 행을 한 문장으로 넣는다. */
    private static void insert(Connection connection, String name, Table table) throws SQLException {
        String row = "(" + String.join(", ", Collections.nCopies(table.columns().size(), "?")) + ")";
        for (int from = 0; from < table.rows().size(); from += ROWS_PER_INSERT) {
            List<List<String>> rows = table.rows().subList(from, Math.min(from + ROWS_PER_INSERT, table.rows().size()));
            String sql = "INSERT INTO %s (%s) VALUES %s".formatted(name, String.join(", ", table.columns()),
                String.join(", ", Collections.nCopies(rows.size(), row)));
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                for (List<String> values : rows) {
                    for (int i = 0; i < values.size(); i++) {
                        boolean isNull = values.get(i).isEmpty() && BLANK_AS_NULL.contains(name + "." + table.columns().get(i));
                        statement.setString(index++, isNull ? null : values.get(i));
                    }
                }
                statement.executeUpdate();
            }
        }
    }

    private static List<String> fields(String line) {
        List<String> fields = new ArrayList<>();
        Matcher matcher = CSV_FIELD.matcher(line + ",");
        while (matcher.find()) {
            fields.add(matcher.group(1) != null ? matcher.group(1).replace("\"\"", "\"") : matcher.group(2));
        }
        return fields;
    }
}
