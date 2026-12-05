# Rebuilds the Noto Sans SC subsets after strings change. Needs fonttools and Noto Sans CJK installed. Run: python3 tools/subset_font.py .
"""Builds small Noto Sans SC subsets (regular, bold) holding every character the app can show:
ASCII, the characters of both strings.xml files and any non-ASCII literal in the Kotlin sources."""
import re, glob, sys, os, html
from fontTools.ttLib import TTCollection
from fontTools import subset
root = sys.argv[1]
chars = set(chr(c) for c in range(0x20, 0x7F)) | set('·→←…°×–—✓’‘“”•%°±™©')
for p in glob.glob(os.path.join(root, 'composeApp/src/commonMain/composeResources/values*/strings.xml')):
    for v in re.findall(r'<string name="\w+">(.*?)</string>', open(p, encoding='utf-8').read(), re.S):
        chars |= set(html.unescape(v))
for p in glob.glob(os.path.join(root, '**/*.kt'), recursive=True):
    chars |= set(c for c in open(p, encoding='utf-8').read() if ord(c) > 0x7F)
chars.discard('\n')
out = os.path.join(root, 'composeApp/src/commonMain/composeResources/font')
os.makedirs(out, exist_ok=True)
for weight, src in [('regular', 'Regular'), ('bold', 'Bold')]:
    ttc = TTCollection(f'/usr/share/fonts/opentype/noto/NotoSansCJK-{src}.ttc')
    font = next(f for f in ttc.fonts if 'Noto Sans CJK SC' in f['name'].getDebugName(1))
    opts = subset.Options(); opts.layout_features = ['*']; opts.name_IDs = ['*']; opts.notdef_outline = True
    s = subset.Subsetter(opts); s.populate(text=''.join(chars)); s.subset(font)
    path = os.path.join(out, f'noto_sans_sc_{weight}.otf'); font.save(path)
    print(path, os.path.getsize(path) // 1024, 'KB')
print(len(chars), 'characters')
