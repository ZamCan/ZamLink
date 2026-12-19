package org.zamcan.zamlink;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.webkit.*;
import java.util.concurrent.*;
import java.util.regex.*;

/** Separate instrumentation package, never packaged with the application. */
public final class Smoke extends Instrumentation {
    WebView web;
    public void onCreate(Bundle args){super.onCreate(args);start();}
    private String eval(String js)throws Exception{
        ArrayBlockingQueue<String> result=new ArrayBlockingQueue<>(1);
        runOnMainSync(()->web.evaluateJavascript(js,r->result.offer(String.valueOf(r))));
        String reply=result.poll(15,TimeUnit.SECONDS);
        if(reply==null)throw new AssertionError("Unresponsive WebView");
        return reply;
    }
    private void until(String js)throws Exception{
        for(int i=0;i<100;i++){if(eval(js).equals("true"))return;Thread.sleep(300);}
        throw new AssertionError("Timed out waiting for "+js+" page="+eval("document.body.innerText.slice(0,100)"));
    }
    private void click(String key)throws Exception{
        String selector="document.querySelector('[data-a=\""+key+"\"]')";
        until("!!"+selector);
        eval(selector+".click()");
    }
    private void status(String step){
        Bundle bundle=new Bundle();bundle.putString("stream","\n"+step+"\n");sendStatus(0,bundle);
    }
    private void runSmoke()throws Exception{
        Intent launch=new Intent().setClassName("org.zamcan.zamlink","org.zamcan.zamlink.Home").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Home app=(Home)startActivitySync(launch);
        runOnMainSync(()->web=(WebView)((ViewGroup)app.findViewById(android.R.id.content)).getChildAt(0));
        until("!!document.querySelector('.hero') && document.querySelectorAll('.tile').length===6");
        status("Android home rendered");
        click("nav:game");until("!!document.querySelector('#wheel')");
        click("profile:Flight");until("!!document.querySelector('[data-hold=\"UP\"]')");
        click("nav:home");click("host");
        until("s.phase==='hosting' && s.port>0");
        Link receiver=Home.current;
        Link peer=new Link(new Platform(){
            public String name(){return "QA peer";}
            public String kind(){return "linux";}
            public String inputMode(){return "desktop";}
            public javax.net.ssl.SSLContext serverContext(){throw new UnsupportedOperationException();}
            public void input(String ev){}
            public void release(){}
            public void capture(boolean value){}
        },0);
        try{
            peer.command("join","127.0.0.1:42886");
            for(int attempt=0;attempt<100;attempt++){
                if(peer.idle()||receiver.idle())throw new AssertionError("Pair closed. Client "+peer.command("state","").split("\"message\":")[1].split(",")[0]+" host "+eval("s.message"));
                if(eval("s.phase==='verify'").equals("true"))break;
                Thread.sleep(200);
            }
            until("s.phase==='verify'");
            Matcher code=Pattern.compile("\"code\":\"([A-F0-9 ]+)\"").matcher(peer.command("state",""));
            if(!code.find() || !eval("s.code").equals("\""+code.group(1)+"\""))throw new AssertionError("Pair mismatch");
            peer.command("accept",code.group(1));click("accept");
            until("s.phase==='live' && !s.control");
            if(!peer.live()||!receiver.receiving())throw new AssertionError("Pair incomplete");
            status("Android Keystore TLS pairing passed");
            click("switch");until("s.pending==='sent'");
            peer.command("allow","");until("s.control && s.epoch===2");
            if(!peer.receiving())throw new AssertionError("Switch failed");
            click("end");until("!!document.querySelector('.hero')");
            status("Android changed roles and disconnected");
        }finally{peer.shutdown();runOnMainSync(app::finish);}
    }
    public void onStart(){
        Bundle output=new Bundle();
        try{
            runSmoke();
            output.putString("stream","\nZAMLINK_ANDROID_OK\n");
            finish(Activity.RESULT_OK,output);
        }catch(Throwable t){
            output.putString("stream","\nZAMLINK_ANDROID_FAILURE\n"+android.util.Log.getStackTraceString(t));
            finish(Activity.RESULT_CANCELED,output);
        }
    }
}
