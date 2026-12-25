# datasource/sap-lab

tech-n-ai가 SAP ERP를 쓴다고 가정하고, 청구·회계·연결·마감 자료가 서로 맞는지 MySQL에서 시험하는 학습용 모듈이다. 회사, 회원, 금액은 모두 가상이고 실제 SAP 시스템에 접속하지 않는다.

서비스 코드와 떨어져 있다. 다른 모듈은 이 모듈에 의존하지 않고, 이 모듈도 서비스의 DB, Kafka, MongoDB를 쓰지 않는다.

## 실행

시험은 전용 MySQL 컨테이너(`127.0.0.1:3311`)에만 접속한다. 저장소 루트에서 실행한다.

```bash
docker compose -f datasource/sap-lab/docker-compose.yml up -d --wait
```

```bash
./gradlew :datasource-sap-lab:test
```

컨테이너가 꺼져 있으면 시험은 실패하지 않고 건너뛴다. 건너뛴 시험은 이유와 함께 콘솔에 `SKIPPED`로 나오므로, 통과했다고 보기 전에 이 표시가 없는지 확인한다. 시험은 데이터베이스를 매번 지우고 다시 만들므로 컨테이너에 다른 자료를 두지 않는다.

이 DB에는 비밀번호가 없다. 가상 자료만 있고 이 컴퓨터에서만 접속할 수 있게 열었다. 컨테이너를 끄려면 `up -d --wait` 대신 `down`을, 자료까지 지우려면 `down -v`를 쓴다.

## 자료

`src/test/resources/sap-lab/data/normal.zip`에 표 48개의 CSV가 62,229행 들어 있다. 한국, 미국, 일본 법인의 2027년 1~3월 자료이고, 회원 1,000명과 기업 고객 12곳은 난수 시드를 고정한 Python 프로그램으로 만든 가상 자료다. 생성 프로그램은 저장소에 넣지 않았다.

시험은 `SyntheticData.read`로 CSV를 읽고 `SyntheticData.load`로 넣는다. 부모 표부터 넣으므로 외래키를 끄지 않는다. 금액은 CSV의 글자 그대로 MySQL에 넘겨 부동소수점 오차가 생기지 않는다.

### 오류를 심은 자료

`experiment-1.zip`(오류 7건), `experiment-2.zip`(6건), `experiment-3.zip`(6건)에는 정상 자료와 내용이 다른 표만 들어 있다. 시험은 정상 자료에 이 표를 덮어써서 넣는다. 생성 프로그램이 있는 폴더에서 아래 코드로 만든 CSV 가운데 `normal.zip`과 다른 파일만 압축했다.

```python
import consol, experiments, world

for number, faults in enumerate((experiments.E1, experiments.E2, experiments.E3), start=1):
    company = world.World(tuple(faults))   # 오류를 심은 1분기 자료
    consol.consolidate(company)            # 세 법인을 합친 연결 전표
    world.save(company, f"experiment-{number}")
```

## 문서

- [데이터 모델](docs/data-model.md): 표 48개, 관계 37개, ERD, 외래키와 점검 쿼리를 나눈 기준
- [SQLite 점검을 MySQL로 옮기며 바꾼 것](docs/mysql-porting.md): 고친 쿼리와 이유, 변조 12건을 DB가 막았는지 점검이 찾았는지
- [시험 결과](docs/results.md): 행 수, 점검, 변조, 오류 탐지 결과와 한계
