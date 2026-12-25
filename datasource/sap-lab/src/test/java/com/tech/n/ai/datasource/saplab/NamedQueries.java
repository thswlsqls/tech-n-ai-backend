package com.tech.n.ai.datasource.saplab;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** "-- 점검: 이름" 줄로 구분한 SQL 파일을 이름별 쿼리로 읽고 실행한다. */
final class NamedQueries {

    private static final String SEPARATOR = "(?m)^-- 점검: ";

    private NamedQueries() {
    }

    static Map<String, String> read(String file) {
        Map<String, String> queries = new LinkedHashMap<>();
        String[] parts = SapLabDatabase.resource(file).split(SEPARATOR);
        for (int i = 1; i < parts.length; i++) {
            String[] nameAndSql = parts[i].split("\n", 2);
            queries.put(nameAndSql[0].strip(), nameAndSql[1]);
        }
        return queries;
    }

    static List<List<String>> rows(Connection connection, String sql) throws SQLException {
        List<List<String>> result = new ArrayList<>();
        try (Statement statement = connection.createStatement(); ResultSet rows = statement.executeQuery(sql)) {
            int columns = rows.getMetaData().getColumnCount();
            while (rows.next()) {
                List<String> row = new ArrayList<>();
                for (int i = 1; i <= columns; i++) {
                    row.add(rows.getString(i));
                }
                result.add(row);
            }
        }
        return result;
    }
}
