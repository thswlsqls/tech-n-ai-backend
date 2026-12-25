-- 무결성 점검 26개. 점검마다 어긋난 행을 돌려주므로 결과가 0행이면 통과다.
-- SQLite에서 옮기며 바꾼 식과 이유는 docs/mysql-porting.md에 있다.

-- 점검: 참조하는 앞 문서가 모두 있다
-- 번호는 docs/data-model.md의 관계 번호다.
SELECT 'R01' AS relation, c.sub_id AS ref FROM tn_plan_change c WHERE NOT EXISTS (SELECT 1 FROM tn_subscription p WHERE p.sub_id=c.sub_id)
UNION ALL
SELECT 'R02' AS relation, c.sub_id AS ref FROM tn_usage_event c WHERE NOT EXISTS (SELECT 1 FROM tn_subscription p WHERE p.sub_id=c.sub_id)
UNION ALL
SELECT 'R03' AS relation, c.sub_id AS ref FROM tn_payment c WHERE NOT EXISTS (SELECT 1 FROM tn_subscription p WHERE p.sub_id=c.sub_id)
UNION ALL
SELECT 'R04' AS relation, c.payment_id AS ref FROM psp_settlement c WHERE NOT EXISTS (SELECT 1 FROM tn_payment p WHERE p.payment_id=c.payment_id)
UNION ALL
SELECT 'R05' AS relation, c.payment_id AS ref FROM tn_sap_outbox c WHERE NOT EXISTS (SELECT 1 FROM tn_payment p WHERE p.payment_id=c.payment_id)
UNION ALL
SELECT 'R06' AS relation, c.opbel AS ref FROM tn_sap_outbox c WHERE NOT EXISTS (SELECT 1 FROM DFKKKO p WHERE p.OPBEL=c.opbel)
UNION ALL
SELECT 'R07' AS relation, c.VKONT AS ref FROM FKKVKP c WHERE NOT EXISTS (SELECT 1 FROM FKKVK p WHERE p.MANDT=c.MANDT AND p.VKONT=c.VKONT)
UNION ALL
SELECT 'R08' AS relation, c.GPART AS ref FROM FKKVKP c WHERE NOT EXISTS (SELECT 1 FROM BUT000 p WHERE p.CLIENT=c.MANDT AND p.PARTNER=c.GPART)
UNION ALL
SELECT 'R09' AS relation, c.VTKEY AS ref FROM DFKK_VT_I c WHERE NOT EXISTS (SELECT 1 FROM DFKK_VT_H p WHERE p.MANDT=c.MANDT AND p.VTKEY=c.VTKEY)
UNION ALL
SELECT 'R10' AS relation, c.VTKEY AS ref FROM DFKK_VT_H c WHERE NOT EXISTS (SELECT 1 FROM tn_subscription p WHERE p.sub_id=c.VTKEY)
UNION ALL
SELECT 'R11' AS relation, c.VTREF AS ref FROM BIT_ITEM c WHERE NOT EXISTS (SELECT 1 FROM DFKK_VT_H p WHERE p.VTKEY=c.VTREF)
UNION ALL
SELECT 'R12' AS relation, c.BILLDOCNO AS ref FROM BIT_ITEM c WHERE NOT EXISTS (SELECT 1 FROM DFKKINVBILL_H p WHERE p.BILLDOCNO=c.BILLDOCNO)
UNION ALL
SELECT 'R13' AS relation, c.BILLDOCNO AS ref FROM DFKKINVBILL_S c WHERE NOT EXISTS (SELECT 1 FROM DFKKINVBILL_H p WHERE p.MANDT=c.MANDT AND p.BILLDOCNO=c.BILLDOCNO)
UNION ALL
SELECT 'R14' AS relation, c.INVDOCNO AS ref FROM DFKKINVDOC_I c WHERE NOT EXISTS (SELECT 1 FROM DFKKINVDOC_H p WHERE p.MANDT=c.MANDT AND p.INVDOCNO=c.INVDOCNO)
UNION ALL
SELECT 'R15' AS relation, c.SRCDOCNO AS ref FROM DFKKINVDOC_I c WHERE NOT EXISTS (SELECT 1 FROM DFKKINVBILL_H p WHERE p.MANDT=c.MANDT AND p.BILLDOCNO=c.SRCDOCNO)
UNION ALL
SELECT 'R16' AS relation, c.OPBEL AS ref FROM DFKKINVDOC_I c WHERE NOT EXISTS (SELECT 1 FROM DFKKKO p WHERE p.MANDT=c.MANDT AND p.OPBEL=c.OPBEL)
UNION ALL
SELECT 'R17' AS relation, c.OPBEL AS ref FROM DFKKOP c WHERE NOT EXISTS (SELECT 1 FROM DFKKKO p WHERE p.MANDT=c.MANDT AND p.OPBEL=c.OPBEL)
UNION ALL
SELECT 'R18' AS relation, c.OPBEL AS ref FROM DFKKOPK c WHERE NOT EXISTS (SELECT 1 FROM DFKKKO p WHERE p.MANDT=c.MANDT AND p.OPBEL=c.OPBEL)
UNION ALL
SELECT 'R19' AS relation, c.AUGBL AS ref FROM DFKKOP c WHERE c.AUGBL IS NOT NULL AND NOT EXISTS (SELECT 1 FROM DFKKKO p WHERE p.MANDT=c.MANDT AND p.OPBEL=c.AUGBL)
UNION ALL
SELECT 'R20' AS relation, c.FIKEY AS ref FROM DFKKKO c WHERE NOT EXISTS (SELECT 1 FROM DFKKSUMC p WHERE p.MANDT=c.MANDT AND p.FIKEY=c.FIKEY)
UNION ALL
SELECT 'R21' AS relation, c.FIKEY AS ref FROM DFKKSUM c WHERE NOT EXISTS (SELECT 1 FROM DFKKSUMC p WHERE p.MANDT=c.MANDT AND p.FIKEY=c.FIKEY)
UNION ALL
SELECT 'R22' AS relation, c.HKONT AS ref FROM DFKKSUM c WHERE NOT EXISTS (SELECT 1 FROM SKA1 p WHERE p.SAKNR=c.HKONT)
UNION ALL
SELECT 'R23' AS relation, c.RLBEL AS ref FROM DFKKRP c WHERE NOT EXISTS (SELECT 1 FROM DFKKKO p WHERE p.MANDT=c.MANDT AND p.OPBEL=c.RLBEL)
UNION ALL
SELECT 'R24' AS relation, c.OPBEL AS ref FROM DFKKRP c WHERE NOT EXISTS (SELECT 1 FROM DFKKKO p WHERE p.MANDT=c.MANDT AND p.OPBEL=c.OPBEL)
UNION ALL
SELECT 'R25' AS relation, c.VKONT AS ref FROM FKKMAKO c WHERE NOT EXISTS (SELECT 1 FROM FKKVK p WHERE p.MANDT=c.MANDT AND p.VKONT=c.VKONT)
UNION ALL
SELECT 'R26' AS relation, c.VTREF AS ref FROM FARR_D_CONTRACT c WHERE NOT EXISTS (SELECT 1 FROM DFKK_VT_H p WHERE p.VTKEY=c.VTREF)
UNION ALL
SELECT 'R27' AS relation, c.CONTRACT_ID AS ref FROM FARR_D_POB c WHERE NOT EXISTS (SELECT 1 FROM FARR_D_CONTRACT p WHERE p.CONTRACT_ID=c.CONTRACT_ID)
UNION ALL
SELECT 'R28' AS relation, c.POB_ID AS ref FROM FARR_D_POSTING c WHERE NOT EXISTS (SELECT 1 FROM FARR_D_POB p WHERE p.POB_ID=c.POB_ID)
UNION ALL
SELECT 'R29' AS relation, c.BELNR AS ref FROM ACDOCA c WHERE NOT EXISTS (SELECT 1 FROM BKPF p WHERE p.MANDT=c.RCLNT AND p.BUKRS=c.RBUKRS AND p.BELNR=c.BELNR AND p.GJAHR=c.GJAHR)
UNION ALL
SELECT 'R30' AS relation, c.RACCT AS ref FROM ACDOCA c WHERE NOT EXISTS (SELECT 1 FROM SKA1 p WHERE p.SAKNR=c.RACCT)
UNION ALL
SELECT 'R31' AS relation, c.RASSC AS ref FROM ACDOCA c WHERE c.RASSC IS NOT NULL AND NOT EXISTS (SELECT 1 FROM T880 p WHERE p.MANDT=c.RCLNT AND p.RCOMP=c.RASSC)
UNION ALL
SELECT 'R32' AS relation, c.RCNTR AS ref FROM ACDOCA c WHERE c.RCNTR<>'' AND NOT EXISTS (SELECT 1 FROM CSKS p WHERE p.KOSTL=c.RCNTR)
UNION ALL
SELECT 'R33' AS relation, c.PRCTR AS ref FROM ACDOCA c WHERE NOT EXISTS (SELECT 1 FROM CEPC p WHERE p.PRCTR=c.PRCTR)
UNION ALL
SELECT 'R34' AS relation, c.BELNR AS ref FROM FEBEP c WHERE NOT EXISTS (SELECT 1 FROM BKPF p WHERE p.BELNR=c.BELNR)
UNION ALL
SELECT 'R35' AS relation, c.AWKEY AS ref FROM ACEPSOIT c WHERE c.AWKEY<>'' AND NOT EXISTS (SELECT 1 FROM BKPF p WHERE p.BELNR=c.AWKEY)
UNION ALL
SELECT 'R36' AS relation, c.belnr AS ref FROM x_journal_approval c WHERE NOT EXISTS (SELECT 1 FROM BKPF p WHERE p.BELNR=c.belnr)
UNION ALL
SELECT 'R37' AS relation, c.RCOMP AS ref FROM T001 c WHERE NOT EXISTS (SELECT 1 FROM T880 p WHERE p.MANDT=c.MANDT AND p.RCOMP=c.RCOMP);

-- 점검: 사용 기록 하나가 BIT 하나로만 들어갔다
SELECT e.event_id, COUNT(b.BITNO) AS items, SUM(b.BIT_AMOUNT) AS billed, e.amount
  FROM tn_usage_event e LEFT JOIN BIT_ITEM b ON b.SRCTAID = e.event_id
 GROUP BY e.event_id
HAVING COUNT(b.BITNO) <> 1 OR SUM(b.BIT_AMOUNT) <> e.amount;

-- 점검: BIT, 청구 문서, 인보이스의 금액이 같다
SELECT h.BILLDOCNO, bit.v AS bit_sum, src.v AS bill_sum, inv.v AS invoice_sum
  FROM DFKKINVBILL_H h
  LEFT JOIN (SELECT BILLDOCNO, SUM(BIT_AMOUNT) v FROM BIT_ITEM GROUP BY BILLDOCNO) bit ON bit.BILLDOCNO = h.BILLDOCNO
  LEFT JOIN (SELECT MANDT, BILLDOCNO, SUM(BIT_AMOUNT) v FROM DFKKINVBILL_S GROUP BY MANDT, BILLDOCNO) src
         ON src.MANDT = h.MANDT AND src.BILLDOCNO = h.BILLDOCNO
  LEFT JOIN (SELECT MANDT, SRCDOCNO, SUM(BETRW) v FROM DFKKINVDOC_I GROUP BY MANDT, SRCDOCNO) inv
         ON inv.MANDT = h.MANDT AND inv.SRCDOCNO = h.BILLDOCNO
 WHERE COALESCE(bit.v, 0) <> COALESCE(src.v, 0) OR COALESCE(src.v, 0) <> COALESCE(inv.v, 0);

-- 점검: 공식 문서 번호에 빈 번호가 없다
SELECT SUBSTR(EXBEL, 1, 2) AS country, COUNT(*) AS documents, MAX(CAST(SUBSTR(EXBEL, 6) AS UNSIGNED)) AS last_number
  FROM DFKKINVDOC_H
 GROUP BY country
HAVING documents <> last_number;

-- 점검: FI-CA 전표마다 고객 항목과 총계정 항목의 합이 0이다
SELECT k.OPBEL, op.v AS customer_sum, opk.v AS ledger_sum
  FROM DFKKKO k
  LEFT JOIN (SELECT MANDT, OPBEL, SUM(BETRW) v FROM DFKKOP GROUP BY MANDT, OPBEL) op ON op.MANDT = k.MANDT AND op.OPBEL = k.OPBEL
  LEFT JOIN (SELECT MANDT, OPBEL, SUM(BETRW) v FROM DFKKOPK GROUP BY MANDT, OPBEL) opk ON opk.MANDT = k.MANDT AND opk.OPBEL = k.OPBEL
 WHERE COALESCE(op.v, 0) + COALESCE(opk.v, 0) <> 0;

-- 점검: 결제 성공 1건이 입금 전표 1건이다
SELECT p.payment_id, COUNT(k.OPBEL) AS documents
  FROM tn_payment p LEFT JOIN DFKKKO k ON k.XBLNR = p.payment_id AND k.BLART = 'PY'
 WHERE p.status = 'SUCCESS'
 GROUP BY p.payment_id
HAVING COUNT(k.OPBEL) <> 1;

-- 점검: 대사 키마다 보낸 합계가 회계전표와 같다
SELECT s.FIKEY, s.HKONT, s.v AS sent, g.v AS posted
  FROM (SELECT FIKEY, HKONT, SUM(BETRW) v FROM DFKKSUM GROUP BY FIKEY, HKONT) s
  LEFT JOIN (SELECT b.AWKEY, a.RACCT, SUM(a.HSL) v
               FROM BKPF b JOIN ACDOCA a ON a.RCLNT = b.MANDT AND a.RBUKRS = b.BUKRS AND a.BELNR = b.BELNR AND a.GJAHR = b.GJAHR
              WHERE b.AWTYP = 'FKKSU' AND a.RLDNR = '0L'
              GROUP BY b.AWKEY, a.RACCT) g ON g.AWKEY = s.FIKEY AND g.RACCT = s.HKONT
 WHERE s.v <> COALESCE(g.v, 0);

-- 점검: 고객 미결 잔액이 총계정원장의 고객 채권과 같다
SELECT o.BUKRS, o.v AS open_items, g.v AS ledger
  FROM (SELECT BUKRS, SUM(BETRW) v FROM DFKKOP GROUP BY BUKRS) o
  LEFT JOIN (SELECT RBUKRS, SUM(HSL) v FROM ACDOCA WHERE RLDNR = '0L' AND RACCT = '121000' GROUP BY RBUKRS) g ON g.RBUKRS = o.BUKRS
 WHERE o.v <> COALESCE(g.v, 0);

-- 점검: 입금 예정일이 지난 PSP 묶음은 은행 입금액과 같다
SELECT p.payout_id, p.v AS expected, b.v AS received
  FROM (SELECT payout_id, SUM(net) v FROM psp_settlement WHERE payout_date <= '20270331' GROUP BY payout_id) p
  LEFT JOIN (SELECT XBLNR, SUM(IF(EPVOZ = 'H', KWBTR, -KWBTR)) v FROM FEBEP GROUP BY XBLNR) b ON b.XBLNR = p.payout_id
 WHERE p.v <> COALESCE(b.v, 0);

-- 점검: 카드 채권 잔액은 아직 정산 내역을 받지 못한 거래와 같다
SELECT c.BUKRS, g.v AS ledger, paid.v AS paid, returned.v AS returned, settled.v AS settled
  FROM T001 c
  JOIN (SELECT RBUKRS, SUM(HSL) v FROM ACDOCA WHERE RLDNR = '0L' AND RACCT = '113100' GROUP BY RBUKRS) g ON g.RBUKRS = c.BUKRS
  LEFT JOIN (SELECT bukrs, SUM(amount) v FROM tn_payment WHERE status = 'SUCCESS' GROUP BY bukrs) paid ON paid.bukrs = c.BUKRS
  LEFT JOIN (SELECT SUBSTR(k.FIKEY, 7, 2) country, SUM(r.BETRR) v
               FROM DFKKRP r JOIN DFKKKO k ON k.MANDT = r.MANDT AND k.OPBEL = r.RLBEL
              GROUP BY country) returned ON returned.country = SUBSTR(c.BUKRS, 1, 2)
  LEFT JOIN (SELECT bukrs, SUM(gross) v FROM psp_settlement GROUP BY bukrs) settled ON settled.bukrs = c.BUKRS
 WHERE g.v <> COALESCE(paid.v, 0) - COALESCE(returned.v, 0) - COALESCE(settled.v, 0);

-- 점검: 은행 명세의 합이 총계정원장의 예금 증감과 같다
SELECT f.BUKRS, f.v AS statement, g.v AS ledger
  FROM (SELECT BUKRS, SUM(IF(EPVOZ = 'H', KWBTR, -KWBTR)) v FROM FEBEP GROUP BY BUKRS) f
  LEFT JOIN (SELECT RBUKRS, SUM(HSL) v FROM ACDOCA WHERE RLDNR = '0L' AND RACCT = '100100' AND GJAHR = '2027' GROUP BY RBUKRS) g
         ON g.RBUKRS = f.BUKRS
 WHERE f.v <> COALESCE(g.v, 0);

-- 점검: 기간 기준 수행의무의 월 수익이 날짜 계산과 같다
-- 그 달 말까지 쌓인 수익에서 전달 말까지 쌓인 수익을 뺀다. 요금제 변경으로 중간에 잘린 수행의무는 다음 점검에서 본다.
-- 날짜가 비거나 기간이 0일이면 계산 결과가 NULL이다. <=>로 비교해 이런 행도 어긋난 것으로 본다.
WITH posted AS (
  SELECT p.POB_ID, SUBSTR(o.RECON_KEY, 5) AS period, p.TRX_PRICE AS price, IF(p.COMPANY_CODE = 'US01', 2, 0) AS digits,
         CAST(p.START_DATE AS DATE) AS a, CAST(p.END_DATE AS DATE) AS b, SUM(o.BETRW) AS v
    FROM FARR_D_POB p
    JOIN FARR_D_CONTRACT c ON c.CONTRACT_ID = p.CONTRACT_ID
    JOIN FARR_D_POSTING o ON o.POB_ID = p.POB_ID AND o.POST_CAT = 'RV'
   WHERE p.EVENT_TYPE = 'TM'
     AND NOT EXISTS (SELECT 1 FROM tn_plan_change g WHERE g.sub_id = c.VTREF AND g.change_date = p.END_DATE)
   GROUP BY p.POB_ID, SUBSTR(o.RECON_KEY, 5)
), days AS (
  SELECT posted.*, DATEDIFF(b, a) AS total,
         DATEDIFF(GREATEST(LEAST(DATE_ADD(DATE '2027-01-01', INTERVAL period - 1 MONTH), b), a), a) AS before_month,
         DATEDIFF(GREATEST(LEAST(DATE_ADD(DATE '2027-01-01', INTERVAL period + 0 MONTH), b), a), a) AS after_month
    FROM posted
)
SELECT POB_ID, period, v AS posted
  FROM days
 WHERE NOT (v <=> ROUND(price * after_month / total, digits)
                  - ROUND(price * before_month / total, digits));

-- 점검: 끝난 수행의무는 배분액을 모두 인식했다
SELECT p.POB_ID, p.TRX_PRICE, SUM(IF(o.POST_CAT = 'RV', -o.BETRW, o.BETRW)) AS remaining
  FROM FARR_D_POB p JOIN FARR_D_POSTING o ON o.POB_ID = p.POB_ID
 WHERE p.END_DATE <= '20270401' AND p.EVENT_TYPE = 'TM'
 GROUP BY p.POB_ID
HAVING remaining <> 0;

-- 점검: 계약부채 잔액이 수행의무별 잔액의 합과 같다
SELECT f.COMPANY_CODE, f.v AS subledger, g.v AS ledger
  FROM (SELECT COMPANY_CODE, SUM(IF(POST_CAT = 'RV', -BETRW, BETRW)) v FROM FARR_D_POSTING GROUP BY COMPANY_CODE) f
  LEFT JOIN (SELECT RBUKRS, -SUM(HSL) v FROM ACDOCA WHERE RLDNR = '0L' AND RACCT = '231000' GROUP BY RBUKRS) g ON g.RBUKRS = f.COMPANY_CODE
 WHERE f.v <> COALESCE(g.v, 0);

-- 점검: 청구 대체 계정과 이관 상대 계정이 월말에 0이다
SELECT RBUKRS, RACCT, IF(RACCT = '239000', CONCAT(GJAHR, POPER), '') AS month, SUM(HSL) AS balance
  FROM ACDOCA
 WHERE RLDNR = '0L' AND RACCT IN ('239000', '899000')
 GROUP BY RBUKRS, RACCT, month
HAVING balance <> 0;

-- 점검: 모든 전표의 차변과 대변이 같다(WSL)
-- 외화평가 전표(FXV)는 법인 통화 금액만 바꾸므로 거래 통화로는 비교하지 않는다.
SELECT a.RBUKRS, a.GJAHR, a.BELNR, a.RLDNR, SUM(a.WSL) AS difference
  FROM ACDOCA a JOIN BKPF b ON b.MANDT = a.RCLNT AND b.BUKRS = a.RBUKRS AND b.BELNR = a.BELNR AND b.GJAHR = a.GJAHR
 WHERE b.AWTYP <> 'FXV'
 GROUP BY a.RBUKRS, a.GJAHR, a.BELNR, a.RLDNR
HAVING difference <> 0;

-- 점검: 모든 전표의 차변과 대변이 같다(HSL)
SELECT RBUKRS, GJAHR, BELNR, RLDNR, SUM(HSL) AS difference
  FROM ACDOCA
 GROUP BY RBUKRS, GJAHR, BELNR, RLDNR
HAVING difference <> 0;

-- 점검: 모든 전표의 차변과 대변이 같다(KSL)
SELECT RBUKRS, GJAHR, BELNR, RLDNR, SUM(KSL) AS difference
  FROM ACDOCA
 GROUP BY RBUKRS, GJAHR, BELNR, RLDNR
HAVING difference <> 0;

-- 점검: 원화와 엔화 금액에 소수가 없다
SELECT BELNR, DOCLN, HSL, KSL
  FROM ACDOCA
 WHERE (RHCUR <> 'USD' AND HSL <> ROUND(HSL)) OR KSL <> ROUND(KSL);

-- 점검: 거래 통화가 법인 통화면 두 금액이 같다
SELECT BELNR, DOCLN, WSL, HSL
  FROM ACDOCA
 WHERE RWCUR = RHCUR AND WSL <> HSL;

-- 점검: 두 원장의 차이는 일본 리스 전표뿐이다
SELECT a.RBUKRS, a.GJAHR, a.BELNR, COUNT(DISTINCT a.RLDNR) AS ledgers, b.BKTXT
  FROM ACDOCA a JOIN BKPF b ON b.MANDT = a.RCLNT AND b.BUKRS = a.RBUKRS AND b.BELNR = a.BELNR AND b.GJAHR = a.GJAHR
 WHERE a.RBUKRS <> 'KR01'
   AND b.BKTXT NOT LIKE '%리스%' AND b.BKTXT NOT LIKE '사용권%' AND b.BKTXT NOT LIKE '임차료(일본%'
 GROUP BY a.RBUKRS, a.GJAHR, a.BELNR, b.BKTXT
HAVING ledgers <> 2;

-- 점검: 반제한 항목끼리 더하면 0이다
SELECT AUGBL, RACCT, ZUONR, SUM(HSL) AS balance
  FROM ACDOCA
 WHERE AUGBL <> '' AND RLDNR = '0L'
 GROUP BY AUGBL, RACCT, ZUONR
HAVING balance <> 0;

-- 점검: 연결 단위로 넘어온 법인 통화 금액이 회계전표와 같다
SELECT u.RBUNIT, u.v AS consolidation, g.v AS ledger
  FROM (SELECT RBUNIT, SUM(HSL) v FROM ACDOCU WHERE PLEVL = '' AND RITEM LIKE '4%' GROUP BY RBUNIT) u
  LEFT JOIN (SELECT a.RBUKRS, SUM(a.HSL) v
               FROM ACDOCA a
               JOIN T001 t ON t.MANDT = a.RCLNT AND t.BUKRS = a.RBUKRS
               JOIN SKA1 s ON s.MANDT = a.RCLNT AND s.KTOPL = t.KTOPL AND s.SAKNR = a.RACCT
              WHERE a.RLDNR = '0L' AND s.XBILK = ''
              GROUP BY a.RBUKRS) g ON g.RBUKRS = u.RBUNIT
 WHERE u.v <> COALESCE(g.v, 0);

-- 점검: 모든 연결 전표의 차변과 대변이 같다
SELECT DOCNR, SUM(KSL) AS difference FROM ACDOCU GROUP BY DOCNR HAVING difference <> 0;

-- 점검: 제거한 뒤 내부거래 잔액과 투자주식이 0이다
SELECT RITEM, SUM(KSL) AS balance
  FROM ACDOCU
 WHERE RITEM IN ('112500', '211500', '411900', '421800', '124000', '599999')
 GROUP BY RITEM
HAVING balance <> 0;

-- 점검: 환산차이가 순자산 계산과 같다(반올림 허용)
-- 연결 전표를 쓰지 않고 다시 계산한다: 순자산 × 환율 변동 + 월별 이익 × (기말 환율 - 평균 환율)
-- 행마다 원 단위로 반올림하므로 한 행에 0.5원까지 차이를 허용한다.
-- 환율이나 잔액이 없어 계산하지 못한 법인도 어긋난 것으로 본다.
WITH history (unit, cur, account, rate) AS (
  VALUES ROW('US01', 'USD', '311000', 1320.00), ROW('US01', 'USD', '321000', 1350.00),
         ROW('JP01', 'JPY', '311000', 9.10), ROW('JP01', 'JPY', '321000', 9.20)
), fx AS (
  SELECT KURST, FCURR, CAST(99999999 - GDATU AS CHAR) AS day, UKURS / FFACT AS rate
    FROM TCURR WHERE KURST IN ('AVG', 'CLO')
), capital AS (
  SELECT h.unit, h.cur, SUM(e.v) AS net_assets, SUM(e.v * h.rate) AS at_history
    FROM history h
    LEFT JOIN (SELECT RBUKRS, RACCT, -SUM(HSL) v FROM ACDOCA WHERE RLDNR = '0L' GROUP BY RBUKRS, RACCT) e
      ON e.RBUKRS = h.unit AND e.RACCT = h.account
   GROUP BY h.unit, h.cur
), income AS (
  SELECT a.RBUKRS AS unit, DATE_FORMAT(LAST_DAY(CONCAT('2027-', SUBSTR(a.POPER, 2), '-01')), '%Y%m%d') AS day, -SUM(a.HSL) AS v
    FROM ACDOCA a
    JOIN T001 t ON t.MANDT = a.RCLNT AND t.BUKRS = a.RBUKRS
    JOIN SKA1 s ON s.MANDT = a.RCLNT AND s.KTOPL = t.KTOPL AND s.SAKNR = a.RACCT
   WHERE a.RLDNR = '0L' AND a.GJAHR = '2027' AND s.XBILK = ''
   GROUP BY a.RBUKRS, a.POPER
), proof AS (
  SELECT c.unit, c.net_assets * closing.rate - c.at_history
         + (SELECT IF(COUNT(average.rate) = COUNT(*), COALESCE(SUM(i.v * (closing.rate - average.rate)), 0), NULL)
              FROM income i LEFT JOIN fx average ON average.KURST = 'AVG' AND average.FCURR = c.cur AND average.day = i.day
             WHERE i.unit = c.unit) AS v
    FROM capital c LEFT JOIN fx closing ON closing.KURST = 'CLO' AND closing.FCURR = c.cur AND closing.day = '20270331'
), ledger AS (
  SELECT RBUNIT, -SUM(IF(RITEM = '331000', KSL, 0)) AS v, COUNT(*) * 0.5 AS tolerance FROM ACDOCU WHERE PLEVL = '' GROUP BY RBUNIT
)
SELECT p.unit, p.v AS proof, l.v AS ledger, l.tolerance
  FROM proof p LEFT JOIN ledger l ON l.RBUNIT = p.unit
 WHERE NOT COALESCE(ABS(p.v - l.v) <= l.tolerance, FALSE);
