import json,base64,sys,os
from playwright.sync_api import sync_playwright
from PIL import Image,ImageDraw
import io
T=[];c=None
for l in open('tabla.txt'):
    l=l.strip()
    if l[0]=='#': c=l[1:]; continue
    n,a,b,s,m,f=l.split(';'); T.append(dict(name=n,cat=c,c1=a,c2=b,sky=s,mid=m,feat=f))
os.makedirs('out',exist_ok=True)
sel=[int(x) for x in sys.argv[1:]] or range(1,301)
with sync_playwright() as p:
    br=p.chromium.launch(); pg=br.new_page(); er=[]; pg.on('pageerror',lambda e:er.append(str(e))); pg.goto('file://'+os.path.abspath('dibuja.html'))
    for i in sel:
        try: d=pg.evaluate('([t,i])=>{draw(t,i);return cv.toDataURL("image/webp",.82)}',[T[i-1],i])
        except Exception as e: print(i,T[i-1]['name'],str(e)[:160]); continue
        open(f'out/{i:03d}.webp','wb').write(base64.b64decode(d.split(',')[1]))
    print(er[:3]); br.close()
json.dump(T,open('temas.json','w'),ensure_ascii=False)
for k in range(0,300,30):
    o=Image.new('RGB',(1500,1230),'#111')
    d=ImageDraw.Draw(o)
    for j in range(30):
        f=f'out/{k+j+1:03d}.webp'
        if os.path.exists(f): o.paste(Image.open(f).convert('RGB').resize((296,185)),((j%5)*300,(j//5)*205)); d.text(((j%5)*300+4,(j//5)*205+187),f"{k+j+1} {T[k+j]['name']}",fill='white')
    o.save(f'hoja{k//30}.png')
