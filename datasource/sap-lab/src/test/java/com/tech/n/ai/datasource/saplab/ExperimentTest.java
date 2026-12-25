package com.tech.n.ai.datasource.saplab;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.tech.n.ai.datasource.saplab.SyntheticData.Table;

/** 기대값은 같은 자료를 SQLite에서 돌린 결과다. 탐지 쿼리는 무엇을 심었는지 모른다. */
@DisplayName("오류를 심은 자료의 탐지 실험")
class ExperimentTest {

    /** 실험 번호 순서의 연결. 0번은 정상 자료다. */
    private static final List<Connection> DATABASES = new ArrayList<>();

    /** DB 4개를 차례로 채우면 몇 분이 걸려 동시에 채운다. */
    @BeforeAll
    static void load() throws Exception {
        SapLabDatabase.assumeRunning();
        Map<String, Table> normal = SyntheticData.read("normal.zip");
        List<Callable<Connection>> loads = List.of(
            () -> load(0, normal), () -> load(1, normal), () -> load(2, normal), () -> load(3, normal));
        try (ExecutorService executor = Executors.newFixedThreadPool(loads.size())) {
            for (Future<Connection> loaded : executor.invokeAll(loads)) {
                DATABASES.add(loaded.get());
            }
        }
    }

    private static Connection load(int experiment, Map<String, Table> normal) throws SQLException {
        Map<String, Table> tables = new HashMap<>(normal);
        if (experiment > 0) {
            tables.putAll(SyntheticData.read("experiment-" + experiment + ".zip"));
        }
        Connection connection = SapLabDatabase.recreate("sap_lab_experiment_" + experiment);
        SyntheticData.load(connection, tables);
        return connection;
    }

    @AfterAll
    static void close() throws SQLException {
        for (Connection connection : DATABASES) {
            connection.close();
        }
    }

    @ParameterizedTest(name = "정상 자료, 실험 {0}")
    @ValueSource(ints = {1, 2, 3})
    @DisplayName("정상 자료에서는 아무것도 찾지 않는다")
    void findsNothingInNormalData(int experiment) throws SQLException {
        // When
        List<List<String>> found = detect(0, "experiment-" + experiment + ".sql");

        // Then
        assertThat(found).isEmpty();
    }

    @ParameterizedTest(name = "오류를 심은 자료, 실험 {0}")
    @MethodSource("injectedFaults")
    @DisplayName("심은 오류를 모두 찾고 다른 것은 찾지 않는다")
    void findsInjectedFaults(int experiment, List<List<String>> expected) throws SQLException {
        // When
        List<List<String>> found = detect(experiment, "experiment-" + experiment + ".sql");

        // Then
        assertThat(found).containsExactlyInAnyOrderElementsOf(expected);
    }

    static Stream<Arguments> injectedFaults() {
        return Stream.of(
            arguments(1, List.of(
                // 사용 기록이 빠짐, 사용 기록이 두 번 들어감
                List.of("사용 기록과 BIT를 건별로 비교", "EV-VTKR900002-0211-chat", "-5270.00", "KR01"),
                List.of("사용 기록과 BIT를 건별로 비교", "EV-VTKR900003-0220-chat", "1139.00", "KR01"),
                // 결제됐는데 장부에 없음, 응답이 늦어 다시 보내 두 번 전기됨
                List.of("결제와 입금 전표를 건별로 비교", "PAY0000160-1", "-14900.00", "KR01"),
                List.of("결제와 입금 전표를 건별로 비교", "PAY0000328-1", "14900.00", "KR01"),
                // 요금제를 올릴 때 옛 요금을 돌려주지 않음
                List.of("요금제를 올린 날 옛 요금의 차감 항목이 있는지 확인", "VTKR000053", "0.00", "KR01"),
                // 결제대행사 입금액이 정산 내역보다 적음
                List.of("PSP 입금 묶음과 은행 입금을 비교", "POJP270212", "-1200.00", "JP01"),
                // 하루치 합계를 총계정원장에 보내지 않음
                List.of("대사 키별 합계와 회계전표를 비교", "270305USP", "-31.18", "US01"))),
            arguments(2, List.of(
                List.of("법인 간 거래를 참조번호별로 비교", "IC2703JPCST", "한쪽만 기록", "577628.00", "KRW", "3"),
                List.of("법인 간 거래를 참조번호별로 비교", "IC2702JPAPI", "다른 달에 기록", "8212.00", "JPY", "2"),
                // 한 건은 더 많이, 한 건은 더 적게 기록해 합계로는 상쇄된다
                List.of("법인 간 거래를 참조번호별로 비교", "IC2703USAPI", "금액이 다름", "120.00", "USD", "3"),
                List.of("법인 간 거래를 참조번호별로 비교", "IC2703USSUB", "금액이 다름", "-120.00", "USD", "3"),
                List.of("법인 간 거래를 참조번호별로 비교", "IC2703USCST", "환율이 다름", "10.43", "USD", "3"),
                List.of("법인 간 거래를 참조번호별로 비교", "IC2703JPAPI", "상대 법인 없음", "10580.00", "JPY", "3"))),
            arguments(3, List.of(
                List.of("작성자와 승인자가 같은 전표", "2000000340", "US_GL1"),
                List.of("승인이나 증빙이 없는 수기 전표", "3000000279", "JP_GL1"),
                List.of("기간을 닫은 뒤에 입력한 전표", "1000000336", "KR_GL1"),
                List.of("함께 가지면 안 되는 역할", "US_AP1", "S02"),
                List.of("수익인식을 거치지 않은 계약부채 전표", "2000000370", "US_GL1"),
                List.of("예정된 발생액 전표가 없음", "ACE-CLOUD:002", "BATCH_FI"))));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("oneSidedChanges")
    @DisplayName("심은 오류에 없는 경우도 법인 간 비교를 그냥 통과하지 않는다")
    void reportsWhatCannotBeCompared(String sql, List<String> expected) throws SQLException {
        // Given
        Connection normal = DATABASES.getFirst();
        normal.setAutoCommit(false);
        try (Statement statement = normal.createStatement()) {
            statement.executeUpdate(sql);

            // When & Then
            assertThat(detect(0, "experiment-2.sql")).containsExactly(expected);
        } finally {
            normal.rollback();
            normal.setAutoCommit(true);
        }
    }

    static Stream<Arguments> oneSidedChanges() {
        String query = "법인 간 거래를 참조번호별로 비교";
        return Stream.of(
            // 한국 쪽 기록이 없음
            arguments("DELETE FROM ACDOCA WHERE RBUKRS = 'KR01' AND ZUONR = 'IC2703USSUB'",
                List.of(query, "IC2703USSUB", "한쪽만 기록", "-1096.71", "USD", "3")),
            // 일본 쪽이 다음 해 1월에 기록함
            arguments("UPDATE ACDOCA SET BUDAT = '20280105' WHERE RBUKRS = 'JP01' AND ZUONR = 'IC2703JPAPI'",
                List.of(query, "IC2703JPAPI", "다른 달에 기록", "10580.00", "JPY", "3")),
            // 환율이 없어 금액을 비교할 수 없음
            arguments("DELETE FROM TCURR WHERE KURST = 'M' AND FCURR = 'USD' AND GDATU = 99999999 - 20270331",
                Arrays.asList(query, "IC2703USCST", "환율이 다름", null, "USD", "3")));
    }

    @Test
    @DisplayName("월 합계만 비교하면 실험 1의 오류 7건 중 1건만 드러난다")
    void monthlyTotalsMissMostFaults() throws SQLException {
        // When & Then
        assertThat(detect(0, "experiment-1-totals.sql")).isEmpty();
        assertThat(detect(1, "experiment-1-totals.sql"))
            .containsExactly(List.of("월 합계만 비교", "US01", "03", "-31.18"));
    }

    @Test
    @DisplayName("월말 잔액만 비교하면 실험 2의 어긋난 거래를 알 수 없고 세 곳의 차이만 보인다")
    void monthEndBalancesShowOnlyTotals() throws SQLException {
        // When & Then
        assertThat(detect(0, "experiment-2-totals.sql")).isEmpty();
        assertThat(detect(2, "experiment-2-totals.sql")).containsExactlyInAnyOrder(
            List.of("월말 잔액만 비교", "JP01", "2", "75966"),
            List.of("월말 잔액만 비교", "JP01", "3", "577628"),
            List.of("월말 잔액만 비교", "US01", "3", "14446"));
    }

    @Test
    @DisplayName("계약부채 증감표는 손으로 고친 미국 3월만 총계정원장과 250달러 어긋난다")
    void rollforward() throws SQLException {
        // Given: 회사코드, 월, 월초, 청구, 수익, 월말, 총계정원장, 차이
        List<List<String>> expected = List.of(
            List.of("계약부채 증감표", "JP01", "1", "281218.00", "173286.00", "155445.00", "299059.00", "299059.00", "0.00"),
            List.of("계약부채 증감표", "JP01", "2", "299059.00", "143587.00", "150049.00", "292597.00", "292597.00", "0.00"),
            List.of("계약부채 증감표", "JP01", "3", "292597.00", "152404.00", "166525.00", "278476.00", "278476.00", "0.00"),
            List.of("계약부채 증감표", "KR01", "1", "15386603.00", "11197847.00", "10682101.00", "15902349.00", "15902349.00", "0.00"),
            List.of("계약부채 증감표", "KR01", "2", "15902349.00", "10225549.00", "10137549.00", "15990349.00", "15990349.00", "0.00"),
            List.of("계약부채 증감표", "KR01", "3", "15990349.00", "10617161.00", "11343731.00", "15263779.00", "15263779.00", "0.00"),
            List.of("계약부채 증감표", "US01", "1", "9722.97", "4444.69", "3975.98", "10191.68", "10191.68", "0.00"),
            List.of("계약부채 증감표", "US01", "2", "10191.68", "3874.53", "3823.10", "10243.11", "10243.11", "0.00"),
            List.of("계약부채 증감표", "US01", "3", "10243.11", "3599.15", "4286.70", "9555.56", "9305.56", "-250.00"));

        // When & Then
        assertThat(detect(3, "experiment-3-rollforward.sql")).isEqualTo(expected);
        assertThat(detect(0, "experiment-3-rollforward.sql")).hasSize(9)
            .allSatisfy(row -> assertThat(row.getLast()).isEqualTo("0.00"));
    }

    /** 찾은 행마다 어느 쿼리가 찾았는지 이름을 앞에 붙인다. */
    private static List<List<String>> detect(int database, String file) throws SQLException {
        List<List<String>> found = new ArrayList<>();
        for (Map.Entry<String, String> query : NamedQueries.read("experiments/" + file).entrySet()) {
            for (List<String> row : NamedQueries.rows(DATABASES.get(database), query.getValue())) {
                List<String> named = new ArrayList<>(List.of(query.getKey()));
                named.addAll(row);
                found.add(named);
            }
        }
        return found;
    }
}
