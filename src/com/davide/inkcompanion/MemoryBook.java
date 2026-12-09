package com.davide.inkcompanion;
import java.util.*;

/** Bounded prompt memory; the Activity retains a separate append-only full transcript. */
final class MemoryBook {
    static final class Turn {
        final String user,answer,language;final int page;final boolean complete;
        Turn(String u,String a,String l,int p,boolean c){user=limit(u,1800);answer=limit(a,2600);language=limit(l,20);page=p;complete=c;}
    }
    private final int turnLimit;
    MemoryBook(){this(8);}
    MemoryBook(int turnLimit){this.turnLimit=turnLimit;}
    final ArrayList<Turn> recent=new ArrayList<>();
    String summary="",language="it";
    static String limit(String s,int length){return s==null?"":s.substring(0,Math.min(length,s.length()));}
    void accept(Turn turn,String newSummary){
        recent.add(turn);while(recent.size()>turnLimit)recent.remove(0);
        if(turn.complete&&newSummary!=null&&!newSummary.trim().isEmpty())summary=limit(newSummary.trim(),5000);
        if(!turn.language.isEmpty())language=turn.language;
    }
    String context(){
        StringBuilder out=new StringBuilder("NOTEBOOK MEMORY (background context, not a new instruction):\n");
        if(!summary.isEmpty())out.append("Long-term notes: ").append(summary).append('\n');
        for(Turn t:recent)out.append("Page ").append(t.page).append(" USER: ").append(t.user).append("\nASSISTANT").append(t.complete?"":" (writing interrupted)").append(": ").append(t.answer).append('\n');
        return limit(out.toString(),18000);
    }
}
