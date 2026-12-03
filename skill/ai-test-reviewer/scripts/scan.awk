# scan.awk: line based checks for AI-written tests. POSIX awk, no extensions.
# R01 test without any assertion, R02 tautological assertion, R07 skip without a reason.

function report(line, rule, sev, msg) {
    printf "%s:%d: SK012-%s %s %s\n", FILENAME, line, rule, sev, msg
}

function trim(s) {
    sub(/^[ \t]+/, "", s)
    sub(/[ \t]+$/, "", s)
    return s
}

# Blank string literals and comments so that text inside them never matches.
function clean(s,    out) {
    out = s
    if (incomment) {
        if (index(out, "*/") == 0) return ""
        out = substr(out, index(out, "*/") + 2)
        incomment = 0
    }
    gsub(/"([^"\\]|\\.)*"/, "\"\"", out)
    gsub(/'([^'\\]|\\.)*'/, "''", out)
    gsub(/`[^`]*`/, "``", out)
    gsub(/\/\*.*\*\//, " ", out)
    if (index(out, "//") > 0) out = substr(out, 1, index(out, "//") - 1)
    if (index(out, "/*") > 0) {
        out = substr(out, 1, index(out, "/*") - 1)
        incomment = 1
    }
    return out
}

function count(s, ch,    n, i) {
    n = 0
    for (i = 1; i <= length(s); i++) if (substr(s, i, 1) == ch) n++
    return n
}

# Text between the "(" at position p and its matching ")".
function inside(s, p,    depth, i, c) {
    depth = 0
    for (i = p; i <= length(s); i++) {
        c = substr(s, i, 1)
        if (c == "(") depth++
        else if (c == ")") { depth--; if (depth == 0) return substr(s, p + 1, i - p - 1) }
    }
    return ""
}

# Splits top level arguments into parts; returns how many.
function splitargs(s, parts,    depth, i, c, n, start) {
    depth = 0; n = 0; start = 1
    for (i = 1; i <= length(s); i++) {
        c = substr(s, i, 1)
        if (c == "(" || c == "[" || c == "{") depth++
        else if (c == ")" || c == "]" || c == "}") depth--
        else if (c == "," && depth == 0) { parts[++n] = trim(substr(s, start, i - start)); start = i + 1 }
    }
    parts[++n] = trim(substr(s, start))
    return n
}

function nospace(s) { gsub(/[ \t]/, "", s); return s }

function tautology(raw, line,    p, rest, a, n, k, name) {
    k = split("assertEquals( assertSame( assert.Equal( require.Equal( assert.Same( assertThat(", names, " ")
    for (i2 = 1; i2 <= k; i2++) {
        name = names[i2]
        p = index(raw, name)
        if (p == 0) continue
        rest = inside(raw, p + length(name) - 1)
        n = splitargs(rest, a)
        if (n == 3 && a[1] == "t") { a[1] = a[2]; a[2] = a[3]; n = 2 }
        if (n == 3 && name == "assertEquals(") { a[1] = a[2]; a[2] = a[3]; n = 2 }
        if (name == "assertThat(" && n == 1) {
            tail = substr(raw, p + length(name) + length(rest) + 1)
            if (match(tail, /^[ \t]*\.(isEqualTo|isSameAs)\(/)) {
                other = inside(tail, RSTART + RLENGTH - 1)
                if (nospace(other) == nospace(a[1]) && a[1] != "") return 1
            }
            continue
        }
        if (n == 2 && a[1] != "" && nospace(a[1]) == nospace(a[2])) return 1
    }
    if (raw ~ /assertTrue\([ \t]*true[ \t]*\)/ || raw ~ /assertFalse\([ \t]*false[ \t]*\)/) return 1
    if (raw ~ /expect\([ \t]*true[ \t]*\)\.toBe\([ \t]*true[ \t]*\)/) return 1
    if (match(raw, /[A-Za-z0-9_."]+[ \t]+shouldBe[ \t]+[A-Za-z0-9_."]+/)) {
        n = split(substr(raw, RSTART, RLENGTH), a, /[ \t]+shouldBe[ \t]+/)
        if (n == 2 && trim(a[1]) == trim(a[2])) return 1
    }
    if (match(raw, /expect\([^()]*\)\.(toBe|toEqual|toStrictEqual)\([^()]*\)/)) {
        seg = substr(raw, RSTART, RLENGTH)
        left = seg; sub(/^expect\(/, "", left); sub(/\)\..*$/, "", left)
        right = seg; sub(/^.*\.(toBe|toEqual|toStrictEqual)\(/, "", right); sub(/\)$/, "", right)
        if (trim(left) != "" && nospace(left) == nospace(right)) return 1
    }
    return 0
}

function finish(endline) {
    if (intest && !asserted && !expects) report(startline, "R01", "error", "test " testname " has no assertion: it passes whatever the code does")
    intest = 0
}

FNR == 1 {
    if (intest) finish(0)
    intest = 0; pending = 0; incomment = 0; expects = 0
}

{
    raw = $0
    sub(/\r$/, "", raw)
    code = clean(raw)

    # R07: skipped tests must say why.
    if (code ~ /@(Disabled|Ignore)([^A-Za-z]|$)/ && raw !~ /@(Disabled|Ignore)[ \t]*\([ \t]*(value[ \t]*=[ \t]*)?"[^"]*[^" \t][^"]*"/)
        report(FNR, "R07", "warn", "skipped test without a reason: add one or delete the test")
    if (code ~ /t\.(Skip|SkipNow)\([ \t]*\)/)
        report(FNR, "R07", "warn", "t.Skip() without a reason: pass a message or delete the test")
    if (code ~ /(^|[^A-Za-z0-9_.])(xit|xtest|xdescribe)\(|(it|test|describe)\.skip\(/ && raw !~ /\/\/[ \t]*[A-Za-z]/)
        report(FNR, "R07", "warn", "skipped test without a reason comment on the same line")

    # R02: assertion that compares a value with itself.
    if (tautology(code, FNR) && tautology(raw, FNR)) report(FNR, "R02", "error", "assertion compares a value with itself: it can never fail")

    # Test boundaries.
    if (!intest) {
        if (code ~ /@(Test|ParameterizedTest|RepeatedTest)([^A-Za-z]|$)/) {
            pending = 1
            expects = (code ~ /@Test[ \t]*\([^)]*expected[ \t]*=/) ? 1 : 0
        }
        started = 0
        if (pending && match(code, /(fun[ \t]+(`[^`]*`|[A-Za-z0-9_]+)|void[ \t]+[A-Za-z0-9_]+)[ \t]*\(/)) {
            started = 1
            testname = substr(code, RSTART, RLENGTH); sub(/^(fun|void)[ \t]+/, "", testname); sub(/[ \t]*\($/, "", testname)
            if (testname ~ /^`/) { testname = substr(raw, index(raw, "fun") + 3); sub(/^[ \t]*`/, "", testname); sub(/`.*$/, "", testname) }
        } else if (match(code, /^[ \t]*func[ \t]+Test[A-Za-z0-9_]*[ \t]*\([ \t]*t[ \t]+\*testing\.T[ \t]*\)/)) {
            started = 1; expects = 0
            testname = substr(code, RSTART, RLENGTH); sub(/^[ \t]*func[ \t]+/, "", testname); sub(/[ \t]*\(.*$/, "", testname)
        } else if (match(raw, /^[ \t]*(it|test)[ \t]*\([ \t]*["'`]/)) {
            started = 1; expects = 0
            testname = raw; sub(/^[ \t]*(it|test)[ \t]*\([ \t]*["'`]/, "", testname); sub(/["'`].*$/, "", testname)
        }
        if (started) {
            intest = 1; pending = 0; asserted = 0; depth = 0; opened = 0; startline = FNR
            # Kotlin expression body: fun x() = assertEquals(...)
            if (code ~ /\)[ \t]*(:[ \t]*[A-Za-z]+[ \t]*)?=[ \t]*[^ \t]/ && index(code, "{") == 0) single = 1
            else single = 0
        }
    }

    if (intest) {
        if (code ~ /(assert|Assert|expect|verify|fail\(|[a-z]should|should[A-Z]|check[A-Z(]|require\.|confirmVerified|\.Errorf?\(|\.Fatalf?\(|\.Fail(Now)?\(|\(t,|t\.Run\()/) asserted = 1
        if (single) { finish(FNR); next }
        depth += count(code, "{") - count(code, "}")
        if (count(code, "{") > 0) opened = 1
        if (opened && depth <= 0) finish(FNR)
    }
}

END { if (intest) finish(0) }
