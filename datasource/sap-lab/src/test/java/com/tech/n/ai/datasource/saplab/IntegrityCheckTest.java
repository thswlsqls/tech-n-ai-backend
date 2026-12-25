package com.tech.n.ai.datasource.saplab;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("무결성 점검")
class IntegrityCheckTest {

    private static final Map<String, String> CHECKS = NamedQueries.read("checks/integrity.sql");

    private static Connection connection;

    @BeforeAll
    static void load() throws SQLException {
        SapLabDatabase.assumeRunning();
        connection = SapLabDatabase.recreate("sap_lab_integrity");
        SyntheticData.load(connection, SyntheticData.read("normal.zip"));
    }

    @AfterAll
    static void close() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }

    @Test
    @DisplayName("점검이 26개다")
    void hasAllChecks() {
        assertThat(CHECKS).hasSize(26);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("checkNames")
    @DisplayName("정상 자료에서 어긋난 행이 없다")
    void passesOnNormalData(String check) throws SQLException {
        // When
        List<List<String>> violations = NamedQueries.rows(connection, CHECKS.get(check));

        // Then
        assertThat(violations).isEmpty();
    }

    static Stream<String> checkNames() {
        return CHECKS.keySet().stream();
    }

    /** 자료를 한 곳만 바꾼 뒤 점검을 돌리고 되돌린다. */
    @Nested
    @DisplayName("변조한 자료")
    class Mutated {

        @BeforeEach
        void begin() throws SQLException {
            connection.setAutoCommit(false);
        }

        @AfterEach
        void restore() throws SQLException {
            connection.rollback();
            connection.setAutoCommit(true);
            execute("SET FOREIGN_KEY_CHECKS = 1");
            assertThat(violatedChecks()).as("되돌린 뒤의 점검 결과").isEmpty();
            assertThat(totalRows()).as("되돌린 뒤의 행 수").isEqualTo(62_229);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("com.tech.n.ai.datasource.saplab.IntegrityCheckTest#baselineMutations")
        @DisplayName("기준 결과에 있는 변조 12건은 DB가 막거나 같은 점검이 찾는다")
        void baseline(Mutation mutation) throws SQLException {
            // Given: 외래키가 막는 변조는 거부되는지 먼저 보고, 점검도 찾는지 보려고 외래키 검사를 끈다
            if (mutation.blockedBy() != null) {
                assertThatThrownBy(() -> execute(mutation.sql()))
                    .isInstanceOf(SQLIntegrityConstraintViolationException.class)
                    .hasMessageContaining(mutation.blockedBy());
                execute("SET FOREIGN_KEY_CHECKS = 0");
            }

            // When
            int changed = execute(mutation.sql());

            // Then
            assertThat(changed).isEqualTo(mutation.changedRows());
            assertThat(violatedChecks()).containsExactlyInAnyOrderElementsOf(mutation.caughtBy());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("com.tech.n.ai.datasource.saplab.IntegrityCheckTest#extraMutations")
        @DisplayName("위 12건이 건드리지 않는 점검 9개도 실패할 수 있고, 계산할 값이 없으면 통과하지 않는다")
        void extra(String check, String sql) throws SQLException {
            // When
            int changed = execute(sql);

            // Then
            assertThat(changed).isEqualTo(1);
            assertThat(violatedChecks()).contains(check);
        }
    }

    /** blockedBy는 이 변조를 막는 외래키 이름이고, 막는 외래키가 없으면 null이다. */
    record Mutation(String name, String sql, String blockedBy, int changedRows, List<String> caughtBy) {

        @Override
        public String toString() {
            return name + (blockedBy == null ? " (점검이 찾음)" : " (DB가 막음)");
        }
    }

    /** SQLite에서 같은 행을 바꿨을 때 걸린 점검 이름을 기대값으로 쓴다. */
    static Stream<Mutation> baselineMutations() {
        return Stream.of(
            new Mutation("BIT 금액을 1건 바꾼다",
                "UPDATE BIT_ITEM SET BIT_AMOUNT = BIT_AMOUNT + 1 "
                    + "WHERE BITNO = '1000000100'",
                null, 1, List.of("BIT, 청구 문서, 인보이스의 금액이 같다")),
            new Mutation("인보이스 1건을 지운다",
                "DELETE FROM DFKKINVDOC_H "
                    + "WHERE MANDT = '100' AND INVDOCNO = '900000000500'",
                "fk_r14", 1, List.of("참조하는 앞 문서가 모두 있다",
                "공식 문서 번호에 빈 번호가 없다")),
            new Mutation("고객 항목 금액을 바꾼다",
                "UPDATE DFKKOP SET BETRW = BETRW + 10 "
                    + "WHERE MANDT = '100' AND OPBEL = '700000000700' AND OPUPW = '000' AND OPUPK = '0001' AND OPUPZ = '000'",
                null, 1, List.of("FI-CA 전표마다 고객 항목과 총계정 항목의 합이 0이다",
                "고객 미결 잔액이 총계정원장의 고객 채권과 같다")),
            new Mutation("입금 전표를 지운다",
                "DELETE FROM DFKKKO "
                    + "WHERE MANDT = '100' AND OPBEL = '700000000002'",
                "fk_r17", 1, List.of("참조하는 앞 문서가 모두 있다",
                "결제 성공 1건이 입금 전표 1건이다")),
            new Mutation("대사 키 합계를 바꾼다",
                "UPDATE DFKKSUM SET BETRW = BETRW + 5 "
                    + "WHERE MANDT = '100' AND BUKRS = 'JP01' AND FIKEY = '270104JPP' AND HKONT = '113100' AND MWSKZ = '' AND PRCTR = 'COMMON'",
                null, 1, List.of("대사 키마다 보낸 합계가 회계전표와 같다")),
            new Mutation("은행 명세 1줄을 지운다",
                "DELETE FROM FEBEP "
                    + "WHERE MANDT = '100' AND KUKEY = '32701' AND ESNUM = '00004'",
                null, 1, List.of("입금 예정일이 지난 PSP 묶음은 은행 입금액과 같다",
                "은행 명세의 합이 총계정원장의 예금 증감과 같다")),
            new Mutation("월 수익 1건을 다음 달로 옮긴다",
                "UPDATE FARR_D_POSTING SET RECON_KEY = 'KR01002' "
                    + "WHERE RECON_KEY = 'KR01001' AND POB_ID = '400000000006' AND POST_CAT = 'RV'",
                null, 1, List.of("기간 기준 수행의무의 월 수익이 날짜 계산과 같다")),
            new Mutation("회계전표 한 줄의 법인 통화 금액을 바꾼다",
                "UPDATE ACDOCA SET HSL = HSL + 1 "
                    + "WHERE RCLNT = '100' AND RLDNR = '2L' AND RBUKRS = 'US01' AND GJAHR = '2027' AND BELNR = '2000000098' AND DOCLN = '000004'",
                null, 1, List.of("모든 전표의 차변과 대변이 같다(HSL)",
                "거래 통화가 법인 통화면 두 금액이 같다")),
            new Mutation("그룹 통화 금액을 바꾼다",
                "UPDATE ACDOCA SET KSL = KSL + 1 "
                    + "WHERE RCLNT = '100' AND RLDNR = '0L' AND RBUKRS = 'US01' AND GJAHR = '2027' AND BELNR = '2000000099' AND DOCLN = '000001'",
                null, 1, List.of("모든 전표의 차변과 대변이 같다(KSL)")),
            new Mutation("미국 원장(2L) 전표 하나를 지운다",
                "DELETE FROM ACDOCA "
                    + "WHERE RCLNT = '100' AND RLDNR = '2L' AND RBUKRS = 'US01' AND GJAHR = '2027' AND BELNR = '2000000386'",
                null, 2, List.of("두 원장의 차이는 일본 리스 전표뿐이다")),
            new Mutation("반제 전표번호를 바꾼다",
                "UPDATE ACDOCA SET AUGBL = 'X' "
                    + "WHERE RCLNT = '100' AND RLDNR = '0L' AND RBUKRS = 'KR01' AND GJAHR = '2027' AND BELNR = '1000000329' AND DOCLN = '000002'",
                null, 1, List.of("반제한 항목끼리 더하면 0이다")),
            new Mutation("연결 환산차이를 1만 원 바꾼다",
                "UPDATE ACDOCU SET KSL = KSL + 10000 "
                    + "WHERE RCLNT = '100' AND RLDNR = '0L' AND RYEAR = '2027' AND DOCNR = '0000000002' AND DOCLN = '000008'",
                null, 1, List.of("모든 연결 전표의 차변과 대변이 같다",
                "환산차이가 순자산 계산과 같다(반올림 허용)")));
    }

    static Stream<Arguments> extraMutations() {
        return Stream.of(
            arguments("사용 기록 하나가 BIT 하나로만 들어갔다",
                "DELETE FROM BIT_ITEM "
                    + "WHERE SRCTAID LIKE 'EV-%' ORDER BY BITNO LIMIT 1"),
            arguments("카드 채권 잔액은 아직 정산 내역을 받지 못한 거래와 같다",
                "UPDATE tn_payment SET amount = amount + 1 "
                    + "WHERE status = 'SUCCESS' ORDER BY payment_id LIMIT 1"),
            arguments("끝난 수행의무는 배분액을 모두 인식했다",
                "UPDATE FARR_D_POSTING SET BETRW = BETRW + 1 "
                    + "WHERE POST_CAT = 'OB' AND POB_ID = '400000000006'"),
            arguments("계약부채 잔액이 수행의무별 잔액의 합과 같다",
                "UPDATE ACDOCA SET HSL = HSL + 1 "
                    + "WHERE RLDNR = '0L' AND RACCT = '231000' ORDER BY RBUKRS, BELNR, DOCLN LIMIT 1"),
            arguments("청구 대체 계정과 이관 상대 계정이 월말에 0이다",
                "UPDATE ACDOCA SET HSL = HSL + 1 "
                    + "WHERE RLDNR = '0L' AND RACCT = '239000' ORDER BY RBUKRS, BELNR, DOCLN LIMIT 1"),
            arguments("모든 전표의 차변과 대변이 같다(WSL)",
                "UPDATE ACDOCA SET WSL = WSL + 1 "
                    + "WHERE RLDNR = '0L' AND RACCT = '100100' ORDER BY RBUKRS, BELNR, DOCLN LIMIT 1"),
            arguments("원화와 엔화 금액에 소수가 없다",
                "UPDATE ACDOCA SET KSL = KSL + 0.5 "
                    + "WHERE RLDNR = '0L' ORDER BY RBUKRS, BELNR, DOCLN LIMIT 1"),
            arguments("연결 단위로 넘어온 법인 통화 금액이 회계전표와 같다",
                "UPDATE ACDOCU SET HSL = HSL + 1 "
                    + "WHERE PLEVL = '' AND RITEM LIKE '4%' ORDER BY DOCNR, DOCLN LIMIT 1"),
            arguments("제거한 뒤 내부거래 잔액과 투자주식이 0이다",
                "UPDATE ACDOCU SET KSL = KSL + 1 "
                    + "WHERE RITEM = '112500' ORDER BY DOCNR, DOCLN LIMIT 1"),
            // 기간이 0일이거나 환율이 없어 비교할 값을 계산할 수 없는 경우
            arguments("기간 기준 수행의무의 월 수익이 날짜 계산과 같다",
                "UPDATE FARR_D_POB SET START_DATE = END_DATE "
                    + "WHERE POB_ID = '400000000006'"),
            arguments("환산차이가 순자산 계산과 같다(반올림 허용)",
                "DELETE FROM TCURR "
                    + "WHERE KURST = 'CLO' AND FCURR = 'USD' AND GDATU = 99999999 - 20270331"),
            arguments("환산차이가 순자산 계산과 같다(반올림 허용)",
                "DELETE FROM TCURR "
                    + "WHERE KURST = 'AVG' AND FCURR = 'JPY' AND GDATU = 99999999 - 20270228"));
    }

    private static List<String> violatedChecks() throws SQLException {
        List<String> violated = new ArrayList<>();
        for (Map.Entry<String, String> check : CHECKS.entrySet()) {
            if (!NamedQueries.rows(connection, check.getValue()).isEmpty()) {
                violated.add(check.getKey());
            }
        }
        return violated;
    }

    private static long totalRows() throws SQLException {
        String counts = SapLabDatabase.tablesInOrder().stream()
            .map(table -> "SELECT COUNT(*) AS n FROM " + table)
            .collect(Collectors.joining(" UNION ALL "));
        String total = NamedQueries.rows(connection, "SELECT SUM(n) FROM (" + counts + ") c").getFirst().getFirst();
        return Long.parseLong(total);
    }

    private static int execute(String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            return statement.executeUpdate(sql);
        }
    }
}
