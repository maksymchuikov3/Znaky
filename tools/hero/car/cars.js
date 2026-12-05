// own original car drawings, viewBox 0 0 340 172, faces right, wheels bottom at y=170
function wheel(x,o){o=o||{};const r=o.r||28,y=170-r;let s=`<circle cx="${x}" cy="${y}" r="${r}" fill="${o.tyre||'#2B2F3A'}"/>`;
 if(o.white)s+=`<circle cx="${x}" cy="${y}" r="${r-6}" fill="#F4F1EA"/>`;
 s+=`<circle cx="${x}" cy="${y}" r="${o.rim||r*.58}" fill="${o.rimc||'#D9DEE6'}"/>`;
 if(o.spokes){for(let i=0;i<o.spokes;i++){const a=i*2*Math.PI/o.spokes;s+=`<line x1="${x}" y1="${y}" x2="${x+Math.cos(a)*(r*.55)}" y2="${y+Math.sin(a)*(r*.55)}" stroke="${o.spc||'#9AA3B2'}" stroke-width="${o.spw||4}" stroke-linecap="round"/>`}}
 if(o.aero)s+=`<circle cx="${x}" cy="${y}" r="${r*.58}" fill="${o.rimc}"/><path d="M${x-r*.4} ${y-r*.1} A${r*.42} ${r*.42} 0 0 1 ${x+r*.3} ${y-r*.3}" stroke="#fff" stroke-opacity=".7" stroke-width="3" fill="none" stroke-linecap="round"/>`;
 s+=`<circle cx="${x}" cy="${y}" r="${r*.16}" fill="${o.hub||'#6B7382'}"/>`;
 if(o.shine)s+=`<circle cx="${x}" cy="${y}" r="${r-2}" fill="url(#tyreSh)"/>`;
 return s}
const DEFS=`<defs>
<radialGradient id="tyreSh" cx=".35" cy=".3" r=".8"><stop offset="0" stop-color="#fff" stop-opacity=".22"/><stop offset=".6" stop-color="#fff" stop-opacity="0"/></radialGradient>
<linearGradient id="gB" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#9FE0CB"/><stop offset=".55" stop-color="#5DBEA2"/><stop offset="1" stop-color="#3E9A80"/></linearGradient>
<linearGradient id="glB" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#E9F6FF"/><stop offset="1" stop-color="#8FB4CF"/></linearGradient>
<linearGradient id="gC" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#C7D4FB"/><stop offset="1" stop-color="#8EA6EE"/></linearGradient>
<linearGradient id="glC" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#3D4A6E"/><stop offset="1" stop-color="#6B7FB3"/></linearGradient>
<linearGradient id="gD" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFCF6A"/><stop offset="1" stop-color="#EE9F2E"/></linearGradient>
<linearGradient id="chrome" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFFFFF"/><stop offset=".5" stop-color="#C9CFD8"/><stop offset="1" stop-color="#8E97A5"/></linearGradient>
</defs>`;
const CARS={
// A · сучасний хетчбек, плаский з деталями
A:(dark)=>`<path d="M22 140 L20 104 Q22 74 48 62 Q58 57 76 56 L178 52 Q204 52 224 68 L256 94 Q306 98 322 112 Q330 120 329 134 L328 142 Q327 146 320 146 L28 146 Q22 146 22 140Z" fill="#F06A5A"/>
<path d="M22 124 L329 124 L328 142 Q327 146 320 146 L28 146 Q22 146 22 140Z" fill="#D9503F"/>
<path d="M36 94 Q38 74 56 67 L102 64 L102 94Z" fill="#CFE7F3"/><path d="M110 64 L176 60 Q196 60 212 74 L236 94 L110 94Z" fill="#CFE7F3"/>
<path d="M118 66 L132 66 L120 92 L112 92Z" fill="#fff" opacity=".55"/><path d="M50 70 L58 68 L48 92 L42 92Z" fill="#fff" opacity=".5"/>
<line x1="106" y1="62" x2="106" y2="124" stroke="#C94535" stroke-width="2.5"/><line x1="190" y1="96" x2="196" y2="124" stroke="#C94535" stroke-width="2"/>
<rect x="160" y="102" width="16" height="4" rx="2" fill="#B83D2E"/><rect x="84" y="102" width="14" height="4" rx="2" fill="#B83D2E"/>
<path d="M234 86 L252 84 Q256 92 248 96 L236 96Z" fill="#E0594A"/>
<path d="M302 104 Q322 106 326 118 L306 116 Q298 112 302 104Z" fill="${dark?'#FFF3B0':'#FFF6D8'}"/>${dark?'<path d="M326 112 L420 98 L420 140 L326 122Z" fill="#FFF2B0" opacity=".25"/>':''}
<path d="M20 100 L30 100 L30 116 L21 116Z" fill="#B3263A"/>
<path d="M300 128 L328 128" stroke="#2B2F3A" stroke-width="4" stroke-linecap="round"/>
<path d="M60 60 Q120 54 176 54" stroke="#fff" stroke-opacity=".45" stroke-width="3" fill="none" stroke-linecap="round"/>
<path d="M44 146 A34 34 0 0 1 112 146Z" fill="#2B2F3A" opacity=".85"/><path d="M234 146 A34 34 0 0 1 302 146Z" fill="#2B2F3A" opacity=".85"/>
${wheel(78,{spokes:5,rimc:'#E4E8EE',spc:'#A5AEBC',spw:5})}${wheel(268,{spokes:5,rimc:'#E4E8EE',spc:'#A5AEBC',spw:5})}`,
// B · м'який 3D кросовер
B:(dark)=>`<path d="M18 138 L18 98 Q20 70 46 58 L70 50 L190 46 Q214 46 232 62 L262 88 Q312 94 326 110 Q334 120 332 136 L330 144 Q328 148 320 148 L26 148 Q18 148 18 138Z" fill="url(#gB)"/>
<path d="M58 44 L186 40" stroke="#5A6472" stroke-width="5" stroke-linecap="round"/>
<path d="M34 90 Q36 70 56 62 L106 58 L106 90Z" fill="url(#glB)"/><path d="M114 58 L188 54 Q206 54 220 68 L242 90 L114 90Z" fill="url(#glB)"/>
<path d="M26 66 Q120 48 220 58" stroke="#fff" stroke-opacity=".55" stroke-width="5" fill="none" stroke-linecap="round"/>
<path d="M24 118 Q170 108 330 118" stroke="#fff" stroke-opacity=".35" stroke-width="3" fill="none"/>
<path d="M18 128 L332 128 L330 144 Q328 148 320 148 L26 148 Q18 148 18 138Z" fill="#4E5866" opacity=".9"/>
<rect x="160" y="98" width="18" height="5" rx="2.5" fill="#2F7E68"/><rect x="88" y="98" width="16" height="5" rx="2.5" fill="#2F7E68"/>
<line x1="110" y1="58" x2="110" y2="128" stroke="#3E9A80" stroke-width="2"/>
<path d="M300 100 Q322 102 328 114 L304 114 Q296 108 300 100Z" fill="${dark?'#FFF3B0':'#FFFFFF'}"/>${dark?'<path d="M328 108 L420 94 L420 138 L328 118Z" fill="#FFF2B0" opacity=".25"/>':''}
<path d="M18 96 L28 96 L28 112 L18 112Z" fill="#C93B4E"/>
<ellipse cx="80" cy="148" rx="38" ry="36" fill="#3A414C" clip-path="inset(0 0 50% 0)"/><path d="M40 148 A40 40 0 0 1 120 148Z" fill="#3A414C"/><path d="M226 148 A40 40 0 0 1 306 148Z" fill="#3A414C"/>
${wheel(80,{r:30,shine:1,rimc:'#C9D1DC',spokes:6,spc:'#8992A1',spw:4})}${wheel(266,{r:30,shine:1,rimc:'#C9D1DC',spokes:6,spc:'#8992A1',spw:4})}`,
// C · електро-компакт
C:(dark)=>`<path d="M22 140 Q16 104 36 84 Q66 46 140 42 Q206 40 248 66 Q266 78 296 90 Q326 98 328 122 L327 142 Q326 146 318 146 L30 146 Q22 146 22 140Z" fill="url(#gC)"/>
<path d="M44 90 Q70 56 140 52 Q196 50 236 76 L252 92 Z" fill="url(#glC)"/>
<path d="M70 70 Q120 56 170 56" stroke="#fff" stroke-opacity=".35" stroke-width="4" fill="none" stroke-linecap="round"/>
<line x1="150" y1="52" x2="150" y2="92" stroke="#7F95D8" stroke-width="3"/>
<path d="M300 100 Q318 102 326 110" stroke="${dark?'#FFF6C8':'#FFFFFF'}" stroke-width="5" fill="none" stroke-linecap="round"/>${dark?'<path d="M326 106 L420 92 L420 136 L326 116Z" fill="#E6F0FF" opacity=".22"/>':''}
<path d="M20 104 L26 102 L26 116 L20 116Z" fill="#E2566B"/>
<rect x="40" y="110" width="22" height="8" rx="4" fill="#5DD4A8"/><path d="M48 112 l4 0 -2 4 4 0" stroke="#fff" stroke-width="1.6" fill="none"/>
<rect x="124" y="104" width="16" height="4" rx="2" fill="#6F86CC"/>
<path d="M22 132 L328 132 L327 142 Q326 146 318 146 L30 146 Q22 146 22 140Z" fill="#6F86CC"/>
<path d="M46 146 A32 32 0 0 1 110 146Z" fill="#2B2F3A" opacity=".85"/><path d="M236 146 A32 32 0 0 1 300 146Z" fill="#2B2F3A" opacity=".85"/>
${wheel(78,{r:27,aero:1,rimc:'#EEF2FA'})}${wheel(268,{r:27,aero:1,rimc:'#EEF2FA'})}`,
// D · спортивне купе
D:(dark)=>`<path d="M14 138 L14 112 Q36 100 92 96 Q128 70 168 66 Q212 66 238 84 L262 98 Q318 104 332 120 L334 138 Q333 146 324 146 L22 146 Q14 146 14 138Z" fill="url(#gD)"/>
<path d="M10 100 L44 98 L44 104 L16 106Z" fill="#3B3F4A"/><path d="M30 104 L34 110" stroke="#3B3F4A" stroke-width="4"/>
<path d="M104 96 Q132 74 166 72 L170 96Z" fill="#3D4558"/><path d="M178 72 Q210 72 232 86 L246 98 L178 98Z" fill="#3D4558"/>
<path d="M112 92 Q134 78 150 76" stroke="#fff" stroke-opacity=".35" stroke-width="3" fill="none"/>
<path d="M14 116 L334 122" stroke="#2F3442" stroke-width="7"/><path d="M14 126 L334 132" stroke="#fff" stroke-width="3" opacity=".8"/>
<path d="M190 106 L250 106" stroke="#D9861F" stroke-width="2"/><path d="M200 108 Q210 116 222 108" fill="#2F3442"/>
<path d="M308 108 L330 114 L326 120 L304 116Z" fill="${dark?'#FFF3B0':'#FFFFFF'}"/>${dark?'<path d="M330 112 L420 100 L420 140 L330 122Z" fill="#FFF2B0" opacity=".25"/>':''}
<path d="M14 112 L26 112 L26 118 L14 118Z" fill="#D7263D"/>
<path d="M14 140 L334 140 L333 142 Q332 146 324 146 L22 146 Q14 146 14 140Z" fill="#2F3442"/>
<path d="M40 146 A36 36 0 0 1 112 146Z" fill="#2B2F3A" opacity=".85"/><path d="M234 146 A36 36 0 0 1 306 146Z" fill="#2B2F3A" opacity=".85"/>
${wheel(76,{r:30,rim:20,rimc:'#3B3F4A',spokes:10,spc:'#C9CFD8',spw:2.5,hub:'#E04848'})}${wheel(270,{r:30,rim:20,rimc:'#3B3F4A',spokes:10,spc:'#C9CFD8',spw:2.5,hub:'#E04848'})}`,
// E · ретро класика
E:(dark)=>`<path d="M16 132 Q14 106 40 102 L84 98 Q98 62 132 56 L198 56 Q228 56 246 94 L300 100 Q330 104 332 126 L330 138 L18 138Z" fill="#6CC3BC"/>
<path d="M84 98 Q98 62 132 56 L198 56 Q228 56 246 94 Z" fill="#F6EBD3"/>
<path d="M98 94 Q108 68 134 64 L160 64 L160 94Z" fill="#CFE7F3"/><path d="M168 64 L196 64 Q218 64 232 94 L168 94Z" fill="#CFE7F3"/>
<path d="M30 104 Q46 82 74 86 Q92 92 96 120 L30 120Z" fill="#5AB1AA"/><path d="M226 108 Q240 84 268 88 Q290 94 294 122 L226 122Z" fill="#5AB1AA"/>
<path d="M20 116 Q170 108 330 116" stroke="#F6EBD3" stroke-width="5" fill="none"/>
<circle cx="318" cy="110" r="9" fill="url(#chrome)"/><circle cx="318" cy="110" r="6" fill="${dark?'#FFF3B0':'#FFFBEA'}"/>${dark?'<path d="M326 104 L420 92 L420 134 L326 116Z" fill="#FFF2B0" opacity=".25"/>':''}
<circle cx="22" cy="110" r="5" fill="#D7263D"/>
<rect x="296" y="130" width="40" height="9" rx="4.5" fill="url(#chrome)"/><rect x="8" y="130" width="34" height="9" rx="4.5" fill="url(#chrome)"/>
<rect x="148" y="100" width="14" height="4" rx="2" fill="url(#chrome)"/><line x1="164" y1="96" x2="164" y2="130" stroke="#4FA39C" stroke-width="2"/>
<path d="M44 138 A32 32 0 0 1 108 138Z" fill="#2B2F3A" opacity=".85"/><path d="M234 138 A32 32 0 0 1 298 138Z" fill="#2B2F3A" opacity=".85"/>
${wheel(76,{r:28,white:1,rim:13,rimc:'url(#chrome)',hub:'#9AA3B2'})}${wheel(266,{r:28,white:1,rim:13,rimc:'url(#chrome)',hub:'#9AA3B2'})}`
};
