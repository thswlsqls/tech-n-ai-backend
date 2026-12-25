-- 비교 대상: 법인 쌍마다 월말 채권 합계와 채무 합계를 기말 환율로 바꿔 비교한다. 1,000원까지는 단수 차이로 본다.
-- 자회사, 월, 차이(원)를 돌려준다.

-- 점검: 월말 잔액만 비교
WITH month_end (period, last_day) AS (
  VALUES ROW(1, '20270131'), ROW(2, '20270228'), ROW(3, '20270331')
), difference AS (
  SELECT t.BUKRS, m.period,
         COALESCE((SELECT SUM(HSL) FROM ACDOCA
                    WHERE RLDNR = '0L' AND RBUKRS = 'KR01' AND RACCT = '131000' AND RASSC = t.BUKRS AND BUDAT <= m.last_day), 0)
         + COALESCE((SELECT SUM(HSL) FROM ACDOCA
                      WHERE RLDNR = '0L' AND RBUKRS = t.BUKRS AND RACCT = '212000' AND BUDAT <= m.last_day), 0) * r.UKURS / r.FFACT AS v
    FROM T001 t
    CROSS JOIN month_end m
    LEFT JOIN TCURR r ON r.KURST = 'CLO' AND r.FCURR = t.WAERS AND r.GDATU = 99999999 - m.last_day
   WHERE t.BUKRS <> 'KR01'
)
SELECT BUKRS, period, CAST(v AS DECIMAL(23, 0)) AS difference FROM difference WHERE NOT COALESCE(ABS(v) <= 1000, FALSE);
