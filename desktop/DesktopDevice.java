package org.zamcan.zamlink;

import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.security.KeyStore;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import javax.imageio.*;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import javax.net.ssl.SSLContext;
import javax.swing.*;

final class DesktopDevice implements Platform {
    private final Robot robot;
    private final String system,name;
    private final Set<Integer> keys=new LinkedHashSet<>(), buttons=new LinkedHashSet<>();
    private final AtomicLong captureId=new AtomicLong();
    private volatile SSLContext context;
    private JWindow stop;
    Link link;
    DesktopDevice(){
        String value=System.getProperty("os.name","").toLowerCase(Locale.ROOT);
        system=value.startsWith("win")?"windows":value.contains("mac")?"mac":"linux";
        String computer=System.getenv(system.equals("windows")?"COMPUTERNAME":"HOSTNAME");
        name=Lan.label(computer==null?system+" computer":computer);
        Robot available=null;
        try{
            if(!"wayland".equalsIgnoreCase(System.getenv("XDG_SESSION_TYPE")) && !GraphicsEnvironment.isHeadless())
                available=new Robot();
        }catch(AWTException|SecurityException ignored){}
        robot=available;
    }
    public String name(){return name;}
    public String kind(){return system;}
    public String inputMode(){return robot!=null?"desktop":"view";}
    public String info(){
        if(robot==null)return "Controller only. Receiving desktop input and screen capture need an interactive desktop. Use X11 on Linux.";
        if(system.equals("mac"))return "Allow Accessibility and Screen Recording in macOS Privacy & Security for desktop input and sharing.";
        return "";
    }
    // Generate an ephemeral TLS identity with JDK keytool. Never distribute a shared key in the app.
    public synchronized SSLContext serverContext()throws Exception{
        if(context!=null)return context;
        Path dir=Files.createTempDirectory("zamlink-");
        Path file=dir.resolve("identity.p12");
        String pass=UUID.randomUUID().toString();
        String executable="keytool"+(system.equals("windows")?".exe":"");
        ProcessBuilder process=new ProcessBuilder(
            Paths.get(System.getProperty("java.home"),"bin",executable).toString(),
            "-genkeypair","-alias","local","-dname","CN=ZamLink","-keyalg","EC","-groupname","secp256r1",
            "-validity","14","-storetype","PKCS12","-keystore",file.toString(),"-storepass:env","ZL_TEMP_PASS","-noprompt");
        process.environment().put("ZL_TEMP_PASS",pass);
        process.redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD);
        try{
            Process task=process.start();
            if(!task.waitFor(20,java.util.concurrent.TimeUnit.SECONDS)){task.destroyForcibly();throw new IOException();}
            if(task.exitValue()!=0)throw new IOException("Keytool failed");
            KeyStore ks=KeyStore.getInstance("PKCS12");
            try(InputStream in=Files.newInputStream(file)){ks.load(in,pass.toCharArray());}
            context=Secure.server(ks,pass.toCharArray());return context;
        }finally{Files.deleteIfExists(file);Files.deleteIfExists(dir);}
    }
    private int key(String k){
        switch(k){
            case "CTRL":return KeyEvent.VK_CONTROL;
            case "META":return system.equals("windows")?KeyEvent.VK_WINDOWS:KeyEvent.VK_META;
            case "ESC":return KeyEvent.VK_ESCAPE;
            case "BACKSPACE":return KeyEvent.VK_BACK_SPACE;
            case "PGUP":return KeyEvent.VK_PAGE_UP;
            case "PGDN":return KeyEvent.VK_PAGE_DOWN;
            case "OPEN":return KeyEvent.VK_OPEN_BRACKET;
            case "CLOSE":return KeyEvent.VK_CLOSE_BRACKET;
            case "BACKTICK":return KeyEvent.VK_BACK_QUOTE;
            case "BACKSLASH":return KeyEvent.VK_BACK_SLASH;
        }
        try{return KeyEvent.class.getField("VK_"+k).getInt(null);}
        catch(Exception e){throw new IllegalArgumentException("Unsupported key");}
    }
    private void press(String chord){
        ArrayList<Integer> pushed=new ArrayList<>();
        for(String s:chord.split("\\+")){
            int k=key(s);if(keys.add(k)){robot.keyPress(k);pushed.add(k);}
        }
        Collections.reverse(pushed);
        for(int k:pushed){robot.keyRelease(k);keys.remove(k);}
    }
    private Rectangle display(){return GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration().getBounds();}
    public void input(String event){
        if(robot==null)return;
        String[] a=event.split(" ",3);
        try{
            switch(a[0]){
                case "type":
                    String text=event.substring(5);
                    if(text.length()>512){link.notice("Send long text through Exchange.");return;}
                    for(char c:text.toCharArray())if(Keys.character(c)==null){link.notice("Use Exchange for non-US characters.");return;}
                    for(char c:text.toCharArray())press(Keys.character(c));
                    break;
                case "tap":press(a[1]);break;
                case "down":int down=key(a[1]);if(keys.add(down))robot.keyPress(down);break;
                case "up":int up=key(a[1]);if(keys.remove(up))robot.keyRelease(up);break;
                case "scroll":robot.mouseWheel(Integer.parseInt(a[1]));break;
                case "mouse":
                    int mask=InputEvent.getMaskForButton(Integer.parseInt(a[1]));
                    if(!a[2].equals("up") && buttons.add(mask))robot.mousePress(mask);
                    if(!a[2].equals("down")&&buttons.remove(mask))robot.mouseRelease(mask);break;
                case "at":
                    Rectangle r=display();
                    robot.mouseMove(r.x+(r.width-1)*Integer.parseInt(a[1])/10000,r.y+(r.height-1)*Integer.parseInt(a[2])/10000);
                    break;
                case "move":
                    Point p=MouseInfo.getPointerInfo().getLocation();
                    robot.mouseMove(p.x+Integer.parseInt(a[1]),p.y+Integer.parseInt(a[2]));break;
            }
        }catch(RuntimeException e){release();link.notice("The desktop denied an input event.");}
    }
    public void release(){
        if(robot==null)return;
        for(int k:keys)try{robot.keyRelease(k);}catch(RuntimeException ignored){}
        for(int m:buttons)try{robot.mouseRelease(m);}catch(RuntimeException ignored){}
        keys.clear();buttons.clear();
    }
    public String extra(String op,String arg){
        if(op.equals("copy")){
            try{Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(arg),null);return "ok";}
            catch(RuntimeException e){return "error";}
        }
        return "";
    }
    public void changed(){
        if(GraphicsEnvironment.isHeadless())return;
        EventQueue.invokeLater(()->{
            if(stop!=null){stop.dispose();stop=null;}
            if(!link.receiving())return;
            stop=new JWindow();stop.setAlwaysOnTop(true);stop.setFocusableWindowState(false);
            JButton button=new JButton("ZamLink   •   Stop session");
            button.setBackground(new Color(163,31,57));button.setForeground(Color.WHITE);
            button.setBorder(BorderFactory.createEmptyBorder(10,18,10,18));
            button.addActionListener(e->link.stop("You ended control."));
            stop.add(button);stop.pack();
            Rectangle r=display();stop.setLocation(r.x+r.width-stop.getWidth()-14,r.y+12);stop.setVisible(true);
        });
    }
    public void capture(boolean enabled){
        long id=captureId.incrementAndGet();
        if(!enabled)return;
        if(robot==null){link.stopSharing();link.notice("Screen capture unavailable.");return;}
        long session=link.generation();
        Link.work(()->{
            try{
                Robot capture=new Robot();
                while(captureId.get()==id && link.sharing()){
                    long started=Link.now();
                    int q=link.quality();
                    Rectangle bounds=display();
                    BufferedImage raw=capture.createScreenCapture(bounds);
                    double s=Math.min(1.0,new int[]{640,1024,1440}[q]/(double)Math.max(bounds.width,bounds.height));
                    BufferedImage image=new BufferedImage((int)(bounds.width*s),(int)(bounds.height*s),BufferedImage.TYPE_INT_RGB);
                    Graphics2D g=image.createGraphics();
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    g.drawImage(raw,0,0,image.getWidth(),image.getHeight(),null);
                    Point p=MouseInfo.getPointerInfo().getLocation();
                    int x=(int)((p.x-bounds.x)*s),y=(int)((p.y-bounds.y)*s);
                    g.setColor(Color.BLACK);g.fillOval(x-6,y-6,13,13);
                    g.setColor(new Color(146,255,202));g.fillOval(x-4,y-4,9,9);g.dispose();
                    ByteArrayOutputStream out=new ByteArrayOutputStream();
                    ImageWriter writer=ImageIO.getImageWritersByFormatName("jpeg").next();
                    try(MemoryCacheImageOutputStream stream=new MemoryCacheImageOutputStream(out)){
                        ImageWriteParam options=writer.getDefaultWriteParam();
                        options.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                        options.setCompressionQuality(new float[]{.48f,.63f,.75f}[q]);
                        writer.setOutput(stream);writer.write(null,new IIOImage(image,null,null),options);
                    }finally{writer.dispose();}
                    if(captureId.get()==id)link.frame(session,out.toByteArray());
                    Thread.sleep(Math.max(8,new int[]{160,92,80}[q]-(Link.now()-started)));
                }
            }catch(Exception e){if(id==captureId.get()){link.stopSharing();link.notice("Screen capture stopped. Check your desktop permissions.");}}
        });
    }
}
