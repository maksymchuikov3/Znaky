const DEFS2=`<defs>
<linearGradient id="gF" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F7F8FA"/><stop offset="1" stop-color="#C9CED8"/></linearGradient>
<linearGradient id="gG" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#E3E7EE"/><stop offset=".6" stop-color="#B5BDCB"/><stop offset="1" stop-color="#8F99AB"/></linearGradient>
<linearGradient id="gH" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#5F7FD8"/><stop offset="1" stop-color="#2F4A9E"/></linearGradient>
<linearGradient id="gI" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFFFFF"/><stop offset="1" stop-color="#E2E6EE"/></linearGradient>
<linearGradient id="glI" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#2A3346"/><stop offset=".5" stop-color="#4A5C80"/><stop offset="1" stop-color="#2A3346"/></linearGradient>
<linearGradient id="gJ" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FF9A86"/><stop offset=".6" stop-color="#F0705C"/><stop offset="1" stop-color="#D2523F"/></linearGradient>
<linearGradient id="dark" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#1F2430"/><stop offset="1" stop-color="#3A4560"/></linearGradient>
<radialGradient id="tyreSh" cx=".35" cy=".3" r=".8"><stop offset="0" stop-color="#fff" stop-opacity=".22"/><stop offset=".6" stop-color="#fff" stop-opacity="0"/></radialGradient>
</defs>`;
const beam=(x,y,dark,c)=>dark?`<path d="M${x} ${y-4} L430 ${y-20} L430 ${y+26} L${x} ${y+6}Z" fill="${c||'#EAF2FF'}" opacity=".22"/>`:'';
const tail=(x,y,w,dark)=>`<rect x="${x}" y="${y}" width="${w}" height="4" rx="2" fill="#E0304A"/>${dark?`<rect x="${x-6}" y="${y-3}" width="${w+6}" height="10" rx="5" fill="#FF4060" opacity=".25"/>`:''}`;
function arch(x,r,y){return `<path d="M${x-r} ${y} A${r} ${r} 0 0 1 ${x+r} ${y}Z" fill="#20242E"/>`}
const CARS2={
// F · кросовер з LED-смугою
F:(d)=>`<path d="M18 140 L18 96 Q20 68 44 56 L74 48 L196 46 Q220 46 238 62 L266 88 Q314 94 326 108 Q334 118 332 134 L330 146 Q329 150 320 150 L26 150 Q18 150 18 140Z" fill="url(#gF)"/>
<path d="M44 56 L74 48 L196 46 Q220 46 238 62 L246 70 L40 70Z" fill="#2B3140"/>
<path d="M36 90 Q38 72 54 66 L112 64 L112 90Z" fill="url(#dark)"/><path d="M118 64 L198 62 Q214 62 226 74 L244 90 L118 90Z" fill="url(#dark)"/>
<path d="M18 124 L332 124 L330 146 Q329 150 320 150 L26 150 Q18 150 18 140Z" fill="#2B3140"/>
<path d="M26 102 Q170 96 328 106" stroke="#fff" stroke-opacity=".7" stroke-width="2" fill="none"/>
<rect x="150" y="104" width="22" height="3" rx="1.5" fill="#9AA2B2"/><rect x="74" y="104" width="22" height="3" rx="1.5" fill="#9AA2B2"/>
<path d="M276 100 L330 108" stroke="${d?'#FFFFFF':'#DDF3FF'}" stroke-width="4" stroke-linecap="round"/>${beam(330,108,d)}
${tail(18,100,14,d)}
${arch(78,38,150)}${arch(270,38,150)}${wheel(78,{r:30,shine:1,rimc:'#2F3542',spokes:5,spc:'#C9D0DB',spw:6,hub:'#C9D0DB'})}${wheel(270,{r:30,shine:1,rimc:'#2F3542',spokes:5,spc:'#C9D0DB',spw:6,hub:'#C9D0DB'})}`,
// G · кутовий електро-клин
G:(d)=>`<path d="M16 140 L18 104 L60 92 L150 50 L250 70 L328 104 L332 136 L328 148 L22 148Z" fill="url(#gG)"/>
<path d="M68 90 L150 56 L236 72 L286 94Z" fill="#273042"/><path d="M150 56 L236 72 L222 74 L150 62Z" fill="#fff" opacity=".25"/>
<line x1="170" y1="62" x2="168" y2="94" stroke="#B5BDCB" stroke-width="3"/>
<path d="M16 128 L332 128 L328 148 L22 148Z" fill="#3A4252"/>
<path d="M300 104 L332 108" stroke="${d?'#FFFFFF':'#F4FBFF'}" stroke-width="3.5" stroke-linecap="round"/>${beam(332,108,d)}
<path d="M18 104 L60 96" stroke="#E0304A" stroke-width="3.5" stroke-linecap="round"/>
<path d="M46 148 L52 124 L104 124 L110 148Z" fill="#20242E"/><path d="M238 148 L244 124 L296 124 L302 148Z" fill="#20242E"/>
${wheel(78,{r:28,aero:1,rimc:'#5B6476'})}${wheel(270,{r:28,aero:1,rimc:'#5B6476'})}`,
// H · ліфтбек / фастбек
H:(d)=>`<path d="M14 136 Q12 118 22 110 L60 100 Q110 62 168 58 Q214 58 244 80 L270 96 Q318 102 332 118 Q336 128 334 140 L332 146 L20 146Z" fill="url(#gH)"/>
<path d="M66 100 Q114 68 166 64 L172 96Z" fill="#1E2638"/><path d="M180 64 Q212 66 236 84 L252 98 L180 98Z" fill="#1E2638"/>
<path d="M80 92 Q120 70 150 68" stroke="#fff" stroke-opacity=".3" stroke-width="3" fill="none"/>
<path d="M60 102 Q140 52 230 74" stroke="#fff" stroke-opacity=".45" stroke-width="3" fill="none"/>
<path d="M20 118 Q170 112 332 120" stroke="#8FA8F0" stroke-opacity=".7" stroke-width="2" fill="none"/>
<rect x="190" y="106" width="20" height="3" rx="1.5" fill="#8FA8F0"/>
<path d="M300 108 Q320 110 332 118" stroke="${d?'#FFFFFF':'#EAF4FF'}" stroke-width="4" stroke-linecap="round" fill="none"/>${beam(332,116,d)}
<path d="M14 112 L60 104" stroke="#E0304A" stroke-width="4" stroke-linecap="round"/>${d?'<path d="M12 110 L60 102" stroke="#FF4060" stroke-width="10" opacity=".25"/>':''}
<path d="M14 134 L334 134 L332 146 L20 146Z" fill="#1E2638"/>
${arch(76,36,146)}${arch(270,36,146)}${wheel(76,{r:30,shine:1,rim:21,rimc:'#C9D0DB',spokes:12,spc:'#6B7486',spw:2,hub:'#2F3542'})}${wheel(270,{r:30,shine:1,rim:21,rimc:'#C9D0DB',spokes:12,spc:'#6B7486',spw:2,hub:'#2F3542'})}`,
// I · мінімалістичний скляний EV
I:(d)=>`<path d="M20 140 Q14 110 30 94 Q58 54 150 46 Q232 44 272 80 Q302 92 320 100 Q334 108 332 128 L330 146 L26 146 Q20 146 20 140Z" fill="url(#gI)"/>
<path d="M40 92 Q66 58 150 52 Q226 50 262 82 L272 92 Z" fill="url(#glI)"/>
<path d="M70 72 Q130 56 200 58" stroke="#fff" stroke-opacity=".35" stroke-width="4" fill="none" stroke-linecap="round"/>
<path d="M290 100 L332 104" stroke="${d?'#FFFFFF':'#BFD8FF'}" stroke-width="3" stroke-linecap="round"/>${beam(332,104,d)}
<path d="M20 106 L32 104" stroke="#E0304A" stroke-width="3" stroke-linecap="round"/>
<path d="M24 130 L330 130" stroke="#D3D9E3" stroke-width="2"/>
<rect x="150" y="100" width="18" height="2.5" rx="1.25" fill="#B8C0CE"/>
${arch(78,34,146)}${arch(268,34,146)}${wheel(78,{r:28,aero:1,rimc:'#F2F4F8',hub:'#B8C0CE'})}${wheel(268,{r:28,aero:1,rimc:'#F2F4F8',hub:'#B8C0CE'})}`,
// J · сучасний хетч, м'який 3D, чорний дах
J:(d)=>`<path d="M22 140 L20 100 Q22 70 46 58 Q60 52 80 52 L184 50 Q208 50 228 66 L258 92 Q310 98 324 112 Q332 122 330 136 L328 146 L28 146 Q22 146 22 140Z" fill="url(#gJ)"/>
<path d="M46 58 Q60 52 80 52 L184 50 Q208 50 228 66 L238 74 L42 74Z" fill="#262B36"/>
<path d="M34 92 Q36 76 52 70 L110 68 L110 92Z" fill="#262B36"/><path d="M116 68 L186 66 Q204 66 218 78 L236 92 L116 92Z" fill="#262B36"/>
<path d="M30 80 Q130 70 228 80" stroke="#fff" stroke-opacity=".5" stroke-width="4" fill="none"/>
<path d="M22 110 Q170 102 330 112" stroke="#fff" stroke-opacity=".35" stroke-width="3" fill="none"/>
<path d="M22 128 L330 128 L328 146 L28 146 Q22 146 22 140Z" fill="#262B36"/>
<rect x="150" y="100" width="20" height="3" rx="1.5" fill="#B84634"/>
<path d="M296 104 Q318 106 326 116" stroke="${d?'#FFFFFF':'#FFF6E0'}" stroke-width="4.5" stroke-linecap="round" fill="none"/>${beam(328,112,d,'#FFF2B0')}
${tail(20,98,12,d)}
${arch(78,36,146)}${arch(268,36,146)}${wheel(78,{r:29,shine:1,rim:18,rimc:'#E8ECF2',spokes:6,spc:'#2F3542',spw:3.5,hub:'#2F3542'})}${wheel(268,{r:29,shine:1,rim:18,rimc:'#E8ECF2',spokes:6,spc:'#2F3542',spw:3.5,hub:'#2F3542'})}`
};
