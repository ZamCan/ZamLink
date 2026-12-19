package org.zamcan.zamlink;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

final class Lan {
    static final int PORT=42886;
    static final String MAGIC="ZAMLINK/1 ";
    private final Map<String,String> devices=new ConcurrentHashMap<>();
    private volatile boolean scanning;
    static boolean local(InetAddress a){
        return a instanceof Inet4Address && (a.isSiteLocalAddress() || a.isLinkLocalAddress() || a.isLoopbackAddress());
    }
    static InetAddress parse(String s)throws IOException {
        if(!s.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) throw new IOException("Use a local IPv4 address");
        InetAddress address=InetAddress.getByName(s);
        if(!local(address))throw new IOException("Use a private network");
        return address;
    }
    static Map<String,InetAddress> interfaces(){
        Map<String,InetAddress> result=new LinkedHashMap<>();
        try {
            Enumeration<NetworkInterface> all=NetworkInterface.getNetworkInterfaces();
            while(all!=null && all.hasMoreElements()){
                NetworkInterface i=all.nextElement();
                if(!i.isUp() || i.isLoopback())continue;
                for(InterfaceAddress a:i.getInterfaceAddresses())
                    if(local(a.getAddress()))result.put(a.getAddress().getHostAddress(),a.getBroadcast());
            }
        }catch(Exception ignored){}
        return result;
    }
    static String label(String label){
        return label.replaceAll("[^\\p{L}\\p{N} ._()\\-]","").trim().substring(0,
            Math.min(40,label.replaceAll("[^\\p{L}\\p{N} ._()\\-]","").trim().length()));
    }
    static void announce(String name,int port, BooleanSupplier live){
        Link.work(()->{
            byte[] bytes=(MAGIC+port+" "+label(name)).getBytes(StandardCharsets.UTF_8);
            try(DatagramSocket ds=new DatagramSocket()){
                ds.setBroadcast(true);
                while(live.getAsBoolean()){
                    Set<InetAddress> targets=new HashSet<>(interfaces().values());
                    targets.add(InetAddress.getByName("255.255.255.255"));
                    for(InetAddress a:targets)if(a!=null){
                        try{ds.send(new DatagramPacket(bytes,bytes.length,a,PORT));}catch(IOException ignored){}
                    }
                    Thread.sleep(1200);
                }
            }catch(Exception ignored){} // Address entry always works independently.
        });
    }
    synchronized void scan(){
        if(scanning)return;
        scanning=true;devices.clear();
        Link.work(()->{
            long until=Link.now()+7500;
            try(DatagramSocket sock=new DatagramSocket(null)){
                sock.setReuseAddress(true);sock.bind(new InetSocketAddress(PORT));sock.setSoTimeout(600);
                byte[] b=new byte[192];
                while(Link.now()<until){
                    DatagramPacket d=new DatagramPacket(b,b.length);
                    try{sock.receive(d);}catch(SocketTimeoutException e){continue;}
                    if(!local(d.getAddress()) || devices.size()>=24)continue;
                    String msg=new String(b,0,d.getLength(),StandardCharsets.UTF_8);
                    if(!msg.startsWith(MAGIC))continue;
                    String[] f=msg.substring(MAGIC.length()).split(" ",2);
                    if(f.length!=2||!f[0].matches("[0-9]{4,5}"))continue;
                    devices.put(d.getAddress().getHostAddress()+":"+f[0],label(f[1]));
                }
            }catch(IOException ignored){}finally{scanning=false;}
        });
    }
    String json(){
        StringBuilder result=new StringBuilder("[");
        for(Map.Entry<String,String> e:devices.entrySet()){
            if(result.length()>1)result.append(',');
            result.append("[").append(Link.q(e.getKey())).append(",").append(Link.q(e.getValue())).append("]");
        }
        return result.append("]").toString();
    }
    boolean scanning(){return scanning;}
}
