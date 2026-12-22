package id.arahin.app;

import java.util.Locale;

/** English and Indonesian. Plain Java, so the instructions can be tested without Android. App chooses the language. */
final class Lang {
    static final String ID="id",EN="en";
    static volatile String now=EN;
    static String t(String en,String id){return ID.equals(now)?id:en;}
    static Locale locale(){return Locale.forLanguageTag(now);}
    /** The setting wins. Otherwise the first language of the device that we have, then English. */
    static String choose(String setting,String... device){
        if(ID.equals(setting) || EN.equals(setting))return setting;
        for(String code:device){
            // Java still uses the old code "in" for Indonesian.
            if(code.equals("in") || code.equals(ID))return ID;
            if(code.equals(EN))return EN;
        }
        return EN;
    }
}
