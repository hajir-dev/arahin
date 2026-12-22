import {P2pClient} from '../wearengine.js'
import vibrator from '@system.vibrator'
import configuration from '@system.configuration'
import {receive, words, say} from './receiver.js'

var link = new P2pClient()
var latest = null
var clock = null
var language = 'en'

export default {
    data: { state:'ARAHIN', arrow:'', heading:'', street:'', info:'' },
    onInit() {
        var self=this
        try { language=configuration.getLocale().language } catch (e) {}
        self.heading=say(language,'Waiting for phone','Menunggu HP')
        link.setPeerPkgName('id.arahin.app')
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
                self.arrow=next.arrow
                self.street=lines.rest
                self.info=next.info
                self.plot(next.map || [],next.glyph)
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
        this.street=''; this.info=''; this.arrow=''
        this.plot([])
    },
    plot(points,glyph){
        var view=this.$element('route')
        if(!view)return
        var ctx=view.getContext('2d')
        ctx.clearRect(0,0,100,100)
        if(glyph){
            ctx.fillStyle='#6AF5C5'
            for(var k=0;k<144;k++){
                var value=parseInt(glyph[k],16)
                for(var bit=0;bit<4;bit++)if(value & (8>>bit))
                    ctx.fillRect(2+(k%6)*16+bit*4,2+Math.floor(k/6)*4,4,4)
            }
            return
        }
        if(points.length<4)return
        ctx.beginPath()
        ctx.lineWidth=4
        ctx.strokeStyle='#6AF5C5'
        ctx.moveTo(points[0],points[1])
        for(var i=2;i<points.length;i+=2)ctx.lineTo(points[i],points[i+1])
        ctx.stroke()
        ctx.fillStyle='#FF993D'
        ctx.fillRect(points[points.length-2]-3,points[points.length-1]-3,6,6)
    },
    onDestroy(){
        clearInterval(clock)
        link.unregisterReceiver({onSuccess:function(){}})
        latest=null
    }
}
