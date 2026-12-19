package org.zamcan.zamlink;

import com.sun.net.httpserver.*;
import java.awt.Desktop;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;

/** The browser UI is a local shell. No control routes are exposed on the LAN. */
public final class Main {
    final DesktopDevice device=new DesktopDevice();
    final Link link=new Link(device);
    private final HttpServer server;
    final String host,token;
    private volatile long seen=Link.now();
    private volatile boolean opened;
    private static final Map<String,String> TYPES=Map.of("/","text/html; charset=utf-8","/ui.js","text/javascript; charset=utf-8",
        "/skin.css","text/css; charset=utf-8","/mark.svg","image/svg+xml");
    Main()throws Exception{
        device.link=link;
        byte[] key=new byte[32];new SecureRandom().nextBytes(key);
        token=Base64.getUrlEncoder().withoutPadding().encodeToString(key);
        server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),12);
        host="127.0.0.1:"+server.getAddress().getPort();
        server.createContext("/",this::route);
        server.setExecutor(Executors.newFixedThreadPool(4,r->Link.daemon(r)));
        server.start();
    }
    String url(){return "http://"+host+"/#"+token;}
    private void route(HttpExchange ex)throws IOException{
        try{
            Headers req=ex.getRequestHeaders(),res=ex.getResponseHeaders();
            res.set("Cache-Control","no-store");
            res.set("X-Frame-Options","DENY");res.set("Referrer-Policy","no-referrer");
            res.set("X-Content-Type-Options","nosniff");
            res.set("Content-Security-Policy","default-src 'none'; style-src 'self' 'unsafe-inline'; script-src 'self'; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'");
            if(!host.equals(req.getFirst("Host"))){ex.sendResponseHeaders(403,-1);return;}
            String path=ex.getRequestURI().getPath();
            byte[] bytes;
            if("GET".equals(ex.getRequestMethod()) && TYPES.containsKey(path)){
                res.set("Content-Type",TYPES.get(path));
                try(InputStream is=Main.class.getResourceAsStream("/ui"+(path.equals("/")?"/index.html":path))){bytes=is.readAllBytes();}
            }else if("POST".equals(ex.getRequestMethod()) && path.matches("/api/[A-Za-z]{2,15}")){
                String bearer=req.getFirst("X-ZamLink");
                if(!("http://"+host).equals(req.getFirst("Origin")) || bearer==null ||
                    !MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),bearer.getBytes(StandardCharsets.UTF_8))){
                    ex.sendResponseHeaders(403,-1);return;
                }
                String op=path.substring(5);
                int max=op.equals("sendFile")?11500000:70000;
                byte[] body=ex.getRequestBody().readNBytes(max+1);
                if(body.length>max){ex.sendResponseHeaders(413,-1);return;}
                seen=Link.now();opened=true;
                if(op.equals("quit")){link.shutdown();Link.work(()->{try{Thread.sleep(300);}catch(Exception ignored){}System.exit(0);});}
                res.set("Content-Type","text/plain; charset=utf-8");
                bytes=link.command(op,new String(body,StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
            }else{ex.sendResponseHeaders(404,-1);return;}
            ex.sendResponseHeaders(200,bytes.length);
            ex.getResponseBody().write(bytes);
        }finally{ex.close();}
    }
    void close(){link.shutdown();server.stop(0);}
    public static void main(String[] args)throws Exception{
        Main app=new Main();
        Runtime.getRuntime().addShutdownHook(new Thread(app::close));
        URI uri=URI.create(app.url());
        try{
            if(!Desktop.isDesktopSupported()||!Desktop.getDesktop().isSupported(Desktop.Action.BROWSE))throw new UnsupportedOperationException();
            Desktop.getDesktop().browse(uri);
        }catch(Exception noBrowser){
            try{
                String platform=app.device.kind();
                String[] cmd=platform.equals("mac")?new String[]{"open",uri.toString()}:
                    platform.equals("windows")?new String[]{"rundll32","url.dll,FileProtocolHandler",uri.toString()}:new String[]{"xdg-open",uri.toString()};
                new ProcessBuilder(cmd).start();
            }catch(Exception ignored){}
        }
        Thread.sleep(5000);
        if(!app.opened)System.out.println("Open privately in a local browser. Do not share this link.\n"+uri);
        while(Link.now()-app.seen<(app.opened?12000:120000))Thread.sleep(750);
        app.close();
        System.exit(0);
    }
}
