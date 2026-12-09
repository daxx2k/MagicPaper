package com.davide.inkcompanion;

import android.graphics.Bitmap;
import android.graphics.Rect;
import java.lang.reflect.Method;

/** Small optional adapter to the tablet's own bitmap/partial-refresh API. */
final class NativeInk {
    private Object enote;
    private Class<?> type;
    private boolean active;
    private int left,top,orientation;
    private Bitmap bitmap;
    String detail="Android bitmap renderer";
    private Object call(String name,Class<?>[] signature,Object... values) throws Exception {
        Method method=type.getMethod(name,signature);return method.invoke(enote,values);
    }
    boolean attach(Bitmap image,int rotation,int x,int y){
        stop();
        try {
            type=Class.forName("android.os.enote.ENoteSetting");enote=type.getMethod("getInstance").invoke(null);
            active=true;
            bitmap=image;orientation=rotation;left=x;top=y;
            call("setWritingJavaBitmap",new Class[]{Bitmap.class,int.class,int.class,int.class},image,rotation,x,y);
            call("setWritingJavaBackgroundBitmap",new Class[]{Bitmap.class,int.class,int.class,int.class},image,rotation,x,y);
            call("setWritingInputJumpPointCount",new Class[]{int.class},1);
            call("setRenderWritingDelayCount",new Class[]{int.class},0);
            call("setWritingEnabled",new Class[]{boolean.class},true);
            call("setPictureMode",new Class[]{int.class},4);
            active=true;detail="Viwoods partial refresh";return true;
        }catch(Throwable unavailable){detail="Android bitmap renderer ("+unavailable.getClass().getSimpleName()+")";stop();return false;}
    }
    boolean isActive(){return active;}
    void begin(){if(!active)return;try{call("setWritingJavaBitmap",new Class[]{Bitmap.class,int.class,int.class,int.class},bitmap,orientation,left,top);}catch(Throwable e){stop();}}
    void render(Rect dirty){if(!active||dirty==null||dirty.isEmpty())return;Rect screen=new Rect(dirty);screen.offset(left,top);try{call("renderWriting",new Class[]{Rect.class},screen);}catch(Throwable e){detail="Android bitmap renderer (native refresh unavailable)";stop();}}
    void stop(){
        if(enote!=null&&active){try{call("setWritingEnabled",new Class[]{boolean.class},false);}catch(Throwable ignored){}try{call("onWritingEnd",new Class[]{});}catch(Throwable ignored){}try{call("releaseWritingJavaBitmap",new Class[]{});}catch(Throwable ignored){}try{call("releaseWritingJavaBackgroundBitmap",new Class[]{});}catch(Throwable ignored){}try{call("setPictureMode",new Class[]{int.class},3);}catch(Throwable ignored){}}
        active=false;bitmap=null;
    }
}
