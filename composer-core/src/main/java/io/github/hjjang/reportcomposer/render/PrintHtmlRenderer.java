package io.github.hjjang.reportcomposer.render;

/**
 * 종이로 넘기기 위한 리포트.
 *
 * <p>PDF 바이너리를 직접 만들지 않는다. 변환은 헤드리스 브라우저나 변환 도구의 몫으로 두고,
 * 여기서는 페이지 크기·여백·쪽 나눔이 정해진 마크업까지만 만든다.
 * 글꼴 내장과 렌더링 엔진은 배포 환경마다 다르므로, 라이브러리가 떠안으면 환경에 묶인다.
 *
 * @author hjjang
 */
public class PrintHtmlRenderer extends HtmlReportRenderer {

    @Override
    public String formatId() {
        return "print";
    }

    @Override
    protected String stylesheet() {
        return """
                @page { size: A4; margin: 18mm 16mm; }
                :root { --ink:#000; --muted:#555; --line:#999; }
                * { box-sizing: border-box; }
                body { margin:0; color:var(--ink); background:#fff;
                       font-family:"Apple SD Gothic Neo","Noto Sans KR",serif;
                       font-size:10.5pt; line-height:1.55; }
                .cover { page-break-after: always; break-after: page; padding-top:40mm; }
                h1 { font-size:20pt; margin:0 0 6pt; }
                h2 { font-size:12pt; margin:0 0 8pt; padding-bottom:4pt; border-bottom:1pt solid var(--ink); }
                .subtitle { color:var(--muted); margin:0 0 16pt; }
                .meta { display:grid; grid-template-columns:auto 1fr; gap:3pt 12pt; font-size:9.5pt; }
                .meta dt { color:var(--muted); }
                .meta dd { margin:0; }
                /* 섹션과 표의 행이 쪽 경계에서 잘리지 않게 한다. */
                section { page-break-inside: avoid; break-inside: avoid; margin-bottom:10mm; }
                table { width:100%; border-collapse:collapse; font-size:9.5pt; }
                th, td { padding:4pt 6pt; border:0.5pt solid var(--line); text-align:left; }
                th { background:#eee; }
                tr { page-break-inside: avoid; break-inside: avoid; }
                thead { display: table-header-group; }
                .metrics { list-style:none; padding:0; margin:0; display:grid;
                           grid-template-columns:repeat(3,1fr); gap:6pt; }
                .metrics li { border:0.5pt solid var(--line); padding:6pt 8pt; }
                .metrics .label { display:block; color:var(--muted); font-size:8.5pt; }
                .metrics .value { display:block; font-size:14pt; font-weight:bold; }
                .metrics .note { display:block; color:var(--muted); font-size:8pt; }
                """;
    }
}
