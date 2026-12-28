# report-composer

공통 리포트 하나를 세워 두고, 테넌트마다 **다른 점만** 설정으로 얹는다.
조립된 문서는 단일 모델이라 웹·인쇄·엑셀이 모두 그 하나를 읽는다.

Java 21 · 코어는 외부 의존성 없음

---

## 어떤 문제를 푸는가

같은 리포트를 여러 고객에게 내보내는 제품에서는 요청이 끝없이 들어온다.

> "우리는 부록을 빼 주세요" · "요약은 한 장으로 줄여 주세요" · "'응시자' 말고 '지원자'로 써 주세요"
> "검토 의견을 맨 앞으로 올려 주세요" · "추이 그래프는 우리도 쓸 수 있나요?"

고객사마다 리포트를 따로 만들면 고객이 늘수록 손이 선형으로 늘고, **공통 로직이 바뀔 때 전부를 손봐야 한다.**
하나를 고치고 둘을 빠뜨리면 그 둘은 발견될 때까지 틀린 채로 나간다.

---

## 핵심 아이디어

테넌트별로 구성을 통째로 적어 두지 않는다. **차이만 적는다.**

```java
// 공통 — 모든 테넌트가 공유한다
BaseLayout.of("overview", "scores", "itemBreakdown", "trend", "recommendation", "comments", "appendix")

// 어느 테넌트의 차이 — 이게 전부다
LayoutOverlay.builder()
        .replace("overview", "briefOverview")   // 요약을 간이형으로
        .remove("appendix")                     // 부록 제외
        .order("scores", "briefOverview")       // 지표를 맨 앞으로
        .heading("itemBreakdown", "세부 항목 점수")
        .term("응시자", "지원자")
        .build();
```

공통이 바뀌면 모든 테넌트에 자동으로 반영되고, 테넌트 파일에는 "무엇이 다른지"만 남는다.

---

## 실제 출력

`mvn install && mvn -pl composer-demo exec:java`

```
공통 구성: overview → scores → itemBreakdown → trend → recommendation → comments → appendix
등록된 섹션 8개 · 출력 형식 3종

테넌트별 조립 결과
────────────────────────────────────────────────────────────────────────────────────
tenant-base           overview → scores → itemBreakdown → trend → recommendation → comments → appendix
tenant-brief          scores → briefOverview → itemBreakdown → comments
                      · trend 빠짐 — 허용되지 않은 기능: trend-section
                      · recommendation 빠짐 — 허용되지 않은 기능: recommendation-section
tenant-review-first   comments → overview → scores → itemBreakdown → trend → appendix
                      · recommendation 빠짐 — 허용되지 않은 기능: recommendation-section
────────────────────────────────────────────────────────────────────────────────────
```

테넌트 3개 × 형식 3종 = 9개 파일이 `out/`에 떨어진다.

```
tenant-base.web.html   tenant-base.print.html   tenant-base.xlsx
tenant-brief.web.html  tenant-brief.print.html  tenant-brief.xlsx
...
```

**섹션 구현과 조립 코드는 테넌트가 몇이든 그대로다.** 늘어나는 것은 변형 설정뿐이다.

---

## 설계

### 1. 변형은 적용 순서가 정해져 있다

순서가 고정돼 있지 않으면 같은 설정이 다른 결과를 낳는다.

```
1. 치환  공통 섹션을 다른 섹션으로 바꾼다
2. 제거  치환된 뒤의 식별자를 기준으로 뺀다
3. 추가  뒤에 붙인다. 이미 있으면 중복해 넣지 않는다
4. 순서  명시된 것이 앞으로 오고, 나머지는 그때까지의 순서를 지킨다
```

용어 치환도 마찬가지다. 앞 규칙이 바꿔 놓은 글자에 뒤 규칙이 다시 걸릴 수 있어,
선언한 차례대로 적용한다. 그래서 변형이 들고 있는 용어 맵은 **선언 순서를 지키는 불변 맵**이다.

`Map.copyOf`는 쓰지 않는다. 순회 순서를 보장하지 않고 JVM 실행마다 달라진다.
같은 JVM 안에서는 늘 같은 순서라 반복 호출로는 드러나지 않고, 재배포하고 나서야
같은 설정이 다른 리포트를 내는 형태로 나타난다.

### 2. 오타는 리포트를 만들기 전에 막는다

구성이 가리키는 섹션이 전부 등록돼 있는지 **조립기를 만들 때** 확인하고, 없으면 그 자리에서 터뜨린다.

같은 자리에서 **같은 섹션이 두 번 들어오는 구성**도 막는다.
치환 대상이 이미 공통에 있는 섹션이거나 순서 재지정에 같은 식별자가 두 번 들어오면
같은 섹션이 두 벌 나간다. 앞의 것만 남기고 조용히 합칠 수도 있지만,
그러면 설정이 틀렸다는 사실이 묻힌다.

**테넌트 식별자도 가린다.** 모르는 테넌트에 기본 거부를 적용하면,
오타 하나로 유료 섹션이 통째로 빠진 리포트가 예외 없이 만들어진다.
권한이 없는 것과 존재하지 않는 것은 다르다. 유료 기능을 사지 않은 테넌트는
`known(...)`으로 등록해 두고, 등록되지 않은 식별자로 조립하면 그 자리에서 터뜨린다.

가장 나쁜 실패는 문서가 만들어지긴 하는데 섹션 하나가 조용히 비어 있는 것이다.
아무도 예외를 보지 못하고, 고객사에 나간 뒤에야 발견된다.

### 3. 권한은 구성과 분리된 관문이다

유료로 파는 구성 요소를 구성 파일에서만 막으면, 설정을 잘못 건드렸을 때 그대로 나간다.
섹션이 "필요한 기능"을 선언하고, 조립할 때 테넌트의 권한을 따로 확인한다.

```java
// 섹션 쪽
public String requiredFeature() { return "trend-section"; }

// 권한 쪽 — 구성과 독립
FeatureMatrix.builder().grant("tenant-base", "trend-section").build()
```

구성에 들어 있어도 권한이 없으면 빠진다. 둘 중 하나만 맞아서는 나가지 않는다.

권한 판정은 "이 테넌트가 그 기능을 샀는가"만 답한다.
"그런 테넌트가 있는가"는 별도 질문이라 따로 묻는다(2절).

### 4. 왜 빠졌는지를 남긴다

> "이 테넌트 리포트에 왜 이 섹션이 없나"

운영에서 가장 자주 오는 질문이다. 조립할 때 사유를 함께 남겨 두면 설정을 뒤져 가며 추측하지 않아도 된다.

```
· trend 빠짐 — 허용되지 않은 기능: trend-section
· comments 빠짐 — 담을 내용이 없음
```

빈 섹션을 내보내지 않는 것도 여기서 처리한다. 섹션 구현이 `null`을 돌려주면 "담을 내용이 없음"으로 기록하고 건너뛴다.

### 5. 모델은 하나, 형식은 여럿

형식마다 모델을 따로 두면 같은 내용이 세 군데로 갈라져 한쪽만 고쳐진다.
섹션 종류를 `sealed`로 봉인해 두었기 때문에, 새 형식을 더할 때 **어떤 섹션을 빠뜨렸는지 컴파일 단계에서 드러난다.**

```java
switch (section) {
    case NarrativeSection narrative -> ...
    case TableSection table -> ...
    case MetricSection metrics -> ...
    // 섹션 종류가 늘면 여기서 컴파일이 깨진다
}
```

웹과 인쇄용은 **마크업을 공유하고 스타일만 다르다.** 마크업까지 따로 두면 두 형식의 내용이 어긋난다.

### 6. 바꾸는 것은 말이지 데이터가 아니다

용어 치환은 제목·문단·표의 열 이름·수치의 이름과 부가설명에 닿는다.
표의 행과 수치의 값은 건드리지 않는다.

표지도 같은 선을 따른다. 문서 제목과 **meta의 라벨**은 말이므로 바꾸고,
**meta의 값**은 데이터이므로 그대로 둔다. 거기에는 대상자 이름이 들어온다.
부제는 호출자가 넘기는 자유 값이라 말인지 데이터인지 가릴 수 없어 건드리지 않는다.
부제가 말이어야 하면 넘기기 전에 호출자가 바꾼다.

데이터까지 치환하면 사람 이름이나 자유 입력에 우연히 들어 있는 글자까지 바뀐다.
이 경계는 테스트로 못 박아 두었다.

### 7. 형식은 모듈 단위로 갈아 끼운다

```
composer-core   리포트 모델 · 조립 규칙 · HTML 렌더러   의존성 없음
composer-xlsx   Excel 렌더러                          Apache POI
composer-demo   실행 예제
```

코어는 `composer-xlsx`를 모른다. Excel이 필요 없는 쪽은 POI를 끌어오지 않는다.
형식이 하나 더 필요해도 코어는 그대로 둔 채 모듈을 더하면 된다.

### PDF에 대한 입장

PDF 바이너리를 직접 만들지 않는다. 인쇄용 렌더러는 **쪽 크기·여백·쪽 나눔이 정해진 HTML**까지 만들고,
변환은 헤드리스 브라우저나 변환 도구의 몫으로 둔다.

```css
@page { size: A4; margin: 18mm 16mm; }
section { page-break-inside: avoid; break-inside: avoid; }
thead { display: table-header-group; }   /* 쪽이 넘어가도 표 머리글이 따라간다 */
```

글꼴 내장과 렌더링 엔진은 배포 환경마다 다르다. 라이브러리가 떠안으면 환경에 묶이고,
한글 글꼴 하나로 저장소가 수 MB 무거워진다.

---

## 검증

```bash
mvn test
```

| 테스트 | 무엇을 증명하는가 |
| --- | --- |
| `TenantOverlayTest` | **신규 테넌트는 변형 설정만 더하면 된다** / 치환·제거·추가·순서가 정해진 차례로 적용된다 / 권한 없는 섹션은 사유와 함께 빠진다 / 등록되지 않은 섹션은 조립 전에 막힌다 / 용어 치환이 말에만 닿고 데이터는 건드리지 않는다 |
| `ConfigurationGuardTest` | 치환 충돌·순서 중복으로 섹션이 두 벌 되는 구성을 조립기 생성 때 막음 / **등록되지 않은 테넌트로 조립하면 터뜨림** / 유료 기능 없는 테넌트는 등록해 두면 정상 조립 |
| `TermBoundaryTest` | **치환이 선언 순서대로 적용된다** / 순서를 뒤집으면 결과도 뒤집힌다 / 변형이 선언 순서를 그대로 들고 있다 / 표지 meta의 라벨은 바뀌고 값은 그대로다 / 부제는 건드리지 않는다 |
| `RendererTest` | 웹과 인쇄용이 같은 섹션을 담는다 / 인쇄용에만 쪽 설정이 들어간다 / 본문의 꺾쇠와 따옴표가 마크업을 깨뜨리지 않는다 |
| `XlsxRendererTest` | 표는 별도 시트로 나간다 / 제목이 겹치거나 엑셀 금지 문자가 있어도 시트가 만들어진다 / 테넌트가 바꾼 제목이 시트 이름에도 반영된다 |

---

## 사용법

```java
ReportComposer<MyData> composer = new ReportComposer<>(
        sectionRegistry,     // 쓸 수 있는 섹션
        baseLayout,          // 공통 구성
        overlaysByTenant,    // 테넌트별 차이
        entitlements);       // 테넌트별 권한

Composition composition = composer.compose(data, "tenant-a", header);

new WebHtmlRenderer().render(composition.document(), out);
new PrintHtmlRenderer().render(composition.document(), out);
new XlsxRenderer().render(composition.document(), out);

composition.omissions().forEach(note ->
        log.info("{} 빠짐 — {}", note.sectionId(), note.reason()));
```

---

## 남은 트레이드오프

| 항목 | 내용 |
| --- | --- |
| 변형의 한계 | 섹션 추가·제거·순서·제목·용어까지만 설정으로 처리한다. 레이아웃 자체가 다른 요구(2단 구성, 전용 표지 디자인)는 섹션이나 렌더러를 새로 만들어야 한다 |
| 용어 치환의 거침 | 단순 문자열 치환이라 조사나 어미는 맞추지 못한다. 어형 변화가 필요한 언어에는 부족하다 |
| 순서 재지정의 표현력 | "이 섹션 바로 뒤에"처럼 상대 위치를 지정할 수 없다. 앞으로 끌어올리는 것만 된다 |
| 설정의 검증 범위 | 섹션 식별자·중복·테넌트 등록 여부는 확인하지만, 그 조합이 보기 좋은 문서가 되는지는 보지 않는다 |
| 테넌트 등록 부담 | 유료 기능을 사지 않은 테넌트도 `known(...)`으로 적어 둬야 한다. 등록을 빠뜨리면 조립이 실패한다. 오타를 묻는 쪽보다 낫다고 봤다 |
| 엑셀의 표현력 | 글과 수치를 한 시트에 늘어놓는 방식이라 서식이 단순하다. 차트나 병합 셀이 필요하면 렌더러를 손봐야 한다 |
| 테넌트 수 | 변형을 메모리에 들고 있는 전제다. 테넌트가 아주 많아지면 조회 단위로 바꿔야 한다 |
| 표지 라벨 충돌 | 서로 다른 meta 라벨이 치환 뒤 같은 말이 되면 한 줄로 합쳐진다. 지금은 막지 않는다 |

## 라이선스

MIT
