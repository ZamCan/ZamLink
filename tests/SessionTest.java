package org.zamcan.zamlink;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.util.Base64;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
import java.util.regex.*;
import javax.net.ssl.*;
import javax.swing.*;

public final class SessionTest {
    static int checks;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);checks++;System.out.println("ok "+name);}
    static void await(BooleanSupplier ready,String name)throws Exception{
        long end=Link.now()+13000;
        while(!ready.getAsBoolean()&&Link.now()<end)Thread.sleep(15);
        check(ready.getAsBoolean(),name);
    }
    static String get(Link link,String key){
        Matcher m=Pattern.compile("\""+key+"\":(\"[^\"]*\"|[^,}]+)").matcher(link.command("state",""));
        if(!m.find())throw new AssertionError(key);
        return m.group(1).replace("\"","");
    }
    static class Mock implements Platform {
        AtomicInteger events=new AtomicInteger(),releases=new AtomicInteger();
        volatile String last; volatile boolean sharing;
        DesktopDevice desktop=new DesktopDevice();
        public String kind(){return "linux";}
        public String name(){return "Peer";}
        public String inputMode(){return "desktop";}
        public SSLContext serverContext()throws Exception{return desktop.serverContext();}
        public void input(String e){events.incrementAndGet();last=e;}
        public void capture(boolean enabled){sharing=enabled;}
        public void release(){releases.incrementAndGet();}
    }
    static void pair(Link host,Link client)throws Exception{
        host.command("host","");
        await(()->!get(host,"port").equals("0"),"listener ready");
        client.command("join","127.0.0.1:"+get(host,"port"));
        await(()->get(client,"phase").equals("verify")&&get(host,"phase").equals("verify"),"TLS + verify");
        String code=get(client,"code");
        check(code.equals(get(host,"code"))&&code.length()==14,"same comparison code");
        host.command("accept",code);client.command("accept","wrong");
        check(!host.live()&&!client.live(),"wrong or early approval fails");
        client.command("accept",code);await(()->get(host,"confirmed").equals("true"),"confirmation visible");
        check(!client.live(),"host consent required");
        host.command("accept",code);await(()->client.live()&&host.receiving(),"connected");
    }
    static void protocol()throws Exception{
        Mock a=new Mock(),b=new Mock();
        Link h=new Link(a,0),c=new Link(b,0);
        try{
            c.command("join","8.8.8.8");await(c::idle,"public IP refused");
            check(!Keys.valid("tap CTRL+BOGUS")&&!Keys.valid("move NaN 1")&&!Keys.valid("mouse 4 down")&&
                !Keys.valid("at 10001 2")&&!Keys.valid("tap ALT++D"),"input allowlist");
            pair(h,c);
            h.command("input","tap F");c.command("input","down W");
            await(()->a.events.get()==1,"controller input");check(b.events.get()==0,"receiver cannot inject");
            await(()->a.releases.get()>0,"held key watchdog");
            c.command("view","");await(()->get(h,"pending").equals("viewOffer"),"screen consent prompt");
            check(!a.sharing,"no capture before consent");h.command("deny","");
            await(()->get(c,"pending").equals(""),"decline view");
            c.command("view","");await(()->get(h,"pending").equals("viewOffer"),"request again");
            h.command("allow","");check(a.sharing,"grant screen");
            h.frame(h.generation(),new byte[]{-1,-40,-1,-39});
            await(()->!c.command("frame","").isEmpty(),"screen bytes delivered");
            c.command("note","Mambo!");await(()->get(h,"note").equals("Mambo!"),"manual text");
            h.command("sendFile","../../test.txt\n"+Base64.getEncoder().encodeToString(new byte[]{10,11}));
            await(()->c.inbound()!=null,"file delivered");
            check(!c.filename().contains("/") && c.inbound()[1]==11,"sanitized name with exact bytes");
            c.command("discard","");await(()->get(h,"fileWaiting").equals("false"),"file receipt");
            h.command("switch","");await(()->get(c,"pending").equals("offer"),"request reversal");
            h.command("allow","");check(h.receiving(),"no self approval");
            c.command("deny","");await(()->get(h,"pending").isEmpty(),"decline reversal");
            h.command("switch","");await(()->get(c,"pending").equals("offer"),"retry reversal");
            c.command("allow","");await(()->c.receiving()&&!h.receiving()&&h.live(),"reverse in place");
            check(!a.sharing&&c.command("frame","").isEmpty(),"screen revoked");
            h.command("input","tap A");c.command("input","tap B");await(()->b.events.get()==1,"new controller input");
            check(a.events.get()==1,"former controller muted");
            c.command("switch","");await(()->get(h,"pending").equals("offer"),"return control");
            h.command("allow","");await(()->get(c,"epoch").equals("3"),"epoch advanced");
            c.command("end","");await(h::idle,"peer disconnect");
            check(get(h,"note").isEmpty()&&h.inbound()==null,"session data removed");
            pair(h,c);h.command("end","");await(c::idle,"re-pair then stop");
        }finally{c.shutdown();h.shutdown();}
    }
    static void localApi()throws Exception{
        Main app=new Main();
        try{
            HttpClient http=HttpClient.newHttpClient();String origin="http://"+app.host;
            for(int i=0;i<3;i++){
                HttpRequest r=HttpRequest.newBuilder(URI.create(origin+"/api/state")).header("Origin",i==0?"https://example.org":origin)
                    .header("X-ZamLink",i==1?"no":app.token).POST(HttpRequest.BodyPublishers.noBody()).build();
                check(http.send(r,HttpResponse.BodyHandlers.ofString()).statusCode()==(i==2?200:403),"local auth "+i);
            }
        }finally{app.close();}
    }
    static void desktop()throws Exception{
        DesktopDevice a=new DesktopDevice();Link h=new Link(a,0);a.link=h;
        Link c=new Link(new Mock(),0);JFrame win=new JFrame();JTextField text=new JTextField();
        try{
            check(a.inputMode().equals("desktop"),"native input adapter");
            SwingUtilities.invokeAndWait(()->{win.add(text);win.setBounds(50,50,450,160);win.setVisible(true);text.requestFocusInWindow();});
            pair(h,c);Thread.sleep(200);
            c.command("input","at 1300 1200");c.command("input","mouse 1 click");
            c.command("input","type ZamLink 42");
            await(()->text.getText().equals("ZamLink 42"),"actual keystrokes in another window");
            Point p=MouseInfo.getPointerInfo().getLocation();c.command("input","move 25 9");
            await(()->MouseInfo.getPointerInfo().getLocation().x==p.x+25,"actual mouse movement");
            c.command("view","");await(()->get(h,"pending").equals("viewOffer"),"desktop screen request");
            h.command("allow","");await(()->c.command("frame","").length()>1000,"desktop JPEG via TLS");
            check(javax.imageio.ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(c.command("frame","")))).getWidth()==1024,"actual capture dimensions");
        }finally{h.shutdown();c.shutdown();SwingUtilities.invokeAndWait(win::dispose);}
    }
    public static void main(String[] args){
        try{protocol();localApi();if(args.length>0)desktop();System.out.println(checks+" checks passed");System.exit(0);}
        catch(Throwable t){t.printStackTrace();System.exit(1);}
    }
}
