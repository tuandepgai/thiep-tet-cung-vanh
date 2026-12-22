import math,sys
sys.path.insert(0,'/tmp/nd')
exec(open('/tmp/nd/v3.py').read().split("def make(")[0])
IDOLS={'vanh':('VANH VLOGS','Vanh &amp; Quỳnh Anh','VV'),'hoang':('HOÀNG MOBI','Hoàng &amp; Hồng Nhung','HM')}
def make(fn,stars,idol,pal=('#C62A22','#8E1614','#5E0B0B'),img=IMG,title="Cùng gói bánh chưng",name=NAME,wish=WISH,no='00001'):
    brand,sig,pre=IDOLS[idol]; vivid=stars>=5; FR='url(#holo)' if stars>=5 else ('url(#gold)' if stars>=3 else 'url(#silver)'); AC='url(#silver)' if stars<=2 else 'url(#gold)'
    d=[f'''<defs>
<radialGradient id="lac" cx=".5" cy=".35" r=".8"><stop offset="0" stop-color="{pal[0]}"/><stop offset=".7" stop-color="{pal[1]}"/><stop offset="1" stop-color="{pal[2]}"/></radialGradient>
<linearGradient id="holo" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FF9DE2"/><stop offset=".2" stop-color="#A0E9FF"/><stop offset=".4" stop-color="#FFF6A5"/><stop offset=".6" stop-color="#B8FFCC"/><stop offset=".8" stop-color="#D7B4FF"/><stop offset="1" stop-color="#FF9DE2"/></linearGradient>
<linearGradient id="gold" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#FFF1B8"/><stop offset=".3" stop-color="#E2A93B"/><stop offset=".55" stop-color="#FFF4C9"/><stop offset=".8" stop-color="#C08A2C"/><stop offset="1" stop-color="#FFE39A"/></linearGradient>
<linearGradient id="silver" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#F4F7FB"/><stop offset=".3" stop-color="#9AA6B8"/><stop offset=".55" stop-color="#FFFFFF"/><stop offset=".8" stop-color="#7F8BA0"/><stop offset="1" stop-color="#E3E8F0"/></linearGradient>
<linearGradient id="gstar" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFF3A0"/><stop offset=".6" stop-color="#FFD23F"/><stop offset="1" stop-color="#FFB800"/></linearGradient>
<linearGradient id="shine" x1="0" y1="0" x2="1" y2="1"><stop offset=".38" stop-color="#fff" stop-opacity="0"/><stop offset=".5" stop-color="#fff" stop-opacity=".25"/><stop offset=".62" stop-color="#fff" stop-opacity="0"/></linearGradient>
<pattern id="pat" width="90" height="90" patternUnits="userSpaceOnUse"><g fill="none" stroke="#F3C969" stroke-width="2" opacity=".13"><circle cx="45" cy="45" r="30"/><circle cx="45" cy="45" r="16"/><circle cx="0" cy="0" r="30"/><circle cx="90" cy="0" r="30"/><circle cx="0" cy="90" r="30"/><circle cx="90" cy="90" r="30"/></g></pattern>
<filter id="sh" x="-10%" y="-10%" width="120%" height="120%"><feDropShadow dx="0" dy="8" stdDeviation="10" flood-color="#2a0000" flood-opacity=".45"/></filter>
<filter id="glow"><feGaussianBlur stdDeviation="8"/></filter>
<clipPath id="ci"><rect x="60" y="190" width="960" height="680" rx="26"/></clipPath></defs>''']
    d.append(f'<rect width="{W}" height="{H}" fill="url(#lac)"/><rect width="{W}" height="{H}" fill="url(#pat)"/>')
    if vivid: d.append('<rect x="14" y="14" width="1052" height="1322" rx="46" fill="none" stroke="url(#holo)" stroke-width="22" filter="url(#glow)" opacity=".8"/>')
    d.append(f'<rect x="16" y="16" width="1048" height="1318" rx="44" fill="none" stroke="{FR}" stroke-width="18"/>')
    d.append(f'<rect x="34" y="34" width="1012" height="1282" rx="32" fill="none" stroke="{AC}" stroke-width="3"/>')
    if vivid:
        for i in range(26): d.append(spark((i*197+60)%1040+20,(i*313+40)%1300+20,5+(i%4)*3,"#FFF3C4",.85))
    # header
    d.append(f'<text x="70" y="112" font-family="{F}" font-weight="900" font-size="44" fill="#FFF6E5" letter-spacing="1">{brand}</text>')
    d.append(f'<text x="72" y="146" font-family="{F}" font-weight="700" font-size="20" fill="#F3C969" letter-spacing="5">BỘ SƯU TẦM TẾT 2027</text>')
    pw=5*80+36; px=1010-pw
    d.append(f'<rect x="{px}" y="62" width="{pw}" height="98" rx="49" fill="{pal[2]}" stroke="{AC}" stroke-width="4"/>')
    for i in range(5): d.append(bigstar(px+18+80*(i+.5),113,31,i<stars))
    # image
    d.append(f'<g filter="url(#sh)"><rect x="60" y="190" width="960" height="680" rx="26" fill="#000"/></g>')
    d.append(f'<g clip-path="url(#ci)"><image href="file://{img}" x="60" y="190" width="960" height="680" preserveAspectRatio="xMidYMid slice"/>')
    if vivid: d.append('<rect x="60" y="190" width="960" height="680" fill="url(#shine)"/>')
    d.append(f'</g><rect x="60" y="190" width="960" height="680" rx="26" fill="none" stroke="{AC}" stroke-width="5"/>')
    # title ribbon
    tw=len(title)*20+90
    d.append(f'<g filter="url(#sh)"><rect x="{540-tw/2}" y="836" width="{tw}" height="70" rx="35" fill="{pal[1]}" stroke="{AC}" stroke-width="4"/></g>')
    d.append(f'<text x="540" y="883" text-anchor="middle" font-family="{F}" font-weight="800" font-size="32" fill="#FFF6E5" letter-spacing="1">{title}</text>')
    if vivid:
        d.append('<rect x="800" y="214" width="196" height="50" rx="25" fill="url(#holo)" stroke="#fff" stroke-width="3"/>')
        d.append(f'<text x="898" y="248" text-anchor="middle" font-family="{F}" font-weight="900" font-size="22" fill="{pal[2]}" letter-spacing="1">ĐẶC BIỆT</text>')
    # message panel
    d.append('<rect x="60" y="930" width="960" height="300" rx="26" fill="#FFF6E5"/>')
    d.append(f'<text x="100" y="1000" font-family="{F}" font-weight="900" font-size="42" fill="{pal[1]}">Gửi {name},</text>')
    for i,l in enumerate(wish): d.append(f'<text x="100" y="{1050+i*42}" font-family="{F}" font-weight="500" font-size="28" fill="#3B2A22">{l}</text>')
    d.append(f'<g transform="rotate(-4 985 1180)"><text x="985" y="1180" text-anchor="end" font-family="Dancing Script" font-weight="700" font-size="56" fill="{pal[1]}">{sig}</text></g>')
    d.append(f'<text x="70" y="1280" font-family="{F}" font-weight="600" font-size="19" fill="#F3C969" letter-spacing="2">MÃ THẺ #{pre}-27-{no}</text>')
    d.append(f'<text x="1010" y="1280" text-anchor="end" font-family="{F}" font-weight="500" font-size="19" fill="#F3C969">Thiết kế bởi DYN · có hỗ trợ AI</text>')
    svg=f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">'+"".join(d)+'</svg>'
    open(f'/tmp/nd/{fn}.html','w').write(f'<!doctype html><html><head><meta charset="utf-8"><style>{css} body{{margin:0}}</style></head><body>{svg}</body></html>')

PAL={1:('Cùng gói bánh chưng',3,('#3A9A5E','#1F6B3F','#0F3F24')),
2:('Đi chợ hoa ngày Tết',3,('#E05A8C','#B3306A','#6E1440')),
3:('Vanh đạp xe chở em',4,('#2FA3C9','#16708F','#0A3F55')),
4:('Lì xì đầu năm',4,('#C62A22','#8E1614','#5E0B0B')),
5:('Lái xe mới đi chúc Tết',5,('#F0A12E','#B8650E','#6E3A05')),
6:('Tết đầu tiên của bé Mít',5,('#4F6BD8','#2A3F9A','#141F55'))}
for k,(t,st,p) in PAL.items(): make(f'S{k}',st,'vanh',pal=p,title=t)
