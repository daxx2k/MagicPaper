package com.davide.inkcompanion;
import java.util.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
public class PencilBrushTest {
 static int checks=0;
 static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
  Ink.Stroke s=new Ink.Stroke(true).add(10,20,1).add(50,40,.6f).add(90,20,1.2f);s.pencil=true;s.width=2.6f;
  check(Ink.Stroke.read(s.json()).pencil,"Pencil brush persists with saved pages");check(Ink.resample(s,2).pencil,"Pencil brush survives animation resampling");check(Ink.transform(s,0,0,2).pencil,"Pencil brush survives layout transforms");
  ArrayList<Ink.Stroke> pieces=new ArrayList<>();pieces.add(s);Ink.erase(pieces,50,20,50,50,5);for(Ink.Stroke piece:pieces)check(piece.pencil,"Eraser fragments retain their brush");
  ArrayList<String> first=new ArrayList<>(),second=new ArrayList<>();PencilBrush.Sink a=(x1,y1,x2,y2,width,alpha)->{check(width>0&&alpha>0&&alpha<255,"Graphite has bounded varying width and opacity");first.add(x1+":"+y1+":"+x2+":"+y2+":"+width+":"+alpha);};PencilBrush.draw(s,a);PencilBrush.draw(s,(x1,y1,x2,y2,width,alpha)->second.add(x1+":"+y1+":"+x2+":"+y2+":"+width+":"+alpha));check(first.equals(second),"Grain is stable on repeated redraws");check(first.size()==6,"Three graphite filaments per vector segment");
  BufferedImage image=new BufferedImage(1000,500,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(Color.WHITE);g.fillRect(0,0,1000,500);g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(new Color(45,45,45));g.setFont(new Font("SansSerif",Font.PLAIN,24));g.drawString("Vector path + pencil brush (rendering check)",35,40);
  PenScene fixture=Sketches.make("cow");for(Ink.Stroke path:fixture.ink){Ink.Stroke target=Ink.transform(path,30,55,1);target.width=2.6f;PencilBrush.draw(target,(x1,y1,x2,y2,width,alpha)->{g.setColor(new Color(30,30,30,alpha));g.setStroke(new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(new java.awt.geom.Line2D.Float(x1,y1,x2,y2));});}g.dispose();ImageIO.write(image,"png",new File(args[0]));
  System.out.println("Pencil brush tests passed: "+checks+" checks for persistence, erasing, resampling and stable graphite rendering");
 }
}
