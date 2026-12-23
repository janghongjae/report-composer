package io.github.hjjang.reportcomposer.render;

/**
 * 화면으로 보는 리포트.
 *
 * @author hjjang
 */
public class WebHtmlRenderer extends HtmlReportRenderer {

    @Override
    public String formatId() {
        return "web";
    }

    @Override
    protected String stylesheet() {
        return """
                :root { --ink:#1b1d21; --muted:#6b7280; --line:#e5e7eb; --accent:#2563eb; --bg:#ffffff; }
                * { box-sizing: border-box; }
                body { margin:0; padding:32px 16px; background:var(--bg); color:var(--ink);
                       font-family:-apple-system,"Apple SD Gothic Neo","Noto Sans KR",sans-serif;
                       line-height:1.65; }
                .cover, section { max-width:860px; margin:0 auto 32px; }
                h1 { font-size:1.9rem; margin:0 0 8px; letter-spacing:-0.02em; }
                h2 { font-size:1.15rem; margin:0 0 14px; padding-bottom:8px;
                     border-bottom:2px solid var(--accent); }
                .subtitle { color:var(--muted); margin:0 0 20px; }
                .meta { display:grid; grid-template-columns:auto 1fr; gap:6px 16px; margin:0;
                        padding:16px; background:#f9fafb; border-radius:8px; font-size:0.9rem; }
                .meta dt { color:var(--muted); }
                .meta dd { margin:0; }
                table { width:100%; border-collapse:collapse; font-size:0.92rem; }
                th, td { padding:10px 12px; border-bottom:1px solid var(--line); text-align:left; }
                th { background:#f9fafb; font-weight:600; }
                .metrics { list-style:none; padding:0; margin:0; display:grid;
                           grid-template-columns:repeat(auto-fit,minmax(170px,1fr)); gap:12px; }
                .metrics li { padding:14px 16px; border:1px solid var(--line); border-radius:8px;
                              display:flex; flex-direction:column; gap:4px; }
                .metrics .label { color:var(--muted); font-size:0.82rem; }
                .metrics .value { font-size:1.5rem; font-weight:650; letter-spacing:-0.02em; }
                .metrics .note { color:var(--muted); font-size:0.78rem; }
                @media (max-width:600px) { body { padding:20px 14px; } h1 { font-size:1.5rem; } }
                """;
    }
}
