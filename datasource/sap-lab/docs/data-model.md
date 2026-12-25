# SAP 실험용 데이터 모델

합성데이터를 MySQL에 넣기 위해 표와 표 사이의 관계를 정한 문서다. 회사, 회원, 금액은 모두 가상이다. SAP 표는 실험에 필요한 열만 옮긴 축약본이고, 실제 SAP 시스템의 테이블 정의가 아니다.

## 1. 규칙

### 외래키와 점검 쿼리를 나누는 기준

자식 표에 부모 기본 키 전체에 대응하는 열이 있으면 외래키를 건다. 하나라도 없으면 점검 쿼리로 확인한다. 외래키는 틀린 자료가 들어오는 것을 막고, 점검 쿼리는 들어온 뒤에 찾는다.

MySQL의 InnoDB에서는 부모 키의 일부 열만 참조하는 외래키도 만들 수 있다. 하지만 SQL 표준이 아니고, MySQL 8.4.0에는 이런 외래키를 막는 설정(`restrict_fk_on_non_standard_key`)이 [추가됐다](https://dev.mysql.com/doc/mysql-shell/26.10/en/mysql-shell-utilities-dump-instance-schema.html). 그래서 쓰지 않는다. 점검 쿼리로 넘긴 관계를 외래키로 만들려고 SAP 표에 없는 열을 더하지도 않는다.

### 열 형식

| 자료 | 형식 | 이유 |
|---|---|---|
| 문자 | `VARCHAR(80)` | 실제 SAP 필드 길이를 공식 자료로 확인하지 못해 한 가지로 두었다. 자료의 가장 긴 값은 68자다 |
| 날짜 | `CHAR(8)` | SAP의 `YYYYMMDD` 표기를 그대로 쓴다. 환율표의 `GDATU`는 99999999에서 날짜를 뺀 값이라 날짜가 아니라 문자로 둔다 |
| 금액 | `DECIMAL(23,2)` | 원, 달러, 엔을 오차 없이 더한다 |
| 환율, 단가, 작업 시간 | `DECIMAL(15,5)` | 소수점 아래 5자리까지 쓴다 |
| 건수 | `BIGINT` | |

열 이름과 설명은 이 문서에 옮기지 않고, 표를 만드는 SQL에 `COMMENT`로 적는다.

문자 비교는 `utf8mb4_0900_bin`으로 한다. MySQL 8.0의 기본값은 대소문자를 구분하지 않는데, 비교할 기준 결과는 대소문자를 구분하는 SQLite에서 나왔다.

### 빈 값과 NULL

아래 네 열만 빈 값을 NULL로 바꾼다. 외래키로 묶는 열은 빈 문자열을 넣으면 "빈 이름을 가진 부모"를 찾다가 거부되고, 날짜 열의 빈 문자열은 날짜가 아니다.

| 열 | 빈 값 | 전체 행 | 이유 |
|---|---|---|---|
| `DFKKOP.AUGBL` | 40 | 3,956 | 아직 반제하지 않아 반제 전표가 없다 |
| `DFKKOP.AUGDT` | 40 | 3,956 | 아직 반제하지 않은 항목이라 날짜가 없다 |
| `ACDOCA.RASSC` | 4,570 | 4,712 | 그룹 안의 다른 법인과 관계없는 행이다. 법인 간 거래 전표에서도 은행이나 외환차이 행 67건에는 상대 법인이 없다 |
| `ACDOCA.AUGDT` | 4,600 | 4,712 | 반제하지 않은 행이다. 1,347건은 미결 항목이고, 3,253건은 은행·비용·세금처럼 미결 관리를 하지 않는 계정이라 앞으로도 날짜가 생기지 않는다 |

그 밖의 빈 문자열은 그대로 둔다. `SKA1.XBILK`의 빈칸이 손익 계정을 뜻하고 `BKPF.LDGRP`의 빈칸이 모든 원장을 뜻하듯이, 빈칸 자체가 값인 열이 많다. 기본 키가 아닌 열은 NULL을 허용하지만, NULL이 들어가는 열은 위의 네 개뿐이다.

### 이 저장소의 공통 규칙과 다른 점

TSID 기본 키, `BaseEntity`, 이력 테이블, soft delete를 쓰지 않는다. SAP 전표는 회사코드·전표번호·회계연도처럼 업무 번호로 찾고 이어지므로, 기본 키를 바꾸면 이 실험에서 확인하려는 관계가 사라진다. 전표는 지우지 않고 반대 전표로 취소하므로 soft delete도 맞지 않는다. 다른 모듈은 이 모듈에 의존하지 않는다.

## 2. 표 48개

### tech-n-ai 앱과 결제대행사

| 표 | 하는 일 | 기본 키 | 행 수 |
|---|---|---|---|
| `tn_plan` | 요금제와 법인별 가격 | `plan_id`, `bukrs` | 12 |
| `tn_subscription` | 회원과 구독. 이름과 이메일은 없다 | `sub_id` | 1,012 |
| `tn_plan_change` | 구독 중간의 변경 | `change_id` | 16 |
| `tn_usage_event` | 기업 고객의 API 사용 기록(하루·API별 합계) | `event_id` | 2,160 |
| `tn_credit_usage` | AI 크레딧 월 사용량 | `sub_id`, `term_start`, `period` | 226 |
| `tn_payment` | 결제 시도와 결과 | `payment_id` | 2,002 |
| `tn_sap_outbox` | SAP로 보낸 결제 전기 요청. 보내기 전에 먼저 쓴다 | `payment_id` | 1,929 |
| `psp_settlement` | 결제대행사(PSP) 정산 내역 | `txn_id` | 1,920 |

### 조직과 기준정보

| 표 | 하는 일 | 기본 키 | 행 수 |
|---|---|---|---|
| `T001` | 회사코드 | `MANDT`, `BUKRS` | 3 |
| `T880` | 그룹 회사(거래 상대 법인) | `MANDT`, `RCOMP` | 3 |
| `TKA01` | 관리회계 영역 | `MANDT`, `KOKRS` | 1 |
| `TKA02` | 관리회계 영역과 회사코드 배정 | `MANDT`, `BUKRS` | 3 |
| `SKA1` | 계정(계정과목표 단계) | `MANDT`, `KTOPL`, `SAKNR` | 37 |
| `SKB1` | 계정(회사코드 단계) | `MANDT`, `BUKRS`, `SAKNR` | 111 |
| `CSKS` | 코스트센터 | `MANDT`, `KOKRS`, `KOSTL`, `DATBI` | 9 |
| `CEPC` | 손익센터 | `MANDT`, `PRCTR`, `DATBI` | 3 |
| `TCURR` | 환율. GDATU는 99999999에서 날짜를 뺀 값 | `MANDT`, `KURST`, `FCURR`, `TCURR`, `GDATU` | 196 |
| `T001B` | 열려 있는 전기 기간(2027년 3월 마감 뒤 상태) | `MANDT`, `RRCTY`, `BUKRS`, `MKOAR`, `BKONT` | 15 |
| `BUT000` | 비즈니스 파트너. 개인 회원은 가명 번호만 쓴다 | `CLIENT`, `PARTNER` | 1,012 |

### FI-CA와 청구

| 표 | 하는 일 | 기본 키 | 행 수 |
|---|---|---|---|
| `FKKVK` | 계약 계정 머리 | `MANDT`, `VKONT` | 1,012 |
| `FKKVKP` | 계약 계정과 파트너 | `MANDT`, `VKONT`, `GPART` | 1,012 |
| `DFKK_VT_H` | provider contract 머리 | `MANDT`, `VTKEY` | 1,012 |
| `DFKK_VT_I` | provider contract 품목. 요금제가 바뀌면 VTPID가 새로 생긴다 | `MANDT`, `VTKEY`, `VTPID`, `VALFR` | 1,023 |
| `BIT_ITEM` | 청구 대상 항목(BIT). 실제 이름은 클래스마다 생성되는 /1FE/0…이다 | `BITNO` | 4,118 |
| `DFKKINVBILL_H` | 청구 문서 머리 | `MANDT`, `BILLDOCNO` | 1,983 |
| `DFKKINVBILL_S` | 청구 문서의 원천(BIT 묶음) | `MANDT`, `BILLDOCNO`, `BILLDOCSRCITEM` | 2,030 |
| `DFKKINVDOC_H` | 인보이스 머리 | `MANDT`, `INVDOCNO` | 1,983 |
| `DFKKINVDOC_I` | 인보이스 품목 | `MANDT`, `INVDOCNO`, `INVDOCITEM` | 2,030 |
| `DFKKKO` | FI-CA 전표 머리 | `MANDT`, `OPBEL` | 4,139 |
| `DFKKOP` | FI-CA 고객 미결 항목 | `MANDT`, `OPBEL`, `OPUPW`, `OPUPK`, `OPUPZ` | 3,956 |
| `DFKKOPK` | FI-CA 총계정 항목 | `MANDT`, `OPBEL`, `OPUPK` | 6,273 |
| `DFKKRP` | 반송 로트 품목(chargeback) | `MANDT`, `KEYR1`, `POSRA` | 3 |
| `FKKMAKO` | 독촉 이력 | `MANDT`, `LAUFD`, `LAUFI`, `GPART`, `VKONT`, `MAZAE` | 17 |
| `DFKKSUM` | 총계정원장으로 보낼 합계 | `MANDT`, `BUKRS`, `FIKEY`, `HKONT`, `MWSKZ`, `PRCTR` | 1,991 |
| `DFKKSUMC` | 대사 키 상태 | `MANDT`, `FIKEY` | 708 |

### 수익인식(RAR)

| 표 | 하는 일 | 기본 키 | 행 수 |
|---|---|---|---|
| `FARR_D_CONTRACT` | 수익 계약 | `CONTRACT_ID` | 1,011 |
| `FARR_D_POB` | 수행의무 | `POB_ID` | 2,939 |
| `FARR_D_POSTING` | 수익인식 전기 자료 | `RECON_KEY`, `POB_ID`, `POST_CAT` | 7,804 |

### 총계정원장

| 표 | 하는 일 | 기본 키 | 행 수 |
|---|---|---|---|
| `BKPF` | 회계전표 머리 | `MANDT`, `BUKRS`, `BELNR`, `GJAHR` | 1,120 |
| `ACDOCA` | 통합 전표 품목(Universal Journal) | `RCLNT`, `RLDNR`, `RBUKRS`, `GJAHR`, `BELNR`, `DOCLN` | 4,712 |
| `FEBEP` | 은행 명세 품목 | `MANDT`, `KUKEY`, `ESNUM` | 218 |
| `ACEPSOIT` | 발생액 전기 품목 | `MANDT`, `BUKRS`, `OBJID`, `POPER` | 3 |

### 연결(Group Reporting)

| 표 | 하는 일 | 기본 키 | 행 수 |
|---|---|---|---|
| `ACDOCU` | 연결 전표 | `RCLNT`, `RLDNR`, `RYEAR`, `DOCNR`, `DOCLN` | 268 |

### 마감과 통제

| 표 | 하는 일 | 기본 키 | 행 수 |
|---|---|---|---|
| `AGR_USERS` | 사용자에게 준 역할 | `MANDT`, `AGR_NAME`, `UNAME`, `FROM_DAT`, `TO_DAT` | 32 |
| `x_sod_rule` | 함께 가지면 안 되는 역할(실험용 표) | `rule_id` | 7 |
| `x_journal_approval` | 수기 전표 승인 기록(실제로는 workflow 로그) | `bukrs`, `belnr` | 108 |
| `x_period_close` | 법인별 기간을 닫은 날(실험용 표) | `bukrs`, `poper` | 9 |
| `x_close_task` | 월마감 작업 목록. 시간은 가정 | `task_id` | 38 |

전체 62,229행이다. `tn_`과 `psp_`로 시작하는 표는 앱과 결제대행사의 자료이고, `x_`로 시작하는 표는 마감과 통제 실험을 위해 만들었다. 모두 SAP 표가 아니다.

## 3. 관계 37개

외래키 26개, 점검 쿼리 11개다. 외래키로 정한 관계는 정상 자료에서 부모가 없는 행이 0건임을 확인했다.

| 번호 | 자식 | 부모 | 구분 | 이유 |
|---|---|---|---|---|
| R01 | `tn_plan_change` (sub_id) | `tn_subscription` (sub_id) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R02 | `tn_usage_event` (sub_id) | `tn_subscription` (sub_id) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R03 | `tn_payment` (sub_id) | `tn_subscription` (sub_id) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R04 | `psp_settlement` (payment_id) | `tn_payment` (payment_id) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R05 | `tn_sap_outbox` (payment_id) | `tn_payment` (payment_id) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R06 | `tn_sap_outbox` (opbel) | `DFKKKO` (OPBEL) | 점검 쿼리 | 부모 키의 `MANDT` 열이 자식에 없다 |
| R07 | `FKKVKP` (MANDT, VKONT) | `FKKVK` (MANDT, VKONT) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R08 | `FKKVKP` (MANDT, GPART) | `BUT000` (CLIENT, PARTNER) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R09 | `DFKK_VT_I` (MANDT, VTKEY) | `DFKK_VT_H` (MANDT, VTKEY) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R10 | `DFKK_VT_H` (VTKEY) | `tn_subscription` (sub_id) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R11 | `BIT_ITEM` (VTREF) | `DFKK_VT_H` (VTKEY) | 점검 쿼리 | 부모 키의 `MANDT` 열이 자식에 없다 |
| R12 | `BIT_ITEM` (BILLDOCNO) | `DFKKINVBILL_H` (BILLDOCNO) | 점검 쿼리 | 부모 키의 `MANDT` 열이 자식에 없다 |
| R13 | `DFKKINVBILL_S` (MANDT, BILLDOCNO) | `DFKKINVBILL_H` (MANDT, BILLDOCNO) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R14 | `DFKKINVDOC_I` (MANDT, INVDOCNO) | `DFKKINVDOC_H` (MANDT, INVDOCNO) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R15 | `DFKKINVDOC_I` (MANDT, SRCDOCNO) | `DFKKINVBILL_H` (MANDT, BILLDOCNO) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R16 | `DFKKINVDOC_I` (MANDT, OPBEL) | `DFKKKO` (MANDT, OPBEL) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R17 | `DFKKOP` (MANDT, OPBEL) | `DFKKKO` (MANDT, OPBEL) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R18 | `DFKKOPK` (MANDT, OPBEL) | `DFKKKO` (MANDT, OPBEL) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R19 | `DFKKOP` (MANDT, AUGBL) | `DFKKKO` (MANDT, OPBEL) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다. 빈 값 40건은 NULL로 넣는다 |
| R20 | `DFKKKO` (MANDT, FIKEY) | `DFKKSUMC` (MANDT, FIKEY) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R21 | `DFKKSUM` (MANDT, FIKEY) | `DFKKSUMC` (MANDT, FIKEY) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R22 | `DFKKSUM` (HKONT) | `SKA1` (SAKNR) | 점검 쿼리 | 부모 키에 계정과목표(`KTOPL`)가 있는데 자식에 없다 |
| R23 | `DFKKRP` (MANDT, RLBEL) | `DFKKKO` (MANDT, OPBEL) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R24 | `DFKKRP` (MANDT, OPBEL) | `DFKKKO` (MANDT, OPBEL) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R25 | `FKKMAKO` (MANDT, VKONT) | `FKKVK` (MANDT, VKONT) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R26 | `FARR_D_CONTRACT` (VTREF) | `DFKK_VT_H` (VTKEY) | 점검 쿼리 | 부모 키의 `MANDT` 열이 자식에 없다 |
| R27 | `FARR_D_POB` (CONTRACT_ID) | `FARR_D_CONTRACT` (CONTRACT_ID) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R28 | `FARR_D_POSTING` (POB_ID) | `FARR_D_POB` (POB_ID) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R29 | `ACDOCA` (RCLNT, RBUKRS, BELNR, GJAHR) | `BKPF` (MANDT, BUKRS, BELNR, GJAHR) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |
| R30 | `ACDOCA` (RACCT) | `SKA1` (SAKNR) | 점검 쿼리 | 부모 키에 계정과목표(`KTOPL`)가 있는데 자식에 없다 |
| R31 | `ACDOCA` (RCLNT, RASSC) | `T880` (MANDT, RCOMP) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다. 빈 값 4,570건은 NULL로 넣는다 |
| R32 | `ACDOCA` (RCNTR) | `CSKS` (KOSTL) | 점검 쿼리 | 부모 키에 관리회계 영역(`KOKRS`)과 유효 종료일(`DATBI`)이 있는데 자식에 없다 |
| R33 | `ACDOCA` (PRCTR) | `CEPC` (PRCTR) | 점검 쿼리 | 부모 키에 유효 종료일(`DATBI`)이 있는데 자식에 없다 |
| R34 | `FEBEP` (BELNR) | `BKPF` (BELNR) | 점검 쿼리 | 부모 키의 `GJAHR` 열이 자식에 없다 |
| R35 | `ACEPSOIT` (AWKEY) | `BKPF` (BELNR) | 점검 쿼리 | 부모 키의 `GJAHR` 열이 자식에 없다 |
| R36 | `x_journal_approval` (belnr) | `BKPF` (BELNR) | 점검 쿼리 | 부모 키의 `MANDT`, `GJAHR` 열이 자식에 없다 |
| R37 | `T001` (MANDT, RCOMP) | `T880` (MANDT, RCOMP) | 외래키 | 부모 기본 키 전체에 대응하는 열이 있다 |

### 계정에 더 거는 외래키

R22와 R30은 계정과목표 열이 없어 `SKA1`을 참조할 수 없다. 대신 회사코드 단계의 계정 표 `SKB1`은 키가 모두 있으므로 외래키를 건다. 전표의 회사코드에 만들어 둔 계정에만 전기할 수 있다는 뜻이다.

| 번호 | 자식 | 부모 |
|---|---|---|
| X01 | `DFKKSUM` (MANDT, BUKRS, HKONT) | `SKB1` (MANDT, BUKRS, SAKNR) |
| X02 | `ACDOCA` (RCLNT, RBUKRS, RACCT) | `SKB1` (MANDT, BUKRS, SAKNR) |

## 4. ERD

실선은 외래키, 점선은 점검 쿼리로 확인하는 관계다. 부모 쪽이 `|o`인 R19와 R31은 부모가 없을 수 있다. 다른 영역의 표도 이어지면 함께 그렸다. 관계가 없는 표는 2장에만 있다.

### 앱에서 청구까지

```mermaid
erDiagram
    tn_subscription ||--o{ tn_plan_change : "R01"
    tn_subscription ||--o{ tn_usage_event : "R02"
    tn_subscription ||--o{ tn_payment : "R03"
    tn_payment ||--o{ psp_settlement : "R04"
    tn_payment ||--o{ tn_sap_outbox : "R05"
    DFKKKO ||..o{ tn_sap_outbox : "R06"
    tn_subscription ||--o{ DFKK_VT_H : "R10"
    DFKK_VT_H ||..o{ BIT_ITEM : "R11"
    DFKKINVBILL_H ||..o{ BIT_ITEM : "R12"
    DFKK_VT_H ||..o{ FARR_D_CONTRACT : "R26"
```

### 청구, 채권, 총계정원장으로 보내는 합계

```mermaid
erDiagram
    FKKVK ||--o{ FKKVKP : "R07"
    BUT000 ||--o{ FKKVKP : "R08"
    DFKK_VT_H ||--o{ DFKK_VT_I : "R09"
    DFKKINVBILL_H ||..o{ BIT_ITEM : "R12"
    DFKKINVBILL_H ||--o{ DFKKINVBILL_S : "R13"
    DFKKINVDOC_H ||--o{ DFKKINVDOC_I : "R14"
    DFKKINVBILL_H ||--o{ DFKKINVDOC_I : "R15"
    DFKKKO ||--o{ DFKKINVDOC_I : "R16"
    DFKKKO ||--o{ DFKKOP : "R17"
    DFKKKO ||--o{ DFKKOPK : "R18"
    DFKKKO |o--o{ DFKKOP : "R19"
    DFKKSUMC ||--o{ DFKKKO : "R20"
    DFKKSUMC ||--o{ DFKKSUM : "R21"
    SKA1 ||..o{ DFKKSUM : "R22"
    DFKKKO ||--o{ DFKKRP : "R23"
    DFKKKO ||--o{ DFKKRP : "R24"
    FKKVK ||--o{ FKKMAKO : "R25"
    SKB1 ||--o{ DFKKSUM : "X01"
```

### 수익인식, 총계정원장, 통제

```mermaid
erDiagram
    DFKK_VT_H ||..o{ FARR_D_CONTRACT : "R26"
    FARR_D_CONTRACT ||--o{ FARR_D_POB : "R27"
    FARR_D_POB ||--o{ FARR_D_POSTING : "R28"
    BKPF ||--o{ ACDOCA : "R29"
    SKA1 ||..o{ ACDOCA : "R30"
    T880 |o--o{ ACDOCA : "R31"
    CSKS ||..o{ ACDOCA : "R32"
    CEPC ||..o{ ACDOCA : "R33"
    BKPF ||..o{ FEBEP : "R34"
    BKPF ||..o{ ACEPSOIT : "R35"
    BKPF ||..o{ x_journal_approval : "R36"
    T880 ||--o{ T001 : "R37"
    SKB1 ||--o{ ACDOCA : "X02"
```
