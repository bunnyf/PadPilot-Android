package com.appleneo.padpilot;

import java.util.Locale;

final class LanguageChoice {
    static String resolve(String preference,Locale system){
        if("zh".equals(preference)||"zh-TW".equals(preference)||"en".equals(preference))return preference;
        if(!"zh".equals(system.getLanguage()))return "en";
        String script=system.getScript(),region=system.getCountry();
        if("Hans".equals(script))return "zh";
        if("Hant".equals(script)||"TW".equals(region)||"MO".equals(region)||"HK".equals(region))return "zh-TW";
        return "zh";
    }
}
