# Checks that every Res.string key used in composeApp exists in both strings.xml files with matching argument counts. Run: python3 tools/keys.py .
"""Lists every Res.string key used in composeApp Kotlin code with the argument counts it is called with,
and checks both strings.xml files for missing keys, extra keys and placeholder counts."""
import re, sys, os, glob, collections
root = sys.argv[1]
src = glob.glob(os.path.join(root, 'composeApp/src/**/*.kt'), recursive=True)
uses = collections.defaultdict(set)
def args_after(text, i):
    # i points just after the key; count top-level commas until the closing paren of the call
    depth, n, j, instr = 0, 0, i, None
    while j < len(text):
        c = text[j]
        if instr:
            if c == '\\': j += 2; continue
            if c == '"': instr = None
            elif c == '$' and text[j+1:j+2] == '{':
                # skip template expression
                d = 1; j += 2
                while d: 
                    if text[j] == '{': d += 1
                    elif text[j] == '}': d -= 1
                    j += 1
                continue
        elif c == '"': instr = '"'
        elif c in '([{': depth += 1
        elif c in ')]}':
            if depth == 0: return n
            depth -= 1
        elif c == ',' and depth == 0: n += 1
        j += 1
    return n
for f in src:
    t = open(f).read()
    for m in re.finditer(r'(\bs|stringResource)\(\s*Res\.string\.(\w+)', t):
        uses[m.group(2)].add(args_after(t, m.end()))
    for m in re.finditer(r'Res\.string\.(\w+)', t):
        if m.group(1) not in uses: uses[m.group(1)].add(-1)   # passed around as a value
def load(p):
    if not os.path.exists(p): return None
    x = open(p).read()
    d = {}
    for m in re.finditer(r'<string name="(\w+)">(.*?)</string>', x, re.S):
        d[m.group(1)] = m.group(2)
    return d
res = os.path.join(root, 'composeApp/src/commonMain/composeResources')
ok = True
if '--list' in sys.argv:
    for k in sorted(uses): print(k, sorted(uses[k]))
    sys.exit()
for lang in ['values', 'values-zh']:
    d = load(os.path.join(res, lang, 'strings.xml'))
    if d is None: print(lang, 'missing file'); ok = False; continue
    for k in sorted(uses):
        if k not in d: print(lang, 'MISSING', k, sorted(uses[k])); ok = False; continue
        ph = set(int(a) for a in re.findall(r'%(\d+)\$s', d[k]))
        n = max(ph) if ph else 0
        if ph and ph != set(range(1, n + 1)): print(lang, 'GAP', k, d[k]); ok = False
        for a in uses[k]:
            if a >= 0 and a != n: print(lang, 'ARGS', k, 'called with', a, 'string has', n, '|', d[k]); ok = False
        v = d[k]
        if re.search(r"(?<!\\)'", v) or re.search(r'&(?!amp;|lt;|gt;|quot;|#)', v) or '<' in v or re.search(r'%(?!\d+\$s)', v):
            print(lang, 'CHARS', k, v); ok = False
    for k in sorted(set(d) - set(uses)): print(lang, 'unused', k)
print('keys used:', len(uses), 'OK' if ok else 'PROBLEMS')
