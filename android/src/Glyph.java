package id.arahin.app;

// 24 x 24 monochrome thumbnail. Preserve the symbol instead of guessing its meaning.
final class Glyph {
    static int light(int color){
        int a=color>>>24;
        return ((color>>16&255)*3+(color>>8&255)*6+(color&255))*a/2550;
    }
    static String pack(int[] colors) {
        if(colors.length!=576)return "";
        int back=light(colors[0]), opacity=colors[0]>>>24, nibble=0, total=0;
        StringBuilder hex=new StringBuilder();
        for(int i=0;i<colors.length;i++){
            int color=colors[i];
            boolean visible=Math.abs((color>>>24)-opacity)>110 || Math.abs(light(color)-back)>86;
            if(visible)total++;
            nibble=(nibble<<1)|(visible?1:0);
            if(i%4==3){hex.append(Character.forDigit(nibble,16));nibble=0;}
        }
        return total<8 || total>460?"":hex.toString();
    }
}
