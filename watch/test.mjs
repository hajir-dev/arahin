import fs from 'node:fs'
import assert from 'node:assert/strict'
const source = fs.readFileSync(new URL('./entry/src/main/js/default/pages/index/receiver.js',import.meta.url))
const {receive} = await import('data:text/javascript;base64,'+source.toString('base64'))
const fixture=fs.readFileSync(new URL('../android/build/packet.json',import.meta.url),'utf8')
const state=receive(null,fixture,1000001)
assert.equal(state.arrow,'→')
assert.equal(state.detail,'Belok kanan ke Jl. Mawar')
assert.equal(state.info,'ETA 09:42')
assert.equal(state.buzz,true)
assert.deepEqual(state.map,[4,96,96,4])
assert.equal(receive(state,fixture,1000002),null)
assert.equal(receive(null,fixture,1090000),null)
assert.equal(receive(null,'broken',1000002),null)
function send(overrides) {return receive(state,JSON.stringify({...state,n:state.n+1,...overrides}),1000002)}
assert.equal(send({map:[3,101]}),null)
assert.equal(send({at:999999}),null)
assert.equal(send({id:'x',test:true}),null)
assert.equal(send({id:'x',end:true}),null)
assert.equal(send({end:true}).end,true)
console.log('13 pengujian penerima jam lulus')

const {words,say}=await import('data:text/javascript;base64,'+fs.readFileSync(new URL('./entry/src/main/js/default/pages/index/receiver.js',import.meta.url)).toString('base64'))
// Run actual lifecycle handlers with a simulated Wear Engine and drawing surface.
const page=fs.readFileSync(new URL('./entry/src/main/js/default/pages/index/index.js',import.meta.url),'utf8')
const {FINGERPRINT}=await import('data:text/javascript;base64,'+fs.readFileSync(new URL('./entry/src/main/js/default/pages/index/phone.js',import.meta.url)).toString('base64'))
const {runs:huaweiRuns}=await import('data:text/javascript;base64,'+fs.readFileSync(new URL('./shared/turn.js',import.meta.url)).toString('base64'))
let peer='',listener,interval,cleaned=false,buzz=0,lines=0,pixels=0,now=1000001
class MockClient {
  setPeerPkgName(id){assert.equal(id,'id.arahin.app')}
  setPeerFingerPrint(hash){assert.match(hash,/^[0-9A-F]{64}$/);peer=hash}
  registerReceiver(callbacks){assert.ok(peer,'Wear Engine refuses a receiver without the phone fingerprint');listener=callbacks; listener.onSuccess()}
  unregisterReceiver(callbacks){cleaned=true;callbacks.onSuccess()}
}
const run=new Function('P2pClient','vibrator','configuration','receive','words','say','runs','FINGERPRINT','Date','setInterval','clearInterval',
  page.replace(/^import .*$/gm,'').replace('export default','return'))
const app=run(MockClient,{vibrate:()=>buzz++},{getLocale:()=>({language:'en'})},receive,words,say,huaweiRuns,FINGERPRINT,{now:()=>now},fn=>{interval=fn},()=>{})
Object.assign(app,app.data)
// Only what the previewer of the Huawei SDK offers: $refs instead of $element, and no clearRect.
app.$refs={drawing:{getContext:()=>({beginPath(){},moveTo(){},lineTo(){lines++},stroke(){},fillRect(){pixels++}})}}
app.onInit()
assert.equal(app.heading,'Waiting for phone')
listener.onReceiveMessage(fixture)
listener.onReceiveMessage(fixture)
assert.equal(buzz,1)
assert.equal(lines,1)
assert.equal(app.heading,'80 m')
assert.ok(app.street.startsWith('Belok kanan'))
assert.equal(app.arrow,'/common/right.png');assert.equal(app.pointed,true);assert.equal(app.drawn,true)
let count=state.n
const huawei=over=>listener.onReceiveMessage(JSON.stringify({...state,n:++count,buzz:false,...over}))
huawei({});assert.equal(lines,1,'An unchanged route must not be drawn again, the canvas keeps everything in memory')
pixels=0
huawei({glyph:'f'.repeat(144)});huawei({glyph:'f'.repeat(144)})
assert.equal(pixels,25);assert.equal(app.pointed,false)
huawei({map:[],title:'Roundabout · 300 m',detail:'Exit 5 · Jl. Haji Mohammad Saleh Ishak',arrow:'⟳'})
assert.equal(app.street,'Roundabout · Exit 5 · Jl. Haji\nMohammad Saleh Ishak')
assert.equal(app.arrow,'/common/round.png');assert.equal(app.drawn,false)
huawei({title:'Turn left · 800 m',detail:'Jl. Medan Merdeka Barat'});assert.equal(app.street,'Turn left\nJl. Medan Merdeka Barat')
huawei({title:'Turn left',detail:'x'.repeat(64)});assert.equal(app.street,'x'.repeat(29)+'…')
const layout=['index.css','index.hml'].map(f=>fs.readFileSync(new URL('./entry/src/main/js/default/pages/index/'+f,import.meta.url),'utf8'))
for(const line of layout[0].trim().split('\n'))assert.match(line,/^[.#]/,'Lite Wearable ignores tag selectors')
for(const [arrow] of Object.entries({'↑':0,'↗':0,'→':0,'↶':0,'←':0,'↖':0,'⟳':0,'⚑':0,'…':0})){
  huawei({arrow,map:[]});assert.equal(app.pointed,true,arrow)
  assert.ok(fs.existsSync(new URL('./entry/src/main/js/default'+app.arrow,import.meta.url)),arrow)
}
now=1100000
interval()
assert.equal(app.heading,'Menunggu HP')
assert.equal(app.street,'')
app.onDestroy()
assert.equal(cleaned,true)
console.log('Pemeriksaan tampilan jam Huawei dengan SDK simulasi lulus')

// Lines written by the phone encoder must read back on the watch.
const mapSource=fs.readFileSync(new URL('./entry/src/main/js/default/pages/index/map.js',import.meta.url))
const {decode,createMap,feed,place,moving,ahead,draw}=await import('data:text/javascript;base64,'+mapSource.toString('base64'))
const text=fs.readFileSync(new URL('../android/build/lines.txt',import.meta.url),'utf8'), lines2=decode(text)
assert.equal(lines2.length,2)
assert.equal(lines2[0].kind,'t')
assert.equal(lines2[0].points.length,6)
assert.equal(lines2[1].name,'Jl. Contoh')
assert.throws(()=>decode('t?'))
const map=createMap(), half=Math.floor(text.length/2), part=(i,d,id=1)=>JSON.stringify({k:'a',id,s:id,i,n:2,lat:-6.195,lon:106.823,d})
assert.equal(feed(map,part(1,text.slice(half)),0),false)
assert.equal(feed(map,part(1,text.slice(half)),0),false)
assert.equal(feed(map,part(0,text.slice(0,half)),0),true)
const pose=(x,h,id=1)=>JSON.stringify({k:'p',id,x,y:0,h,f:h,l:1})
assert.equal(feed(map,pose(0,350),0),true)
assert.equal(feed(map,pose(10,10),1000),true)
assert.equal(place(map,1450).x,5)
assert.equal(Math.round(place(map,1450).h),360)
assert.equal(moving(map,3000),false)
assert.equal(feed(map,pose(10,10,9),1000),false)
assert.equal(feed(map,'broken',0),false)
assert.deepEqual(ahead([0,0,10,0,20,0],12,1),[12,0,20,0])
let strokes=0
draw(new Proxy({},{get:(o,k)=>k in o?o[k]:()=>{if(k==='stroke')strokes++},set:(o,k,v)=>{o[k]=v;return true}}),map,1450,408,480)
assert.equal(strokes,6)
console.log('17 pemeriksaan peta garis lulus')

assert.deepEqual(words({title:'Belok kanan · 150 m',detail:'Jl. Logam'}),{main:'150 m',rest:'Belok kanan · Jl. Logam'})
assert.deepEqual(words({title:'Bundaran · 1,4 km',detail:''}),{main:'1,4 km',rest:'Bundaran'})
assert.deepEqual(words({title:'Tiba di tujuan',detail:'Monas'}),{main:'Tiba di tujuan',rest:'Monas'})
console.log('3 pemeriksaan jarak di jam lulus')

// Amazfit and Xiaomi use the same receiver. Their pages run here with simulated system modules.
const read=path=>fs.readFileSync(new URL(path,import.meta.url),'utf8')
assert.equal(read('entry/src/main/js/default/pages/index/turn.js'),read('shared/turn.js'))
for(const dir of ['zepp/lib','xiaomi/src/common']){
  assert.equal(read(dir+'/receiver.js'),source.toString())
  assert.equal(read(dir+'/turn.js'),read('shared/turn.js'))
}
const {shape,runs}=await import('data:text/javascript;base64,'+Buffer.from(read('shared/turn.js')).toString('base64'))
for(const line of read('../android/build/shapes.txt').trim().split('\n')){
  const [symbol,...points]=line.split(' '), mine=shape(symbol).flat()
  assert.equal(mine.length,points.length)
  mine.forEach((v,i)=>assert.ok(Math.abs(v*10-points[i])<=1,symbol))
}
assert.deepEqual(shape(''),[])
assert.deepEqual(runs('f00000'+'0'.repeat(137)+'1'),[[0,0,4],[23,23,1]])
assert.equal(runs('f'.repeat(144)).length,24)
const settle=()=>new Promise(done=>setImmediate(done))
const body=text=>text.replace(/^import .*$/gm,'')
const next=(over)=>JSON.stringify({...state,n:state.n+1,...over})

// Amazfit: the page asks its half in the Zepp app, which asks the phone.
{
  let side,page,response={status:200,body:fixture},sent,code='',motor=0,light=null,time=1000001,polls,polygons=0,rects=0,strokes=0
  new Function('BaseSideService','AppSideService','fetch',body(read('zepp/app-side/index.js')))(o=>o,o=>{side=o},async o=>{sent=o;if(!response)throw Error('refused');return response})
  side.settings={getItem:()=>code}
  const widgets=[],make=()=>{const w={text:'',setProperty(k,v){Object.assign(w,typeof v==='string'?{text:v}:v)},clear(){},setPaint(){},drawPoly(){polygons++},drawRect(){rects++},drawLine(){strokes++}};widgets.push(w);return w}
  class Vibrator{setMode(){} start(){motor++}}
  const names=['BasePage','Page','createWidget','widget','prop','align','text_style','getDeviceInfo','setPageBrightTime','resetPageBrightTime','pauseDropWristScreenOff','resetDropWristScreenOff','Vibrator','VIBRATOR_SCENE_SHORT_STRONG','receive','words','say','getLanguage','shape','runs','Date','setInterval','clearInterval']
  new Function(...names,body(read('zepp/page/index.js')))(o=>o,o=>{page=o},make,{},{},{},{},()=>({width:466,height:466}),()=>{light=true},()=>{light=false},()=>{},()=>{},Vibrator,1,receive,words,say,()=>2,shape,runs,{now:()=>time},f=>{polls=f},()=>{})
  page.request=q=>new Promise((yes,no)=>side.onRequest(q,(e,v)=>e?no(e):yes(v)))
  const [,heading,street,info]=[0,1,2,3].map(i=>()=>widgets[i].text)
  page.build();await settle()
  assert.equal(heading(),'Enter the code in the Zepp app');assert.equal(sent,undefined)
  code=' abcd2345 ';polls();await settle();await settle()
  assert.equal(sent.headers['X-Arahin-Code'],'ABCD2345');assert.equal(sent.url,'http://127.0.0.1:47931/v1/guide')
  assert.equal(heading(),'80 m');assert.ok(street().startsWith('Belok kanan'));assert.equal(info(),'ETA 09:42')
  assert.equal(motor,1);assert.equal(polygons,2);assert.equal(light,true)
  polls();await settle();await settle();assert.equal(motor,1)
  response=null;polls();await settle();await settle();assert.equal(heading(),'80 m')
  response={status:200,body:JSON.parse(next({arrow:'',glyph:'f'.repeat(144),buzz:false}))};polls();await settle();await settle()
  assert.equal(rects,24)
  time=1100000;response=null;polls();await settle();await settle()
  assert.notEqual(heading(),'80 m');assert.equal(light,false)
  response={status:403,body:'{}'};polls();await settle();await settle();assert.equal(heading(),'Isi kode di aplikasi Zepp')
  page.onDestroy()
}
console.log('Pemeriksaan aplikasi Amazfit dengan sistem simulasi lulus')

// Xiaomi: messages are pushed by Mi Fitness.
{
  let link={},buzz=0,light=null,time=1000001,tick,fills=0
  const script=read('xiaomi/src/pages/index/index.ux').match(/<script>([\s\S]*)<\/script>/)[1]
  const app=new Function('interconnect','vibrator','brightness','configuration','receive','words','say','shape','runs','Date','setInterval','clearInterval',body(script).replace('export default','return'))(
    {instance:()=>link},{vibrate:()=>buzz++},{setKeepScreenOn:o=>{light=o.keepScreenOn}},{getLocale:()=>({language:'en'})},receive,words,say,shape,runs,{now:()=>time},f=>{tick=f},()=>{})
  Object.assign(app,app.private)
  app.$element=()=>({getContext:()=>({clearRect(){},beginPath(){},moveTo(){},lineTo(){},closePath(){},stroke(){},fill(){fills++},fillRect(){fills++}})})
  app.onInit();assert.equal(app.heading,'Waiting for phone');link.onopen({});assert.equal(app.heading,'Waiting for directions')
  link.onmessage({data:fixture});link.onmessage({data:fixture})
  assert.equal(app.heading,'80 m');assert.equal(buzz,1);assert.equal(fills,2);assert.equal(light,true)
  link.onclose({});assert.equal(app.heading,'80 m')
  link.onmessage({data:next({arrow:'',glyph:'f'.repeat(144),buzz:false})});assert.equal(fills,26)
  time=1100000;tick();assert.equal(app.heading,'Menunggu petunjuk');assert.equal(light,false)
  link.onmessage({data:next({n:state.n+9,at:1099999})});assert.equal(app.heading,'80 m')
  link.onmessage({data:JSON.stringify({v:1,id:state.id,n:state.n+10,at:1100000,end:true,test:false,buzz:false})});assert.equal(app.heading,'Selesai')
  app.onDestroy()
}
console.log('Pemeriksaan aplikasi Xiaomi dengan sistem simulasi lulus')
assert.deepEqual(['id','in','en','fr',undefined].map(l=>say(l,'en','id')),['id','id','en','en','en'])
assert.ok(read('garmin/manifest.xml').includes(read('../android/links/GarminLink.java').match(/APP="([0-9a-f]{32})"/)[1]))
assert.equal(JSON.parse(read('xiaomi/src/manifest.json')).package,'id.arahin.app')
console.log('Identitas aplikasi Garmin dan Xiaomi cocok dengan aplikasi HP')
// The Huawei installer rejects a package without both icons.
for(const [name,size] of [['icon',114],['icon_small',41]]) assert.equal(fs.readFileSync(new URL(`./entry/src/main/resources/base/media/${name}.png`,import.meta.url)).readUInt32BE(16),size)
console.log('Ikon Huawei lengkap')
