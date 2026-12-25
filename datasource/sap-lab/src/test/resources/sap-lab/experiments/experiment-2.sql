-- 실험 2. 세 법인을 한 그룹으로: 법인 간 거래를 참조번호별로 비교한다.
-- 참조번호는 IC + 연도 2자리 + 월 2자리 + 자회사 국가 2자리 + 거래 종류다. 예: IC2703USSUB
-- 탐지 쿼리는 참조번호, 어긋난 종류, 금액, 통화, 월을 돌려준다. 환율이 없어 비교하지 못한 거래는 금액을 NULL로 돌려준다.

-- 점검: 법인 간 거래를 참조번호별로 비교
WITH recorded AS (
  -- 거래가 속한 달 말까지 기록된 채권(한국, k_)과 채무(자회사, s_). 기록이 없는 쪽은 NULL이다.
  SELECT ZUONR AS ref,
         SUM(IF(RBUKRS = 'KR01', WSL, NULL)) AS k_w,
         SUM(IF(RBUKRS <> 'KR01', WSL, NULL)) AS s_w,
         SUM(IF(RBUKRS <> 'KR01', HSL, NULL)) AS s_h,
         COALESCE(MIN(IF(RBUKRS = 'KR01', RWCUR, NULL)), MIN(RWCUR)) AS cur,
         MIN(IF(RBUKRS <> 'KR01', RWCUR, NULL)) AS s_cur,
         MIN(IF(RBUKRS <> 'KR01', BUDAT, NULL)) AS posted_on,
         MAX(IF(RBUKRS <> 'KR01', RASSC, NULL)) AS partner
    FROM ACDOCA
   WHERE RLDNR = '0L' AND ZUONR LIKE 'IC%' AND BLART IN ('DR', 'KR', 'SA') AND RACCT IN ('131000', '212000')
     AND SUBSTR(BUDAT, 1, 6) <= CONCAT('20', SUBSTR(ZUONR, 3, 4))
   GROUP BY ZUONR
), pair AS (
  SELECT c.ref, CAST(SUBSTR(c.ref, 5, 2) AS UNSIGNED) AS period, c.cur, c.k_w, c.s_w, c.s_h, c.partner,
         t.BUKRS AS subsidiary, t.WAERS AS local_cur,
         IF(c.s_cur = t.WAERS, c.s_w, ROUND(c.s_w / (r.UKURS / r.FFACT), IF(t.WAERS = 'USD', 2, 0))) AS expected_h
    FROM recorded c
    JOIN T001 t ON SUBSTR(t.BUKRS, 1, 2) = SUBSTR(c.ref, 7, 2)
    LEFT JOIN TCURR r ON r.KURST = 'M' AND r.FCURR = t.WAERS AND r.GDATU = 99999999 - c.posted_on
)
SELECT ref,
       IF(EXISTS (SELECT 1 FROM ACDOCA a
                   WHERE a.RLDNR = '0L' AND a.ZUONR = pair.ref AND a.BLART IN ('DR', 'KR', 'SA')
                     AND a.RBUKRS = IF(k_w IS NULL, 'KR01', subsidiary) AND a.RACCT = IF(k_w IS NULL, '131000', '212000')),
          '다른 달에 기록', '한쪽만 기록') AS kind,
       COALESCE(k_w, s_w) AS amount, cur, period
  FROM pair WHERE k_w IS NULL OR s_w IS NULL
UNION ALL
SELECT ref, '금액이 다름', k_w + s_w, cur, period FROM pair WHERE k_w + s_w <> 0
UNION ALL
SELECT ref, '환율이 다름', CAST(s_h - expected_h AS DECIMAL(23, 2)), local_cur, period FROM pair
 WHERE s_w IS NOT NULL AND NOT COALESCE(ABS(s_h - expected_h) <= 0.011, FALSE)
UNION ALL
SELECT ref, '상대 법인 없음', COALESCE(k_w, s_w), cur, period FROM pair WHERE s_w IS NOT NULL AND partner IS NULL;
