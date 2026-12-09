package com.davide.inkcompanion;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.text.InputType;
import android.security.keystore.*;
import android.util.Base64;
import android.util.AtomicFile;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.text.Normalizer;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

public class MainActivity extends Activity {
    final Handler ui=new Handler(Looper.getMainLooper());
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    final ExecutorService pageWriter=Executors.newSingleThreadExecutor();
    final PageSaveOrder saveOrder=new PageSaveOrder();final Object saveLock=new Object();
    final ArrayList<Ink.Stroke> strokes=new ArrayList<>();
    final HashMap<String,List<Ink.Stroke>> personal=new HashMap<>();
    final Map<String,List<Ink.Stroke>> defaults=Ink.alphabet();
    final ArrayList<Map<String,List<Ink.Stroke>>> styledAlphabets=new ArrayList<>();
    int fontStyle(){return Math.max(0,Math.min(3,prefs.getInt("handwritingStyle",0)));}
    int paperStyle(){return Math.max(0,Math.min(3,prefs.getInt("paperStyle",2)));}
    Map<String,List<Ink.Stroke>> selectedAlphabet(){int n=fontStyle();return n==0?defaults:styledAlphabets.get(n-1);}

    android.content.SharedPreferences prefs;
    Paper paper;
    TextView status;
    CheckBox apiEnabledControl;
    volatile int revision=0;
    int page=1,answered=0;
    final ReplyState replyState=new ReplyState();
    boolean busy=false,animating=false,paused=false,calibrating=false,penDown=false,visible=true;
    volatile HttpURLConnection connection;
    float scroll=0;
    View paperMargin;
    long hoverUntil=0;
    String glyph="a";
    ArrayList<Ink.Stroke> calibration=new ArrayList<>();
    ArrayList<Ink.Stroke> queued=new ArrayList<>();
    final Runnable autosave=()->saveBackground();
    final Runnable idle=()->{if(visible&&!penDown&&!calibrating&&!paused&&!busy&&!animating&&replyState.pending())request();};
    final Runnable tick=new Runnable(){public void run(){animateFrame();}};
    Ink.Stroke partial;
    int queueIndex=0,pointIndex=0;
    String warning="";
    final MemoryBook memory=new MemoryBook();
    MemoryBook.Turn pendingTurn;String pendingSummary="";
    float[] selection=null,gameBounds=null;
    String gameBoard="",pendingBoard=null;char gameHuman='X';int gamePage=-1;
    ArrayList<Ink.Stroke> gestureUndo=null;int gesturePage=-1;
    int letterSerial=0;


    @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("settings",MODE_PRIVATE);prefs.edit().putBoolean("fastInk",false).apply();page=prefs.getInt("page",1);loadGlyphs();loadMemory();loadGame();for(int style=1;style<=3;style++)styledAlphabets.add(HandwritingStyles.make(style));
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(Color.WHITE);
        LinearLayout bar=new LinearLayout(this);bar.setPadding(8,0,8,0);
        button(bar,"Notebook",()->menu());button(bar,"Undo",()->undo());button(bar,"Pause",()->{paused=!paused;cancelPending();status(paused?"Paused · take your time writing":"Write · I will reply after your pause");if(!paused)schedule();});button(bar,"Settings",()->settings());
        // The notebook has no visible controls. Hold a finger in the top-right corner.
        // Match the geometry of the device-verified Pen Test (56dp controls + 74dp status).
        // The ROM fast surface breaks when it occupies the entire display.
        if(Build.MODEL.toLowerCase(Locale.ROOT).contains("mini")){
            paperMargin=new View(this){
                final Paint rules=new Paint(Paint.ANTI_ALIAS_FLAG);
                protected void onDraw(Canvas canvas){
                    super.onDraw(canvas);canvas.drawColor(Color.WHITE);
                    float factor=Math.max(1,getWidth())/1000f;
                    canvas.save();canvas.scale(factor,factor);
                    drawRules(canvas,paperStyle(),1000,getHeight()/factor,rules);canvas.restore();
                }
            };
            root.addView(paperMargin,new LinearLayout.LayoutParams(-1,dp(56)));
            status=new TextView(this);status.setTextSize(12);
            root.addView(status,new LinearLayout.LayoutParams(-1,dp(74)));
        }
        paper=new Paper();root.addView(paper,new LinearLayout.LayoutParams(-1,0,1));
        if(status==null)status=new TextView(this);
        setContentView(root);getWindow().setNavigationBarColor(Color.TRANSPARENT);getWindow().setStatusBarColor(Color.TRANSPARENT);if(Build.VERSION.SDK_INT>=29)getWindow().setNavigationBarContrastEnforced(false);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        loadPage();status("Page "+page+" · write with the pen · automatic replies");
        try { if(readKey().isEmpty()) setupFromPc(); } catch(Exception ignored) {}
        if(!prefs.getBoolean("intro",false))new AlertDialog.Builder(this).setTitle("Magic Pencil · prototype")
          .setMessage("Write on the page. After a pause, AI answers below, stroke by stroke. Tap the folded lower-right corner for Settings, or the sketched sheet at lower left for a new page. Hold a finger in the top-right corner for your notebook. Full pages are archived automatically; writing continues on a fresh sheet.\n\nSettings lets you configure a vision model and API key. The page is sent to OpenAI automatically after your writing pause. API usage is billed separately.\n\nNotebook → Offline demo shows writing, a drawing and a chart. Sample your handwriting one character at a time. E-ink responsiveness still needs device testing.")
          .setPositiveButton("Start",(d,w)->prefs.edit().putBoolean("intro",true).apply()).show();
    }
    int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    float pageLimit(){return paper==null||paper.getHeight()==0?1350:Math.max(300,paper.getHeight()/paper.scale()-72);}
    void freshPage(){selection=null;gestureUndo=null;savePage();page=Ink.unusedPage(getFilesDir(),page,prefs.getInt("lastPage",page));prefs.edit().putInt("page",page).putInt("lastPage",page).apply();strokes.clear();scroll=0;if(paper!=null)paper.invalidate();savePage();}
    void hiddenMenu(){ui.removeCallbacks(idle);new AlertDialog.Builder(this).setTitle("Magic Pencil").setItems(new String[]{"Settings","Notebook",paused?"Resume automatic replies":"Pause automatic replies"},(d,w)->{if(w==0)settings();if(w==1)menu();if(w==2){paused=!paused;if(!paused)schedule();toast(paused?"Automatic replies paused":"Automatic replies resumed");}}).show();}
    boolean setupInFlight=false;
    void setupFromPc(){setupFromPc(null,false);}
    void setupFromPc(Runnable ready,boolean interactive){
        if(setupInFlight){toast("API setup is already running. Please wait a few seconds.");return;}
        setupInFlight=true;
        final ProgressDialog progress=interactive?ProgressDialog.show(this,"Connect API key","Connecting to your PC... Keep Connect-MagicPencil-Key.bat open.",true,false):null;
        new Thread(()->{
            try {
                String secret=Setup.fetch();
                try{storeKey(secret);}catch(Exception e){throw new IOException("The key arrived but Android could not save it securely.",e);}
                prefs.edit().putBoolean("enabled",true).apply();
                ui.post(()->{setupInFlight=false;if(progress!=null)progress.dismiss();if(ready!=null)ready.run();if(visible){status("API connected");if(interactive)new AlertDialog.Builder(this).setTitle("API connected").setMessage("Your API key is saved securely. Automatic replies are enabled. Write in Italian or English.").setPositiveButton("Done",(d,w)->{}).show();else toast("API connected. Write in Italian or English.");}});
            } catch(Exception e) {
                final String reason=setupFailure(e);
                ui.post(()->{setupInFlight=false;if(progress!=null)progress.dismiss();if(!visible)return;status(reason);if(interactive)new AlertDialog.Builder(this).setTitle("PC connection failed").setMessage(reason).setPositiveButton("Close",null).show();else toast("API setup pending. Hold the top-right corner for Settings.");});
            }
        },"MagicPencilSetup").start();
    }
    String setupFailure(Exception e){
        if(e instanceof java.net.SocketTimeoutException)return "The PC did not answer at the setup service. Keep the setup window open and check that both devices are on the same Wi-Fi. Windows may be blocking the Python connection.";
        if(e instanceof java.net.ConnectException)return "Could not connect to the setup service. The setup service may be closed or blocked by the PC firewall.";
        if(e instanceof javax.net.ssl.SSLException)return "The encrypted connection could not be verified. Check the tablet date and time. PC and tablet must use the matching Magic Pencil setup files. Detail: "+e.getClass().getSimpleName();
        if(e instanceof java.net.UnknownHostException)return "The PC address could not be reached. Check the tablet Wi-Fi connection.";
        String detail=e.getMessage();
        return detail!=null&&!detail.contains("sk-")&&!detail.contains("/setup/")?e.getClass().getSimpleName()+": "+detail:"Setup failed: "+e.getClass().getSimpleName();
    }
    void button(LinearLayout parent,String label,Runnable r){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextSize(13);b.setMinWidth(0);b.setPadding(4,0,4,0);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));b.setTextColor(Color.BLACK);b.setOnClickListener(v->r.run());parent.addView(b,new LinearLayout.LayoutParams(0,-1,1));}
    void status(String s){if(status!=null)status.setText(s);}
    void cancelPending(){finishMemory(false);pendingBoard=null;revision++;ui.removeCallbacks(idle);busy=false;HttpURLConnection c=connection;if(c!=null)c.disconnect();connection=null;if(animating){animating=false;ui.removeCallbacks(tick);if(partial!=null&&!partial.points.isEmpty())strokes.add(partial);partial=null;queued.clear();saveSoon();paper.invalidate();}}
    void schedule(){ui.removeCallbacks(idle);if(!paused&&!calibrating&&visible)ui.postDelayed(idle,prefs.getInt("pause",3)*1000L);}
    void saveSoon(){ui.removeCallbacks(autosave);ui.postDelayed(autosave,350);}
    float bottom(){float b=0;for(Ink.Stroke s:strokes)b=Math.max(b,s.bottom());return b;}
    void undo(){if(gestureUndo!=null&&gesturePage==page){cancelPending();strokes.clear();strokes.addAll(gestureUndo);gestureUndo=null;selection=null;replyState.settled();saveSoon();paper.invalidate();toast("Gesture undone");return;}if(calibrating){if(!calibration.isEmpty())calibration.remove(calibration.size()-1);paper.invalidate();return;}cancelPending();if(!strokes.isEmpty()){boolean ai=strokes.get(strokes.size()-1).ai;do{strokes.remove(strokes.size()-1);}while(ai&&!strokes.isEmpty()&&strokes.get(strokes.size()-1).ai);}answered=revision;replyState.settled();saveSoon();paper.invalidate();status("Last stroke / reply undone");}
    void menu(){new AlertDialog.Builder(this).setTitle("Notebook · page "+page).setItems(new String[]{"Previous page","Next / new page","My handwriting","Offline demo","Export page PNG","Retry reply","Clear this page","Undo last stroke / reply / gesture","Forget conversation memory"},(d,w)->{
      if(w==0||w==1){if(calibrating){toast("Finish the handwriting sample first");return;}cancelPending();savePage();page=Math.max(1,page+(w==0?-1:1));prefs.edit().putInt("page",page).apply();scroll=0;loadPage();paper.invalidate();status("Page "+page);}
      if(w==2)chooseGlyph();if(w==3){if(calibrating)return;demo();}if(w==4)export();if(w==5){if(!calibrating){cancelPending();request();}}
      if(w==7)undo();
      if(w==8)new AlertDialog.Builder(this).setMessage("Forget conversation memory? Saved pages remain in your notebook.").setNegativeButton("Cancel",null).setPositiveButton("Forget",(a,b)->{cancelPending();memory.recent.clear();memory.summary="";memory.language="it";try{writeAtomic("conversation.json","{}");}catch(Exception e){toast("Memory could not be cleared");}toast("Conversation memory cleared");}).show();
      if(w==6)new AlertDialog.Builder(this).setMessage("Clear page "+page+"?").setNegativeButton("No",null).setPositiveButton("Clear",(a,b)->{cancelPending();strokes.clear();if(gamePage==page){gameBoard="";gameBounds=null;gamePage=-1;saveGame();}scroll=0;answered=revision;replyState.settled();savePage();paper.invalidate();}).show();
    }).show();}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}

    class Paper extends PenSheet {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final PenTiming timing=new PenTiming();
        Ink.Stroke current;
        boolean cacheDirty=true,erasing,pageDrawn;
        float eraseX,eraseY,fingerX,fingerY;
        int corner;long fingerDown;int completedPenStrokes;
        final Runnable hold=()->{if(!penDown)hiddenMenu();};
        Paper(){super(MainActivity.this);setContentDescription("Write with the pen. Folded corner opens Settings. Lower-left corner starts a page.");}
        float scale(){return Math.max(1,getWidth())/1000f;}
        boolean fastPreferred(){String model=Build.MODEL.toLowerCase(Locale.ROOT);return prefs.getBoolean("fastMini",model.contains("aipaper")&&model.contains("mini"));}
        @Override public void invalidate(){cacheDirty=true;super.invalidate();}
        void rebuildPage(){
            if(bitmap==null||drawing)return;
            bitmap.eraseColor(Color.WHITE);
            ink.save();ink.scale(scale(),scale());ink.translate(0,-scroll);
            drawRules(ink,paperStyle(),1000,getHeight()/scale(),paint);
            for(Ink.Stroke stroke:calibrating?calibration:strokes)drawStroke(ink,stroke,paint);
            ink.restore();
            ink.save();ink.scale(scale(),scale());
            for(Ink.Stroke icon:PaperDesign.icons(1000,getHeight()/scale()).ink)drawStroke(ink,icon,paint,Color.rgb(84,81,75));
            ink.restore();cacheDirty=false;
        }
        @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){
            stopNative();pageDrawn=false;if(bitmap!=null)bitmap.recycle();
            if(w>0&&h>0){bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);ink=new Canvas(bitmap);rebuildPage();}
            post(this::startNative);
        }
        void startNative(){
            if(!visible||!hasWindowFocus()||!pageDrawn||bitmap==null||drawing||nativeInk.running||!fastPreferred())return;
            if(cacheDirty)rebuildPage();
            int[] origin=new int[2];getLocationOnScreen(origin);
            if(!prefs.edit().putBoolean("fastMini",false).commit())return;
            if(nativeInk.start(bitmap,getResources().getConfiguration().orientation,origin[0],origin[1]))prefs.edit().putBoolean("fastMini",true).apply();
        }
        void stopNative(){nativeInk.stop();finishInterrupted();}
        void dispose(){stopNative();removeCallbacks(hold);if(bitmap!=null){bitmap.recycle();bitmap=null;ink=null;}}
        @Override protected void onDraw(Canvas canvas){
            if(cacheDirty&&!drawing)rebuildPage();
            super.onDraw(canvas);
            if(!pageDrawn){pageDrawn=true;postOnAnimation(this::startNative);}
            if(drawing)return;
            canvas.save();canvas.scale(scale(),scale());canvas.translate(0,-scroll);
            if(partial!=null&&!calibrating)drawStroke(canvas,partial,paint);
            if(busy&&!calibrating){
                float y=Math.min(pageLimit()-45,bottom()+35);
                paint.setColor(Color.BLACK);paint.setStyle(Paint.Style.FILL);
                for(int i=0;i<3;i++)canvas.drawCircle(52+i*10,y+12,1.8f,paint);
            }
            if(calibrating){paint.setColor(0xffdddddd);paint.setStrokeWidth(1);canvas.drawLine(60,440,940,440,paint);canvas.drawLine(60,160,940,160,paint);}
            canvas.restore();
        }
        int penCorner;float penCornerX,penCornerY;long penCornerDown;
        @Override void accept(int action,float x,float y,float pressure,boolean eraser){
            if(action==MotionEvent.ACTION_DOWN&&!eraser){
                penCorner=PaperDesign.corner(x/scale(),y/scale(),1000,getHeight()/scale());
                if(penCorner!=0){penCornerX=x;penCornerY=y;penCornerDown=SystemClock.uptimeMillis();ui.removeCallbacks(idle);}
            }
            if(penCorner!=0){
                int hit=penCorner;
                if(Math.hypot(x-penCornerX,y-penCornerY)>dp(18)||action==MotionEvent.ACTION_CANCEL){penCorner=0;return;}
                if(action==MotionEvent.ACTION_UP){
                    penCorner=0;
                    if(SystemClock.uptimeMillis()-penCornerDown<=600)post(()->activateCorner(hit));
                }
                return;
            }
            super.accept(action,x,y,pressure,eraser);
        }
        @Override boolean beginStroke(float x,float y,boolean erase){
            if(x<0||y<0||x>=getWidth()||y>=getHeight())return false;
            ui.removeCallbacks(idle);ui.removeCallbacks(autosave);ui.removeCallbacks(hold);
            cancelPending();if(cacheDirty)rebuildPage();
            penDown=true;erasing=erase;eraseX=x/scale();eraseY=y/scale()+scroll;
            if(!erase){selection=null;gestureUndo=null;current=new Ink.Stroke(false);current.width=3.4f/scale();(calibrating?calibration:strokes).add(current);}
            return true;
        }
        @Override void recordSample(int action,float x,float y,float pressure,boolean erase){
            float px=Math.max(0,Math.min(getWidth()-1,x))/scale();
            float py=Math.max(0,Math.min(getHeight()-1,y))/scale()+scroll;
            if(erasing){Ink.erase(calibrating?calibration:strokes,eraseX,eraseY,px,py,14/scale());eraseX=px;eraseY=py;}
            else if(current!=null)current.add(px,py,pressure);
            if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
                Ink.Stroke finished=current;boolean erased=erasing;
                if(action==MotionEvent.ACTION_UP){
                    completedPenStrokes++;
                    status("Native strokes: "+completedPenStrokes+" | samples: "+nativeInk.callbacks);
                }
                penDown=false;current=null;erasing=false;saveSoon();
                // Run page gestures and API scheduling after the bridge calls onWritingEnd.
                if(action==MotionEvent.ACTION_UP)post(()->finishInput(finished,erased));
                if(erased){cacheDirty=true;post(this::invalidate);}
            }
        }
        @Override void finishInterrupted(){drawing=false;penDown=false;current=null;erasing=false;saveSoon();}
        void finishInput(Ink.Stroke finished,boolean erased){
            if(calibrating)return;
            saveSoon();
            if(erased){answered=revision;replyState.settled();}
            else if(finished!=null&&DrawingAnnotations.onArtwork(finished,strokes)){finished.annotation=true;if(replyState.pending())schedule();}
            else if(finished!=null&&!applyGesture(finished)){replyState.written();schedule();}
        }
        void commitAiStroke(Ink.Stroke stroke){
            if(ink==null)return;if(cacheDirty)rebuildPage();
            ink.save();ink.scale(scale(),scale());ink.translate(0,-scroll);drawStroke(ink,stroke,paint);ink.restore();
        }
        void present(boolean finished){super.invalidate();}
        void activateCorner(int hit){
            if(hit==1)settings();
            else if(hit==2){if(calibrating)toast("Finish the handwriting sample first");else{cancelPending();replyState.settled();freshPage();}}
        }
        @Override public boolean onHoverEvent(MotionEvent event){if(event.getAction()!=MotionEvent.ACTION_HOVER_EXIT)hoverUntil=System.currentTimeMillis()+650;return true;}
        @Override public boolean onTouchEvent(MotionEvent event){
            int type=event.getToolType(event.getActionIndex()),action=event.getActionMasked();
            if(type==MotionEvent.TOOL_TYPE_STYLUS||type==MotionEvent.TOOL_TYPE_ERASER){
                if(nativeInk.running)return true;
                if(action==MotionEvent.ACTION_DOWN)requestUnbufferedDispatch(event);
                if(action==MotionEvent.ACTION_MOVE)for(int i=0;i<event.getHistorySize();i++)accept(action,event.getHistoricalX(i),event.getHistoricalY(i),event.getHistoricalPressure(i),type==MotionEvent.TOOL_TYPE_ERASER);
                accept(action,event.getX(),event.getY(),event.getPressure(),type==MotionEvent.TOOL_TYPE_ERASER);return true;
            }
            if(prefs.getBoolean("finger",false)&&!nativeInk.running){
                if(action==MotionEvent.ACTION_MOVE)for(int i=0;i<event.getHistorySize();i++)accept(action,event.getHistoricalX(i),event.getHistoricalY(i),event.getHistoricalPressure(i),false);
                accept(action,event.getX(),event.getY(),event.getPressure(),false);return true;
            }
            if(penDown)return true;
            if(action==MotionEvent.ACTION_DOWN){
                fingerX=event.getX();fingerY=event.getY();fingerDown=event.getEventTime();
                corner=PaperDesign.corner(fingerX/scale(),fingerY/scale(),1000,getHeight()/scale());
                if(fingerX>getWidth()*.78f&&fingerY<getHeight()*.18f)ui.postDelayed(hold,850);
            }
            if(action==MotionEvent.ACTION_MOVE&&Math.hypot(event.getX()-fingerX,event.getY()-fingerY)>dp(18)){corner=0;ui.removeCallbacks(hold);}
            if(action==MotionEvent.ACTION_CANCEL){corner=0;ui.removeCallbacks(hold);}
            if(action==MotionEvent.ACTION_UP){ui.removeCallbacks(hold);if(event.getEventTime()-fingerDown<=600)activateCorner(corner);corner=0;}
            return true;
        }
    }
    static void drawRules(Canvas c,int kind,float w,float h,Paint p){p.setStyle(Paint.Style.STROKE);for(PaperDesign.Rule l:PaperDesign.rules(kind,w,h)){p.setColor(Color.rgb(l.gray,l.gray,l.gray));p.setStrokeWidth(l.width);c.drawLine(l.x1,l.y1,l.x2,l.y2,p);}}
    static void drawStroke(Canvas c,Ink.Stroke s,Paint p){drawStroke(c,s,p,Color.BLACK);}
    static void drawStroke(Canvas c,Ink.Stroke s,Paint p,int color){p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        if(s.pencil){PencilBrush.draw(s,(ax,ay,bx,by,width,alpha)->{p.setStrokeWidth(width);p.setAlpha(alpha);c.drawLine(ax,ay,bx,by,p);});p.setAlpha(255);return;}
        for(int i=1;i<s.points.size();i++){float[] a=s.points.get(i-1),b=s.points.get(i);p.setStrokeWidth(s.width*(.65f+Math.min(1.5f,b[2])*.35f));c.drawLine(a[0],a[1],b[0],b[1],p);}
        if(s.points.size()==1){float[] a=s.points.get(0);p.setStrokeWidth(s.width);c.drawPoint(a[0],a[1],p);}
    }
    Bitmap snapshot(){int height=(int)Math.min(Ink.HEIGHT,Math.max(300,bottom()+35));Bitmap b=Bitmap.createBitmap(1000,height,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(Color.WHITE);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);for(Ink.Stroke s:strokes)drawStroke(c,s,p);return b;}
    Bitmap latestUserSnapshot(){
        int lastAi=-1;for(int i=0;i<strokes.size();i++)if(strokes.get(i).ai)lastAi=i;
        if(lastAi<0)return null; // The first page already contains only user ink.
        ArrayList<Ink.Stroke> latest=new ArrayList<>();for(int i=lastAi+1;i<strokes.size();i++)if(!strokes.get(i).ai&&!strokes.get(i).annotation&&!DrawingAnnotations.onArtwork(strokes.get(i),strokes))latest.add(strokes.get(i));
        if(latest.isEmpty())return null;
        float[] bounds=Ink.bounds(latest);float x=Math.max(0,bounds[0]-24),y=Math.max(0,bounds[1]-24);
        int w=Math.max(120,(int)Math.ceil(bounds[2]-x+24)),h=Math.max(100,(int)Math.ceil(bounds[3]-y+24));
        Bitmap image=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(image);canvas.drawColor(Color.WHITE);canvas.translate(-x,-y);Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);for(Ink.Stroke stroke:latest)drawStroke(canvas,stroke,paint);return image;
    }
    void export(){if(calibrating)return;Bitmap b=snapshot();File f=new File(getCacheDir(),"page-export.png");try(FileOutputStream out=new FileOutputStream(f)){b.compress(Bitmap.CompressFormat.PNG,100,out);}catch(Exception e){toast("Export failed");b.recycle();return;}b.recycle();Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT);intent.setType("image/png");intent.putExtra(Intent.EXTRA_TITLE,"MagicPencil-pagina-"+page+".png");startActivityForResult(intent,42);}
    @Override protected void onActivityResult(int r,int result,Intent data){super.onActivityResult(r,result,data);if(r==43&&result==RESULT_OK&&data!=null){importApiKey(data.getData());return;}if(r==42&&result==RESULT_OK&&data!=null){try(InputStream in=new FileInputStream(new File(getCacheDir(),"page-export.png"));OutputStream out=getContentResolver().openOutputStream(data.getData())){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);toast("Page exported");}catch(Exception e){toast("Export failed");}}}
    void importApiKey(android.net.Uri uri){
        try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
            byte[] buffer=new byte[1024];int n;while((n=in.read(buffer))!=-1){if(bytes.size()+n>4096)throw new IOException("Invalid key file");bytes.write(buffer,0,n);}
            JSONObject config=new JSONObject(bytes.toString("UTF-8"));if(!"magic-pencil-api-v1".equals(config.optString("format")))throw new IOException("Choose MagicPencil-key.json");
            String secret=config.getString("key").trim();if(!secret.startsWith("sk-")||secret.length()<30)throw new IOException("Invalid key file");storeKey(secret);prefs.edit().putBoolean("enabled",true).apply();if(apiEnabledControl!=null)apiEnabledControl.setChecked(true);
            boolean removed=false;try{removed=android.provider.DocumentsContract.deleteDocument(getContentResolver(),uri);}catch(Exception ignored){}
            new AlertDialog.Builder(this).setTitle("API connected").setMessage("Your key is saved securely. Automatic replies are enabled.\n\n"+(removed?"The temporary key file was removed from the tablet.":"Please delete MagicPencil-key.json from Download after setup.")).setPositiveButton("Done",null).show();
        }catch(Exception e){new AlertDialog.Builder(this).setTitle("Key import failed").setMessage("Choose MagicPencil-key.json from your tablet Download folder. No settings were changed.").setPositiveButton("Close",null).show();}
    }

    void settings(){ui.removeCallbacks(idle);LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(18),dp(4),dp(18),0);
        Spinner handwriting=choice(form,"Handwriting style",HandwritingStyles.NAMES,fontStyle());
        Spinner paperChoice=choice(form,"Paper background",PaperDesign.NAMES,paperStyle());
        View appearance=new View(this){final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);protected void onDraw(Canvas c){super.onDraw(c);c.drawColor(Color.WHITE);float scale=Math.max(1,getWidth())/1000f;c.save();c.scale(scale,scale);drawRules(c,paperChoice.getSelectedItemPosition(),1000,350,p);int style=handwriting.getSelectedItemPosition();Map<String,List<Ink.Stroke>> font=style==0?defaults:styledAlphabets.get(style-1);float x=75,y=100,size=52;for(int cp:"Hello! Ciao!".codePoints().toArray()){if(Character.isWhitespace(cp)){x+=size*.55f;continue;}String ch=new String(Character.toChars(cp));List<Ink.Stroke> glyph=style==0?personal.get(ch):null;float factor=size;if(glyph==null){glyph=font.get(ch);if(glyph==null)glyph=font.get(ch.toLowerCase(Locale.ROOT));factor=size*1.35f;}if(glyph==null)continue;float[] b=Ink.bounds(glyph);for(Ink.Stroke source:glyph){Ink.Stroke st=Ink.transform(source,x-b[0]*factor,y,factor);st.width=HandwritingStyles.weight(style);drawStroke(c,st,p);}x+=Ink.glyphAdvance(glyph,factor,size);}c.restore();}};
        form.addView(appearance,new LinearLayout.LayoutParams(-1,dp(112)));
        android.widget.AdapterView.OnItemSelectedListener previewListener=new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> a){}public void onItemSelected(android.widget.AdapterView<?> a,View v,int pos,long id){appearance.invalidate();}};handwriting.setOnItemSelectedListener(previewListener);paperChoice.setOnItemSelectedListener(previewListener);
        TextView note=new TextView(this);note.setText("Your page is sent to OpenAI after the writing pause. The key is encrypted on this device. API usage is billed separately. The reading model must support images. Drawings use a separate image-generation model, with separate API usage and longer processing time. Reply language is automatic: Italian, English or another language.");form.addView(note);
        TextView penInfo=new TextView(this);penInfo.setText("Pen renderer: Pen Test sheet 0.13.0 | "+paper.nativeInk.detail+" | Native samples: "+paper.nativeInk.callbacks+"\n"+paper.timing.summary());form.addView(penInfo);
        EditText key=field(form,"OpenAI API key (leave blank to keep current key)","");key.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        EditText model=field(form,"Vision-capable model",prefs.getString("model","gpt-4.1-mini"));
        EditText imageModel=field(form,"Drawing image model",prefs.getString("imageModel",ImageDrawing.DEFAULT_MODEL));
        EditText textSize=field(form,"AI handwriting size: 28-60",Integer.toString(prefs.getInt("textSize",36)));textSize.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText pause=field(form,"Pause before reply: 2–15 seconds",Integer.toString(prefs.getInt("pause",3)));pause.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText speed=field(form,"Writing speed: 1 slow, 2 normal, 3 fast",Integer.toString(prefs.getInt("speed",3)));speed.setInputType(InputType.TYPE_CLASS_NUMBER);
        CheckBox fastMini=new CheckBox(this);fastMini.setText("Viwoods fast pen");fastMini.setChecked(paper.fastPreferred());form.addView(fastMini);
        CheckBox tiledInk=new CheckBox(this);tiledInk.setText("Update ink in small areas (recommended)");tiledInk.setChecked(prefs.getBoolean("tiledInk",true));form.addView(tiledInk);
        CheckBox immediatePen=new CheckBox(this);immediatePen.setText("Immediate pen events (try off if jittery)");immediatePen.setChecked(prefs.getBoolean("immediatePen",true));form.addView(immediatePen);
        CheckBox finger=new CheckBox(this);finger.setText("Finger writing (for testing; turn off on the tablet)");finger.setChecked(prefs.getBoolean("finger",false));form.addView(finger);
        CheckBox enabled=new CheckBox(this);apiEnabledControl=enabled;enabled.setChecked(prefs.getBoolean("enabled",false));TextView apiStatus=new TextView(this);try{apiStatus.setText(readKey().isEmpty()?"API key: not configured":"API key: saved; replies are automatic");}catch(Exception ignored){apiStatus.setText("API key: could not be read");}form.addView(apiStatus);
        Button setup=new Button(this);setup.setText("Set up from PC");setup.setAllCaps(false);setup.setOnClickListener(v->setupFromPc(()->enabled.setChecked(true),true));form.addView(setup);
        Button importKey=new Button(this);importKey.setText("Import key file (USB)");importKey.setAllCaps(false);importKey.setOnClickListener(v->{Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.addCategory(Intent.CATEGORY_OPENABLE);pick.setType("application/json");pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);startActivityForResult(pick,43);});form.addView(importKey);
        Button exportPenTrace=new Button(this);exportPenTrace.setText("Save pen diagnostic");
        exportPenTrace.setAllCaps(false);exportPenTrace.setOnClickListener(v->PenTrace.export(this));form.addView(exportPenTrace);
        Button penComparison=new Button(this);
        penComparison.setText("Open Pen Test");penComparison.setAllCaps(false);
        penComparison.setOnClickListener(v->{
            paper.stopNative();
            startActivity(new Intent(this,com.davide.magicpencil.pentest.PenTestActivity.class));
        });
        form.addView(penComparison);
        Button notebook=new Button(this);notebook.setText("Notebook / Undo / My handwriting");notebook.setAllCaps(false);notebook.setOnClickListener(v->menu());form.addView(notebook);
        ScrollView sc=new ScrollView(this);sc.addView(form);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Settings").setView(sc).setNegativeButton("Close",null).setNeutralButton("Delete key",(d,w)->{prefs.edit().remove("secret").putBoolean("enabled",false).apply();cancelPending();status("Key removed · API replies disabled");}).setPositiveButton("Save",null).create();
        dialog.setOnShowListener(d->dialog.getButton(-1).setOnClickListener(v->{try{int lettering=Integer.parseInt(textSize.getText().toString());if(lettering<28||lettering>60)throw new Exception("Handwriting size: 28-60");int delay=Integer.parseInt(pause.getText().toString()),rate=Integer.parseInt(speed.getText().toString());if(delay<2||delay>15||rate<1||rate>3)throw new Exception("Pause: 2–15; speed: 1–3");String m=model.getText().toString().trim();if(m.isEmpty())throw new Exception("Enter the model name");if(!key.getText().toString().trim().isEmpty())storeKey(key.getText().toString().trim());prefs.edit().putString("imageModel",imageModel.getText().toString().trim().isEmpty()?ImageDrawing.DEFAULT_MODEL:imageModel.getText().toString().trim()).putInt("handwritingStyle",handwriting.getSelectedItemPosition()).putInt("paperStyle",paperChoice.getSelectedItemPosition()).putInt("textSize",lettering).putString("model",m).putInt("pause",delay).putInt("speed",rate).putBoolean("fastMini",fastMini.isChecked()).putBoolean("tiledInk",tiledInk.isChecked()).putBoolean("immediatePen",immediatePen.isChecked()).putBoolean("finger",finger.isChecked()).apply();paper.invalidate();if(paperMargin!=null)paperMargin.invalidate();dialog.dismiss();status("Settings saved · write to begin");}catch(Exception e){toast(e.getMessage()==null?"Unable to save":e.getMessage());}}));dialog.setOnDismissListener(d->{((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(paper.getWindowToken(),0);if(replyState.pending()&&!busy&&!animating&&!paused)schedule();});dialog.show();
    }
    Spinner choice(LinearLayout form,String label,String[] values,int selected){TextView title=new TextView(this);title.setText(label);title.setPadding(0,dp(12),0,0);form.addView(title);Spinner spinner=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,values);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);spinner.setAdapter(adapter);spinner.setSelection(selected);form.addView(spinner);return spinner;}
    EditText field(LinearLayout l,String hint,String value){TextView label=new TextView(this);label.setText(hint);label.setPadding(0,dp(12),0,0);l.addView(label);EditText e=new EditText(this);e.setSingleLine(true);e.setText(value);l.addView(e);return e;}
    SecretKey key() throws Exception {KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);if(ks.containsAlias("ink-api"))return (SecretKey)ks.getKey("ink-api",null);KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");g.init(new KeyGenParameterSpec.Builder("ink-api",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());return g.generateKey();}
    void storeKey(String secret) throws Exception {Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());prefs.edit().putString("secret",Base64.encodeToString(c.getIV(),Base64.NO_WRAP)+":"+Base64.encodeToString(c.doFinal(secret.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP)).apply();}
    String readKey() throws Exception {return SavedApiKey.read(this);}

    void chooseGlyph(){if(calibrating){finishGlyph();return;}EditText input=new EditText(this);input.setText("a");new AlertDialog.Builder(this).setTitle("Sample your handwriting").setMessage("Choose ONE character, including accents. Write it large, then use Notebook → My handwriting to save it. Repeat for other characters. This reuses your actual pen strokes; it does not yet clone connected cursive.").setView(input).setNegativeButton("Close",null).setPositiveButton("Write sample",(d,w)->{String s=input.getText().toString();if(s.codePointCount(0,s.length())!=1){toast("Choose exactly one character");return;}cancelPending();glyph=s;calibrating=true;calibration.clear();scroll=0;paper.invalidate();status("Sample «"+glyph+"» · Notebook → My handwriting to save");}).show();}
    void finishGlyph(){new AlertDialog.Builder(this).setTitle("Sample «"+glyph+"»").setItems(new String[]{"Save sample","Try again","Exit without saving"},(d,w)->{if(w==0){if(calibration.isEmpty()){toast("Write the character first");return;}personal.put(glyph,Ink.normalize(calibration));saveGlyphs();}if(w==1){calibration.clear();paper.invalidate();return;}calibrating=false;calibration.clear();scroll=0;answered=revision;paper.invalidate();status("Handwriting: "+personal.size()+" personal characters");}).show();}
    void saveGlyphs(){try{JSONObject o=new JSONObject();for(String k:personal.keySet()){JSONArray a=new JSONArray();for(Ink.Stroke s:personal.get(k))a.put(s.json());o.put(k,a);}writeAtomic("glyphs.json",o.toString());}catch(Exception e){toast("Could not save samples");}}
    void loadGlyphs(){try{JSONObject o=new JSONObject(readFile("glyphs.json"));Iterator<String> it=o.keys();while(it.hasNext()){String k=it.next();JSONArray a=o.getJSONArray(k);ArrayList<Ink.Stroke> list=new ArrayList<>();for(int i=0;i<a.length();i++)list.add(Ink.Stroke.read(a.getJSONObject(i)));personal.put(k,list);}}catch(Exception ignored){}}
    String pageJson(List<Ink.Stroke> ink)throws JSONException{JSONArray a=new JSONArray();for(Ink.Stroke stroke:ink)a.put(stroke.json());return new JSONObject().put("strokes",a).toString();}
    void saveBackground(){
        if(penDown||animating){ui.postDelayed(autosave,500);return;}
        final String filename="page-"+page+".json";final ArrayList<Ink.Stroke> snapshot=new ArrayList<>(strokes);final long token=saveOrder.next();
        pageWriter.submit(()->{try{String data=pageJson(snapshot);synchronized(saveLock){if(saveOrder.current(token))writeAtomic(filename,data);}}catch(Exception e){ui.post(()->{if(visible)status("Page autosave failed");});}});
    }
    void savePage(){long token=saveOrder.next();try{String filename="page-"+page+".json",data=pageJson(strokes);synchronized(saveLock){if(saveOrder.current(token))writeAtomic(filename,data);}}catch(Exception e){status("Page could not be saved - keep the app open");}}
    void loadPage(){strokes.clear();try{JSONArray a=new JSONObject(readFile("page-"+page+".json")).getJSONArray("strokes");for(int i=0;i<a.length();i++)strokes.add(Ink.Stroke.read(a.getJSONObject(i)));}catch(FileNotFoundException ignored){}catch(Exception e){toast("Could not read page");}answered=++revision;replyState.settled();}
    String readFile(String name) throws Exception {try(InputStream in=new AtomicFile(new File(getFilesDir(),name)).openRead();ByteArrayOutputStream b=new ByteArrayOutputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)b.write(buf,0,n);return b.toString("UTF-8");}}
    void writeAtomic(String name,String value) throws Exception {AtomicFile f=new AtomicFile(new File(getFilesDir(),name));FileOutputStream out=null;try{out=f.startWrite();out.write(value.getBytes(StandardCharsets.UTF_8));f.finishWrite(out);}catch(Exception e){if(out!=null)f.failWrite(out);throw e;}}

    void request(){if(penDown||calibrating||busy||animating||!visible)return;if(strokes.isEmpty())return;
        final String secret;try{secret=readKey();if(secret.isEmpty())throw new Exception();}catch(Exception e){answered=revision;toast("API key missing or unreadable. Open Settings to import it again.");status("Enter the API key in Settings");return;}
        final int token=revision;final long inputSnapshot=replyState.snapshot();final Bitmap bitmap=snapshot();final Bitmap newestInk=selection==null?latestUserSnapshot():selectionSnapshot();final boolean explaining=selection!=null;final String memoryContext=memory.context();final String lastLanguage=memory.language;final float sheetHeight=pageLimit();final String knownBoard=gamePage==page?gameBoard+"; human plays "+gameHuman:"";final String model=prefs.getString("model","gpt-4.1-mini");busy=true;paper.invalidate();status("Reading your page and preparing a reply…");
        worker.submit(()->{HttpURLConnection local=null;try{
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();bitmap.compress(Bitmap.CompressFormat.PNG,100,bytes);bitmap.recycle();
            String image="data:image/png;base64,"+Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP);
            String system=NotebookPrompt.SYSTEM+"\n"+GAME_PROMPT;
            JSONArray content=new JSONArray().put(new JSONObject().put("type","text").put("text","Read this notebook page. Reply to its latest request. Output JSON.")).put(new JSONObject().put("type","image_url").put("image_url",new JSONObject().put("url",image).put("detail","high")));
            if(newestInk!=null){ByteArrayOutputStream freshBytes=new ByteArrayOutputStream();newestInk.compress(Bitmap.CompressFormat.PNG,100,freshBytes);newestInk.recycle();String freshImage="data:image/png;base64,"+Base64.encodeToString(freshBytes.toByteArray(),Base64.NO_WRAP);content.put(new JSONObject().put("type","text").put("text","NEW USER INK ONLY: answer this handwriting. Infer the reply language from this image, not the previous AI text on the full page."));content.put(new JSONObject().put("type","image_url").put("image_url",new JSONObject().put("url",freshImage).put("detail","high")));}
            content.put(new JSONObject().put("type","text").put("text",memoryContext+"\nLast user language: "+lastLanguage+(explaining?"\nGESTURE: explain the content in the enclosed crop. Do not answer an old question again.":"")+"\nCurrent page coordinates: full image width 1000. Page height "+sheetHeight+". Existing game: "+knownBoard));
            JSONArray messages=new JSONArray().put(new JSONObject().put("role","system").put("content",system)).put(new JSONObject().put("role","user").put("content",content));
            JSONObject body=new JSONObject().put("model",model).put("messages",messages).put("max_completion_tokens",3500).put("response_format",new JSONObject().put("type","json_object"));
            JSONObject candidate=null;
            for(int attempt=0;attempt<2;attempt++){
            local=(HttpURLConnection)new URL("https://api.openai.com/v1/chat/completions").openConnection();local.setConnectTimeout(15000);local.setReadTimeout(60000);local.setRequestMethod("POST");local.setRequestProperty("Authorization","Bearer "+secret);local.setRequestProperty("Content-Type","application/json");local.setDoOutput(true);
            synchronized(this){if(token!=revision){local.disconnect();return;}connection=local;}
            try(OutputStream out=local.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}
            int code=local.getResponseCode();if(code!=200)throw apiFailure(local,"Reading API",code);
            ByteArrayOutputStream response=new ByteArrayOutputStream();try(InputStream in=local.getInputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(response.size()>1500000)throw new IOException("Reply too large");response.write(buf,0,n);}}
            JSONObject envelope=new JSONObject(response.toString("UTF-8"));String reply=envelope.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
                try{JSONObject parsed=new JSONObject(reply);if(ImageDrawing.required(parsed))generateDrawing(parsed,secret,token);candidate=ResponseValidator.validate(parsed);break;}
                catch(JSONException invalid){if(attempt==1)throw new IOException("The model did not return a usable drawing. Notebook > Retry reply.");messages.put(new JSONObject().put("role","assistant").put("content",reply));messages.put(new JSONObject().put("role","user").put("content","Correct the previous JSON: "+invalid.getMessage()+". Read the original handwriting again and return faithful recognized_user_text and correct intent. For a drawing request return image_prompt describing the requested subject/scene and empty text, not a description, promise or local sketch name. For numeric charts return actual data in visuals. For greetings and other questions return the requested answer. Preserve the reply language."));}
                finally{local.disconnect();if(connection==local)connection=null;}

            }
            if(candidate==null)throw new IOException("No usable drawing returned");
            final JSONObject result=candidate;
            ui.post(()->{if(token!=revision||!visible)return;busy=false;paper.invalidate();answered=revision;try{renderResponse(result);replyState.replied(inputSnapshot);selection=null;}catch(Exception e){queued.clear();pendingBoard=null;toast(e instanceof IllegalArgumentException?e.getMessage():"The AI reply could not be drawn. Notebook > Retry reply.");status("Invalid reply · Notebook → Retry reply");}});
        }catch(Exception e){final String reason=e instanceof java.net.SocketTimeoutException?"Connection timed out":e instanceof IOException?e.getMessage():"Could not read the model reply";ui.post(()->{if(token==revision&&visible){busy=false;paper.invalidate();answered=revision;new AlertDialog.Builder(this).setTitle("API request failed").setMessage(reason).setPositiveButton("Close",null).show();status(reason+" · Notebook → Retry reply");}});}finally{if(!bitmap.isRecycled())bitmap.recycle();if(newestInk!=null&&!newestInk.isRecycled())newestInk.recycle();if(local!=null)local.disconnect();if(connection==local)connection=null;}});
    }

    IOException apiFailure(HttpURLConnection c,String service,int code){String body="";try{InputStream stream=c.getErrorStream();if(stream!=null)try(InputStream in=stream;ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buffer=new byte[1024];int n;while(out.size()<8192&&(n=in.read(buffer,0,Math.min(buffer.length,8192-out.size())))!=-1)out.write(buffer,0,n);body=out.toString("UTF-8");}}catch(Exception ignored){}return new IOException(ApiFailure.describe(service,code,body));}
    void generateDrawing(JSONObject result,String secret,int token)throws Exception{
        if(token!=revision)throw new IOException("Drawing cancelled");
        JSONObject body=ImageDrawing.payload(result,prefs.getString("imageModel",ImageDrawing.DEFAULT_MODEL));result.put("intent","draw");
        HttpURLConnection imageConnection=(HttpURLConnection)new URL("https://api.openai.com/v1/images/generations").openConnection();imageConnection.setConnectTimeout(15000);imageConnection.setReadTimeout(150000);imageConnection.setRequestMethod("POST");imageConnection.setRequestProperty("Authorization","Bearer "+secret);imageConnection.setRequestProperty("Content-Type","application/json");imageConnection.setDoOutput(true);
        synchronized(this){if(token!=revision){imageConnection.disconnect();throw new IOException("Drawing cancelled");}connection=imageConnection;}
        try{
            try(OutputStream out=imageConnection.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}
            int code=imageConnection.getResponseCode();if(code!=200)throw apiFailure(imageConnection,"Image API",code);
            ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream in=imageConnection.getInputStream()){byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1){if(token!=revision)throw new IOException("Drawing cancelled");if(bytes.size()+n>16000000)throw new IOException("Generated image too large");bytes.write(buffer,0,n);}}
            JSONObject response=new JSONObject(bytes.toString("UTF-8"));String encoded=response.getJSONArray("data").getJSONObject(0).getString("b64_json");byte[] imageBytes=Base64.decode(encoded,Base64.DEFAULT);
            BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(imageBytes,0,imageBytes.length,options);if(options.outWidth<1||options.outHeight<1||options.outWidth>4096||options.outHeight>4096)throw new IOException("Invalid generated image dimensions");options.inSampleSize=1;while(Math.max(options.outWidth,options.outHeight)/options.inSampleSize>640)options.inSampleSize*=2;options.inJustDecodeBounds=false;
            Bitmap image=BitmapFactory.decodeByteArray(imageBytes,0,imageBytes.length,options);if(image==null)throw new IOException("Generated image could not be decoded");
            PenScene scene;try{int[] pixels=new int[image.getWidth()*image.getHeight()];image.getPixels(pixels,0,image.getWidth(),0,0,image.getWidth(),image.getHeight());try{scene=RasterInk.trace(pixels,image.getWidth(),image.getHeight());}catch(IllegalArgumentException e){throw new IOException("The generated drawing could not be converted to pen strokes. Please retry.");}}finally{image.recycle();}
            if(token!=revision)throw new IOException("Drawing cancelled");JSONArray paths=new JSONArray();for(Ink.Stroke stroke:scene.ink){JSONArray points=new JSONArray();for(float[] p:stroke.points)points.put(new JSONArray(new float[]{p[0],p[1]}));paths.put(points);}
            result.put("visuals",new JSONArray().put(new JSONObject().put("kind","generated").put("paths",paths)));if(!DrawingIntent.wantsExplanation(result.optString("recognized_user_text","")))result.put("text","");
        }finally{imageConnection.disconnect();if(connection==imageConnection)connection=null;}
    }
    boolean isBoardMove(){
        if(gamePage!=page||gameBounds==null||strokes.isEmpty())return false;
        Ink.Stroke last=strokes.get(strokes.size()-1);if(last.ai)return false;
        float[] b=Ink.bounds(Collections.singletonList(last));
        return b[0]>=gameBounds[0]-8&&b[2]<=gameBounds[0]+gameBounds[2]+8&&b[1]>=gameBounds[1]-8&&b[3]<=gameBounds[1]+gameBounds[3]+8;
    }
    boolean applyGesture(Ink.Stroke stroke){
        if(stroke==null)return false;
        float[] b=Ink.bounds(Collections.singletonList(stroke));
        if(gamePage==page&&gameBounds!=null&&b[0]<gameBounds[0]+gameBounds[2]&&b[2]>gameBounds[0]&&b[1]<gameBounds[1]+gameBounds[3]&&b[3]>gameBounds[1])return false;
        PenGesture.Kind kind=PenGesture.detect(stroke,strokes);if(kind==PenGesture.Kind.NONE)return false;
        gestureUndo=new ArrayList<>(strokes);gestureUndo.remove(stroke);gesturePage=page;strokes.remove(stroke);
        if(kind==PenGesture.Kind.SCRATCH){for(int i=1;i<stroke.points.size();i++){float[] a=stroke.points.get(i-1),z=stroke.points.get(i);Ink.erase(strokes,a[0],a[1],z[0],z[1],10);}replyState.settled();selection=null;paper.invalidate();saveSoon();return true;}
        selection=b;paper.invalidate();saveSoon();return false;
    }
    Bitmap selectionSnapshot(){
        float x=Math.max(0,selection[0]-6),y=Math.max(0,selection[1]-6);int w=Math.max(100,(int)Math.ceil(selection[2]-x+6)),h=Math.max(80,(int)Math.ceil(selection[3]-y+6));
        Bitmap image=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(image);c.drawColor(Color.WHITE);c.translate(-x,-y);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);for(Ink.Stroke stroke:strokes)drawStroke(c,stroke,p);return image;
    }
    JSONObject turnJson(MemoryBook.Turn t)throws JSONException{return new JSONObject().put("user",t.user).put("answer",t.answer).put("language",t.language).put("page",t.page).put("complete",t.complete);}
    void finishMemory(boolean complete){
        if(pendingTurn==null)return;MemoryBook.Turn t=new MemoryBook.Turn(pendingTurn.user,pendingTurn.answer,pendingTurn.language,pendingTurn.page,complete);pendingTurn=null;
        memory.accept(t,complete?pendingSummary:"");pendingSummary="";
        try{JSONArray recent=new JSONArray();for(MemoryBook.Turn item:memory.recent)recent.put(turnJson(item));writeAtomic("conversation.json",new JSONObject().put("summary",memory.summary).put("language",memory.language).put("recent",recent).toString());writeAtomic("turn-"+System.currentTimeMillis()+".json",turnJson(t).toString());}catch(Exception e){toast("Conversation memory could not be saved");}
    }
    void loadMemory(){try{JSONObject o=new JSONObject(readFile("conversation.json"));memory.summary=MemoryBook.limit(o.optString("summary",""),5000);memory.language=o.optString("language","it");JSONArray a=o.optJSONArray("recent");if(a!=null)for(int i=Math.max(0,a.length()-8);i<a.length();i++){JSONObject t=a.getJSONObject(i);memory.recent.add(new MemoryBook.Turn(t.optString("user"),t.optString("answer"),t.optString("language"),t.optInt("page",1),t.optBoolean("complete",true)));}}catch(Exception ignored){}}
    void saveGame(){try{JSONObject o=new JSONObject().put("board",gameBoard).put("human",String.valueOf(gameHuman)).put("page",gamePage);if(gameBounds!=null)o.put("bounds",new JSONArray(gameBounds));writeAtomic("game.json",o.toString());}catch(Exception e){toast("Game could not be saved");}}
    void loadGame(){try{JSONObject o=new JSONObject(readFile("game.json"));gameBoard=TicTacToe.normalized(o.getString("board"));gameHuman=o.optString("human","X").charAt(0);gamePage=o.optInt("page",-1);JSONArray a=o.getJSONArray("bounds");gameBounds=new float[]{(float)a.getDouble(0),(float)a.getDouble(1),(float)a.getDouble(2),(float)a.getDouble(3)};}catch(Exception ignored){gameBoard="";gameBounds=null;}}
    static final String GAME_PROMPT="TIC TAC TOE / TRIS: Detect when the user draws a 3x3 grid with X/O, asks to play tris or tic tac toe, or continues a game. Return optional game:{board:'X...O....',human:'X',new_game:false,create_grid:false,confidence:0.98,x:100,y:100,w:450,h:450}. board is exactly 9 row-major cells, X O or dot for empty. Read all 9 cells from the FULL PAGE image, including existing AI marks. Never invent, relocate or skip a mark. x,y,w,h describe the outer board rectangle in FULL PAGE 1000-wide image coordinates. confidence measures certainty of all cells AND grid bounds. If confidence below 0.9 ask the user to clarify, omit game. Never choose the AI move: the app computes it. X always moves first; human defaults to X unless user chooses O. create_grid true only when asked to start a game and no grid exists, with an empty board. new_game true only for an explicit restart or a clearly separate new blank grid. For every game response, including setup, ALWAYS return text as an empty string. The app alone supplies one short sentence at the end for win, loss or draw. During play only the computed X/O move appears on the existing grid. Never explain whose turn it is or narrate a move. For an existing game, new X/O marks require the game object, never a conversational text response. Do not add game visuals or describe a move before it is validated. Do not interpret X/O marks as pen gestures. If a previous game state is supplied all its occupied cells must still match the image.";
    void renderGame(JSONObject game,PageFlow flow)throws Exception{
        if(game.optDouble("confidence",0)<.9)throw new IllegalArgumentException("The grid is unclear. Please make X and O easier to read.");
        String board=TicTacToe.normalized(game.optString("board",""));char human=game.optString("human","X").toUpperCase(Locale.ROOT).charAt(0);if(human!='X'&&human!='O')throw new IllegalArgumentException("Use X or O for tris");
        boolean create=game.optBoolean("create_grid",false),restart=game.optBoolean("new_game",false)||gamePage!=page||gameBounds==null;
        if(create){if(!board.equals("........."))throw new IllegalArgumentException("A new grid must be empty");restart=true;PageFlow.Slot slot=flow.place(360,true);float side=360*slot.scale;gameBounds=new float[]{(1000-side)/2,slot.y,side,side};queued.addAll(TicTacToe.grid(gameBounds[0],slot.y,side,side).ink);}
        else {float x=(float)game.optDouble("x",0),y=(float)game.optDouble("y",0),w=(float)game.optDouble("w",0),h=(float)game.optDouble("h",0);if(!Float.isFinite(x+y+w+h)||x<0||y<0||w<150||h<150||x+w>985||y+h>pageLimit()-38)throw new IllegalArgumentException("Please draw the grid fully inside the page margins");if(!restart){if(human!=gameHuman||!TicTacToe.follows(gameBoard,board,human))throw new IllegalArgumentException("I could not confirm your new move. Please check the grid; occupied cells must stay unchanged.");}if(!restart){float[] old=gameBounds;if(Math.abs(x-old[0])>w*.15f||Math.abs(y-old[1])>h*.15f||Math.abs(w-old[2])>w*.2f||Math.abs(h-old[3])>h*.2f)throw new IllegalArgumentException("I could not locate the same grid. Please make its lines clearer.");x=old[0];y=old[1];w=old[2];h=old[3];}gameBounds=new float[]{x,y,w,h};flow.cursor=Math.max(flow.cursor,y+h+20);}
        gameHuman=human;gamePage=page;int move=TicTacToe.move(board,human);
        if(move>=0){char ai=TicTacToe.other(human);queued.addAll(TicTacToe.mark(move,ai,gameBounds[0],gameBounds[1],gameBounds[2],gameBounds[3]).ink);char[] updated=board.toCharArray();updated[move]=ai;pendingBoard=new String(updated);}else pendingBoard=board;

        // A game with no AI move still commits its validated board and grid.
        if(queued.isEmpty()){gameBoard=pendingBoard;pendingBoard=null;saveGame();}
    }
    static class Printed {String text;float x,y,size;Printed(String t,float a,float b,float s){text=t;x=a;y=b;size=s;}}
    ArrayList<Printed> printed=new ArrayList<>();
    void renderResponse(JSONObject result) throws Exception {
        queued.clear();warning="";letterSerial=0;if(result.optString("intent","").equals("annotation")){saveSoon();return;}
        String text=MemoryBook.limit(result.optString("text",""),1600);
        PageFlow flow=new PageFlow(pageLimit(),strokes.isEmpty()?34:bottom()+20);
        JSONObject game=result.optJSONObject("game");
        if(game!=null){renderGame(game,flow);String state=pendingBoard==null?gameBoard:pendingBoard;text=TicTacToe.caption(state,gameHuman,result.optString("language",memory.language));}
        else if(isBoardMove()){throw new IllegalArgumentException("I could not read the next move. Please make the mark clearer.");}
        if(!text.trim().isEmpty())enqueueText(text,flow,prefs.getInt("textSize",36));
        JSONArray visuals=result.optJSONArray("visuals");if(game==null&&visuals!=null){if(visuals.length()>3)throw new JSONException("Too many visuals");for(int i=0;i<visuals.length();i++){JSONObject visual=visuals.getJSONObject(i);PenScene scene=Visuals.read(visual);enqueueScene(scene,flow,visual);}}
        if(queued.isEmpty()){if(game!=null)return;throw new JSONException("Empty reply");}
        for(int i=0;i<queued.size();i++)queued.set(i,Ink.resample(queued.get(i),2));
        if(!result.optBoolean("offline_demo",false)){pendingTurn=new MemoryBook.Turn(result.optString("recognized_user_text","[handwritten request]"),text,result.optString("language",memory.language),page,false);pendingSummary=result.optString("memory_update","");}
        animating=true;queueIndex=pointIndex=0;partial=null;status("AI is writing.");ui.post(tick);
    }
    void enqueueText(String text,PageFlow flow,float size){
        if(Ink.needsShapedText(text)){int start=queued.size();layoutText(text,0,0,900,size);placeBlock(start,flow,false);return;}
        StringBuilder line=new StringBuilder();
        for(String paragraph:normalPunctuation(text).split("\\n",-1)){
            for(String word:paragraph.trim().split("\\s+")){if(word.isEmpty())continue;if(line.length()>0&&inkTextWidth(line+" "+word,size)>895){enqueueLine(line.toString(),flow,size);line.setLength(0);}if(line.length()>0)line.append(' ');line.append(word);}
            if(line.length()>0){enqueueLine(line.toString(),flow,size);line.setLength(0);}
        }
    }
    void enqueueLine(String line,PageFlow flow,float size){int start=queued.size();layoutText(line,0,0,900,size);placeBlock(start,flow,false);}
    void enqueueScene(PenScene scene,PageFlow flow,JSONObject spec){
        int start=queued.size();queued.addAll(scene.ink);for(PenScene.Label l:scene.labels){float size=l.size;float measured=inkTextWidth(l.text,size);if(measured>l.width*2)size*=.8f;layoutText(l.text,l.x,l.y,l.width,size);}boolean annotated=spec.optString("kind","").equals("chart")||spec.optString("kind","").equals("flow")||!scene.labels.isEmpty();boolean large=spec.optBoolean("_large_requested",false),small=spec.optBoolean("_small_requested",false);placeBlock(start,flow,true,DrawingSize.width(annotated,large,small),DrawingSize.height(annotated,large,small));
    }
    void placeBlock(int start,PageFlow flow,boolean picture){placeBlock(start,flow,picture,900,480);}
    void placeBlock(int start,PageFlow flow,boolean picture,float maxWidth,float maxHeight){
        if(start==queued.size())return;List<Ink.Stroke> local=new ArrayList<>(queued.subList(start,queued.size()));queued.subList(start,queued.size()).clear();float[] b=Ink.bounds(local);
        float w=Math.max(1,b[2]-b[0]),h=Math.max(1,b[3]-b[1]),base=Math.min(1,maxWidth/w);if(picture)base=Math.min(base,maxHeight/h);
        PageFlow.Slot slot=flow.place(h*base,picture);float factor=base*slot.scale,x=picture?(1000-w*factor)/2:50;
        for(Ink.Stroke source:local){Ink.Stroke t=new Ink.Stroke(true);t.width=source.width;t.pencil=source.pencil;for(float[] p:source.points)t.add(x+(p[0]-b[0])*factor,slot.y+(p[1]-b[1])*factor,p[2]);queued.add(t);}
    }
    static class Letter {
        List<Ink.Stroke> strokes;
        float scale,left,width;
        String fallback;
    }
    Letter letter(int cp,float size){
        Letter g=new Letter();String ch=new String(Character.toChars(cp));
        g.strokes=fontStyle()==0?personal.get(ch):null;g.scale=size;
        String normalized=Normalizer.normalize(ch,Normalizer.Form.NFD);
        if(g.strokes==null){
            String base=normalized.substring(0,Character.charCount(normalized.codePointAt(0)));
            g.strokes=fontStyle()==0?personal.get(base):null;
            if(g.strokes==null){g.strokes=selectedAlphabet().get(base);if(g.strokes==null)g.strokes=selectedAlphabet().get(base.toLowerCase(Locale.ROOT));g.scale=size*1.35f;}
            if(g.strokes!=null&&normalized.codePointCount(0,normalized.length())>1){
                g.strokes=new ArrayList<>(g.strokes);float[] b=Ink.bounds(g.strokes);float cx=(b[0]+b[2])*.5f,top=b[1],bottom=b[3];int accent=normalized.codePointAt(Character.charCount(normalized.codePointAt(0)));
                Ink.Stroke mark=new Ink.Stroke(true);
                if(accent==0x308){mark.add(cx-.1f,top-.13f,1).add(cx-.09f,top-.13f,1);g.strokes.add(mark);mark=new Ink.Stroke(true);mark.add(cx+.1f,top-.13f,1).add(cx+.11f,top-.13f,1);}
                else if(accent==0x327)mark.add(cx,bottom+.03f,1).add(cx+.07f,bottom+.1f,1).add(cx-.04f,bottom+.15f,1);
                else if(accent==0x302)mark.add(cx-.13f,top-.04f,1).add(cx,top-.18f,1).add(cx+.13f,top-.04f,1);
                else if(accent==0x300)mark.add(cx+.08f,top-.04f,1).add(cx-.08f,top-.17f,1);
                else mark.add(cx-.08f,top-.04f,1).add(cx+.08f,top-.17f,1);
                g.strokes.add(mark);
            }
        }
        if(g.strokes!=null){g.left=Ink.bounds(g.strokes)[0];g.width=Ink.glyphAdvance(g.strokes,g.scale,size);}
        else {g.fallback=ch;android.text.TextPaint p=new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG);p.setTypeface(Typeface.create("cursive",Typeface.NORMAL));p.setTextSize(size*1.35f);g.width=Math.max(size*.35f,p.measureText(ch))+size*.2f;}
        return g;
    }
    float inkTextWidth(String word,float size){float width=0;for(int cp:word.codePoints().toArray())width+=Character.isWhitespace(cp)?size*.55f:letter(cp,size).width;return width;}
    String normalPunctuation(String text){return text.replace('\u2018','\'').replace('\u2019','\'').replace('\u201c','"').replace('\u201d','"').replace('\u2013','-').replace('\u2014','-').replace("\u2026","...");}
    float layoutText(String raw,float left,float top,float width,float size){
        String text=normalPunctuation(raw);
        boolean shaped=Ink.needsShapedText(text);
        if(shaped)return layoutShaped(text,left,top,width,size);
        float x=left,y=top;
        for(String word:text.split("(?<=\\s)|(?=\\s)")){
            if(word.equals("\n")){x=left;y+=size*1.75f;continue;}
            if(!word.trim().isEmpty()&&x>left&&x+inkTextWidth(word,size)>left+width){x=left;y+=size*1.75f;}
            for(int cp:word.codePoints().toArray()){
                if(cp=='\n'){x=left;y+=size*1.75f;continue;}
                if(Character.isWhitespace(cp)){x+=size*.55f;continue;}
                // Decorative emoji must not switch the entire paragraph's handwriting engine.
                if(cp>0xffff&&Character.getType(cp)==Character.OTHER_SYMBOL)continue;
                Letter g=letter(cp,size);if(x>left&&x+g.width>left+width){x=left;y+=size*1.75f;}

                if(g.strokes!=null){int seed=++letterSerial*1103515245+cp*12345;float stretch=1+((seed>>>8)&255)/255f*.028f-.014f,slant=(((seed>>>16)&255)/255f-.5f)*.035f,baseline=(((seed>>>1)&127)/127f-.5f)*size*.045f;float[] box=Ink.bounds(g.strokes);for(Ink.Stroke stroke:g.strokes){Ink.Stroke t=new Ink.Stroke(true);t.width=HandwritingStyles.weight(fontStyle())-.05f+((seed>>>12)&7)*.025f;for(float[] pt:stroke.points){float gx=(pt[0]-g.left)*g.scale*stretch+(pt[1]-box[1])*g.scale*slant;t.add(x+gx,y+pt[1]*g.scale+baseline,pt[2]);}queued.add(t);}}
                else outlineSymbol(g.fallback,x,y,size);
                x+=g.width;
            }
        }
        return y+size*1.5f;
    }
    void outlineSymbol(String text,float x,float y,float size){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setTypeface(Typeface.create("cursive",Typeface.NORMAL));p.setTextSize(size*1.35f);Path path=new Path();p.getTextPath(text,0,text.length(),0,0,path);RectF b=new RectF();path.computeBounds(b,true);path.offset(x-b.left,y+size*.1f-b.top);traceOutline(path);
    }
    void traceOutline(Path path){PathMeasure pm=new PathMeasure(path,false);do{float length=pm.getLength();if(length>0){Ink.Stroke stroke=new Ink.Stroke(true);stroke.width=1.5f;float[] pos=new float[2];for(float d=0;d<length;d+=2){pm.getPosTan(d,pos,null);stroke.add(pos[0],pos[1],1);}pm.getPosTan(length,pos,null);stroke.add(pos[0],pos[1],1);queued.add(stroke);}}while(pm.nextContour());}
    float layoutShaped(String text,float left,float top,float width,float size){
        android.text.TextPaint paint=new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG);paint.setTypeface(Typeface.create("cursive",Typeface.NORMAL));paint.setTextSize(size*1.35f);
        android.text.StaticLayout lines=android.text.StaticLayout.Builder.obtain(text,0,text.length(),paint,Math.max(20,(int)width)).setIncludePad(false).setLineSpacing(size*.2f,1).build();
        for(int i=0;i<lines.getLineCount();i++){int a=lines.getLineStart(i),b=lines.getLineEnd(i);String line=text.substring(a,b).replace("\n","");Path path=new Path();paint.getTextPath(line,0,line.length(),left+lines.getLineLeft(i),top+lines.getLineBaseline(i),path);traceOutline(path);}
        return top+lines.getHeight();
    }
    void animateFrame(){if(!animating||!visible)return;int budget=prefs.getInt("speed",3)==3?35:prefs.getInt("speed",3)==2?15:6;
        while(budget-->0&&queueIndex<queued.size()){Ink.Stroke source=queued.get(queueIndex);if(partial==null){if(!source.points.isEmpty()&&source.bottom()>pageLimit()-35){float shift=source.points.get(0)[1]>=pageLimit()?pageLimit():source.points.get(0)[1]-45;freshPage();if(pendingBoard!=null&&gameBounds!=null&&gameBounds[1]>=shift){gameBounds[1]-=shift;gamePage=page;}for(int j=queueIndex;j<queued.size();j++)for(float[] p:queued.get(j).points)p[1]-=shift;}partial=new Ink.Stroke(true);partial.width=source.width;partial.pencil=source.pencil;}if(pointIndex<source.points.size()){float[] p=source.points.get(pointIndex++);partial.add(p[0],p[1],p[2]);}if(pointIndex>=source.points.size()){paper.commitAiStroke(partial);strokes.add(partial);partial=null;pointIndex=0;queueIndex++;}}
        paper.present(true);if(queueIndex<queued.size())ui.postDelayed(tick,60);else{animating=false;partial=null;queued.clear();finishMemory(true);if(pendingBoard!=null){gameBoard=pendingBoard;pendingBoard=null;saveGame();}savePage();status("Your turn · page "+page+warning);}}
    void demo(){cancelPending();try{JSONObject r=new JSONObject("{\"offline_demo\":true,\"text\":\"Hello Davide! Smooth pen drawings and a chart calculated from actual values.\",\"visuals\":[{\"kind\":\"sketch\",\"subject\":\"cat\"},{\"kind\":\"chart\",\"type\":\"bar\",\"title\":\"Illustrative example\",\"categories\":[\"A\",\"B\",\"C\"],\"series\":[{\"values\":[12,28,19]}]}]}");renderResponse(r);answered=revision;}catch(Exception e){toast("Could not draw demo");}}
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);if(paper!=null){if(focus)paper.post(()->paper.startNative());else paper.stopNative();}}
    @Override protected void onPause(){super.onPause();if(paper!=null)paper.stopNative();visible=false;cancelPending();answered=revision;savePage();}
    @Override protected void onResume(){super.onResume();visible=true;if(paper!=null)paper.post(()->paper.startNative());if(replyState.pending()&&!paused)schedule();}
    @Override protected void onDestroy(){ui.removeCallbacksAndMessages(null);worker.shutdownNow();pageWriter.shutdown();if(paper!=null)paper.dispose();super.onDestroy();}
}
