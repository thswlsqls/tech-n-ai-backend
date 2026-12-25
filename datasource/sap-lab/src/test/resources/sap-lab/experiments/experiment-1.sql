-- 실험 1. 청구에서 장부까지: 앱의 기록과 전표를 건별로 비교한다.
-- 탐지 쿼리는 참조번호, 금액 차이, 회사코드를 돌려준다.

-- 점검: 사용 기록과 BIT를 건별로 비교
SELECT e.event_id AS ref, CAST(COALESCE(SUM(b.BIT_AMOUNT), 0) - e.amount AS DECIMAL(23, 2)) AS amount, s.bukrs
  FROM tn_usage_event e
  JOIN tn_subscription s ON s.sub_id = e.sub_id
  LEFT JOIN BIT_ITEM b ON b.SRCTAID = e.event_id
 GROUP BY e.event_id
HAVING COUNT(b.BITNO) <> 1;

-- 점검: 결제와 입금 전표를 건별로 비교
SELECT p.payment_id AS ref, CAST((COUNT(k.OPBEL) - 1) * p.amount AS DECIMAL(23, 2)) AS amount, p.bukrs
  FROM tn_payment p LEFT JOIN DFKKKO k ON k.XBLNR = p.payment_id AND k.BLART = 'PY'
 WHERE p.status = 'SUCCESS'
 GROUP BY p.payment_id
HAVING COUNT(k.OPBEL) <> 1;

-- 점검: 요금제를 올린 날 옛 요금의 차감 항목이 있는지 확인
SELECT c.sub_id AS ref, CAST(0 AS DECIMAL(23, 2)) AS amount, s.bukrs
  FROM tn_plan_change c JOIN tn_subscription s ON s.sub_id = c.sub_id
 WHERE c.kind = 'UPGRADE'
   AND NOT EXISTS (SELECT 1 FROM BIT_ITEM b WHERE b.VTREF = c.sub_id AND b.BITTYPE = 'CREDIT' AND b.BITDATE = c.change_date);

-- 점검: PSP 입금 묶음과 은행 입금을 비교
SELECT p.payout_id AS ref, COALESCE(b.v, 0) - p.v AS amount, p.bukrs
  FROM (SELECT payout_id, bukrs, SUM(net) v FROM psp_settlement WHERE payout_date <= '20270331' GROUP BY payout_id, bukrs) p
  LEFT JOIN (SELECT XBLNR, SUM(IF(EPVOZ = 'H', KWBTR, -KWBTR)) v FROM FEBEP GROUP BY XBLNR) b ON b.XBLNR = p.payout_id
 WHERE COALESCE(b.v, 0) <> p.v;

-- 점검: 대사 키별 합계와 회계전표를 비교
SELECT s.FIKEY AS ref, CAST(-SUM(ABS(s.BETRW)) / 2 AS DECIMAL(23, 2)) AS amount, s.BUKRS
  FROM DFKKSUM s
 WHERE NOT EXISTS (SELECT 1 FROM BKPF b WHERE b.AWTYP = 'FKKSU' AND b.AWKEY = s.FIKEY)
 GROUP BY s.FIKEY, s.BUKRS;
