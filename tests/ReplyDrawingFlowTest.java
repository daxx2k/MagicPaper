package com.davide.magicpencil.pentest;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** Exercises real reply orchestration with fake HTTPS and deterministic bitmap decoding. */
public class ReplyDrawingFlowTest {
 private static final Queue<Response> responses=new ConcurrentLinkedQueue<>();
 private static final Queue<Response> safetyResponses=new ConcurrentLinkedQueue<>();
 private static final List<FakeConnection> safetyRequests=new CopyOnWriteArrayList<>();
 private static final List<FakeConnection> requests=new CopyOnWriteArrayList<>();
 private static int checks;
 private static void check(boolean condition,String message){checks++;if(!condition)throw new AssertionError(message);}
 private static class Response {
  final int code;final String body;final CountDownLatch entered=new CountDownLatch(1),release;
  Response(int code,String body,boolean blocked){this.code=code;this.body=body;release=new CountDownLatch(blocked?1:0);}
 }
 private static class FakeConnection extends HttpURLConnection {
  final Response response;final ByteArrayOutputStream sent=new ByteArrayOutputStream();
  FakeConnection(URL url){
   super(url);
   if(url.getPath().equals("/v1/moderations")){
    Response next=safetyResponses.poll();
    response=next==null?new Response(200,"{\"results\":[{\"flagged\":false}]}",false):next;
    safetyRequests.add(this);
   }else{response=responses.remove();requests.add(this);}
  }
  public void connect(){}
  public void disconnect(){response.release.countDown();}
  public boolean usingProxy(){return false;}
  public OutputStream getOutputStream(){return sent;}
  public int getResponseCode()throws IOException{
   response.entered.countDown();
   try{if(!response.release.await(5,TimeUnit.SECONDS))throw new IOException("Fake request timed out");}
   catch(InterruptedException e){throw new IOException(e);}
   return response.code;
  }
  public InputStream getInputStream(){return new ByteArrayInputStream(response.body.getBytes(StandardCharsets.UTF_8));}
  public InputStream getErrorStream(){return getInputStream();}
  JSONObject body()throws Exception{return new JSONObject(sent.toString("UTF-8"));}
 }
 private static String answer(String user,String reply,String prompt)throws Exception{
  JSONObject content=new JSONObject().put("user",user).put("reply",reply).put("image_prompt",prompt);
  return answer(content);
 }
 private static String answer(JSONObject content)throws Exception{
  return new JSONObject().put("choices",new JSONArray().put(new JSONObject().put("message",new JSONObject().put("content",content.toString())))).toString();
 }
 private static void settle(TextReply reply)throws Exception{
  Field field=TextReply.class.getDeclaredField("worker");field.setAccessible(true);
  ((ExecutorService)field.get(reply)).submit(()->{}).get(5,TimeUnit.SECONDS);Handler.drain();
 }
 private static void start(TextReply reply,JSONArray history){
  reply.schedule(()->new TextReply.Input(new Bitmap(),history,7));Handler.advance();
 }
 public static void main(String[] args)throws Exception{
  URL.setURLStreamHandlerFactory(protocol->protocol.equals("https")?new URLStreamHandler(){
   protected URLConnection openConnection(URL url){return new FakeConnection(url);}
  }:null);
  List<TextReply.Reply> shown=new ArrayList<>();List<TextReply.Turn> accepted=new ArrayList<>();
  TextReply reply=new TextReply(new Context(),shown::add,accepted::add);
  try{
   int[] captures={0};
   reply.schedule(()->{captures[0]++;return new TextReply.Input(new Bitmap(),new JSONArray(),7);});
   Handler.advanceBy(350);
   check(shown.isEmpty()&&captures[0]==0,"No indicator during short pauses between letters");
   Handler.advanceBy(2649);
   check(shown.isEmpty()&&captures[0]==0&&requests.isEmpty(),"No indicator or capture before the complete submission pause");
   reply.cancel();Handler.advance();
   check(captures[0]==0&&requests.isEmpty()&&shown.isEmpty(),"New writing cancels the queued request without flashing dots");
   shown.clear();
   reply.schedule(()->null);Handler.advance();
   check(shown.get(shown.size()-1).phase==TextReply.Reply.IDLE,"Empty capture clears waiting without an error response");
   shown.clear();
   JSONArray history=new JSONArray().put(new JSONObject().put("role","user").put("content","My name is Davide"));
   responses.add(new Response(200,answer("Come mi chiamo?","Ti chiami Davide!",""),false));
   start(reply,history);settle(reply);
   check(requests.size()==1,"Text conversation does not call image generation");
   JSONObject conversationRequest=requests.get(0).body();
   check(conversationRequest.getString("model").equals("gpt-6-luna")
    &&conversationRequest.getString("reasoning_effort").equals("none"),"Conversation uses the new low-latency vision model");
   check(conversationRequest.getJSONArray("messages").getJSONObject(0).getString("content").contains("Figo!, Bello!, or Nice!"),
    "Brief reactions are explicitly interpreted in context");
   check(shown.get(shown.size()-1).text.equals("Ti chiami Davide!"),"Ordinary reply remains intact");
   check(requests.get(0).body().getJSONArray("messages").getJSONObject(1).getString("content").contains("Davide"),"Saved conversation is sent");

   shown.clear();accepted.clear();requests.clear();
   responses.add(new Response(200,answer("disegna una giraffa astronauta","Lo faccio","A giraffe astronaut on Saturn"),false));
   responses.add(new Response(200,"{\"data\":[{\"b64_json\":\"Zml4dHVyZQ==\"}]}",false));
   start(reply,history);settle(reply);
   TextReply.Reply drawing=shown.get(shown.size()-1);
   check(requests.size()==2&&requests.get(1).getURL().getPath().equals("/v1/images/generations"),"Drawing uses the image endpoint after recognition");
   check(requests.get(1).body().getString("prompt").contains("giraffe astronaut on Saturn"),"Complete scene reaches image generation");
   check(drawing.success&&!drawing.drawing.isEmpty()&&drawing.text.isEmpty(),"Generated lines are delivered without an announcement");
   check(accepted.size()==1&&accepted.get(0).through==7&&accepted.get(0).reply.contains("Saturn"),"Successful drawing commits subject memory and input boundary once");

   shown.clear();accepted.clear();requests.clear();
   responses.add(new Response(200,answer(new JSONObject().put("user","calcola 2*(3+4)").put("reply","wrong").put("math",new JSONObject().put("kind","formula").put("expression","2*(3+4)"))),false));
   start(reply,history);settle(reply);
   check(requests.size()==1&&shown.get(shown.size()-1).text.endsWith("= 14"),"Formula uses local arithmetic and never the image endpoint");
   shown.clear();accepted.clear();requests.clear();
   responses.add(new Response(200,answer("5+2 =","The answer is 8.",""),false));
   start(reply,history);settle(reply);
   check(requests.size()==1&&shown.get(shown.size()-1).inlineArithmetic
       &&shown.get(shown.size()-1).text.equals("7"),"Incomplete arithmetic uses only the locally computed result");
   shown.clear();accepted.clear();requests.clear();
   responses.add(new Response(200,answer(new JSONObject().put("user","").put("game",
        new JSONObject().put("board","X........").put("human","X"))),false));
   start(reply,history);settle(reply);
   List<com.davide.inkcompanion.Ink.Stroke> handDrawn=new ArrayList<>();
   handDrawn.add(new com.davide.inkcompanion.Ink.Stroke(false).add(140,100,1).add(140,220,1));
   handDrawn.add(new com.davide.inkcompanion.Ink.Stroke(false).add(180,100,1).add(180,220,1));
   handDrawn.add(new com.davide.inkcompanion.Ink.Stroke(false).add(100,140,1).add(220,140,1));
   handDrawn.add(new com.davide.inkcompanion.Ink.Stroke(false).add(100,180,1).add(220,180,1));
   float[] grid=com.davide.inkcompanion.TicTacToe.handDrawnGrid(handDrawn);
   check(grid!=null&&grid[4]==4,"A four-stroke grid is found without vision");
   com.davide.inkcompanion.Ink.Stroke loop=new com.davide.inkcompanion.Ink.Stroke(false)
      .add(120,110,1).add(130,120,1).add(120,130,1).add(110,120,1).add(120,110,1);
   check(com.davide.inkcompanion.TicTacToe.handwrittenMark(Collections.singletonList(loop))=='O'
      &&com.davide.inkcompanion.TicTacToe.containingCell(grid,new float[]{110,110,130,130})==0,
      "A handwritten circle is a move in the top-left cell");
   check(com.davide.inkcompanion.TicTacToe.containingCell(grid,new float[]{130,110,150,130})==-1,
      "A mark crossing a divider cannot be assigned to a cell");
   // Tilt the dividers in both directions, as when drawing the grid by hand.
   for(com.davide.inkcompanion.Ink.Stroke stroke:handDrawn)for(float[] point:stroke.points){
    float originalX=point[0],originalY=point[1];
    point[0]=originalX+.25f*(originalY-100);
    point[1]=originalY-.2f*(originalX-100);
   }
   float[] tilted=com.davide.inkcompanion.TicTacToe.handDrawnGrid(handDrawn);
   check(tilted!=null,"Tilted divider strokes still form a grid");
   for(int cell=0;cell<9;cell++){
    List<com.davide.inkcompanion.Ink.Stroke> mark=com.davide.inkcompanion.TicTacToe.cellInk(cell,'X',tilted);
    float x=120+40*(cell%3),y=120+40*(cell/3);
    float[] box=com.davide.inkcompanion.Ink.bounds(mark);
    check(Math.abs((box[0]+box[2])/2-(x+.25f*(y-100)))<.1f
      &&Math.abs((box[1]+box[3])/2-(y-.2f*(x-100)))<.1f,"Each cross follows the actual skewed cell center");
    check(com.davide.inkcompanion.TicTacToe.containingCell(tilted,mark)==cell,"Cross stays inside its intended cell");
   }
   com.davide.inkcompanion.Ink.Stroke nearDivider=new com.davide.inkcompanion.Ink.Stroke(false)
       .add(124,113,1).add(143,120,1).add(124,129,1);
   check(com.davide.inkcompanion.TicTacToe.containingCell(grid,Collections.singletonList(nearDivider))==-1
       &&com.davide.inkcompanion.TicTacToe.slightlyOverlappingCell(grid,Collections.singletonList(nearDivider))==0,
       "A small overlap keeps the move in its center cell");
   com.davide.inkcompanion.Ink.Stroke roundedMark=new com.davide.inkcompanion.Ink.Stroke(false)
       .add(110,120,1).add(117,108,1).add(136,109,1).add(148,120,1)
       .add(136,131,1).add(117,132,1).add(110,120,1);
   check(com.davide.inkcompanion.TicTacToe.slightlyOverlappingCell(grid,Collections.singletonList(roundedMark))==0,
       "A circle with most of its ink in one cell tolerates a digitizer or grid offset");
   nearDivider.add(156,120,1);
   check(com.davide.inkcompanion.TicTacToe.slightlyOverlappingCell(grid,Collections.singletonList(nearDivider))==-1,
       "A move far across the divider remains ambiguous");
   com.davide.inkcompanion.Hangman.Turn newGame=com.davide.inkcompanion.Hangman.play("","Giochiamo all'impiccato!");
   check(newGame!=null&&newGame.reply.contains("Tentativi rimasti: 6"),"Italian handwritten game command starts Hangman");
   for(int style=0;style<4;style++)check(com.davide.inkcompanion.NotebookLettering.layout(newGame.reply,1000,1000,0,style,24)!=null,
       "The hidden word can be drawn by each handwriting style");
   String savedGame=new JSONObject().put("word","BALENA").put("guessed","").put("italian",true).toString();
   com.davide.inkcompanion.Hangman.Turn hit=com.davide.inkcompanion.Hangman.play(savedGame,"A");
   check(hit.reply.startsWith("- A - - - A"),"A correct guess reveals every occurrence");
   com.davide.inkcompanion.Hangman.Turn miss=com.davide.inkcompanion.Hangman.play(hit.state,"Z");
   check(miss.reply.contains("Tentativi rimasti: 5"),"A wrong guess costs one attempt");
   check(com.davide.inkcompanion.Hangman.play(miss.state,"Z").state.equals(miss.state),"Repeating a letter costs nothing");
   for(char letter:new char[]{'B','L','E','N'})hit=com.davide.inkcompanion.Hangman.play(hit.state,String.valueOf(letter));
   check(hit.state.isEmpty()&&hit.reply.contains("Hai vinto"),"Solving the word ends the game");
   for(boolean computerFirst:new boolean[]{false,true}){
    TrisMatch match=new TrisMatch();
    float[] boardBounds=computerFirst?new float[]{100,100,220,220}:tilted;
    TrisMatch.Turn turn=match.resolve(1,computerFirst,computerFirst?".........":"O........",
        "O","it",boardBounds,1000,true,null,1);
    match.commit(turn,1);
    check(turn.symbol=='X'&&turn.cell==4,"X responds in the center in both opening modes");
    boolean rejected=false;
    try{match.resolve(1,false,turn.board,"O","it",boardBounds,1000,true,null,1);}
    catch(IllegalArgumentException expected){rejected=true;}
    check(rejected&&match.board.equals(turn.board),"An occupied-cell attempt leaves the board untouched");
    int rounds=0;
    while(match.active(1)&&rounds++<5){
     char[] next=match.board.toCharArray();
     int cell=match.board.indexOf('.');next[cell]='O';
     turn=match.resolve(1,false,new String(next),"O","it",boardBounds,1000,true,null,1);
     if(turn.cell>=0)check(next[turn.cell]=='.',"The computer uses an empty cell");
     match.commit(turn,1);
    }
    check(!match.active(1)&&!turn.caption.isEmpty(),"Each opening mode can reach a complete result");
   }
   List<com.davide.inkcompanion.Ink.Stroke> winLine=com.davide.inkcompanion.TicTacToe.winningInk("X...X...X",tilted);
   check(winLine.size()==1&&winLine.get(0).points.size()==3,"A win draws through three cell centers");
   for(int i=0;i<3;i++){
    float[] point=winLine.get(0).points.get(i);
    check(com.davide.inkcompanion.TicTacToe.containingCell(tilted,
       Collections.singletonList(new com.davide.inkcompanion.Ink.Stroke(true).add(point[0],point[1],1)))==i*4,
       "The highlight follows the winning diagonal on a tilted grid");
   }
   check(com.davide.inkcompanion.TicTacToe.winningInk("XOXOXOOXO",tilted).isEmpty(),"A draw has no highlight");
   JSONObject ambiguous=new JSONObject().put("user","O").put("reply","Hello")
       .put("game",new JSONObject().put("board","O........"));
   check(ReplyRoute.select(ambiguous,false,"").kind==ReplyRoute.Kind.TRIS,
       "A board report can route a handwritten O to tris");
   String hangmanState=new JSONObject().put("word","ROCKET").put("guessed","").put("italian",false).toString();
   ReplyRoute letter=ReplyRoute.select(ambiguous,false,hangmanState);
   check(letter.kind==ReplyRoute.Kind.HANGMAN&&letter.hangman.reply.startsWith("- O"),
       "A standalone O during Hangman is a letter even with a competing board report");
   check(ReplyRoute.select(ambiguous,true,hangmanState).kind==ReplyRoute.Kind.NOTEBOOK,
       "Explicit annotation requests bypass both games");
   for(String language:new String[]{"en","it"}){
    TrisMatch match=new TrisMatch();
    float[] bounds={100,100,220,220};
    TrisMatch.Turn opening=match.resolve(1,true,".........","O",language,bounds,1000,true,null,1);
    int[] humanCells={0,6,5,2};
    match.commit(opening,1);
    TrisMatch.Turn finish=opening;
    for(int cell:humanCells){
     if(!match.active(1))break;
     char[] board=match.board.toCharArray();
     if(board[cell]!='.')cell=match.board.indexOf('.');
     board[cell]='O';
     finish=match.resolve(1,false,new String(board),"O",
         language.equals("en")?"it":"en",bounds,1000,true,null,1);
     match.commit(finish,1);
    }
    check(!finish.caption.isEmpty()&&finish.language.equals(language),"The outcome keeps the opening language");
   }
   String circleFirst=com.davide.inkcompanion.TicTacToe.notebookBoard("O........",'O');
   check(com.davide.inkcompanion.TicTacToe.notebookMove(circleFirst,'O')==4,
       "Opening with a circle gives the AI a legal cross in the center");
   check(requests.size()==1&&shown.get(shown.size()-1).game.getString("board").equals("X........")
       &&accepted.isEmpty(),"A game report is validated by the page before it is acknowledged");
   shown.clear();accepted.clear();requests.clear();
   responses.add(new Response(200,answer("Giochiamo a tris, fai tu.","",""),false));
   start(reply,history);settle(reply);
   check(requests.size()==1&&shown.get(shown.size()-1).startTris,"Written command opens a new computer-first board");
   check(com.davide.inkcompanion.TicTacToe.move(".........",'O')==4,"Computer opens with X in center");
   int followup=com.davide.inkcompanion.TicTacToe.move("O...X....",'O');
   check(followup>=0&&"O...X....".charAt(followup)=='.',"After the user's O, computer makes another legal X");
   shown.clear();requests.clear();
   TextReply.Reply localMove=new TextReply.Reply("",true,Collections.emptyList(),"normal");
   localMove.game=new JSONObject().put("board","O........");
   reply.schedule(()->{throw new AssertionError("Local play must skip vision");},()->localMove);
   Handler.advanceBy(3000);
   check(shown.size()==1&&shown.get(0).phase==TextReply.Reply.WAITING,"Local play displays thinking before the move");
   Handler.advanceBy(749);
   check(shown.size()==1,"The thinking indicator remains visible briefly");
   Handler.advanceBy(1);
   check(shown.size()==2&&shown.get(1)==localMove&&requests.isEmpty(),"The move appears after the indicator without an API call");
   shown.clear();
   reply.schedule(()->null,()->localMove);
   Handler.advanceBy(3000);
   reply.cancel();
   Handler.advanceBy(750);
   check(shown.size()==1&&shown.get(0).phase==TextReply.Reply.WAITING,"Cancellation prevents a stale move");



   shown.clear();accepted.clear();requests.clear();
   responses.add(new Response(200,answer(new JSONObject().put("user","disegna y=x^2").put("reply","").put("math",new JSONObject().put("kind","chart").put("function","x^2").put("xmin",-2).put("xmax",2))),false));
   start(reply,history);settle(reply);
   check(requests.size()==1&&shown.get(shown.size()-1).numeric&&!shown.get(shown.size()-1).drawing.isEmpty(),"Function graphs deliver computed vector geometry in one request");

   shown.clear();accepted.clear();requests.clear();
   Bitmap annotationCrop=new Bitmap(),annotationPage=new Bitmap();
   responses.add(new Response(200,answer("unreadable marks","Hai aggiunto un cappello.","unwanted new picture"),false));
   reply.scheduleNow(()->new TextReply.Input(annotationCrop,annotationPage,history,9,true));Handler.advanceBy(0);settle(reply);
   check(requests.size()==1&&shown.get(shown.size()-1).drawing.isEmpty(),"Annotation question cannot accidentally generate a replacement image");
   JSONArray annotationContent=requests.get(0).body().getJSONArray("messages").getJSONObject(2).getJSONArray("content");
   check(annotationContent.length()==4&&annotationContent.getJSONObject(0).getString("text").contains("Ask AI about annotations"),"Explicit annotation question includes close-up and full-page context");
   check(annotationCrop.recycled&&annotationPage.recycled,"Both annotation snapshots are released");
   check(accepted.size()==1&&accepted.get(0).through==9,"Only a successful explicit question acknowledges annotation input");
   shown.clear();accepted.clear();requests.clear();
   Bitmap cancelledCrop=new Bitmap(),cancelledPage=new Bitmap();
   Response delayedAnnotation=new Response(200,answer("annotation","An explanation",""),true);responses.add(delayedAnnotation);
   reply.scheduleNow(()->new TextReply.Input(cancelledCrop,cancelledPage,history,9,true));Handler.advanceBy(0);
   check(delayedAnnotation.entered.await(5,TimeUnit.SECONDS),"Annotation request reaches its cancellation point");
   reply.cancel();settle(reply);
   check(accepted.isEmpty()&&shown.size()==1&&cancelledCrop.recycled&&cancelledPage.recycled,"New writing cancels stale annotation answers and releases both images");
   shown.clear();accepted.clear();requests.clear();
   shown.clear();accepted.clear();requests.clear();
   responses.add(new Response(200,answer("draw a zombie","","A friendly zombie"),false));
   responses.add(new Response(403,"{\"error\":{\"message\":\"Model access denied\"}}",false));
   start(reply,history);settle(reply);
   check(accepted.isEmpty(),"Failed image generation never acknowledges user writing");
   check(!shown.get(shown.size()-1).success&&shown.get(shown.size()-1).text.contains("403"),"Image permission errors stay explicit");

   shown.clear();accepted.clear();requests.clear();
   responses.add(new Response(200,answer("draw a moon","","A crescent moon"),false));
   Response delayed=new Response(200,"{\"data\":[{\"b64_json\":\"Zml4dHVyZQ==\"}]}",true);responses.add(delayed);
   start(reply,history);
   check(delayed.entered.await(5,TimeUnit.SECONDS),"Image request reaches cancellation point");
   reply.cancel();settle(reply);
   check(accepted.isEmpty()&&shown.size()==1,"Writing again suppresses late artwork and memory commit");
   check(responses.isEmpty(),"All scripted requests consumed");
   shown.clear();accepted.clear();requests.clear();safetyRequests.clear();
   responses.add(new Response(200,answer("Hello","unsafe fixture",""),false));
   safetyResponses.add(new Response(200,"{\"results\":[{\"flagged\":true}]}",false));
   start(reply,history);settle(reply);
   check(shown.get(shown.size()-1).text.contains("family-friendly")&&accepted.size()==1
       &&!accepted.get(0).reply.contains("unsafe fixture"),"Flagged model output stays off the page and out of memory");
   shown.clear();accepted.clear();requests.clear();safetyRequests.clear();
   responses.add(new Response(200,answer("Hello","unreviewed fixture",""),false));
   safetyResponses.add(new Response(503,"{}",false));
   start(reply,history);settle(reply);
   check(!shown.get(shown.size()-1).success&&accepted.isEmpty(),"Moderation outage withholds unreviewed replies");
   shown.clear();accepted.clear();requests.clear();safetyRequests.clear();
   responses.add(new Response(200,answer("Draw a cat","","A simple cat sketch"),false));
   responses.add(new Response(200,"{\"data\":[{\"b64_json\":\"Zml4dHVyZQ==\"}]}",false));
   safetyResponses.add(new Response(200,"{\"results\":[{\"flagged\":false}]}",false));
   safetyResponses.add(new Response(200,"{\"results\":[{\"flagged\":true}]}",false));
   start(reply,history);settle(reply);
   check(safetyRequests.size()==2&&safetyRequests.get(1).body().getJSONArray("input")
       .getJSONObject(0).getString("type").equals("image_url")
       &&shown.get(shown.size()-1).drawing.isEmpty(),"The generated image itself must pass before display");
   shown.clear();accepted.clear();requests.clear();safetyRequests.clear();
   JSONArray gameHistory=new JSONArray()
       .put(new JSONObject().put("role","user").put("content","Let's play Twenty Questions"))
       .put(new JSONObject().put("role","assistant").put("content","Is it a dolphin?"));
   responses.add(new Response(200,answer(new JSONObject().put("user","Yes").put("reply","I got it!")
       .put("image_prompt","A friendly dolphin pencil sketch").put("drawing_size","small")
       .put("include_explanation",true)),false));
   responses.add(new Response(200,"{\"data\":[{\"b64_json\":\"Zml4dHVyZQ==\"}]}",false));
   start(reply,gameHistory);settle(reply);
   TextReply.Reply finale=shown.get(shown.size()-1);
   check(requests.size()==2&&finale.success&&finale.text.equals("I got it!")&&finale.size.equals("small")
       &&!finale.drawing.isEmpty()&&safetyRequests.size()==2,"A confirmed Twenty Questions answer has a small moderated sketch and caption");
   shown.clear();accepted.clear();requests.clear();safetyRequests.clear();
   responses.add(new Response(200,answer("Giochiamo a 20 domande!","Unverified AI text",""),false));
   start(reply,history);settle(reply);
   check(safetyRequests.isEmpty()&&shown.get(shown.size()-1).text.equals("Pensa a qualcosa. 1. E un essere vivente?")
       &&accepted.get(0).user.equals("Giochiamo a 20 domande"),"Twenty Questions opens with fixed text without requiring moderation service");
   shown.clear();accepted.clear();requests.clear();safetyRequests.clear();
   responses.add(new Response(200,answer("Yes","Unreviewed question",""),false));
   safetyResponses.add(new Response(403,"{}",false));
   start(reply,gameHistory);settle(reply);
   check(!shown.get(shown.size()-1).success&&shown.get(shown.size()-1).text.contains("HTTP 403")
       &&accepted.isEmpty(),"A forbidden moderation request reports the HTTP code and withholds generated content");
   System.out.println("Reply drawing flow checks passed: "+checks+" (mock HTTPS; no API calls or real images generated)");
  }finally{reply.close();}
 }
}
