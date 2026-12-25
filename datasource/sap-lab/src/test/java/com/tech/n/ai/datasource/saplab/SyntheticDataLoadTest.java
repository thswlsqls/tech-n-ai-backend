package com.tech.n.ai.datasource.saplab;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.tech.n.ai.datasource.saplab.SyntheticData.Table;

@DisplayName("정상 합성데이터 적재")
class SyntheticDataLoadTest {

    private static Map<String, Table> csv;
    private static Connection connection;

    @BeforeAll
    static void load() throws SQLException {
        SapLabDatabase.assumeRunning();
        csv = SyntheticData.read("normal.zip");
        connection = SapLabDatabase.recreate("sap_lab_load");
        SyntheticData.load(connection, csv);
    }

    @AfterAll
    static void close() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }

    @Test
    @DisplayName("표 48개의 행 수가 CSV와 같고 합계가 62,229행이다")
    void rowCounts() throws SQLException {
        // Given
        Map<String, Long> expected = new TreeMap<>();
        csv.forEach((name, table) -> expected.put(name, (long) table.rows().size()));

        // When
        Map<String, Long> actual = countRows();

        // Then
        assertThat(actual).hasSize(48).isEqualTo(expected);
        assertThat(actual.values().stream().mapToLong(Long::longValue).sum()).isEqualTo(62_229);
    }

    @Test
    @DisplayName("금액, 환율, 정수 열마다 합계가 CSV를 더한 값과 같다")
    void sums() throws SQLException {
        // Given
        Map<String, BigDecimal> expected = new TreeMap<>();
        for (Column column : columns()) {
            if (column.numeric()) {
                expected.put(column.toString(), csv.get(column.table()).values(column.name()).stream()
                    .map(BigDecimal::new).reduce(BigDecimal.ZERO, BigDecimal::add).stripTrailingZeros());
            }
        }

        // When
        Map<String, BigDecimal> actual = sumNumbers();

        // Then
        assertThat(actual).isNotEmpty().isEqualTo(expected);
    }

    @Test
    @DisplayName("다시 적재해도 행 수와 합계가 같다")
    void reload() throws SQLException {
        // Given
        Map<String, Long> firstCounts = countRows();
        Map<String, BigDecimal> firstSums = sumNumbers();

        // When
        connection.close();
        connection = SapLabDatabase.recreate("sap_lab_load");
        SyntheticData.load(connection, csv);

        // Then
        assertThat(countRows()).isEqualTo(firstCounts);
        assertThat(sumNumbers()).isEqualTo(firstSums);
    }

    @Test
    @DisplayName("NULL은 정해 둔 네 열에만 있고, 건수가 CSV의 빈 값과 같다")
    void nulls() throws SQLException {
        // Given
        Map<String, Long> expected = new TreeMap<>();
        for (String column : SyntheticData.BLANK_AS_NULL) {
            String[] name = column.split("\\.");
            expected.put(column, csv.get(name[0]).values(name[1]).stream().filter(String::isEmpty).count());
        }

        // When
        Map<String, Long> actual = new TreeMap<>();
        for (Column column : columns()) {
            long nulls = queryLong("SELECT COUNT(*) FROM %s WHERE %s IS NULL".formatted(column.table(), column.name()));
            if (nulls > 0) {
                actual.put(column.toString(), nulls);
            }
        }

        // Then
        assertThat(actual).isEqualTo(expected);
    }

    private record Column(String table, String name, boolean numeric) {

        @Override
        public String toString() {
            return table + "." + name;
        }
    }

    private static List<Column> columns() throws SQLException {
        String sql = "SELECT TABLE_NAME, COLUMN_NAME, DATA_TYPE IN ('decimal', 'bigint') "
            + "FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE()";
        List<Column> columns = new ArrayList<>();
        try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                columns.add(new Column(rows.getString(1), rows.getString(2), rows.getBoolean(3)));
            }
        }
        return columns;
    }

    private static Map<String, Long> countRows() throws SQLException {
        Map<String, Long> counts = new TreeMap<>();
        for (String table : SapLabDatabase.tablesInOrder()) {
            counts.put(table, queryLong("SELECT COUNT(*) FROM " + table));
        }
        return counts;
    }

    private static Map<String, BigDecimal> sumNumbers() throws SQLException {
        Map<String, BigDecimal> sums = new TreeMap<>();
        for (Column column : columns()) {
            if (column.numeric()) {
                try (Statement statement = connection.createStatement();
                     ResultSet row = statement.executeQuery("SELECT SUM(%s) FROM %s".formatted(column.name(), column.table()))) {
                    row.next();
                    sums.put(column.toString(), row.getBigDecimal(1).stripTrailingZeros());
                }
            }
        }
        return sums;
    }

    private static long queryLong(String sql) throws SQLException {
        try (Statement statement = connection.createStatement(); ResultSet row = statement.executeQuery(sql)) {
            row.next();
            return row.getLong(1);
        }
    }
}
