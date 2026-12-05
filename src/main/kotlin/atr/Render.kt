package atr

internal fun jsonString(s: String): String {
    val sb = StringBuilder("\"")
    for (ch in s) {
        when {
            ch == '"' -> sb.append("\\\"")
            ch == '\\' -> sb.append("\\\\")
            ch == '\n' -> sb.append("\\n")
            ch == '\r' -> sb.append("\\r")
            ch == '\t' -> sb.append("\\t")
            ch < ' ' -> sb.append("\\u%04x".format(ch.code))
            else -> sb.append(ch)
        }
    }
    return sb.append('"').toString()
}

internal fun renderJson(r: Report): String {
    val sb = StringBuilder()
    sb.append("{\n  \"files\": [")
    r.files.forEachIndexed { i, f ->
        sb.append(if (i == 0) "\n" else ",\n")
        sb.append(
            "    {\"path\": ${jsonString(f.path)}, \"score\": " +
                "${f.score}, \"tests\": ${f.tests.size}, \"findings\": [",
        )
        f.sorted().forEachIndexed { j, x ->
            sb.append(if (j == 0) "\n" else ",\n")
            sb.append(
                "      {\"rule\": ${jsonString(
                    x.rule,
                )}, \"severity\": ${jsonString(
                    x.severity,
                )}, \"line\": ${x.line}, \"message\": ${jsonString(x.message)}}",
            )
        }
        sb.append(if (f.findings.isEmpty()) "]}" else "\n    ]}")
    }
    sb.append(if (r.files.isEmpty()) "],\n" else "\n  ],\n")
    sb.append(
        "  \"summary\": {\"files\": ${r.files.size}, \"tests\": " +
            "${r.tests}, \"errors\": ${r.errors}, \"warnings\": ${r.warnings}},\n",
    )
    sb.append("  \"verdict\": ${jsonString(r.verdict)}\n}\n")
    return sb.toString()
}

private fun cell(s: String): String = s.replace("|", "\\|")

internal fun renderMarkdown(r: Report): String {
    val sb = StringBuilder()
    sb.append("# ai-test-reviewer\n\n")
    sb.append(
        "Verdict: **${r.verdict}** | files: ${r.files.size} | tests: " +
            "${r.tests} | errors: ${r.errors} | warnings: ${r.warnings}\n\n",
    )
    if (r.files.isNotEmpty()) {
        sb.append("| file | tests | score |\n|---|---:|---:|\n")
        for (f in r.files) sb.append("| ${cell(f.path)} | ${f.tests.size} | ${f.score} |\n")
        sb.append('\n')
    }
    val all = r.files.flatMap { f -> f.sorted().map { f.path to it } }
    if (all.isEmpty()) {
        sb.append("No findings.\n")
    } else {
        sb.append("## Findings\n\n| file | line | rule | severity | message |\n|---|---:|---|---|---|\n")
        for ((path, x) in all) {
            sb.append(
                "| ${cell(path)} | ${x.line} | ${x.rule} | ${x.severity} | ${cell(x.message)} |\n",
            )
        }
    }
    return sb.toString()
}
