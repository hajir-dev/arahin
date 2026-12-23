import {P2pClient} from '../wearengine.js'
import vibrator from '@system.vibrator'
import configuration from '@system.configuration'
import {receive, words, say} from './receiver.js'
import {runs} from './turn.js'
import {FINGERPRINT} from './phone.js'

// Lite Wearable reads only class and id selectors and finds elements with $refs. Its fonts have no arrows.
// The images are drawn from shared/turn.js.
var ARROWS = {'↑':'up', '↗':'upright', '→':'right', '↶':'uturn', '←':'left', '↖':'upleft', '⟳':'round', '⚑':'flag', '…':'wait'}
// The canvas cannot be cleared: everything ever drawn stays in memory. So it is drawn only when the picture changes.
var painted = ''

// The watch breaks lines inside words, so lines are cut at spaces here. At most two lines of about 30 letters.
function fold(text) {
    var limit=30, cut=text.indexOf(' · '), lines=['']
    if(text.length<=limit)return text
    if(cut>0 && cut<=limit && text.length-cut-3<=limit)return text.substring(0,cut)+'\n'+text.substring(cut+3)
    var words=text.split(' ')
    for(var i=0;i<words.length;i++){
        var last=lines[lines.length-1], next=last?last+' '+words[i]:words[i]
        if(next.length<=limit || !last)lines[lines.length-1]=next
        else lines.push(words[i])
    }
    for(var k=0;k<lines.length;k++)if(lines[k].length>limit)lines[k]=lines[k].substring(0,limit-1)+'…'
    if(lines.length>2)lines[1]=lines[1].substring(0,limit-1)+'…'
    if(lines[0].substring(lines[0].length-2)===' ·')lines[0]=lines[0].substring(0,lines[0].length-2)
    return lines.length>1?lines[0]+'\n'+lines[1]:lines[0]
}

var link = new P2pClient()
var latest = null
var clock = null
var language = 'en'

export default {
    data: { state:'ARAHIN', arrow:'/common/up.png', pointed:false, drawn:false, heading:'', street:'', info:'' },
    onInit() {
        var self=this
        try { language=configuration.getLocale().language } catch (e) {}
        self.heading=say(language,'Waiting for phone','Menunggu HP')
        link.setPeerPkgName('id.arahin.app')
        link.setPeerFingerPrint(FINGERPRINT)
        link.registerReceiver({
            onSuccess:function(){ self.state=say(language,'CONNECTED TO SERVICE','TERHUBUNG KE LAYANAN') },
            onFailure:function(){ self.state=say(language,'CHECK HUAWEI HEALTH','PERIKSA HUAWEI HEALTH') },
            onReceiveMessage:function(raw) {
                if (!raw || raw.isFileType) return
                var next=receive(latest, typeof raw==='string'?raw:raw.data, Date.now())
                if (!next) return
                latest=next
                if(next.lang)language=next.lang
                if(next.end){self.resetView(say(language,'Finished','Selesai'));return}
                self.state=next.test?say(language,'SIMULATION','SIMULASI'):'ARAHIN'
                var lines=words(next)
                self.heading=lines.main
                self.street=fold(lines.rest)
                self.info=next.info
                self.plot(next.arrow,next.map || [],next.glyph)
                if (next.buzz===true) vibrator.vibrate({mode:'short'})
            }
        })
        clock=setInterval(function(){
            var idle=say(language,'Waiting for phone','Menunggu HP')
            if(latest && !latest.end && Date.now()>=latest.until && self.heading!==idle)self.resetView(idle)
        },1000)
    },
    resetView(label){
        this.state='ARAHIN'
        this.heading=label
        this.street=''; this.info='';
        this.plot('',[])
    },
    plot(arrow,points,glyph){
        var key=glyph || (points.length>=4?points.join():'')
        this.pointed=!glyph && !!ARROWS[arrow]
        if(this.pointed)this.arrow='/common/'+ARROWS[arrow]+'.png'
        this.drawn=!!key
        if(!key || key===painted)return
        var view=this.$refs.drawing
        if(!view)return
        painted=key
        var ctx=view.getContext('2d')
        ctx.fillStyle='#071B23'
        ctx.fillRect(0,0,120,120)
        ctx.fillStyle='#6AF5C5'
        if(glyph){
            runs(glyph).forEach(function(r){ctx.fillRect(r[0]*5,r[1]*5,r[2]*5,5)})
            return
        }
        ctx.beginPath()
        ctx.lineWidth=4
        ctx.strokeStyle='#6AF5C5'
        ctx.moveTo(12+points[0],10+points[1])
        for(var i=2;i<points.length;i+=2)ctx.lineTo(12+points[i],10+points[i+1])
        ctx.stroke()
        ctx.fillStyle='#FF993D'
        ctx.fillRect(7+points[points.length-2],5+points[points.length-1],10,10)
    },
    onDestroy(){
        clearInterval(clock)
        link.unregisterReceiver({onSuccess:function(){}})
        latest=null
        painted=''
    }
}
