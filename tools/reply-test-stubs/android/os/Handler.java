package android.os;
public class Handler {
 private static final java.util.Queue<Runnable> immediate=new java.util.concurrent.ConcurrentLinkedQueue<>();
 private static final class Scheduled {
  final Runnable task;final long time;
  Scheduled(Runnable task,long time){this.task=task;this.time=time;}
 }
 private static final java.util.List<Scheduled> delayed=new java.util.ArrayList<>();
 private static long now;
 public Handler(Looper looper){}
 public boolean post(Runnable task){immediate.add(task);return true;}
 public boolean postDelayed(Runnable task,long delay){delayed.add(new Scheduled(task,now+delay));return true;}
 public void removeCallbacks(Runnable task){delayed.removeIf(item->item.task==task);}
 public static void drain(){Runnable task;while((task=immediate.poll())!=null)task.run();}
 public static void advanceBy(long millis){
  now+=millis;
  while(true){
   Scheduled next=null;
   for(Scheduled item:delayed)if(item.time<=now&&(next==null||item.time<next.time))next=item;
   if(next==null)return;delayed.remove(next);next.task.run();
  }
 }
 public static void advance(){
  while(!delayed.isEmpty()){
   long next=Long.MAX_VALUE;for(Scheduled item:delayed)next=Math.min(next,item.time);
   advanceBy(Math.max(0,next-now));
  }
 }
}
