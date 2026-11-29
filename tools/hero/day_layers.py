import sys,importlib.util
spec=importlib.util.spec_from_file_location('day','/mnt/project-files/home-soft-bg/source/scenes-day/day.py');d=importlib.util.module_from_spec(spec);spec.loader.exec_module(d)
from PIL import Image
for n in ['car','moto','boat']:
    d.S='out/bg_%s.png'
    im=d.day(n,'B'); im.save(f'out/bgday_{n}.png')
    Image.open(f'out/bg_{n}.png').convert('RGB').save(f'out/bgnight_{n}.png')
