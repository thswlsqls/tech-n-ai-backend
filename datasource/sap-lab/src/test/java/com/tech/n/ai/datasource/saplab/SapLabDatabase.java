package com.tech.n.ai.datasource.saplab;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Assumptions;

/**
 * SAP 실험용 MySQL(127.0.0.1:3311)에 시험용 데이터베이스를 새로 만든다.
 * 서비스 DB와 섞이지 않도록 접속 주소를 고정했다.
 */
final class SapLabDatabase {

    private static final String SERVER = "jdbc:mariadb://127.0.0.1:3311/";
    private static final String START_COMMAND =
        "docker compose -f datasource/sap-lab/docker-compose.yml up -d --wait";

    private SapLabDatabase() {
    }

    /** 컨테이너가 꺼져 있으면 시험을 건너뛰고, 켜는 명령을 알려 준다. */
    static void assumeRunning() {
        try (Connection ignored = connect("")) {
            // 접속만 확인한다.
        } catch (SQLException e) {
            String reason = "SAP 실험용 MySQL에 접속하지 못해 건너뛴다. 켜는 명령: "
                + START_COMMAND + " (" + e.getMessage() + ")";
            // Gradle 보고서에는 건너뛴 이유가 남지 않아 콘솔에도 적는다.
            System.err.println(reason);
            Assumptions.abort(reason);
        }
    }

    /** 같은 이름의 데이터베이스가 있으면 지우고 다시 만든 뒤 표를 만든다. */
    static Connection recreate(String name) throws SQLException {
        try (Connection server = connect(""); Statement statement = server.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS " + name);
            statement.execute("CREATE DATABASE " + name);
        }
        Connection connection = connect(name);
        try (Statement statement = connection.createStatement()) {
            statement.execute(resource("schema.sql"));
        }
        return connection;
    }

    /** schema.sql에서 표를 만드는 순서. 부모 표가 자식 표보다 먼저 나온다. */
    static List<String> tablesInOrder() {
        return Pattern.compile("^CREATE TABLE (\\w+)", Pattern.MULTILINE).matcher(resource("schema.sql"))
            .results().map(match -> match.group(1)).toList();
    }

    private static Connection connect(String database) throws SQLException {
        return DriverManager.getConnection(SERVER + database + "?allowMultiQueries=true", "root", "");
    }

    private static String resource(String name) {
        try (InputStream in = SapLabDatabase.class.getResourceAsStream("/sap-lab/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
