package com.davide.inkcompanion;
import java.util.*;
/** Android queue/CPU measurements only; this cannot measure physical e-ink refresh. */
final class PenTiming {
 long inputs,draws,queueTotal,queueMax,drawTotal;
 void input(long eventMs,long nowMs){long lag=Math.max(0,nowMs-eventMs);inputs++;queueTotal+=lag;queueMax=Math.max(queueMax,lag);}
 void draw(long nanos){draws++;drawTotal+=Math.max(0,nanos);}
 String summary(){return inputs==0?"Pen timing: write a few strokes first":String.format(Locale.ROOT,"Android input queue: %.1f ms (max %d)\nDrawing CPU: %.2f ms\nScreen refresh delay is not included.",queueTotal/(double)inputs,queueMax,draws==0?0:drawTotal/(double)draws/1000000);}
}
