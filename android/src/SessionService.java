package org.zamcan.zamlink;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.io.*;
import java.nio.*;

/** Short-lived, visible service for a user-approved pair only. */
public final class SessionService extends Service {
    private static SessionService running;
    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private HandlerThread thread;
    private final Handler main=new Handler(Looper.getMainLooper());
    private long last;
    private volatile int revision;
    private Link owner;
    public IBinder onBind(Intent i){return null;}
    public void onCreate(){
        super.onCreate();running=this;owner=Home.current;
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("sessions","Connected devices",NotificationManager.IMPORTANCE_LOW));
    }
    private void show(boolean capture){
        int immutable=PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent end=PendingIntent.getService(this,1,new Intent(this,SessionService.class).setAction("end"),immutable);
        PendingIntent open=PendingIntent.getActivity(this,2,new Intent(this,Home.class).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),immutable);
        Notification n=new Notification.Builder(this,"sessions").setContentTitle(capture?"ZamLink · Sharing screen":"ZamLink · Connected")
            .setSmallIcon(R.drawable.mark).setOngoing(true).setContentIntent(open).setOnlyAlertOnce(true)
            .setContentText("Tap to open your local session.").addAction(new Notification.Action.Builder(null,"Disconnect",end).build()).build();
        startForeground(42,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE |
            (capture?ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION:0));
    }
    public int onStartCommand(Intent intent,int flags,int id){
        if(intent==null || owner==null || owner!=Home.current || !owner.live()){stopSelf();return START_NOT_STICKY;}
        if("end".equals(intent.getAction())){owner.stop("Disconnected.");stopSelf();return START_NOT_STICKY;}
        Intent consent=intent.getParcelableExtra("consent");
        try{
            if(consent!=null && owner.sharing()&&owner.generation()==intent.getLongExtra("session",-1)&&owner.epoch()==intent.getLongExtra("epoch",-1)){
                release();show(true);
                projection=getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK,consent);
                if(projection==null)throw new IllegalStateException();
                MediaProjection active=projection;
                projection.registerCallback(new MediaProjection.Callback(){
                    public void onStop(){if(projection==active){release();owner.stopSharing();}}
                    public void onCapturedContentResize(int w,int h){
                        if(projection==active && w>0 && h>0)try{configure(w,h);}catch(Exception e){owner.stopSharing();}
                    }
                },main);
                thread=new HandlerThread("Screen");thread.start();
                DisplayMetrics dm=new DisplayMetrics();
                getSystemService(WindowManager.class).getDefaultDisplay().getRealMetrics(dm);
                configure(dm.widthPixels,dm.heightPixels);
            }else show(projection!=null);
        }catch(Exception e){release();owner.stopSharing();owner.notice("Cannot start screen capture. Check permissions.");}
        return START_NOT_STICKY;
    }
    private void configure(int w,int h){
        int q=owner.quality(),density=getResources().getDisplayMetrics().densityDpi;
        double scale=Math.min(1,new int[]{640,960,1280}[q]/(double)Math.max(w,h));
        int width=Math.max(2,(int)(w*scale)),height=Math.max(2,(int)(h*scale));
        if(reader!=null && reader.getWidth()==width && reader.getHeight()==height)return;
        int token=++revision;
        ImageReader previous=reader;
        reader=ImageReader.newInstance(width,height,PixelFormat.RGBA_8888,3);
        long session=owner.generation();
        reader.setOnImageAvailableListener(r->{
            if(revision!=token)return;
            try(Image im=r.acquireLatestImage()){
                int quality=owner.quality();
                if(im==null || Link.now()-last<new int[]{180,110,85}[quality] || !owner.sharing())return;
                last=Link.now();
                Image.Plane plane=im.getPlanes()[0];ByteBuffer buffer=plane.getBuffer();
                int stride=plane.getRowStride(),pixels=width*4;
                if(plane.getPixelStride()!=4)return;
                ByteBuffer tight=ByteBuffer.allocate(pixels*height);
                for(int row=0;row<height;row++){
                    buffer.limit(buffer.capacity());buffer.position(row*stride);buffer.limit(row*stride+pixels);tight.put(buffer);
                }
                tight.rewind();Bitmap bmp=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
                bmp.copyPixelsFromBuffer(tight);
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                bmp.compress(Bitmap.CompressFormat.JPEG,new int[]{48,62,72}[quality],out);bmp.recycle();
                if(token==revision)owner.frame(session,out.toByteArray());
            }catch(RuntimeException e){if(token==revision)main.post(()->{if(revision==token)owner.stopSharing();});}
        },new Handler(thread.getLooper()));
        if(display==null){
            display=projection.createVirtualDisplay("ZamLink",width,height,density,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.getSurface(),null,main);
            if(display==null)throw new IllegalStateException();
        }else{display.resize(width,height,density);display.setSurface(reader.getSurface());}
        if(previous!=null)previous.close();
    }
    private void release(){
        revision++;
        if(display!=null){display.release();display=null;}
        if(reader!=null){reader.close();reader=null;}
        if(projection!=null){MediaProjection p=projection;projection=null;p.stop();}
        if(thread!=null){thread.quitSafely();thread=null;}
    }
    static void endProjection(){
        if(running!=null){running.release();if(running.owner!=null&&running.owner.live())running.show(false);}
    }
    public void onDestroy(){
        release();if(running==this)running=null;super.onDestroy();
    }
}
