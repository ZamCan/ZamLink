package org.zamcan.zamlink;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.bluetooth.*;
import java.util.*;

/** Android Bluetooth HID Device profile. Only a chosen bonded host may connect. */
final class Hid {
    // Report ID 1: keyboard (modifier byte, reserved, six keys). ID 2: three buttons, relative x/y/wheel.
    static final byte[] REPORT=hex("05010906a1018501050719e029e715002501750195088102950175088101"+
        "95067508150025650507190029658100c0"+
        "05010902a10185020901a10005091901290315002501950375018102950175058101"+
        "05010930093109381581257f750895038106c0c0");
    private static byte[] hex(String s){
        byte[] b=new byte[s.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(s.substring(i*2,i*2+2),16);return b;
    }
    private final Activity app;
    private final Link link;
    private final BluetoothAdapter adapter;
    private volatile BluetoothHidDevice profile;
    private volatile BluetoothDevice peer;
    private final Set<Integer> keys=new LinkedHashSet<>();
    private int buttons,cycle;
    private boolean registering;
    Hid(Activity activity,Link link){
        this.link=link;app=activity;BluetoothManager service=activity.getSystemService(BluetoothManager.class);
        adapter=service==null?null:service.getAdapter();
    }
    private boolean permission(){
        return Build.VERSION.SDK_INT<31 || (app.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED &&
            app.checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE)==PackageManager.PERMISSION_GRANTED);
    }
    String devices(){
        if(adapter==null)return "missing";
        if(!permission())return "permission";
        try{
            if(!adapter.isEnabled())return "disabled";
            StringBuilder result=new StringBuilder("[");
            for(BluetoothDevice d:adapter.getBondedDevices()){
                if(result.length()>1)result.append(',');
                String label=d.getName();
                result.append("[").append(Link.q(d.getAddress())).append(",").append(Link.q(label==null?"Paired device":Lan.label(label))).append("]");
            }
            return result.append("]").toString();
        }catch(SecurityException e){return "permission";}
    }
    void pair(){
        if(adapter==null){link.notice("Bluetooth is unavailable.");return;}
        if(!permission()){
            app.requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_ADVERTISE},33);return;
        }
        try{
            if(!adapter.isEnabled()){app.startActivity(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE));return;}
            app.startActivity(new Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION,120));
        }catch(Exception e){link.notice("Pair the devices through Android Bluetooth settings.");}
    }
    void start(String id){
        if(!link.bluetooth())return;
        if(!permission() || adapter==null){link.stop("Bluetooth permission needed.");return;}
        try{
            for(BluetoothDevice d:adapter.getBondedDevices())if(id.equals(d.getAddress()))peer=d;
            if(peer==null){link.stop("Choose a paired device.");return;}
            final int token=++cycle;
            registering=true;
            boolean requested=adapter.getProfileProxy(app,new BluetoothProfile.ServiceListener(){
                public void onServiceConnected(int type,BluetoothProfile connection){
                    if(cycle!=token||!link.bluetooth()){adapter.closeProfileProxy(type,connection);return;}
                    profile=(BluetoothHidDevice)connection;
                    try{
                        BluetoothHidDeviceAppSdpSettings settings=new BluetoothHidDeviceAppSdpSettings(
                            "ZamLink","Wireless keyboard and touchpad","ZamCan Nexus",BluetoothHidDevice.SUBCLASS1_COMBO,REPORT);
                        boolean ok=profile.registerApp(settings,null,null,app.getMainExecutor(),new BluetoothHidDevice.Callback(){
                            public void onAppStatusChanged(BluetoothDevice plugged,boolean ready){
                                if(token!=cycle)return;
                                if(!ready){link.btLost();return;}
                                try{if(!profile.connect(peer)&&profile.getConnectionState(peer)!=BluetoothProfile.STATE_CONNECTED)
                                    link.stop("The paired host did not accept HID.");}
                                catch(Exception e){link.btLost();}
                            }
                            public void onConnectionStateChanged(BluetoothDevice d,int state){
                                if(token!=cycle||d==null)return;
                                try{
                                    if(!d.equals(peer)){if(state==BluetoothProfile.STATE_CONNECTED)profile.disconnect(d);return;}
                                    if(state==BluetoothProfile.STATE_CONNECTED){registering=false;link.btReady(d.getName()==null?"HID host":d.getName());}
                                    if(state==BluetoothProfile.STATE_DISCONNECTED&&!registering)link.btLost();
                                }catch(Exception e){link.btLost();}
                            }
                            public void onGetReport(BluetoothDevice d,byte type,byte id,int size){
                                if(token!=cycle || !d.equals(peer))return;
                                try{if(type==BluetoothHidDevice.REPORT_TYPE_INPUT && (id==1||id==2))
                                    profile.replyReport(d,type,id,new byte[id==1?8:4]);
                                }catch(Exception ignored){}
                            }
                            public void onVirtualCableUnplug(BluetoothDevice d){if(token==cycle)link.btLost();}
                        });
                        if(!ok)link.stop("HID registration failed. Close other controller apps.");
                    }catch(Exception e){link.stop("Bluetooth HID is unavailable.");}
                }
                public void onServiceDisconnected(int type){if(token==cycle)link.btLost();}
            },BluetoothProfile.HID_DEVICE);
            if(!requested)link.stop("This phone does not offer Bluetooth HID.");
        }catch(Exception e){link.stop("Bluetooth connection failed.");}
    }
    void close(){
        cycle++;BluetoothHidDevice p=profile;profile=null;BluetoothDevice d=peer;peer=null;
        if(p==null)return;
        try{if(d!=null)p.disconnect(d);p.unregisterApp();adapter.closeProfileProxy(BluetoothProfile.HID_DEVICE,p);}catch(Exception ignored){}
    }
    private static int usage(String k){
        if(k.length()==1){char c=k.charAt(0);return c>='A'?c-'A'+4:c=='0'?39:c-'1'+30;}
        if(k.matches("F[0-9]+"))return 57+Integer.parseInt(k.substring(1));
        switch(k){
            case "CTRL":return 224;case "SHIFT":return 225;case "ALT":return 226;case "META":return 227;
            case "ENTER":return 40;case "ESC":return 41;case "BACKSPACE":return 42;case "TAB":return 43;case "SPACE":return 44;
            case "MINUS":return 45;case "EQUALS":return 46;case "OPEN":return 47;case "CLOSE":return 48;case "BACKSLASH":return 49;
            case "SEMICOLON":return 51;case "QUOTE":return 52;case "BACKTICK":return 53;case "COMMA":return 54;case "PERIOD":return 55;
            case "SLASH":return 56;case "HOME":return 74;case "PGUP":return 75;case "DELETE":return 76;case "END":return 77;
            case "PGDN":return 78;case "RIGHT":return 79;case "LEFT":return 80;case "DOWN":return 81;case "UP":return 82;
            default:return 0;
        }
    }
    private void report(int id,byte[] report){
        BluetoothHidDevice p=profile;
        if(p==null || peer==null)return;
        try{if(!p.sendReport(peer,id,report))throw new IllegalStateException();}
        catch(Exception e){int token=cycle;app.runOnUiThread(()->{if(token==cycle)link.btLost();});}
    }
    private void keyboard(){
        byte[] b=new byte[8];int n=2;
        for(int k:keys)if(k>=224)b[0]|=1<<(k-224);else if(n<8)b[n++]=(byte)k;
        report(1,b);
    }
    private void tap(String chord){
        Set<Integer> before=new LinkedHashSet<>(keys);
        for(String s:chord.split("\\+"))keys.add(usage(s));
        keyboard();keys.retainAll(before);keyboard();
    }
    private byte axis(int n){return (byte)Math.max(-127,Math.min(127,n));}
    private void mouse(int x,int y,int z){report(2,new byte[]{(byte)buttons,axis(x),axis(y),axis(z)});}
    void input(String event){
        String[] f=event.split(" ",3);
        switch(f[0]){
            case "type":
                if(event.length()>517){link.notice("Use at most 512 characters.");return;}
                for(char c:event.substring(5).toCharArray())if(Keys.character(c)==null){link.notice("Use the US keyboard character set.");return;}
                for(char c:event.substring(5).toCharArray())tap(Keys.character(c));break;
            case "tap":tap(f[1]);break;
            case "down":keys.add(usage(f[1]));keyboard();break;
            case "up":keys.remove(usage(f[1]));keyboard();break;
            case "move":mouse(Integer.parseInt(f[1]),Integer.parseInt(f[2]),0);break;
            case "scroll":mouse(0,0,-Integer.parseInt(f[1]));break;
            case "mouse":
                int mask=f[1].equals("1")?1:f[1].equals("3")?2:4;
                if(!f[2].equals("up")){buttons|=mask;mouse(0,0,0);}
                if(!f[2].equals("down")){buttons&=~mask;mouse(0,0,0);}break;
        }
    }
    void release(){keys.clear();buttons=0;if(profile!=null){keyboard();mouse(0,0,0);}}
}
