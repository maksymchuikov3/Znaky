'use strict';
const root=document.getElementById('app'), [mode,vehicle]=location.hash.slice(1).split('/');
const dark=matchMedia('(prefers-color-scheme: dark)').matches, theme=dark?'dark':'light';
const source=globalThis.materials||{}, data=globalThis.catalog||{};
let frame=0,stack=[],cleanup=()=>{},stopSpeech=()=>window.webkit?.messageHandlers?.voice?.postMessage('');
function tag(parent,type,text,cls) {
    const e=document.createElement(type);
    if (cls)e.className=cls;
    if (text!=null)e.textContent=String(text).replaceAll('**','');
    parent.append(e);return e;
}
function button(parent,text,fn,cls){const b=tag(parent,'button',text,cls);b.onclick=fn;return b}
function speak(text){window.webkit?.messageHandlers?.voice?.postMessage(text)}
function picture(parent,path,title){
    const image=tag(parent,'img');image.alt=title||'';image.src='../'+path;image.loading='lazy';
    image.onerror=()=>image.remove();
}
function show(fn,back=false){
    cancelAnimationFrame(frame);cleanup();cleanup=()=>{};stopSpeech();root.replaceChildren();
    if(!back)stack.push(fn);
    if(stack.length>1)button(root,'‹ Назад до списку',()=>{stack.pop();show(stack.at(-1),true)});
    fn();scrollTo(0,0);
}
function menu(entries,open){
    const search=tag(root,'input');search.type='search';search.placeholder='Пошук';
    const box=tag(root,'div');
    function render(){
        box.replaceChildren();
        for(const e of entries.filter(e=>e.name.toLowerCase().includes(search.value.toLowerCase().trim())))
            button(box,e.name+'  ›',()=>show(()=>open(e)));
        if(!box.children.length)tag(box,'p','Нічого не знайдено');
    }
    search.oninput=render;render();
}
function paragraphs(parent,arr){
    for(const text of arr||[])tag(parent,'p',Array.isArray(text)?text.join(' · '):text);
}
function canvasBox(parent,kind,key,seconds=0,version=0,cues=[]){
    const pane=tag(parent,'div'), canvas=tag(pane,'canvas'),ctx=canvas.getContext('2d');
    const bar=tag(pane,'div',null,'bar');
    let view=0,paths=false,t=0,playing=false,last=0,audio=false,next=0;
    const traffic=kind==='traffic',mechanism=kind==='mechanism';
    const label=mechanism?tag(pane,'p'):null;
    if(mechanism)canvas.style.aspectRatio='4/3';
    if(kind==='junction'||kind==='signs'||kind==='officer'){canvas.style.aspectRatio='1';canvas.style.maxWidth='360px'}
    function draw(){
        const w=canvas.clientWidth,h=canvas.clientHeight;
        if(!w||!h)return;
        const scale=Math.min(devicePixelRatio,2);
        if(canvas.width!==Math.round(w*scale)||canvas.height!==Math.round(h*scale)){
            canvas.width=Math.round(w*scale);canvas.height=Math.round(h*scale)
        }
        ctx.setTransform(scale,0,0,scale,0,0);ctx.clearRect(0,0,w,h);ctx.save();
        try{
            if(mechanism){
                const n=cues.length, pos=Math.min(n-.00001,t*n/seconds),step=Math.floor(pos);
                label.textContent=cues[step].text;
                drawArt(ctx,w,h,kind,key,pos-step,dark,step,0,false)
            }else drawArt(ctx,w,h,kind,key,traffic?t:t/(seconds||1),dark,version,view,paths)
        }finally{ctx.restore()}
    }
    const resize=new ResizeObserver(draw);resize.observe(canvas);
    const prev=cleanup;cleanup=()=>{resize.disconnect();prev()};
    if(seconds){
        const slider=tag(pane,'input');slider.type='range';slider.min=0;slider.max=seconds;slider.step=.01;slider.value=0;
        slider.setAttribute('aria-label','Позиція відтворення');
        function tick(now){
            if(!playing)return;
            if(last)t=Math.min(seconds,t+Math.min(.1,(now-last)/1000));last=now;
            slider.value=t;draw();
            if(audio&&next<cues.length&&t>=cues[next].at)speak(cues[next++].text);
            if(t<seconds)frame=requestAnimationFrame(tick);
            else {playing=false;play.textContent='Повторити'}
        }
        const play=button(bar,'Відтворити',()=>{
            if(t>=seconds){t=0;next=0}
            playing=!playing;last=0;play.textContent=playing?'Пауза':'Відтворити';
            cancelAnimationFrame(frame);
            if(playing)frame=requestAnimationFrame(tick);else stopSpeech()
        },'primary');
        slider.oninput=()=>{t=+slider.value;next=cues.filter(x=>x.at<t).length;stopSpeech();draw()};
        if(cues.length)button(bar,'Озвучити',e=>{
            audio=!audio;e.target.textContent=audio?'Вимкнути звук':'Озвучити';
            if(!audio)stopSpeech();else if(!playing)play.click()
        });
    }
    if(kind==='anatomy'){
        view=1;
        for(const [v,title] of ['Зовні','У розрізі','Схема'].entries())button(bar,title,()=>{view=v;draw()});
        pane.focusPart=part=>{key=key.split(':')[0]+':'+part;draw()};
        pane.style.position='';parent.model=pane;
    }
    if(traffic){
        button(bar,'Ракурс',e=>{view=(view+1)%3;e.target.textContent=['Місто','Схема','З білета'][view];draw()});
        if(seconds)button(bar,'Траєкторії',e=>{paths=!paths;e.target.classList.toggle('active',paths);draw()})
    }
    button(bar,'На весь екран',e=>{e.target.textContent=pane.classList.toggle('full')?'Згорнути':'На весь екран'});
}
function traffic(s,version=-1){
    button(root,progress.saved[s.id]?'Прибрати зі збереженого':'Зберегти ситуацію',e=>{
        progress.saved[s.id]=!progress.saved[s.id];save();e.target.textContent=progress.saved[s.id]?'Прибрати зі збереженого':'Зберегти ситуацію'
    });
    tag(root,'small',s.topic);tag(root,'h2',s.title);
    if(version<0){
        canvasBox(root,'traffic',s.id);
        tag(root,'p',s.question);
        s.answers.forEach((text,i)=>button(root,text,()=>{
            s.picked=i;progress.results[s.id]=i===s.correct;save();
            stack.pop();show(()=>traffic(s,0))
        }));
        return
    }
    const tabs=tag(root,'div',null,'bar');
    ['Правильний проїзд','Приклад ДТП'].forEach((label,v)=>button(tabs,label,()=>{
        stack.pop();show(()=>traffic(s,v))
    },v===version?'active':''));
    canvasBox(root,'traffic',s.id,s.duration[version],version,s.narration[version]);
    tag(root,'h3',s.picked===s.correct?'Правильно':'Правильна відповідь');
    tag(root,'p',s.answers[s.correct]);tag(root,'h3','Чому так?');tag(root,'p',s.why);
    tag(root,'h3','Правила з ПДР');tag(root,'p',s.rule);
    const group=data.traffic.filter(x=>x.topic===s.topic);
    const idx=group.findIndex(x=>x.id===s.id);
    if(idx+1<group.length)button(root,'Наступна ситуація',()=>replacePage(()=>traffic(group[idx+1])),'primary');
    button(root,'Ще раз',()=>{stack.pop();show(()=>traffic(s))});
}
function glossary(){
    const terms=source.terms.filter(t=>(t[1]==='WATER')===(vehicle==='boat'));
    button(root,'Перевірити знання',()=>show(()=>{
        const draw=()=>{
            const options=terms.slice().sort(()=>Math.random()-.5).slice(0,4);
            const term=options[Math.floor(Math.random()*options.length)];
            tag(root,'p',term[2]);
            const group=tag(root,'div');
            options.forEach(t=>button(group,t[0],()=>{
                group.replaceChildren();tag(group,'h3',t===term?'Правильно':'Правильна відповідь: '+term[0]);
                button(group,'Далі',()=>{stack.pop();show(draw)},'primary')
            }))
        };draw()
    }));
    menu(terms.map(t=>({name:t[0],t})),({t})=>{
        tag(root,'h2',t[0]);if(t[6])termImage(t);
        tag(root,'p',t[2]);tag(root,'small',t[3]);paragraphs(root,[t[4],t[5]].filter(Boolean));
        button(root,'Озвучити',()=>speak(t[2]));
    })
}
function reference(){
    const list=mode==='officer'?[{id:'sides',title:'Руки в сторони'},{id:'forward',title:'Права рука вперед'},{id:'up',title:'Рука вгору'}]:
        data[mode];
    if(mode==='signs'){
        button(root,'Знак на швидкість',()=>show(()=>timed(list)),'primary');
        button(root,'Картки · Знаю / Ще не знаю',()=>show(()=>cards(list)));
        button(root,'Тренування знаків',()=>show(()=>sprint(list,'signs')))
    }
    menu(list.map(v=>({...v,name:((mode==='signs'||mode==='markings')?v.id+' · ':'')+v.title})),v=>{
        tag(root,'h2',v.name);canvasBox(root,mode,v.id);tag(root,'p',v.why);
        paragraphs(root,v.steps);if(v.avoid?.length){tag(root,'h3','Чого уникати');paragraphs(root,v.avoid)}
        tag(root,'small',v.source);
        if(mode==='aid')button(root,'Озвучити',()=>speak(v.steps.join('. ')))
    })
}
function boatRefs(){
    for(const path of ['pdr/boat','pdr/psvv']){
        const book=source[path];tag(root,'h3',book.title);
        for(const s of book.sections)button(root,s.title,()=>show(()=>{
            tag(root,'h2',s.title);
            for(const point of s.points){
                tag(root,'h3',point.n);
                for(const b of point.blocks){
                    if(b.src)picture(root,b.src);
                    if(b.text)tag(root,'p',[b.mark,b.text].filter(Boolean).join(' '));
                    paragraphs(root,b.rows)
                }
            }
        }))
    }
}
function course(){
    const d=source['courses/'+vehicle];
    menu((d.chapters||d.lessons).map(v=>({...v,name:v.title})),v=>{
        tag(root,'h2',v.title);
        for(const item of v.steps||v.cards)button(root,item.title,()=>show(()=>{
            tag(root,'h2',item.title);
            if(item.scene)canvasBox(root,'course',item.scene,7);
            if(item.text)tag(root,'p',item.text);
            paragraphs(root,item.facts);
            if(item.ref)tag(root,'small',item.ref);
            for(const q of item.quotes||[]){tag(root,'h3',q.label);paragraphs(root,q.text)}
        }))
    })
}
function overview(){
    const {vehicles,lessons}=source['overview/overview'];
    for(const v of vehicles.filter(v=>v.id===vehicle||(vehicle==='car'&&v.id==='ev'))){
        button(root,v.name,()=>show(()=>{
            const pane=tag(root,'div'),frame3d=tag(pane,'iframe');
            frame3d.src='../overview3d/index.html'+(dark?'?dark':'')+'#'+v.id;
            const controls=tag(pane,'div',null,'bar');
            const set=o=>frame3d.contentWindow?.postMessage({type:'vehicle',options:o},'*');
            button(controls,'На весь екран',e=>{e.target.textContent=pane.classList.toggle('full')?'Згорнути':'На весь екран'});
            const range=tag(pane,'input');range.type='range';range.min=0;range.max=1;range.step=.01;range.value=0;
            range.setAttribute('aria-label','Розібрати на вузли');
            range.oninput=()=>set({focus:null,explode:+range.value});
            button(controls,'Зібрати',()=>{range.value=0;set({focus:null,explode:0,animate:true})});
            button(controls,'Розібрати',()=>{range.value=1;set({focus:null,explode:1,animate:true})});
            button(root,'Огляд у розрізі та схема',()=>show(()=>parts(v.id==='car'?'ice':v.id)));
            for(const g of v.groups){
                const group=tag(root,'details');tag(group,'summary',g.name);
                group.ontoggle=()=>{if(group.open)set({focus:g.hue})};
                for(const s of g.systems)button(group,s.title,()=>show(()=>{
                    function player(key){
                        const lesson=lessons[key];
                        tag(root,'h3',lesson.title);
                        const cues=lesson.steps.map((x,i)=>({at:i*lesson.period/lesson.steps.length,text:x.label+'. '+x.text}));
                        canvasBox(root,'mechanism',key,lesson.period,0,cues);
                        if(s.lesson==='ice')button(root,key==='ice'?'Весь двигун':'Один циліндр',()=>show(()=>player(key==='ice'?'i4':'ice')));
                        for(const step of lesson.steps){tag(root,'h3',step.label);tag(root,'p',step.text)}
                        if(lesson.note)tag(root,'p',lesson.note);
                        paragraphs(root,lesson.parts)
                    }
                    if(lessons[s.lesson]){
                        player(s.lesson)
                    }else if(s.card){
                        picture(root,'overview/art/'+s.id+'_'+theme+'.webp',s.title);
                        tag(root,'p',s.card.text);paragraphs(root,s.card.facts);
                    }
                }))
            }
        }),'primary')
    }
}
function parts(id){
    const d=source['anatomy/parts'],v=d.kinds[id];
    tag(root,'h2',v.title);tag(root,'p',v.lead);
    const model=tag(root,'div');
    canvasBox(model,'anatomy',id,12);
    const art=tag(root,'img'),bar=tag(root,'div',null,'bar');
    let schema=[];
    const sections={},rules=source['anatomy/rules'];
    art.style.maxHeight='none';
    art.onclick=e=>{
        const r=art.getBoundingClientRect(),x=(e.clientX-r.left)/r.width,y=(e.clientY-r.top)/r.height;
        const nearby=schema.filter(({box:[a,b,c,d]})=>a<=x&&x<=c&&b<=y&&y<=d);
        if(!nearby.length)return;
        const detail=sections[nearby[0].id];
        if(detail){detail.open=true;detail.scrollIntoView({block:'center'})}
    };
    function set(key){schema=source.schema[id+'_'+key]||[];art.src='../anatomy/schema/'+id+'_'+key+'_'+theme+'.webp'}
    set('xr');
    for(const [code,label] of [['out','Зовні'],['xr','У розрізі'],['sch','Схема']])button(bar,label,()=>set(code));
    for(const k of v.parts){
        const p=d.parts[k],detail=tag(root,'details');tag(detail,'summary',p.name);detail.ontoggle=()=>{if(detail.open)model.model.focusPart(k)};
        tag(detail,'p',p.kid);paragraphs(detail,p.how);paragraphs(detail,p.facts);paragraphs(detail,p.check);tag(detail,'p',p.exam);
        sections[k]=detail;
        for(const ref of rules.refs[k]||[])if(rules.rules[ref])tag(detail,'p',ref+' · '+rules.rules[ref]);
    }
}
function sprint(items,kind) {
    const variants=items.slice().sort(()=>Math.random()-.5).slice(0,4);
    const target=variants[Math.floor(Math.random()*variants.length)];
    if(kind==='signs')canvasBox(root,'signs',target.id);else picture(root,target.image,'Знак');
    const box=tag(root,'div');
    for(const choice of variants)button(box,choice.title||choice.name,()=>{
        box.replaceChildren();
        tag(box,'h3',choice===target?'Правильно':'Правильна відповідь: '+(target.title||target.name));
        tag(box,'p',target.why||target.about);
        button(box,'Наступний знак',()=>{stack.pop();show(()=>sprint(items,kind))},'primary')
    })
}
function start(){
    if(mode==='junction')return junction();
    if(mode==='overview')return overview();
    if(mode==='glossary')return glossary();
    if(mode==='books')return boatRefs();
    if(mode==='water'){
        button(root,'Тренування знаків',()=>show(()=>sprint(source['water/signs'].groups.flatMap(g=>g.signs),'water')),'primary');
        for(const group of source['water/signs'].groups){
            tag(root,'h2',group.title);
            for(const s of group.signs){
                const el=tag(root,'details');tag(el,'summary',s.index+' · '+s.name);
                picture(el,s.image,s.name);tag(el,'p',s.about);for(const t of s.tables||[])picture(el,t.src)
            }
        }
        return
    }
    if(mode==='course')return course();
    if(mode==='traffic')return situations();
    if(mode==='officer')return signals();
    if(mode==='car'){
        for(const [k,title] of Object.entries({BRAKES:'Гальма',ABS:'ABS',STOPPING:'Зупинний шлях',REGEN:'Рекуперація',CHARGING:'Заряджання',HIGH_VOLTAGE:'Висока напруга'}))
            button(root,title,()=>show(()=>{tag(root,'h2',title);canvasBox(root,'car',k,6)}));
        return
    }
    reference()
}
const progress=window.studyState||{};
show(start)

function junction(){
    button(root,'Поворот ліворуч',()=>show(()=>{
        canvasBox(root,'junction','left',8);
        for(const [title,why] of source.left){tag(root,'h3',title);tag(root,'p',why)}
    }));
    data.priority.forEach((level,i)=>button(root,level.title,()=>show(()=>{
        tag(root,'h2',level.title);tag(root,'p',level.situation);
        tag(root,'p','Оберіть автомобілі в порядку проїзду.');
        const order=[],box=tag(root,'div');
        for(const color of ['Синій','Жовтий'])button(box,color,e=>{
            order.push(color);e.target.disabled=true;
            if(order.length===level.order.length){
                tag(root,'h3',order.every((v,i)=>level.order[i]===v)?'Правильно':'Перевірте порядок');
                tag(root,'p',level.hint);
                canvasBox(root,'junction',String(i),7)
            }
        })
    })))
}

function termImage(t){
    const key=t[6],box=tag(root,'div');
    box.style.position='relative';
    picture(box,'glossary/'+key+(dark?'_D':'_L')+'.webp',t[0]);
    if(!source.animations[key]||matchMedia('(prefers-reduced-motion: reduce)').matches)return;
    const live=tag(box,'iframe');
    box.style.aspectRatio='16/10';
    live.title=source.animations[key];
    live.style.cssText='position:absolute;inset:0;height:100%;width:100%;opacity:0;margin:0';
    const ready=e=>{
        if(e.source!==live.contentWindow)return;
        if(e.data==='term-ready'){box.firstChild.style.visibility='hidden';live.style.opacity='1'}
        if(e.data==='term-failed'){box.firstChild.style.visibility='visible';live.remove()}
    };
    addEventListener('message',ready);
    const previous=cleanup;cleanup=()=>{removeEventListener('message',ready);previous()};
    live.src='../glossary3d/index.html'+(dark?'?dark':'')+'#'+key;
}
function save(){
    window.webkit?.messageHandlers?.learn?.postMessage(JSON.stringify(progress))
}
function replacePage(fn){stack.pop();show(fn)}
function signals(){
    for(const [key,title,note] of source.groups){
        button(root,title,()=>show(()=>{
            tag(root,'h2',title);tag(root,'p',note);
            for(const [,group,label,pose,scheme,focus,cars,trams,people,ref] of source.officers){
                if(group!==key)continue;
                button(root,label,()=>show(()=>{
                    tag(root,'h2',label);
                    if(scheme)canvasBox(root,'officer',scheme+':'+focus);
                    for(const [name,text] of [['Транспорт',cars],['Трамваї',trams],['Пішоходи',people]])if(text){
                        tag(root,'h3',name);tag(root,'p',text)
                    }
                    tag(root,'small','ПДР · '+ref);
                    button(root,'Озвучити',()=>speak([cars,trams,people].filter(Boolean).join('. ')))
                }))
            }
        }))
    }
}
function timed(list,score=0,streak=0,prev='') {
    const pool=list.filter(s=>s.id!==prev);
    const sign=pool[Math.floor(Math.random()*pool.length)];
    const other=pool.filter(s=>s.title!==sign.title).sort(()=>Math.random()-.5);
    const candidates=other.filter(s=>s.id.split('.')[0]===sign.id.split('.')[0]).concat(other);
    const choices=Array.from(new Set(candidates.map(s=>s.title))).slice(0,3).concat(sign.title).sort(()=>Math.random()-.5);
    const status=tag(root,'h3'),timer=tag(root,'p');
    function update(){status.textContent='Рахунок '+score+' · Серія '+streak+' · Рекорд '+(progress.best||0)}
    update();canvasBox(root,'signs',sign.id);
    const group=tag(root,'div');let ended=false;
    const end=Date.now()+8000;
    function finish(picked){
        if(ended)return;
        ended=true;clearInterval(interval);
        const right=picked===sign.title&&Date.now()<end;
        streak=right?streak+1:0;score+=100*Math.min(streak,5);
        progress.best=Math.max(progress.best||0,score);save();update();
        timer.textContent=right?'Правильно':picked==null?'Час вичерпано':'Помилка';
        group.replaceChildren();tag(group,'h3',sign.id+' · '+sign.title);tag(group,'p',sign.why);
        button(group,'Наступний знак',()=>replacePage(()=>timed(list,score,streak,sign.id)),'primary')
    }
    const tick=()=>{const left=end-Date.now();timer.textContent=Math.max(0,Math.ceil(left/1000))+' с';if(left<=0)finish(null)};
    const interval=setInterval(tick,150);tick();
    const old=cleanup;cleanup=()=>{clearInterval(interval);old()};
    for(const c of choices)button(group,c,()=>finish(c))
}
function cards(list,index=0) {
    const known=progress.known??={};
    if(index>=list.length) {
        tag(root,'h2','Знаю · '+Object.values(known).filter(Boolean).length+' із '+list.length);
        button(root,'Повторити незнайомі',()=>replacePage(()=>cards(list,list.findIndex(s=>!known[s.id])<0?0:list.findIndex(s=>!known[s.id]))));
        return
    }
    const sign=list[index];
    tag(root,'small','Картка '+(index+1)+' із '+list.length);canvasBox(root,'signs',sign.id);
    button(root,'Показати назву та пояснення',e=>{
        e.target.remove();tag(root,'h3',sign.id+' · '+sign.title);tag(root,'p',sign.why);
        const bar=tag(root,'div',null,'bar');
        for(const [i,title] of ['Ще не знаю','Знаю'].entries())button(bar,title,()=>{
            known[sign.id]=i;save();
            let n=index+1;while(n<list.length&&known[list[n].id])n++;
            replacePage(()=>cards(list,n))
        },i?'primary':'')
    })
}
function situations(){
    const results=progress.results??={},saved=progress.saved??={};
    const tabs=tag(root,'section',null,'bar'),content=tag(root,'div');
    const groups=[...new Set(data.traffic.map(s=>s.topic))];
    function render(filter){
        content.replaceChildren();
        for(const topic of groups){
            const all=data.traffic.filter(s=>s.topic===topic);
            const done=all.filter(s=>s.id in results).length;
            if(filter===1&&(done===0||done===all.length))continue;
            const filtered=all.filter(s=>filter===2?results[s.id]===false:filter===3?saved[s.id]:true);
            if(!filtered.length)continue;
            const count=filtered.filter(s=>results[s.id]===false).length;
            button(content,topic+' · '+done+' із '+all.length+(count?' · Помилок: '+count:''),()=>show(()=>{
                tag(root,'h2',topic);
                const next=filtered.find(s=>!(s.id in results))||filtered[0];
                button(root,done?'Продовжити':'Почати',()=>show(()=>traffic(next)),'primary');
                menu(filtered.map(s=>({...s,name:(s.id in results?(results[s.id]?'✓ ':'× '):'')+s.title})),s=>traffic(s))
            }))
        }
        if(!content.children.length)tag(content,'p',filter===2?'Немає помилок для повторення':'Поки порожньо')
    }
    for(const [i,title] of ['Усі','У процесі','Помилки','Збережене'].entries())button(tabs,title,()=>render(i));
    button(tabs,'Як це працює',()=>show(()=>{
        tag(root,'h2','Ситуації в 3D');tag(root,'p','Виберіть відповідь. Перегляньте правильний проїзд і приклад ДТП. Змінюйте ракурс, рухайте повзунок і вмикайте озвучення за бажанням.')
    }));
    render(0)
}
