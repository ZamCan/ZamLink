package org.zamcan.zamlink;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.*;

/** One foreground pair. Every authority transition runs under this object's lock. */
public final class Link {
    static final int HELLO=0x5a4c0101;
    static final int CONFIRM=1,ALLOW=2,ASK=3,SWAP=4,DENY=5,INPUT=6,FRAME=7,END_FRAME=8,
                     NOTE=9,FILE=10,PULSE=11,REQUEST_VIEW=12,RESUME=13,QUALITY=14,ACK=15;
    public static final int FILE_LIMIT=8*1024*1024;
    private static final byte[] EMPTY=new byte[0];
    private final Platform os;
    private final Lan lan=new Lan();
    private final ScheduledExecutorService clock=Executors.newSingleThreadScheduledExecutor(r->daemon(r));
    private final int listenPort;
    private String phase="idle", code="", peer="", mode="", kind="", message="", pending="", note="", fileName="", addresses="";
    private boolean host,controller,sharing,confirmed,hid,awaitingView;
    private int port,quality=1,remoteQuality=1;
    private long epoch,expires,deadline,pressed,version,lastPulse,serial;
    private Closeable transport;
    private Pipe pipe;
    private byte[] frame,attachment;
    private long frameId;
    private volatile boolean closed;
    public Link(Platform adapter){this(adapter,Lan.PORT);}
    public Link(Platform adapter,int port){
        os=adapter;listenPort=port;refresh();
        clock.scheduleAtFixedRate(this::tick,100,100,TimeUnit.MILLISECONDS);
    }
    static Thread daemon(Runnable task){Thread t=new Thread(task,"ZamLink");t.setDaemon(true);return t;}
    public static void work(Runnable r){daemon(r).start();}
    static long now(){return System.nanoTime()/1000000L;}
    static String q(String s){
        StringBuilder b=new StringBuilder("\"");
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);
            if(c=='"'||c=='\\')b.append('\\').append(c);
            else if(c<32 || c=='\u2028'||c=='\u2029')b.append(String.format(Locale.ROOT,"\\u%04x",(int)c));
            else b.append(c);
        }
        return b.append('"').toString();
    }
    private void refresh(){
        work(()->{String a=String.join(", ",Lan.interfaces().keySet());synchronized(this){addresses=a;}});
    }
    private synchronized void tick(){
        if(closed)return;
        long t=now();
        if(expires!=0 && t>=expires){stop("Pairing expired. Start again.");return;}
        if(deadline!=0 && t>=deadline){stop("Request timed out. Session ended.");return;}
        if(!live())return;
        if(pressed!=0 && t-pressed>900){release();}
        if(!hid && t-lastPulse>=1400){
            lastPulse=t;send(PULSE,EMPTY);
        }
    }
    public synchronized boolean live(){return phase.equals("live");}
    public synchronized boolean sharing(){return live() && sharing;}
    public synchronized boolean idle(){return phase.equals("idle");}
    public synchronized boolean receiving(){return live() && !controller;}
    public synchronized boolean bluetooth(){return hid;}
    public synchronized long generation(){return version;}
    public synchronized long epoch(){return epoch;}
    public synchronized int quality(){return remoteQuality;}
    public synchronized void notice(String s){message=s;serial++;}
    public synchronized void shutdown(){closed=true;stop("");clock.shutdownNow();}
    private static void close(Closeable c){if(c!=null)try{c.close();}catch(Exception ignored){}}
    private void release(){pressed=0;os.release();}
    private void clearScreen(){
        boolean was=sharing;
        sharing=false;awaitingView=false;
        if(was)os.capture(false);
        if(pipe!=null)pipe.video=null;
        frame=null;frameId++;
    }
    public synchronized void stop(String reason){
        version++; expires=deadline=0;
        boolean wasHid=hid;
        phase="idle";pending=peer=code=kind=mode=note=fileName="";attachment=null;fileWaiting=false;
        controller=host=confirmed=hid=false;port=0;epoch=0;remoteQuality=1;
        if(pipe!=null){pipe.done=true;pipe.queue.clear();pipe=null;}
        Closeable previous=transport;transport=null;
        if(previous!=null)work(()->close(previous));
        release();clearScreen();
        if(wasHid)os.extra("btStop","");
        notice(reason);os.changed();
    }
    private synchronized void fail(long id,String msg){if(id==version)stop(msg);}
    private synchronized boolean on(long id,String p){return version==id && phase.equals(p);}
    private synchronized boolean attach(long id,Closeable c){
        if(version!=id){close(c);return false;}
        transport=c;return true;
    }
    private void start(String address){
        if(!idle()||closed)return;
        refresh();host=address.isEmpty();expires=now()+120000;
        phase=host?"hosting":"connecting";notice("");
        long id=++version;
        work(()->{
            try{
                SSLSocket socket;
                if(address.isEmpty()){
                    SSLContext ctx=os.serverContext();
                    try(SSLServerSocket listener=(SSLServerSocket)ctx.getServerSocketFactory().createServerSocket(listenPort,2)){
                        if(!attach(id,listener))return;
                        int p=listener.getLocalPort();
                        synchronized(this){if(id!=version)return;port=p;}
                        Lan.announce(os.name(),p,()->on(id,"hosting"));
                        socket=(SSLSocket)listener.accept();
                        if(!Lan.local(socket.getInetAddress())){close(socket);throw new IOException();}
                    }
                }else{
                    String[] a=address.split(":",-1);
                    if(a.length>2)throw new IOException();
                    InetAddress ip=Lan.parse(a[0]);
                    int p=a.length==2?Integer.parseInt(a[1]):Lan.PORT;
                    if(p<1024 || p>65535)throw new IOException();
                    socket=(SSLSocket)Secure.client().getSocketFactory().createSocket();
                    if(!attach(id,socket))return;
                    socket.connect(new InetSocketAddress(ip,p),6500);
                }
                if(!attach(id,socket))return;
                socket.setSoTimeout(6500);socket.setTcpNoDelay(true);
                socket.setEnabledProtocols(new String[]{"TLSv1.3"});
                socket.startHandshake();
                Pipe link=new Pipe(socket);
                byte[] local=new byte[32],remote=new byte[32];new SecureRandom().nextBytes(local);
                link.out.writeInt(HELLO);link.out.write(local);
                link.out.writeUTF(Lan.label(os.name()));link.out.writeUTF(os.kind());link.out.writeUTF(os.inputMode());
                link.out.flush();
                if(link.in.readInt()!=HELLO)throw new IOException();
                link.in.readFully(remote);
                String theirName=link.in.readUTF(),theirKind=link.in.readUTF(),theirMode=link.in.readUTF();
                if(theirName.length()>48 || !theirKind.matches("android|windows|linux|mac") ||
                    !theirMode.matches("desktop|keyboard|view"))throw new IOException();
                boolean server=address.isEmpty();
                String check=Secure.comparison(socket.getSession(),server,server?remote:local,server?local:remote);
                synchronized(this){
                    if(id!=version)return;
                    pipe=link;code=check;peer=Lan.label(theirName);mode=theirMode;kind=theirKind;phase="verify";
                    socket.setSoTimeout(65000);expires=now()+60000;
                }
                work(()->{
                    try{link.writeLoop();}catch(Exception e){fail(id,"Connection closed.");}
                });
                link.readLoop();
            }catch(Exception e){
                fail(id,on(id,"hosting")?"Cannot receive. Check the network and port.":
                    on(id,"connecting")?"Check the local address and choose Receive on the other device first.":"Connection closed. Pair again to continue.");
            }
        });
    }
    private static final class Packet{
        final int type;final long epoch;final byte[] data;
        Packet(int t,long e,byte[] bytes){type=t;epoch=e;data=bytes;}
    }
    private final class Pipe {
        final SSLSocket socket;final DataInputStream in;final DataOutputStream out;
        final BlockingQueue<Packet> queue=new ArrayBlockingQueue<>(128);
        volatile Packet video;
        volatile boolean done;
        long total;
        Pipe(SSLSocket s)throws IOException{
            socket=s;
            in=new DataInputStream(new BufferedInputStream(s.getInputStream()));
            out=new DataOutputStream(new BufferedOutputStream(s.getOutputStream(),32768));
        }
        void writeLoop()throws Exception{
            long seq=0;
            while(!done){
                Packet item=queue.poll(9,TimeUnit.MILLISECONDS);
                if(item==null){synchronized(Link.this){item=video;video=null;}}
                if(item==null || done)continue;
                out.writeByte(item.type);out.writeLong(item.epoch);out.writeLong(++seq);
                out.writeInt(item.data.length);out.write(item.data);out.flush();
            }
        }
        void readLoop()throws Exception{
            while(!done){
                int t=in.readUnsignedByte();long e=in.readLong();
                if(in.readLong()!=++total)throw new IOException();
                int n=in.readInt();
                synchronized(Link.this){
                    if(pipe!=this)return;
                    int max=t==FILE?FILE_LIMIT+128:t==FRAME?1500000:t==NOTE?65536:t==INPUT?17000:t==QUALITY?1:0;
                    if(n<0||n>max||(!live() && n>0))throw new IOException();
                }
                byte[] data=new byte[n];in.readFully(data);
                synchronized(Link.this){if(pipe!=this)return;receive(t,e,data);}
            }
        }
    }
    private void send(int t,byte[] data){
        if(pipe!=null && !pipe.queue.offer(new Packet(t,epoch,data)))stop("Link too slow. Input released.");
    }
    private void begin()throws IOException{
        pipe.socket.setSoTimeout(6500);phase="live";expires=0;controller=!host;code="";
        lastPulse=now();epoch=1;os.changed();
        send(QUALITY,new byte[]{(byte)quality});
    }
    private void ask(String request){
        pending=request;deadline=now()+30000;release();
    }
    private void done(){pending="";deadline=0;}
    private void swap(){
        release();clearScreen();done();controller=!controller;epoch++;os.changed();
    }
    private void receive(int t,long e,byte[] b)throws Exception{
        // A file already in flight belongs to the same pair. Input and frames never cross a switch.
        if(e<epoch && (t==FILE||t==ACK||t==NOTE) && e==epoch-1 && live())e=epoch;
        if(e<epoch)return;
        if(e!=epoch)throw new IOException();
        if(!live()){
            if(host && t==CONFIRM && phase.equals("verify") && !confirmed){confirmed=true;return;}
            if(!host && t==ALLOW && phase.equals("waiting")){begin();return;}
            throw new IOException("Consent required");
        }
        switch(t){
            case PULSE:return;
            case ASK:
                if(!controller || !pending.isEmpty())throw new IOException();
                ask("offer");return;
            case SWAP:
                if(controller || !pending.equals("sent"))throw new IOException();
                swap();return;
            case DENY:
                if(!pending.equals("sent")&&!pending.equals("viewSent"))throw new IOException();
                done();notice("Request declined.");return;
            case REQUEST_VIEW:
                if(controller || sharing || !pending.isEmpty())throw new IOException();
                ask("viewOffer");return;
            case RESUME:
                if(!controller || !pending.equals("viewSent"))throw new IOException();
                done();awaitingView=true;return;
            case FRAME:
                if(!controller || b.length<4 || b[0]!=(byte)255 || b[1]!=(byte)216)throw new IOException();
                if(!awaitingView && frame==null)return;
                awaitingView=false;frame=b;frameId++;return;
            case END_FRAME:
                if(controller){frame=null;frameId++;awaitingView=false;}
                else clearScreen();
                return;
            case INPUT:
                if(controller)throw new IOException();
                if(!pending.isEmpty())return;
                String event=new String(b,StandardCharsets.UTF_8);
                if(!Keys.valid(event))throw new IOException();
                apply(event);return;
            case NOTE:
                note=new String(b,StandardCharsets.UTF_8);notice("New text in Exchange.");return;
            case FILE:
                if(attachment!=null || b.length<2 || (b[0]&255)>120 || b[0]<=0 || b.length<=b[0] || b.length-1-b[0]>FILE_LIMIT)
                    throw new IOException();
                fileName=clean(new String(b,1,b[0],StandardCharsets.UTF_8));
                attachment=Arrays.copyOfRange(b,1+b[0],b.length);
                notice("New file in Exchange.");return;
            case ACK:fileWaiting=false;notice("Your peer cleared the previous file.");return;
            case QUALITY:
                if(b.length!=1 || b[0]<0 || b[0]>2)throw new IOException();
                remoteQuality=b[0];return;
            default:throw new IOException();
        }
    }
    private void apply(String event){
        if(event.equals("reset")){release();return;}
        if(event.equals("hold")){if(pressed!=0)pressed=now();return;}
        if(event.startsWith("down ")||event.endsWith(" down"))pressed=now();
        os.input(event);
    }
    public synchronized void pauseInput(){
        if(!live())return;
        if(controller && !hid)send(INPUT,"reset".getBytes(StandardCharsets.UTF_8));
        release();
    }
    public synchronized void frame(long session,byte[] jpeg){
        if(version==session && sharing() && pipe!=null && jpeg.length<=1500000)
            pipe.video=new Packet(FRAME,epoch,jpeg);
    }
    public synchronized void stopSharing(){
        if(!live() || hid)return;
        clearScreen();send(END_FRAME,EMPTY);
    }
    public synchronized void btReady(String name){
        if(!phase.equals("bt"))return;
        hid=true;host=false;peer=Lan.label(name);phase="live";controller=true;
        mode="desktop";kind="bluetooth";epoch=1;expires=0;notice("");os.changed();
    }
    public synchronized void btLost(){
        if(hid || phase.equals("bt"))stop("Bluetooth disconnected.");
    }
    private static String clean(String n){
        String safe=Lan.label(n).replaceAll("^[. ]+","").replaceAll("[. ]+$","");
        return safe.isEmpty()?"ZamLink-file":safe;
    }
    private boolean fileWaiting;
    private void sendFile(String value){
        if(fileWaiting){notice("Wait for your peer to clear the file.");return;}
        int i=value.indexOf('\n');if(i<1||i>256)return;
        byte[] name=clean(value.substring(0,i)).getBytes(StandardCharsets.UTF_8);
        byte[] data=Base64.getDecoder().decode(value.substring(i+1));
        if(data.length>FILE_LIMIT || name.length>120){notice("Choose a smaller file or a shorter name.");return;}
        byte[] packet=new byte[1+name.length+data.length];packet[0]=(byte)name.length;
        System.arraycopy(name,0,packet,1,name.length);System.arraycopy(data,0,packet,1+name.length,data.length);
        fileWaiting=true;send(FILE,packet);notice("File queued.");
    }
    public synchronized byte[] inbound(){return attachment;}
    public synchronized String filename(){return fileName;}
    public synchronized String command(String op,String arg){
        if(closed)return "";
        try{
            if(op.equals("state"))return json();
            if(op.equals("end")){stop("Disconnected.");return "";}
            if(op.equals("clear")){notice("");return "";}
            if(op.equals("quality") && arg.matches("[012]")){
                quality=Integer.parseInt(arg);if(live()&&!hid)send(QUALITY,new byte[]{(byte)quality});return "";
            }
            if(op.equals("btList")||op.equals("btPair"))return idle()?os.extra(op,arg):"";
            if(op.equals("motion"))return os.extra(op,arg);
            if(idle()){
                switch(op){
                    case "host":start("");break;
                    case "join":if(!arg.trim().isEmpty())start(arg.trim());break;
                    case "scan":lan.scan();refresh();break;
                    case "bt":if(os.kind().equals("android")){
                        phase="bt";hid=true;expires=now()+60000;version++;os.extra(op,arg);
                    }break;
                }
                return "";
            }
            if(op.equals("accept") && phase.equals("verify") && code.equals(arg)){
                if(!host){phase="waiting";send(CONFIRM,EMPTY);}
                else if(confirmed){send(ALLOW,EMPTY);begin();}
                return "";
            }
            if(!live())return "";
            if(op.equals("input") && controller && pending.isEmpty() && Keys.valid(arg)){
                if(hid)apply(arg);else send(INPUT,arg.getBytes(StandardCharsets.UTF_8));return "";
            }
            if(hid)return "";
            switch(op){
                case "switch":
                    if(!controller&&pending.isEmpty()){ask("sent");send(ASK,EMPTY);}break;
                case "allow":
                    if(pending.equals("offer") && controller){send(SWAP,EMPTY);swap();}
                    else if(pending.equals("viewOffer") && !controller){
                        done();sharing=true;send(RESUME,EMPTY);os.capture(true);
                    }break;
                case "deny":
                    if(pending.equals("offer")||pending.equals("viewOffer")){done();send(DENY,EMPTY);}break;
                case "view":
                    if(controller&&pending.isEmpty()&&!awaitingView&&frame==null){ask("viewSent");send(REQUEST_VIEW,EMPTY);}break;
                case "hide":stopSharing();break;
                case "frame":return frame==null?"":Base64.getEncoder().encodeToString(frame);
                case "note":
                    byte[] text=arg.getBytes(StandardCharsets.UTF_8);
                    if(text.length<=65536){send(NOTE,text);notice("Text queued.");}break;
                case "copy":if(!note.isEmpty())return os.extra("copy",note);break;
                case "sendFile":sendFile(arg);break;
                case "getFile":return attachment==null?"":Base64.getEncoder().encodeToString(attachment);
                case "save":if(attachment!=null)return os.extra("save",fileName);break;
                case "discard":if(attachment!=null){fileName="";attachment=null;send(ACK,EMPTY);}break;
            }
        }catch(Exception e){stop("Could not complete this action safely.");}
        return "";
    }
    private String json(){
        return "{\"phase\":"+q(phase)+",\"name\":"+q(os.name())+",\"local\":"+q(os.inputMode())+
            ",\"os\":"+q(os.kind())+",\"peer\":"+q(peer)+",\"mode\":"+q(mode)+",\"kind\":"+q(kind)+
            ",\"host\":"+host+",\"control\":"+controller+",\"code\":"+q(code)+",\"confirmed\":"+confirmed+
            ",\"ip\":"+q(addresses)+",\"port\":"+port+",\"pending\":"+q(pending)+",\"hid\":"+hid+
            ",\"epoch\":"+epoch+",\"version\":"+version+",\"sharing\":"+sharing+",\"quality\":"+quality+
            ",\"viewing\":"+(frame!=null||awaitingView)+",\"frame\":"+frameId+",\"serial\":"+serial+
            ",\"seconds\":"+Math.max(0,((deadline>0?deadline:expires)-now()+999)/1000)+
            ",\"message\":"+q(message)+",\"info\":"+q(os.info())+",\"devices\":"+lan.json()+",\"scanning\":"+lan.scanning()+
            ",\"note\":"+q(note)+",\"file\":"+q(fileName)+",\"fileSize\":"+(attachment==null?0:attachment.length)+
            ",\"fileWaiting\":"+fileWaiting+"}";
    }
}
