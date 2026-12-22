import sys, math, subprocess, os
W,H=1080,1350
F="Be Vietnam Pro"
TIERS={1:('THƯỜNG','#4CC38A','#1E7A50'),2:('HIẾM','#3FA2FF','#1A5FB0'),3:('SỬ THI','#B47BFF','#6A34C9'),
       4:('HUYỀN THOẠI','#FFC233','#C27C00'),5:('THẦN THOẠI','#FF5A4E','#B3160F')}
IDOL={'vanh':('VANH VLOGS','Vanh &amp; Quỳnh Anh','VV'),'hoang':('HOÀNG MOBI','Hoàng &amp; Hồng Nhung','HM')}
def cham(x,y,w,h,c):  # chamfered rect path
    return f'M{x+c},{y} H{x+w-c} L{x+w},{y+c} V{y+h-c} L{x+w-c},{y+h} H{x+c} L{x},{y+h-c} V{y+c} Z'
def star(cx,cy,r,on,col):
    pts=[]
    for i in range(10):
        a=-math.pi/2+i*math.pi/5; rr=r if i%2==0 else r*.45
        pts.append(f'{cx+rr*math.cos(a):.1f},{cy+rr*math.sin(a):.1f}')
    f='url(#gstar)' if on else '#2A2F45'; s='#FFF3C4' if on else '#454B66'
    return f'<polygon points="{" ".join(pts)}" fill="{f}" stroke="{s}" stroke-width="3" stroke-linejoin="round"/>'
def mai(cx,cy,r,op=.9):
    g=''.join(f'<ellipse cx="{cx+r*.55*math.cos(a):.1f}" cy="{cy+r*.55*math.sin(a):.1f}" rx="{r*.42:.1f}" ry="{r*.3:.1f}" transform="rotate({math.degrees(a):.0f} {cx+r*.55*math.cos(a):.1f} {cy+r*.55*math.sin(a):.1f})" fill="#FFD23F"/>' for a in [i*2*math.pi/5-math.pi/2 for i in range(5)])
    return f'<g opacity="{op}">{g}<circle cx="{cx}" cy="{cy}" r="{r*.22:.1f}" fill="#E0731A"/></g>'
def make(out,stars,idol='vanh',art='./art.jpg',title='Cùng gói bánh chưng',name='Sơn Phạm',
         wish=('Năm mới lên rank vù vù, lì xì đầy túi.','Chúc bạn và gia đình một năm toàn thắng!'),no='00001'):
    label,c1,c2=TIERS[stars]; brand,sig,pre=IDOL[idol]; holo=stars==5
    FR='url(#holo)' if holo else 'url(#rar)'
    d=[f'''<defs>
<radialGradient id="bg" cx=".5" cy=".18" r=".95"><stop offset="0" stop-color="{c2}" stop-opacity=".95"/><stop offset=".45" stop-color="#121633"/><stop offset="1" stop-color="#070915"/></radialGradient>
<linearGradient id="rar" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFFFFF"/><stop offset=".25" stop-color="{c1}"/><stop offset=".55" stop-color="{c2}"/><stop offset=".8" stop-color="{c1}"/><stop offset="1" stop-color="#FFFFFF"/></linearGradient>
<linearGradient id="holo" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FF9DE2"/><stop offset=".2" stop-color="#A0E9FF"/><stop offset=".4" stop-color="#FFF6A5"/><stop offset=".6" stop-color="#B8FFCC"/><stop offset=".8" stop-color="#D7B4FF"/><stop offset="1" stop-color="#FF5A4E"/></linearGradient>
<linearGradient id="gstar" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFF3A0"/><stop offset=".6" stop-color="#FFD23F"/><stop offset="1" stop-color="#FFB800"/></linearGradient>
<linearGradient id="tag" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="{c1}"/><stop offset="1" stop-color="{c2}"/></linearGradient>
<linearGradient id="shine" x1="0" y1="0" x2="1" y2="1"><stop offset=".38" stop-color="#fff" stop-opacity="0"/><stop offset=".5" stop-color="#fff" stop-opacity=".22"/><stop offset=".62" stop-color="#fff" stop-opacity="0"/></linearGradient>
<pattern id="hex" width="52" height="90" patternUnits="userSpaceOnUse"><path d="M26,0 L52,15 V45 L26,60 L0,45 V15 Z M26,60 V90" fill="none" stroke="{c1}" stroke-width="1.5" opacity=".14"/></pattern>
<filter id="glow" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation="10"/></filter>
<filter id="sh"><feDropShadow dx="0" dy="6" stdDeviation="8" flood-color="#000" flood-opacity=".55"/></filter>
<clipPath id="ci"><path d="{cham(60,196,960,680,40)}"/></clipPath></defs>''']
    d.append(f'<rect width="{W}" height="{H}" fill="url(#bg)"/><rect width="{W}" height="{H}" fill="url(#hex)"/>')
    # outer frame + glow
    d.append(f'<path d="{cham(18,18,1044,1314,56)}" fill="none" stroke="{c1 if not holo else "#FF9DE2"}" stroke-width="18" filter="url(#glow)" opacity=".75"/>')
    d.append(f'<path d="{cham(18,18,1044,1314,56)}" fill="none" stroke="{FR}" stroke-width="12"/>')
    d.append(f'<path d="{cham(38,38,1004,1274,44)}" fill="none" stroke="{c1}" stroke-width="2" opacity=".7"/>')
    # corner mai
    for (x,y) in [(60,60),(1020,60),(60,1290),(1020,1290)]: d.append(mai(x,y,16,.85))
    # header
    d.append(f'<text x="92" y="112" font-family="{F}" font-weight="900" font-size="46" fill="#FFFFFF" letter-spacing="1">{brand}</text>')
    d.append(f'<text x="94" y="148" font-family="{F}" font-weight="700" font-size="20" fill="{c1}" letter-spacing="5">THẺ TẾT 2027</text>')
    pw=5*74+40; px=1000-pw
    d.append(f'<path d="{cham(px,66,pw,90,22)}" fill="#0B0E22" stroke="{c1}" stroke-width="3"/>')
    for i in range(5): d.append(star(px+20+74*(i+.5),111,29,i<stars,c1))
    # art
    d.append(f'<path d="{cham(60,196,960,680,40)}" fill="none" stroke="{c1}" stroke-width="16" filter="url(#glow)" opacity=".7"/>')
    d.append(f'<g clip-path="url(#ci)">')
    if art: d.append(f'<image href="file://{art}" x="60" y="196" width="960" height="680" preserveAspectRatio="xMidYMid slice"/>')
    else:
        d.append(f'<rect x="60" y="196" width="960" height="680" fill="#1A1F3D"/><rect x="60" y="196" width="960" height="680" fill="url(#hex)"/>')
        d.append(f'<text x="540" y="520" text-anchor="middle" font-family="{F}" font-weight="800" font-size="40" fill="#FFFFFF" opacity=".8">Tranh Hoàng &amp; Hồng Nhung</text>')
        d.append(f'<text x="540" y="570" text-anchor="middle" font-family="{F}" font-weight="600" font-size="26" fill="{c1}">chờ ảnh tham chiếu của hai bạn</text>')
    if stars>=4: d.append('<rect x="60" y="196" width="960" height="680" fill="url(#shine)"/>')
    d.append('</g>')
    d.append(f'<path d="{cham(60,196,960,680,40)}" fill="none" stroke="{FR}" stroke-width="5"/>')
    # rarity tag top-left of art (slanted)
    tw=len(label)*21+70
    d.append(f'<g filter="url(#sh)"><path d="M60,236 H{60+tw} L{40+tw},290 H60 Z" fill="url(#tag)"/></g>')
    d.append(f'<text x="84" y="274" font-family="{F}" font-weight="900" font-size="28" fill="#FFFFFF" letter-spacing="2">{label}</text>')
    # title bar parallelogram
    tw=len(title)*20+110
    d.append(f'<g filter="url(#sh)"><path d="M{540-tw/2+24},846 H{540+tw/2+24} L{540+tw/2-24},912 H{540-tw/2-24} Z" fill="#0B0E22" stroke="{c1}" stroke-width="4"/></g>')
    d.append(f'<text x="540" y="890" text-anchor="middle" font-family="{F}" font-weight="800" font-size="32" fill="#FFFFFF" letter-spacing="1">{title}</text>')
    # message panel
    d.append(f'<path d="{cham(60,944,960,286,28)}" fill="#0B0E22" fill-opacity=".88" stroke="{c1}" stroke-width="2.5"/>')
    d.append(f'<rect x="60" y="972" width="8" height="70" fill="{c1}"/>')
    d.append(f'<text x="100" y="1012" font-family="{F}" font-weight="900" font-size="42" fill="{c1}">Gửi {name},</text>')
    for i,l in enumerate(wish): d.append(f'<text x="100" y="{1064+i*42}" font-family="{F}" font-weight="500" font-size="28" fill="#E9ECF8">{l}</text>')
    d.append(f'<g transform="rotate(-4 985 1192)"><text x="985" y="1192" text-anchor="end" font-family="Dancing Script" font-weight="700" font-size="56" fill="#FFD23F">{sig}</text></g>')
    d.append(f'<text x="96" y="1282" font-family="{F}" font-weight="600" font-size="19" fill="{c1}" letter-spacing="2">MÃ THẺ #{pre}-27-{no}</text>')
    d.append(f'<text x="984" y="1282" text-anchor="end" font-family="{F}" font-weight="500" font-size="19" fill="#9AA3C7">Thiết kế bởi DYN · có hỗ trợ AI</text>')
    svg=f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">'+''.join(d)+'</svg>'
    html=f'./{os.path.basename(out)}.html'
    open(html,'w').write(f'<!doctype html><html><head><meta charset="utf-8"><style>body{{margin:0;background:#000}}</style></head><body>{svg}</body></html>')
    subprocess.run(['google-chrome','--headless=new','--no-sandbox','--disable-gpu','--allow-file-access-from-files','--hide-scrollbars',f'--screenshot={out}',f'--window-size={W},{H}',f'file://{html}'],capture_output=True)
if __name__=='__main__':
    for s in range(1,6): make(f'./t{s}.png',s,no=f'0000{s}')
    make('./hoang3.png',3,idol='hoang',art=None,no='00001')
