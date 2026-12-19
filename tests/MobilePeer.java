package org.zamcan.zamlink;

import java.util.regex.*;
import javax.net.ssl.SSLContext;

/** Local-only interoperability fixture. It cannot operate the host computer. */
public final class MobilePeer implements Platform {
    final DesktopDevice tls=new DesktopDevice();
    volatile String last="";
    public String name(){return "ZamLink test peer";}
    public String kind(){return "linux";}
    public String inputMode(){return "desktop";}
    public void input(String s){last=s;}
    public void capture(boolean b){}
    public void release(){}
    public SSLContext serverContext()throws Exception{return tls.serverContext();}
    public static void main(String[] args)throws Exception{
        MobilePeer device=new MobilePeer();
        Link link=new Link(device,0);
        String endpoint="127.0.0.1:"+Integer.parseInt(args[0]);
        link.command("join",endpoint);
        long start=Link.now();
        String code="";
        while(Link.now()-start<60000){
            Matcher m=Pattern.compile("\"code\":\"([A-F0-9 ]+)\"").matcher(link.command("state",""));
            if(m.find()){code=m.group(1);break;}
            if(link.idle())break;
            Thread.sleep(100);
        }
        if(code.isEmpty())throw new AssertionError(link.command("state",""));
        System.out.println("Compare both displays before approving on the emulator. "+code);
        link.command("accept",code);
        start=Link.now();
        while(!link.live() && Link.now()-start<60000)Thread.sleep(150);
        if(!link.live())throw new AssertionError("Receiver did not confirm");
        System.out.println("Paired with Android");
        link.command("note","Hello from the desktop test");
        while(link.live()&&Link.now()-start<140000){
            if(link.command("state","").contains("\"pending\":\"offer\"")){
                System.out.println("Test receiver accepted switch");
                link.command("allow","");
            }
            if(link.receiving()&&!device.last.isEmpty()){
                System.out.println("Reversed and received a mapped control");
                break;
            }
            Thread.sleep(100);
        }
        link.shutdown();System.exit(0);
    }
}
