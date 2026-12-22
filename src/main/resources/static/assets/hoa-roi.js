/* Hoa mai / hoa đào rơi chéo, thỉnh thoảng – tách nguyên từ web demo.
   Cách dùng: đặt <div class="petals" id="petals" aria-hidden="true"></div> ngay sau <body>,
   nạp nen-va-hieu-ung.css và file này. Không cần thư viện, không cần ảnh (hoa vẽ bằng SVG). */
(function(){
 const box=document.getElementById("petals");if(!box||!box.animate||matchMedia("(prefers-reduced-motion: reduce)").matches)return;
 const flower=(c,ce,cc)=>'<svg viewBox="-20 -20 40 40"><g fill="'+c+'" stroke="'+ce+'" stroke-width=".8">'+[0,72,144,216,288].map(a=>'<ellipse cx="0" cy="-9" rx="6.5" ry="9" transform="rotate('+a+')"/>').join("")+'</g><circle r="4" fill="'+cc+'"/><g stroke="'+cc+'" stroke-width="1" stroke-linecap="round">'+[0,72,144,216,288].map(a=>'<path d="M0 0v-7" transform="rotate('+(a+36)+')"/>').join("")+'</g></svg>';
 const petal=c=>'<svg viewBox="-12 -12 24 24"><path d="M0-10C7-7 8 3 0 10C-8 3-7-7 0-10z" fill="'+c+'" opacity=".95"/><path d="M0-8V8" stroke="rgba(255,255,255,.5)" stroke-width=".8"/></svg>';
 /* 0: hoa mai, 1: hoa đào, 2: cánh mai, 3: cánh đào */
 const KIND=[()=>flower("#ffc928","#e89a10","#e8590c"),()=>flower("#ffb3c8","#f07fa0","#d6336c"),()=>petal("#ffd24a"),()=>petal("#ffa8c2")];
 let live=0,bag=[];
 function spawn(){
  const W=Math.max(innerWidth,document.documentElement.clientWidth),H=innerHeight,cap=Math.round(6*Math.max(1,W/1200)); /* tối đa ~6 bông cùng lúc */
  if(document.hidden||live>=cap)return;
  if(!bag.length){bag=[0,1,2,3,4,5,6,7];bag.sort(()=>Math.random()-.5)}const zone=bag.pop(),el=document.createElement("div");el.className="petal";
  const big=Math.random()<.55,sz=big?18+Math.random()*14:12+Math.random()*8;
  el.style.width=el.style.height=sz+"px";el.innerHTML=KIND[big?(Math.random()<.5?0:1):(Math.random()<.5?2:3)]();
  const x0=(zone+Math.random())/8*W*1.15-W*.2,y0=Math.random()*H*.45-40,dx=(.25+Math.random()*.25)*H*(Math.random()<.8?1:-1),dy=H*(.45+Math.random()*.35),r=(Math.random()*2-1)*260,d=9000+Math.random()*6000,sw=20+Math.random()*30;
  const k=[];for(let i=0;i<=10;i++){const t=i/10;k.push({transform:"translate("+(x0+dx*t+Math.sin(t*Math.PI*2)*sw)+"px,"+(y0+dy*t)+"px) rotate("+(r*t)+"deg)",opacity:t<.18?t/.18*.85:t>.72?(1-t)/.28*.85:.85})}
  box.appendChild(el);live++;
  el.animate(k,{duration:d,easing:"linear"}).onfinish=()=>{el.remove();live--};
 }
 (function loop(){spawn();if(Math.random()<.35)setTimeout(spawn,500+Math.random()*900);setTimeout(loop,(1800+Math.random()*2600)/Math.min(2,Math.max(1,innerWidth/1300)))})();
})();
