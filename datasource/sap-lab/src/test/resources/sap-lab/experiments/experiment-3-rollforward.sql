-- 계약부채 증감표: 월초 + 청구 - 수익 = 월말. 수익인식 보조원장의 월말 잔액을 총계정원장과 나란히 둔다.
-- 회사코드, 월, 월초, 청구, 수익, 월말, 총계정원장, 차이를 돌려준다.

-- 점검: 계약부채 증감표
WITH month_end (period, last_day) AS (
  VALUES ROW(1, '20270131'), ROW(2, '20270228'), ROW(3, '20270331')
), movement AS (
  SELECT t.BUKRS, m.period, m.last_day,
         COALESCE((SELECT SUM(BETRW) FROM FARR_D_POSTING WHERE COMPANY_CODE = t.BUKRS AND POST_CAT = 'OB'), 0) AS opening,
         COALESCE((SELECT SUM(BETRW) FROM FARR_D_POSTING WHERE RECON_KEY = CONCAT(t.BUKRS, LPAD(m.period, 3, '0')) AND POST_CAT = 'IN'), 0) AS invoiced,
         COALESCE((SELECT SUM(BETRW) FROM FARR_D_POSTING WHERE RECON_KEY = CONCAT(t.BUKRS, LPAD(m.period, 3, '0')) AND POST_CAT = 'RV'), 0) AS revenue
    FROM T001 t CROSS JOIN month_end m
), balance AS (
  SELECT movement.*, opening + SUM(invoiced - revenue) OVER (PARTITION BY BUKRS ORDER BY period) AS closing,
         -(SELECT SUM(HSL) FROM ACDOCA WHERE RLDNR = '0L' AND RBUKRS = movement.BUKRS AND RACCT = '231000' AND BUDAT <= movement.last_day) AS ledger
    FROM movement
)
SELECT BUKRS, period, closing - invoiced + revenue AS opening, invoiced, revenue, closing, ledger, ledger - closing AS difference
  FROM balance
 ORDER BY BUKRS, period;
