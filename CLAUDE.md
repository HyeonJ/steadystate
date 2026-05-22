# steadystate

> LLM 호출에 결함을 *일부러* 주입하고, 보호(재시도·서킷브레이커·폴백) 유무에 따른 **가용성·지연을 측정**하는 데모. 카오스 엔지니어링의 *steady-state hypothesis*에서 이름을 땄다.

## 이 프로젝트의 정체성

- **임무**: "서킷브레이커 다는 법"이 아니라, *비결정 실패를 재현하고 우아한 저하를 증명*한다. 측정과 트레이드오프 노출이 핵심.
- **포지셔닝**: 언어 불문 "LLM 신뢰성 엔지니어링". **Java/Spring은 첫 데모 수단일 뿐 경계가 아니다.** 원리(관측성·재시도·서킷브레이커·SLO·카오스)가 자산.
- **가치는 도구가 아니라 수치·회고**다. 코드는 수치를 만드는 수단. (회고: `docs/writeups/`)

## 핵심 원칙 (코드 수정 시 지킬 것)

- **오프라인·무비용**: API 키 없이 빌드·실행돼야 한다. 실제 provider는 *옵션*으로만 추가 (기본은 `FakeLlmClient`).
- **결정성·재현성**: `FaultInjectingLlmClient`는 시드 가능. "랜덤" 실패도 재현돼야 한다.
- **정직한 측정**: 좋아 보이는 수치를 위해 시나리오를 조작하지 말 것. 트레이드오프(가용성↑ vs 지연↑)를 숨기지 말고 드러낸다.
- **OSS 지향**: 코드·주석·README·회고는 영어. 커밋 메시지는 한글 OK.

## 구조

| 파일 | 역할 |
|---|---|
| `llm/LlmClient` | LLM 호출 추상화 (1메서드). 실 provider로 교체하는 지점 |
| `llm/FakeLlmClient` | 결정적 오프라인 스텁 |
| `llm/FaultInjectingLlmClient` | 결함 주입 데코레이터 (시드 가능) |
| `reliability/ResilientLlmService` | @Retry + @CircuitBreaker + 폴백 (Resilience4j) |
| `web/SummarizeController` | `POST /summarize` |
| `test/ReliabilityMeasurementTest` | 헤드라인 실험 (before/after 수치) |

## 빌드·실행

```bash
./gradlew build                                         # 컴파일 + 테스트
./gradlew test --tests ReliabilityMeasurementTest -i    # 측정 수치 콘솔 출력
./gradlew bootRun                                        # 서비스 (localhost:8080)
```

## 스택
Java 21 · Spring Boot 3.4 · Resilience4j 2 · Micrometer · Gradle 8.14 (wrapper)

## 로드맵
- [ ] 결함 유형 추가: malformed/partial output, latency spike, schema 위반
- [ ] 지속 장애 regime 실험 (브레이커 부하차단)
- [ ] 실 provider(Spring AI) 옵션 프로필
- [ ] Prometheus/Grafana 메트릭 (`/actuator/prometheus` 이미 켜짐)
