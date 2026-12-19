package org.zamcan.zamlink;

import java.util.*;

public final class Keys {
    private static final Set<String> NAMES=new HashSet<>(Arrays.asList(
        "LEFT RIGHT UP DOWN ENTER SPACE BACKSPACE TAB ESC DELETE HOME END PGUP PGDN CTRL ALT SHIFT META MINUS EQUALS COMMA PERIOD SLASH SEMICOLON QUOTE OPEN CLOSE BACKSLASH BACKTICK".split(" ")));
    static boolean valid(String action) {
        if(action.length()>4200)return false;
        if(action.startsWith("type "))return action.length()>5 && action.length()<=4101;
        String[] fields=action.split(" ",-1);
        if(fields.length==1)return action.equals("reset") || action.equals("hold");
        if(fields.length>3)return false;
        switch(fields[0]){
            case "move": case "at":
                return fields.length==3 && number(fields[1],fields[0].equals("at")) && number(fields[2],fields[0].equals("at"));
            case "scroll": return fields.length==2 && fields[1].matches("-?[0-9]{1,2}");
            case "mouse": return fields.length==3 && fields[1].matches("[123]") && fields[2].matches("up|down|click");
            case "tap": case "down": case "up":
                if(fields.length!=2 || fields[1].length()>42)return false;
                String[] keys=fields[1].split("\\+",-1);
                if(keys.length>4 || (keys.length>1&&!fields[0].equals("tap")))return false;
                for(String k:keys)if(!NAMES.contains(k) && !k.matches("[A-Z0-9]|F([1-9]|1[012])"))return false;
                return true;
            default:return false;
        }
    }
    private static boolean number(String s,boolean absolute){
        return absolute ? s.matches("[0-9]{1,5}")&&Integer.parseInt(s)<=10000 : s.matches("-?[0-9]{1,4}");
    }
    public static String character(char c){
        if(c>='a' && c<='z') return ""+Character.toUpperCase(c);
        if(c>='A' && c<='Z') return "SHIFT+"+c;
        if(c>='0' && c<='9')return ""+c;
        String base=" \n\t-=,./;'[]\\\u0060", upper="   _+<>?:\"{}|~";
        String[] labels="SPACE ENTER TAB MINUS EQUALS COMMA PERIOD SLASH SEMICOLON QUOTE OPEN CLOSE BACKSLASH BACKTICK".split(" ");
        int i=base.indexOf(c); if(i>=0)return labels[i];
        i=upper.indexOf(c); if(i>=0)return "SHIFT+"+labels[i];
        i=")!@#$%^&*(".indexOf(c); return i<0?null:"SHIFT+"+i;
    }
}
