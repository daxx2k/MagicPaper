package com.davide.inkcompanion;
public class NotebookCornersTest {
 static void check(boolean value){if(!value)throw new AssertionError();}
 public static void main(String[] args){
  NotebookCorners.Tap tap=new NotebookCorners.Tap(18);
  check(tap.input(0,1400,1620,false,1440,1660,0)==0);
  check(tap.input(1,1400,1620,false,1440,1660,100)==1);
  check(tap.input(0,40,1620,false,1440,1660,200)==0);
  check(tap.input(1,40,1620,false,1440,1660,300)==2);
  check(tap.input(0,400,400,false,1440,1660,400)==-1);
  check(tap.input(2,410,410,false,1440,1660,450)==-1);
  check(tap.input(1,420,420,false,1440,1660,500)==-1);
  check(tap.input(0,40,1620,true,1440,1660,600)==-1);
  check(tap.input(0,40,1620,false,1440,1660,700)==0);
  check(tap.input(2,140,1620,false,1440,1660,750)==0);
  check(tap.input(1,140,1620,false,1440,1660,800)==0);
  check(tap.input(0,40,1620,false,1440,1660,900)==0);
  check(tap.input(1,40,1620,false,1440,1660,1700)==0);
  check(tap.input(0,40,1620,false,1440,1660,1800)==0);
  check(tap.input(3,40,1620,false,1440,1660,1900)==0);
  check(tap.input(1,40,1620,false,1440,1660,2000)==-1);
  check(NotebookCorners.hit(-1,1620,1440,1660)==0);
  check(NotebookCorners.hit(1440,1620,1440,1660)==0);
  System.out.println("Corner checks passed: settings, new page, handwriting passthrough, eraser, drag, long press, cancellation and bounds.");
 }
}
