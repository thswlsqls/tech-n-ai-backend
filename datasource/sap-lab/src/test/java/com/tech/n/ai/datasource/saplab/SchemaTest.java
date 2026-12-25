package com.tech.n.ai.datasource.saplab;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("SAP 실험용 표 정의")
class SchemaTest {

    private static final String INSERT_HEADER =
        "INSERT INTO BKPF (MANDT, BUKRS, BELNR, GJAHR) VALUES ('100', 'KR01', '1', '2027')";
    private static final String INSERT_ITEM =
        "INSERT INTO ACDOCA (RCLNT, RLDNR, RBUKRS, GJAHR, BELNR, DOCLN) VALUES ('100', '0L', 'KR01', '2027', '1', '1')";

    private static Connection connection;

    @BeforeAll
    static void createSchema() throws SQLException {
        SapLabDatabase.assumeRunning();
        connection = SapLabDatabase.recreate("sap_lab_schema");
    }

    @AfterAll
    static void close() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }

    @Test
    @DisplayName("빈 데이터베이스에 표 48개를 만든다")
    void createsAllTables() throws SQLException {
        // When
        long tables = count("SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE()");

        // Then
        assertThat(tables).isEqualTo(48);
    }

    @Test
    @DisplayName("외래키가 데이터 모델 문서에서 외래키로 정한 관계와 모두 같다")
    void foreignKeysMatchDocument() throws SQLException, IOException {
        // Given
        Map<String, String> documented = documentedForeignKeys();

        // When
        Map<String, String> actual = actualForeignKeys();

        // Then
        assertThat(documented).hasSize(28);
        assertThat(actual).isEqualTo(documented);
    }

    @Nested
    @DisplayName("DB가 거부하는 자료")
    class Rejected {

        @BeforeEach
        void begin() throws SQLException {
            connection.setAutoCommit(false);
        }

        @AfterEach
        void rollback() throws SQLException {
            connection.rollback();
            connection.setAutoCommit(true);
        }

        @Test
        @DisplayName("같은 기본 키를 두 번 넣을 수 없다")
        void duplicateKey() throws SQLException {
            // Given
            execute(INSERT_HEADER);

            // When & Then
            assertThatThrownBy(() -> execute(INSERT_HEADER))
                .isInstanceOf(SQLIntegrityConstraintViolationException.class)
                .hasMessageContaining("Duplicate entry");
        }

        @Test
        @DisplayName("머리가 없는 전표 품목을 넣을 수 없다")
        void missingParent() {
            // When & Then
            assertThatThrownBy(() -> execute(INSERT_ITEM))
                .isInstanceOf(SQLIntegrityConstraintViolationException.class)
                .hasMessageContaining("fk_r29");
        }

        @Test
        @DisplayName("품목이 남아 있는 전표 머리를 지울 수 없다")
        void referencedParent() throws SQLException {
            // Given
            execute(INSERT_HEADER);
            execute(INSERT_ITEM);

            // When & Then
            assertThatThrownBy(() -> execute("DELETE FROM BKPF WHERE BELNR = '1'"))
                .isInstanceOf(SQLIntegrityConstraintViolationException.class)
                .hasMessageContaining("fk_r29");
        }
    }

    /** 문서의 관계 표에서 외래키 행만 읽는다. 예: fk_r07 → FKKVKP(MANDT, VKONT) → FKKVK(MANDT, VKONT) */
    private static Map<String, String> documentedForeignKeys() throws IOException {
        Pattern row = Pattern.compile("^\\| ([RX]\\d\\d) \\| `(\\w+)` \\((.+?)\\) \\| `(\\w+)` \\((.+?)\\) \\|(.*)$");
        Map<String, String> keys = new TreeMap<>();
        for (String line : Files.readAllLines(Path.of("docs/data-model.md"))) {
            Matcher matcher = row.matcher(line);
            if (matcher.matches() && !matcher.group(6).startsWith(" 점검 쿼리 ")) {
                keys.put("fk_" + matcher.group(1).toLowerCase(),
                    matcher.group(2) + "(" + matcher.group(3) + ") → " + matcher.group(4) + "(" + matcher.group(5) + ")");
            }
        }
        return keys;
    }

    private static Map<String, String> actualForeignKeys() throws SQLException {
        String sql = """
            SELECT CONSTRAINT_NAME,
                   CONCAT(TABLE_NAME, '(', GROUP_CONCAT(COLUMN_NAME ORDER BY ORDINAL_POSITION SEPARATOR ', '), ') → ',
                          REFERENCED_TABLE_NAME, '(',
                          GROUP_CONCAT(REFERENCED_COLUMN_NAME ORDER BY ORDINAL_POSITION SEPARATOR ', '), ')')
              FROM information_schema.KEY_COLUMN_USAGE
             WHERE TABLE_SCHEMA = DATABASE() AND REFERENCED_TABLE_NAME IS NOT NULL
             GROUP BY CONSTRAINT_NAME, TABLE_NAME, REFERENCED_TABLE_NAME
            """;
        Map<String, String> keys = new TreeMap<>();
        try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(sql)) {
            while (rows.next()) {
                keys.put(rows.getString(1), rows.getString(2));
            }
        }
        return keys;
    }

    private static long count(String sql) throws SQLException {
        try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getLong(1);
        }
    }

    private static void execute(String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
