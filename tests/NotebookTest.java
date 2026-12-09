package com.davide.inkcompanion;
import java.util.*;
import java.io.*;
public class NotebookTest {
 static int checked=0,games=0;
 static void check(boolean b,String why){checked++;if(!b)throw new AssertionError(why);}
 static void near(double a,double b){check(Math.abs(a-b)<1e-6,"Expected "+b+", got "+a);}
 static void cannotLose(String board,char human){char[] b=board.toCharArray();char winner=TicTacToe.winner(b);check(winner!=human,"AI lost on "+board);if(winner!='.'||TicTacToe.full(b)){games++;return;}if(TicTacToe.turn(b)==human){for(int i=0;i<9;i++)if(b[i]=='.'){b[i]=human;cannotLose(new String(b),human);b[i]='.';}}else {int move=TicTacToe.move(board,human);check(move>=0&&b[move]=='.',"AI chose occupied cell");b[move]=TicTacToe.other(human);cannotLose(new String(b),human);}}
 public static void main(String[] args)throws Exception {
  check(DrawingIntent.wantsVisual("disegna un toro","answer"),"Italian drawing request cannot be accepted as plain text");
  check(DrawingIntent.wantsVisual("draw a bull",""),"English drawing request detected");
  check(DrawingIntent.wantsVisual("un paesaggio","draw"),"Explicit drawing intent detected");
  check(DrawingIntent.basicSubject("disegna un toro").equals("bull"),"Missing bull visual can use local renderer");
  check(DrawingIntent.basicSubject("draw a bull in a field").isEmpty(),"Complex request must not silently lose its scene");
  check(!DrawingIntent.wantsVisual("non disegnare un toro","answer"),"Negative drawing instruction respected");
  check(DrawingIntent.promise("Metto un toro per te"),"Reported empty promise is rejected");
  check(!DrawingIntent.promise("Quali dati devo usare?"),"Clarifying question is not a promise");
  check(DrawingIntent.wantsExplanation("disegna e spiega un toro"),"Requested explanation may accompany a drawing");
  near(new Formula("-2^2").value(0),-4);near(new Formula("2^3^2").value(0),512);near(new Formula("sin(pi/2)+x^2").value(3),10);near(new Formula("sqrt(9)+ln(e)+1e-2").value(0),4.01);
  boolean rejected=false;try{new Formula("system(1)").value(0);}catch(IllegalArgumentException e){rejected=true;}check(rejected,"Unsupported function allowed");
  check(TicTacToe.LEGAL.size()==5478,"All and only 5478 reachable board states");cannotLose(".........",'X');cannotLose(".........",'O');
  for(String state:TicTacToe.LEGAL){char[] board=state.toCharArray();if(TicTacToe.winner(board)=='.'&&!TicTacToe.full(board))check(TicTacToe.caption(state,'X',"it").isEmpty(),"No commentary while a game is ongoing");}
  check(TicTacToe.caption("XXXOO....",'X',"it").equals("Hai vinto!"),"Human victory caption");
  check(TicTacToe.caption("XXXOO....",'O',"en").equals("I win!"),"AI victory caption");
  check(TicTacToe.caption("XOXXOOOXX",'X',"it").equals("Pareggio!"),"Draw caption");
  check(TicTacToe.move("XX.OO....",'O')==2,"AI takes immediate winning move");check(TicTacToe.follows("X...O....","XX..O....",'X'),"Human move accepted");check(!TicTacToe.follows("X...O....",".X..O....",'X'),"Erased occupied cell rejected");
  rejected=false;try{TicTacToe.normalized("XXXOOO...");}catch(IllegalArgumentException e){rejected=true;}check(rejected,"Impossible dual winners rejected");
  PageFlow flow=new PageFlow(1000,100);PageFlow.Slot a=flow.place(50,false),b=flow.place(200,true);near(b.y-a.y-50,16);check(b.y<200,"Compact graphic gap");PageFlow next=new PageFlow(1000,900);check(next.place(200,true).y==1034,"Picture turns page");PageFlow fit=new PageFlow(1000,780);check(fit.place(220,true).scale<1,"Picture scales to remaining space");
  MemoryBook m=new MemoryBook();for(int i=0;i<15;i++)m.accept(new MemoryBook.Turn("question"+i,"answer"+i,"it",i,true),"Remember Davide");check(m.recent.size()==8&&m.context().contains("question14")&&m.context().contains("Remember Davide"),"Bounded memory keeps latest turns and summary");m.accept(new MemoryBook.Turn("interrupted","partial","en",16,false),"Wrong summary");check(m.summary.equals("Remember Davide"),"Interrupted answer does not replace summary");
  ArrayList<Ink.Stroke> underlying=new ArrayList<>();underlying.add(new Ink.Stroke(false).add(110,105,1).add(130,120,1));underlying.add(new Ink.Stroke(false).add(145,110,1).add(155,120,1));
  Ink.Stroke circle=new Ink.Stroke(false);for(int i=0;i<=80;i++){double t=2*Math.PI*i/80;circle.add(140+(float)Math.cos(t)*80,115+(float)Math.sin(t)*50,1);}check(PenGesture.detect(circle,underlying)==PenGesture.Kind.CIRCLE,"Enclosing circle detected");Ink.Stroke letter=new Ink.Stroke(false);for(int i=0;i<=40;i++){double t=2*Math.PI*i/40;letter.add(140+(float)Math.cos(t)*15,115+(float)Math.sin(t)*15,1);}check(PenGesture.detect(letter,underlying)==PenGesture.Kind.NONE,"Ordinary letter O preserved");
  Ink.Stroke scratch=new Ink.Stroke(false);for(int i=0;i<41;i++)scratch.add(i%10<5?90+(i%5)*28:202-(i%5)*28,101+i*.6f,1);check(PenGesture.detect(scratch,underlying)==PenGesture.Kind.SCRATCH,"Scratch erase detected");
  NumericChart.Series data=new NumericChart.Series("data",new double[]{0,1,2},new double[]{12,28,19});PenScene chart=NumericChart.draw("bar",Arrays.asList(data),new String[]{"A","B","C"},"Actual values","","units");check(chart.labels.stream().anyMatch(l->l.text.equals("28")),"Exact data labels retained");
  PenScene line=NumericChart.draw("line",Arrays.asList(new NumericChart.Series("",new double[]{0,1,2},new double[]{0,5,10})),new String[0],"","","");Ink.Stroke path=null;for(Ink.Stroke st:line.ink)if(st.points.size()==3)path=st;check(path!=null,"Numeric line path exists");near(path.points.get(1)[0],(112+850)/2.0);near(path.points.get(1)[1],(32+365)/2.0);
  try(PrintWriter out=new PrintWriter(args[0],"UTF-8")){String[] subjects={"bull","cat","dog","robot","tree","flower","house","rocket","heart","cell","atom"};for(String subject:subjects){PenScene scene=Sketches.make(subject);check(scene!=null&&!scene.ink.isEmpty(),"Sketch exists "+subject);dump(out,subject,scene);}dump(out,"chart",chart);double[] x=new double[121],y=x.clone();for(int i=0;i<x.length;i++){x[i]=-Math.PI+2*Math.PI*i/120;y[i]=Math.sin(x[i]);}dump(out,"sin(x)",NumericChart.draw("line",Arrays.asList(new NumericChart.Series("",x,y)),new String[0],"Sine function","x","y"));}
  System.out.println("Notebook tests passed: "+checked+" checks; "+games+" full game branches; 13 rendered scenes");
 }
 static void dump(PrintWriter out,String name,PenScene scene){out.println("SCENE\t"+name);for(Ink.Stroke s:scene.ink){out.print("PATH");for(float[] p:s.points)out.print("\t"+p[0]+","+p[1]);out.println();}for(PenScene.Label l:scene.labels)out.println("LABEL\t"+l.x+"\t"+l.y+"\t"+l.size+"\t"+l.text);}
}
