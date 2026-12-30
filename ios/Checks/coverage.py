"""Check navigation inventory and source asset consumption, without claiming UI parity."""
import json, re
from pathlib import Path
root = Path(__file__).resolve().parents[2]
report = (root/'ios/PARITY.md').read_text()
screens = sorted(p.stem for p in (root/'feature').glob('*/src/main/**/*Screen*.kt') if p.stem.endswith(('Screen','Screens')))
missing = [k for k in screens if not re.search(r'\b'+k+r'\b',report)]
assert screens and not missing, missing
pbx = (root/'ios/StartPDR.xcodeproj/project.pbxproj').read_text()
for path in re.findall(r'path = "(\.\./[^"]+)"',pbx):
    assert (root/'ios'/path).exists(),path
course = root/'core/data/src/main/assets/content'
bank = json.loads((course/'questions.json').read_text())
topics = {t['id'] for t in bank['topics']}
questions = bank['questions']
assert all(q['topicId'] in topics for q in questions)
assert len({q['id'] for q in questions}) == len(questions)
for q in questions:
    assert sum(a['id']==q['correctAnswerId'] for a in q['answers'])==1,q['id']
    if q.get('image'): assert (course.parent/q['image']).is_file(),q['image']
for k in ['B','A','BOAT']:
    print(k,sum(k in q['categories'] for q in questions))
print('Inventory',len(screens),'screens,',len(questions),'questions,',len(topics),'topics')
