package de.aniworld.tv;

import android.annotation.TargetApi;
import android.graphics.*;
import android.os.*;
import android.view.*;
import java.util.concurrent.*;

/** Copies only the small browser strip behind the dock, at a bounded refresh rate. */
@TargetApi(26)
final class DockBackdrop {
    private final View browser;
    private final MobileDock dock;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private long previous;
    private boolean busy,closed;
    private final Runnable trailing=this::capture;
    DockBackdrop(View browser,MobileDock dock){this.browser=browser;this.dock=dock;}
    void refresh(){
        if(closed)return;main.removeCallbacks(trailing);
        long delay=Math.max(0,120-(SystemClock.uptimeMillis()-previous));main.postDelayed(trailing,delay);
    }
    void pause(){main.removeCallbacks(trailing);}
    private void capture(){
        if(closed||dock.getVisibility()!=View.VISIBLE||!dock.isShown()||dock.getWidth()==0)return;
        if(busy){main.removeCallbacks(trailing);main.postDelayed(trailing,80);return;}
        SurfaceView source=find(browser);if(source==null||!source.getHolder().getSurface().isValid())return;
        int[] from=new int[2],to=new int[2];source.getLocationInWindow(from);dock.getLocationInWindow(to);
        Rect frame=source.getHolder().getSurfaceFrame();
        float sx=frame.width()/(float)Math.max(1,source.getWidth()),sy=frame.height()/(float)Math.max(1,source.getHeight());
        Rect region=new Rect(Math.round((to[0]-from[0])*sx),Math.round((to[1]-from[1])*sy),Math.round((to[0]-from[0]+dock.getWidth())*sx),Math.round((to[1]-from[1]+dock.getHeight())*sy));
        if(!region.intersect(0,0,frame.width(),frame.height())||region.isEmpty())return;
        int width=Math.min(240,Math.max(1,region.width()/4));int height=Math.max(1,Math.round(width*region.height()/(float)region.width()));
        Bitmap image=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);busy=true;previous=SystemClock.uptimeMillis();
        try{PixelCopy.request(source,region,image,result->{
            if(closed){busy=false;image.recycle();return;}
            if(result!=PixelCopy.SUCCESS){busy=false;image.recycle();return;}
            worker.execute(()->{try{blur(image,5);main.post(()->{busy=false;if(!closed&&dock.isAttachedToWindow())dock.setBackdrop(image);else image.recycle();});}catch(RuntimeException ignored){main.post(()->busy=false);}});
        },main);}catch(IllegalArgumentException e){busy=false;image.recycle();}
    }
    private SurfaceView find(View view){if(view instanceof SurfaceView)return (SurfaceView)view;if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){SurfaceView found=find(group.getChildAt(i));if(found!=null)return found;}}return null;}
    static void blur(Bitmap bitmap,int radius){int w=bitmap.getWidth(),h=bitmap.getHeight();int[] a=new int[w*h],b=new int[w*h];bitmap.getPixels(a,0,w,0,0,w,h);for(int i=0;i<2;i++){pass(a,b,w,h,radius,true);pass(b,a,w,h,radius,false);}bitmap.setPixels(a,0,w,0,0,w,h);}
    private static void pass(int[] src,int[] dest,int w,int h,int radius,boolean horizontal){
        int rows=horizontal?h:w,len=horizontal?w:h,span=radius*2+1;
        for(int row=0;row<rows;row++){int aa=0,rr=0,gg=0,bb=0;
            for(int k=-radius;k<=radius;k++){int at=Math.max(0,Math.min(len-1,k));int c=src[horizontal?row*w+at:at*w+row];aa+=c>>>24;rr+=(c>>>16)&255;gg+=(c>>>8)&255;bb+=c&255;}
            for(int pos=0;pos<len;pos++){
                dest[horizontal?row*w+pos:pos*w+row]=((aa/span)<<24)|((rr/span)<<16)|((gg/span)<<8)|(bb/span);
                int drop=Math.max(0,pos-radius),add=Math.min(len-1,pos+radius+1);int old=src[horizontal?row*w+drop:drop*w+row],next=src[horizontal?row*w+add:add*w+row];aa+=(next>>>24)-(old>>>24);rr+=((next>>>16)&255)-((old>>>16)&255);gg+=((next>>>8)&255)-((old>>>8)&255);bb+=(next&255)-(old&255);
            }
        }
    }
    void close(){closed=true;pause();worker.shutdown();}
}
