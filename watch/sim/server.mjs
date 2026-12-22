// Watch screen simulator. Usage: node watch/sim/server.mjs [device serial]. An emulator is used only when named.
// Reads the phone's debug mirror through adb and serves a page on this computer only.
import {createServer} from 'node:http'
import {connect} from 'node:net'
import {execFileSync} from 'node:child_process'
import {readFileSync} from 'node:fs'
import {homedir} from 'node:os'
const PORT=Number(process.env.PORT||8765)
const adb=process.env.ADB||homedir()+'/Library/Android/sdk/platform-tools/adb'
const run=(...args)=>execFileSync(adb,args,{encoding:'utf8'}).trim()
const pages={
    '/':['text/html; charset=utf-8',new URL('index.html',import.meta.url)],
    '/map.js':['text/javascript',new URL('../entry/src/main/js/default/pages/index/map.js',import.meta.url)],
    '/receiver.js':['text/javascript',new URL('../entry/src/main/js/default/pages/index/receiver.js',import.meta.url)]
}
const viewers=new Set(), latest={}
let phone=false
// A page opened later still needs the current area, route and position.
const drawing={a:[],r:[],p:[]}
function vector(body){
    const m=JSON.parse(body), list=drawing[m.k]
    if(!list)return
    if(m.k==='p'||m.i===0)list.length=0
    if(m.k==='a'&&m.i===0)drawing.r.length=drawing.p.length=0
    list.push(body)
    push('V',body)
}
function push(type,data){
    const text='event: '+type+'\ndata: '+JSON.stringify(data)+'\n\n'
    if(type!=='P'&&type!=='V')latest[type]=text
    for(const v of viewers)v.write(text)
}
function state(on){if(on!==phone){phone=on;push('phone',on);console.log(on?'HP tersambung':'HP terputus')}}
let port, serial
function link(){
    try{
        if(!serial){
            const ids=run('devices').split('\n').slice(1).filter(l=>/\tdevice$/.test(l)).map(l=>l.split('\t')[0])
            serial=process.argv[2]||ids.find(i=>!i.startsWith('emulator-'))
        }
        if(!serial)throw Error('Tidak ada HP')
        if(!port)port=run('-s',serial,'forward','tcp:0','localabstract:id.arahin.app.mirror')
    }catch(e){if(!process.argv[2])serial=null;port=null;setTimeout(link,3000);return}
    let buffer=Buffer.alloc(0)
    const s=connect(Number(port),'127.0.0.1')
    s.on('data',chunk=>{
        buffer=Buffer.concat([buffer,chunk])
        while(buffer.length>=5){
            const size=buffer.readUInt32BE(1)
            if(size>2000000){s.destroy();return}
            if(buffer.length<5+size)return
            const type=String.fromCharCode(buffer[0]), body=buffer.subarray(5,5+size)
            state(true)
            if(type==='N')push('N',body.toString())
            else if(type==='V')vector(body.toString())
            else if(type==='P')push('P',JSON.parse(body.toString()))
            buffer=buffer.subarray(5+size)
        }
    })
    s.on('error',()=>{port=null})
    s.on('close',()=>{state(false);setTimeout(link,2000)})
}
createServer((req,res)=>{
    // The page shows a live location, so refuse other sites that resolve to this address.
    if(!['localhost:'+PORT,'127.0.0.1:'+PORT].includes(req.headers.host)){res.writeHead(403).end();return}
    if(req.url==='/events'){
        res.writeHead(200,{'content-type':'text/event-stream','cache-control':'no-store'})
        res.write('event: phone\ndata: '+phone+'\n\n')
        if(latest.N)res.write(latest.N)
        for(const body of [...drawing.a,...drawing.r,...drawing.p])res.write('event: V\ndata: '+JSON.stringify(body)+'\n\n')
        viewers.add(res);req.on('close',()=>viewers.delete(res));return
    }
    if(req.url==='/start' && req.method==='POST'){
        // Another site cannot add this header without a preflight, which is never answered.
        if(!req.headers['x-simulator']){res.writeHead(403).end();return}
        let error=''
        try{
            if(!serial)throw Error('HP belum terhubung lewat USB')
            if(!phone){
                const app='id.arahin.app'
                if(!/ACCESS_COARSE_LOCATION: granted=true/.test(run('-s',serial,'shell','dumpsys','package',app)))throw Error('Izinkan Lokasi untuk Arahin di HP')
                // Android allows location in a service only when it starts while the app is visible.
                run('-s',serial,'shell','am','start','-W','-n',app+'/.Home')
                const out=run('-s',serial,'shell','am','start-foreground-service','-n',app+'/.Mirror')
                if(/Error|Exception/.test(out))throw Error(out)
            }
        }catch(e){error=e.message.split('\n')[0]}
        res.writeHead(200,{'content-type':'application/json'}).end(JSON.stringify({error}));return
    }
    const page=pages[req.url]
    if(!page){res.writeHead(404).end();return}
    res.writeHead(200,{'content-type':page[0],'cache-control':'no-store'}).end(readFileSync(page[1]))
}).listen(PORT,'127.0.0.1',()=>{console.log('Simulator jam: http://localhost:'+PORT);link()})
function quit(){try{if(port)run('-s',serial,'forward','--remove','tcp:'+port)}catch{}process.exit()}
process.on('SIGINT',quit);process.on('SIGTERM',quit)
