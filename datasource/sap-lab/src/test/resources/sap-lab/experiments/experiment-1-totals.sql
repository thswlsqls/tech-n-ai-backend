-- 비교 대상: 회사와 월마다 앱의 결제 합계와 장부의 카드 입금 합계만 맞춰 본다. 회사코드, 월, 차이를 돌려준다.

-- 점검: 월 합계만 비교
SELECT p.bukrs, p.month, COALESCE(g.v, 0) - p.v AS difference
  FROM (SELECT bukrs, SUBSTR(pay_date, 5, 2) AS month, SUM(amount) v FROM tn_payment WHERE status = 'SUCCESS' GROUP BY bukrs, month) p
  LEFT JOIN (SELECT a.RBUKRS, SUBSTR(a.BUDAT, 5, 2) AS month, SUM(a.HSL) v
               FROM ACDOCA a JOIN BKPF b ON b.MANDT = a.RCLNT AND b.BUKRS = a.RBUKRS AND b.BELNR = a.BELNR AND b.GJAHR = a.GJAHR
              WHERE a.RLDNR = '0L' AND a.RACCT = '113100' AND b.AWTYP = 'FKKSU' AND b.AWKEY LIKE '%P'
              GROUP BY a.RBUKRS, month) g ON g.RBUKRS = p.bukrs AND g.month = p.month
 WHERE COALESCE(g.v, 0) <> p.v;
