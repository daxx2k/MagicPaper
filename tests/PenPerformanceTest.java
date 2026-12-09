package com.davide.inkcompanion;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
public class PenPerformanceTest {
 static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
  PageSaveOrder order=new PageSaveOrder();long old=order.next();CountDownLatch preparing=new CountDownLatch(1),release=new CountDownLatch(1);AtomicReference<String> disk=new AtomicReference<>("initial");ExecutorService writer=Executors.newSingleThreadExecutor();
  Future<?> pending=writer.submit(()->{preparing.countDown();try{release.await();}catch(InterruptedException e){Thread.currentThread().interrupt();return;}if(order.current(old))disk.set("stale autosave");});
  check(preparing.await(2,TimeUnit.SECONDS),"Background snapshot started");long explicit=order.next();disk.set("new explicit save");release.countDown();pending.get(2,TimeUnit.SECONDS);check(disk.get().equals("new explicit save"),"Delayed autosave cannot overwrite newer explicit page save");check(order.current(explicit)&&!order.current(old),"Only the newest snapshot can commit");writer.shutdown();
  PenTiming timing=new PenTiming();timing.input(100,120);timing.input(200,190);timing.draw(1000000);timing.draw(3000000);check(timing.summary().contains("10.0 ms")&&timing.summary().contains("2.00 ms"),"Queue and CPU timing units/averages are correct");check(timing.summary().contains("Screen refresh delay is not included"),"Android timings never claim physical e-ink latency");
  System.out.println("Pen performance tests passed: stale autosave ordering, background-write completion, timing units and physical-refresh boundary");
 }
}
