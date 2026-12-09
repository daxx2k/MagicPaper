package com.davide.inkcompanion;
import java.util.*;
/** Exhaustively validated legal states and minimax; vision only reads the board. */
public final class TicTacToe {
 static final int[][] LINES={{0,1,2},{3,4,5},{6,7,8},{0,3,6},{1,4,7},{2,5,8},{0,4,8},{2,4,6}};
 static final int[] ORDER={4,0,2,6,8,1,3,5,7};
 static final Set<String> LEGAL=new HashSet<>();static{collect(".........".toCharArray(),'X');}
 public static char other(char p){return p=='X'?'O':'X';}
 public static String caption(String board,char human,String language){char[] b=normalized(board).toCharArray();char win=winner(b);boolean italian=language!=null&&language.startsWith("it");if(win!='.')return win==human?(italian?"Hai vinto!":"You win!"):(italian?"Ho vinto!":"I win!");return full(b)?(italian?"Pareggio!":"It's a draw!"):"";}
 static char winner(char[] b){for(int[] l:LINES)if(b[l[0]]!='.'&&b[l[0]]==b[l[1]]&&b[l[1]]==b[l[2]])return b[l[0]];return '.';}
 static boolean full(char[] b){for(char c:b)if(c=='.')return false;return true;}
 static void collect(char[] b,char player){String key=new String(b);if(!LEGAL.add(key)||winner(b)!='.'||full(b))return;for(int i=0;i<9;i++)if(b[i]=='.'){b[i]=player;collect(b,other(player));b[i]='.';}}
 static char turn(char[] b){int x=0,o=0;for(char c:b){if(c=='X')x++;if(c=='O')o++;}return x==o?'X':'O';}
 public static String normalized(String raw){String s=raw.toUpperCase(Locale.ROOT).replace('0','O').replace('_','.').replace('-','.').replaceAll("\\s","");if(!LEGAL.contains(s))throw new IllegalArgumentException("The grid is unclear or contains an invalid move. Please correct it.");return s;}
 static int score(char[] b,char player,char ai,int depth){char w=winner(b);if(w!='.')return w==ai?10-depth:depth-10;if(full(b))return 0;int best=player==ai?-100:100;for(int i:ORDER)if(b[i]=='.'){b[i]=player;int v=score(b,other(player),ai,depth+1);b[i]='.';best=player==ai?Math.max(best,v):Math.min(best,v);}return best;}
 public static int move(String board,char human){char[] b=normalized(board).toCharArray();if(human!='X'&&human!='O')throw new IllegalArgumentException("Choose X or O");if(winner(b)!='.'||full(b))return -1;char ai=other(human);if(turn(b)!=ai)return -1;int best=-100,move=-1;for(int i:ORDER)if(b[i]=='.'){b[i]=ai;int v=score(b,human,ai,0);b[i]='.';if(v>best){best=v;move=i;}}return move;}
 public static boolean follows(String previous,String next,char human){if(previous==null||previous.isEmpty())return true;int changes=0;for(int i=0;i<9;i++)if(previous.charAt(i)!=next.charAt(i)){if(previous.charAt(i)!='.'||next.charAt(i)!=human)return false;changes++;}return changes==1;}
 static PenScene grid(float x,float y,float width,float height){PenScene s=new PenScene();for(int i=1;i<=2;i++){s.line(x+width*i/3,y,x+width*i/3,y+height);s.line(x,y+height*i/3,x+width,y+height*i/3);}return s;}
 // The notebook lets the human open with either symbol. The solver expects X to open.
 public static String notebookBoard(String raw,char human){
  if(human=='X')return normalized(raw);
  if(human!='O')throw new IllegalArgumentException("Choose X or O");
  return swapSymbols(normalized(swapSymbols(raw)));
 }
 public static int notebookMove(String board,char human){
  return human=='O'?move(swapSymbols(board),'X'):move(board,human);
 }
 public static String notebookCaption(String board,char human,String language){
  return human=='O'?caption(swapSymbols(board),'X',language):caption(board,human,language);
 }
 private static String swapSymbols(String board){
  return board.toUpperCase(Locale.ROOT).replace('0','O').replace("X","\u0001").replace('O','X').replace('\u0001','O');
 }
 public static boolean requestsOpening(String text){
  String command=text.toLowerCase(Locale.ROOT).replaceAll("[^a-z]+"," ").trim();
  return command.matches("(giochiamo a )?tris (fai tu|inizia tu|comincia tu)")
      ||command.matches("(play |let s play )?tic tac toe (you start|you go first)");
 }
 public static List<Ink.Stroke> gridInk(float[] bounds){
  return grid(bounds[0],bounds[1],bounds[2]-bounds[0],bounds[3]-bounds[1]).ink;
 }
 public static float[] handDrawnGrid(List<Ink.Stroke> ink){
  for(int start=ink.size()-4;start>=0;start--){
   List<float[]> horizontal=new ArrayList<>(),vertical=new ArrayList<>();
   for(int i=start;i<start+4;i++){
    List<float[]> points=ink.get(i).points;
    if(points.size()<2)continue;
    float[] box=Ink.bounds(Collections.singletonList(ink.get(i)));
    float w=box[2]-box[0],h=box[3]-box[1];
    if(w>=90&&w>1.45f*h)horizontal.add(fitDivider(points,0,box));
    else if(h>=90&&h>1.45f*w)vertical.add(fitDivider(points,1,box));
   }
   if(horizontal.size()!=2||vertical.size()!=2)continue;
   horizontal.sort(Comparator.comparingDouble(a->a[2]));
   vertical.sort(Comparator.comparingDouble(a->a[2]));
   float[] h0=horizontal.get(0),h1=horizontal.get(1),v0=vertical.get(0),v1=vertical.get(1);
   float[] grid={Float.POSITIVE_INFINITY,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY,Float.NEGATIVE_INFINITY,start+4,
     h0[0],h0[1],h1[0],h1[1],v0[0],v0[1],v1[0],v1[1]};
   boolean fits=true;
   for(int row=0;row<4;row++)for(int col=0;col<4;col++){
    float[] p=intersection(grid,col,row);
    if(!Float.isFinite(p[0])||!Float.isFinite(p[1]))fits=false;
    grid[0]=Math.min(grid[0],p[0]);grid[1]=Math.min(grid[1],p[1]);
    grid[2]=Math.max(grid[2],p[0]);grid[3]=Math.max(grid[3],p[1]);
    if(row==1||row==2){
     float[] line=horizontal.get(row-1);
     fits&=p[0]>=line[3]-30&&p[0]<=line[4]+30;
    }
    if(col==1||col==2){
     float[] line=vertical.get(col-1);
     fits&=p[1]>=line[3]-30&&p[1]<=line[4]+30;
    }
    if(col>0){float[] before=intersection(grid,col-1,row);fits&=p[0]-before[0]>=26;}
    if(row>0){float[] before=intersection(grid,col,row-1);fits&=p[1]-before[1]>=26;}
   }
   if(fits&&grid[2]-grid[0]>=100&&grid[3]-grid[1]>=100)return grid;
  }
  return null;
 }
 private static float[] fitDivider(List<float[]> points,int axis,float[] box){
  double x=0,y=0,xx=0,xy=0;
  for(float[] p:points){x+=p[axis];y+=p[1-axis];xx+=p[axis]*p[axis];xy+=p[axis]*p[1-axis];}
  double n=points.size();
  float slope=(float)((xy-x*y/n)/(xx-x*x/n));
  float offset=(float)((y-slope*x)/n);
  return new float[]{slope,offset,(box[1-axis]+box[3-axis])/2,box[axis],box[axis+2]};
 }
 private static float[] intersection(float[] grid,int col,int row){
  if(grid.length<13)return new float[]{grid[0]+(grid[2]-grid[0])*col/3,grid[1]+(grid[3]-grid[1])*row/3};
  float hSlope=grid[5]+(row-1)*(grid[7]-grid[5]),hOffset=grid[6]+(row-1)*(grid[8]-grid[6]);
  float vSlope=grid[9]+(col-1)*(grid[11]-grid[9]),vOffset=grid[10]+(col-1)*(grid[12]-grid[10]);
  float d=1-hSlope*vSlope;
  if(d<.25f)return new float[]{Float.NaN,Float.NaN};
  float x=(vSlope*hOffset+vOffset)/d;
  return new float[]{x,hSlope*x+hOffset};
 }
 private static float[][] corners(float[] grid,int cell){
  int col=cell%3,row=cell/3;
  return new float[][]{intersection(grid,col,row),intersection(grid,col+1,row),
    intersection(grid,col+1,row+1),intersection(grid,col,row+1)};
 }
 private static boolean contains(float[][] corners,float x,float y){
  for(int i=0;i<4;i++){
   float[] a=corners[i],b=corners[(i+1)%4];
   if((b[0]-a[0])*(y-a[1])-(b[1]-a[1])*(x-a[0])<-.01f)return false;
  }
  return true;
 }
 public static int containingCell(float[] grid,List<Ink.Stroke> ink){
  for(int cell=0;cell<9;cell++){
   float[][] corners=corners(grid,cell);
   boolean inside=!ink.isEmpty();
   for(Ink.Stroke stroke:ink)for(float[] p:stroke.points)inside&=contains(corners,p[0],p[1]);
   if(inside)return cell;
  }
  return -1;
 }
 public static int slightlyOverlappingCell(float[] grid,List<Ink.Stroke> ink){
  if(ink.isEmpty())return -1;
  float[] box=Ink.bounds(ink);
  float centerX=(box[0]+box[2])/2,centerY=(box[1]+box[3])/2;
  float tolerance=Math.min(grid[2]-grid[0],grid[3]-grid[1])*.10f;
  for(int cell=0;cell<9;cell++){
   float[][] polygon=corners(grid,cell);
   if(!contains(polygon,centerX,centerY))continue;
   boolean close=true;
   for(int edge=0;edge<4;edge++){
    float[] a=polygon[edge],b=polygon[(edge+1)%4];
    float dx=b[0]-a[0],dy=b[1]-a[1];
    double margin=tolerance*Math.hypot(dx,dy);
    for(Ink.Stroke stroke:ink)for(float[] point:stroke.points)
     if(dx*(point[1]-a[1])-dy*(point[0]-a[0]) < -margin)close=false;
   }
   if(!close)continue;
   // Count ink length, so a cluster of pen samples near an edge does not dominate the result.
   double inside=0,total=0;
   for(Ink.Stroke stroke:ink)for(int i=1;i<stroke.points.size();i++){
    float[] a=stroke.points.get(i-1),b=stroke.points.get(i);
    double sampleLength=Math.hypot(b[0]-a[0],b[1]-a[1])/16;
    total+=16*sampleLength;
    for(int sample=0;sample<16;sample++){
     float t=(sample+.5f)/16;
     if(contains(polygon,a[0]+t*(b[0]-a[0]),a[1]+t*(b[1]-a[1])))inside+=sampleLength;
    }
   }
   if(total>0&&inside>=total*.75)return cell;
  }
  return -1;
 }
 public static List<Ink.Stroke> winningInk(String board,float[] grid){
  for(int[] line:LINES){
   char symbol=board.charAt(line[0]);
   if(symbol=='.'||symbol!=board.charAt(line[1])||symbol!=board.charAt(line[2]))continue;
   Ink.Stroke stroke=new Ink.Stroke(true);
   stroke.width=4;
   for(int cell:line){
    float x=0,y=0;
    for(float[] corner:corners(grid,cell)){x+=corner[0];y+=corner[1];}
    stroke.add(x/4,y/4,1);
   }
   return Collections.singletonList(stroke);
  }
  return Collections.emptyList();
 }
 public static List<Ink.Stroke> cellInk(int cell,char player,float[] grid){
  float[][] q=corners(grid,cell);
  List<Ink.Stroke> paths=mark(0,player,0,0,3,3).ink;
  for(Ink.Stroke path:paths)for(float[] p:path.points){
   float u=p[0],v=p[1];
   for(int axis=0;axis<2;axis++)p[axis]=(1-v)*((1-u)*q[0][axis]+u*q[1][axis])+v*((1-u)*q[3][axis]+u*q[2][axis]);
  }
  return paths;
 }
 public static char handwrittenMark(List<Ink.Stroke> ink){
  if(ink.size()==1){
   List<float[]> points=ink.get(0).points;
   if(points.size()<5)return '.';
   float[] box=Ink.bounds(ink);float w=box[2]-box[0],h=box[3]-box[1];
   float[] a=points.get(0),b=points.get(points.size()-1);
   if(w>=8&&h>=8&&w/h>.4f&&w/h<2.5f&&Math.hypot(a[0]-b[0],a[1]-b[1])<Math.min(w,h)*.62f)return 'O';
  }
  if(ink.size()==2){
   float slope=1;
   for(Ink.Stroke stroke:ink){
    if(stroke.points.size()<2)return '.';
    float[] a=stroke.points.get(0),b=stroke.points.get(stroke.points.size()-1);
    float dx=b[0]-a[0],dy=b[1]-a[1];
    if(Math.abs(dx)<7||Math.abs(dy)<7)return '.';
    slope*=Math.signum(dx*dy);
   }
   if(slope<0){
    float[] a=Ink.bounds(Collections.singletonList(ink.get(0))),b=Ink.bounds(Collections.singletonList(ink.get(1)));
    if(Math.min(a[2],b[2])>Math.max(a[0],b[0])&&Math.min(a[3],b[3])>Math.max(a[1],b[1]))return 'X';
   }
  }
  return '.';
 }
 public static int containingCell(float[] grid,float[] mark){
  float w=(grid[2]-grid[0])/3,h=(grid[3]-grid[1])/3;
  int col=(int)Math.floor((mark[0]-grid[0])/w),row=(int)Math.floor((mark[1]-grid[1])/h);
  if(col<0||row<0||col>2||row>2||mark[2]>grid[0]+(col+1)*w||mark[3]>grid[1]+(row+1)*h)return -1;
  return row*3+col;
 }
 public static List<Ink.Stroke> cellInk(int cell,char player,float x,float y,float width,float height){return mark(cell,player,x,y,width,height).ink;}
 static PenScene mark(int cell,char player,float x,float y,float width,float height){PenScene s=new PenScene();float cw=width/3,ch=height/3,cx=x+(cell%3+.5f)*cw,cy=y+(cell/3+.5f)*ch,rx=cw*.27f,ry=ch*.27f;if(player=='O')s.ellipse(cx,cy,rx,ry);else{s.line(cx-rx,cy-ry,cx+rx,cy+ry);s.line(cx+rx,cy-ry,cx-rx,cy+ry);}return s;}
}
