"""Fails if img-hd holds anything but the vector renders listed in vector.txt (e.g. a traced copy)."""
import os,sys
H='core/data/src/main/assets/content/img-hd/'
listed={l.split()[0] for l in open('tools/content/redraw/vector.txt') if l.strip()}
have={f[:-5] for f in os.listdir(H)}
extra,missing=have-listed,listed-have
print(f'img-hd {len(have)}, vector.txt {len(listed)}, not listed {len(extra)}, missing {len(missing)}')
sys.exit(1 if extra or missing else 0)
