# Clean copies of question pictures (content/img-hd)

The app shows `img-hd/<name>.webp` instead of the original ГСЦ picture when it exists; the untouched
original stays one tap away (zoom → «Оригінал ГСЦ»).

Since 2026-12-14 every img-hd picture is drawn **entirely from vectors** — no tracing. `vector.txt`
lists each picture with its signs (code + box in the original) and circled answer numbers;
`compose.py` renders them from the app's own sign artwork (core:art RoadSigns = official ДСТУ 4100
vectors) and draws the numbers as text. Every picture was compared with its original by eye: same
signs, same order and places, same numbers. Signs with other numbers, identification signs of vehicles, traffic lights and
older drawings are drawn by hand in `custom.py` (2026-12-29).

A picture gets no img-hd (the original ГСЦ file is shown) when it is a photo or scene, or when any
part of it has no exact vector.
Earlier automatically traced copies were all removed. `check.py` fails if img-hd holds any picture
that is not in vector.txt (or misses one).
