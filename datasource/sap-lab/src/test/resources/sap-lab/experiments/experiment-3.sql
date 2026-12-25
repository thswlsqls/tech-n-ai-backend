-- 실험 3. 정한 날에 끝나고 증명되는 마감: 통제를 어긴 기록을 찾는다.
-- 탐지 쿼리는 참조번호와 관련된 사람 또는 규칙을 돌려준다.

-- 점검: 작성자와 승인자가 같은 전표
SELECT belnr AS ref, created_by AS who FROM x_journal_approval WHERE created_by = approved_by;

-- 점검: 승인이나 증빙이 없는 수기 전표
SELECT b.BELNR AS ref, b.USNAM AS who
  FROM BKPF b LEFT JOIN x_journal_approval a ON a.bukrs = b.BUKRS AND a.belnr = b.BELNR
 WHERE b.USNAM LIKE '%\_GL%' AND (a.belnr IS NULL OR a.approved_by = '' OR a.evidence = '');

-- 점검: 기간을 닫은 뒤에 입력한 전표
SELECT b.BELNR AS ref, b.USNAM AS who
  FROM BKPF b JOIN x_period_close c ON c.bukrs = b.BUKRS AND CAST(c.poper AS UNSIGNED) = CAST(b.MONAT AS UNSIGNED)
 WHERE b.GJAHR = '2027' AND b.CPUDT > c.closed_on;

-- 점검: 함께 가지면 안 되는 역할
SELECT a.UNAME AS ref, r.rule_id AS who
  FROM x_sod_rule r
  JOIN AGR_USERS a ON a.AGR_NAME LIKE CONCAT('%\_', r.role_a)
  JOIN AGR_USERS b ON b.UNAME = a.UNAME AND b.AGR_NAME LIKE CONCAT('%\_', r.role_b);

-- 점검: 수익인식을 거치지 않은 계약부채 전표
SELECT DISTINCT a.BELNR AS ref, b.USNAM AS who
  FROM ACDOCA a JOIN BKPF b ON b.MANDT = a.RCLNT AND b.BUKRS = a.RBUKRS AND b.BELNR = a.BELNR AND b.GJAHR = a.GJAHR
 WHERE a.RACCT = '231000' AND a.GJAHR = '2027' AND b.AWTYP <> 'FARR';

-- 점검: 예정된 발생액 전표가 없음
SELECT CONCAT(e.OBJID, ':', e.POPER) AS ref, 'BATCH_FI' AS who
  FROM ACEPSOIT e
 WHERE NOT EXISTS (SELECT 1 FROM BKPF b WHERE b.MANDT = e.MANDT AND b.BUKRS = e.BUKRS AND b.BELNR = e.AWKEY);
