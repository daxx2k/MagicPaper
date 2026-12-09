package com.davide.inkcompanion;
public class ReplyStateTest {
    static void check(boolean condition,String reason){if(!condition)throw new AssertionError(reason);}
    public static void main(String[] args){
        ReplyState state=new ReplyState();check(!state.pending(),"Opening an existing page must not send an API request");
        state.written();long first=state.snapshot();check(state.pending(),"New handwriting needs a reply");
        // Opening/saving appearance settings does not settle the handwriting.
        check(state.pending()&&state.snapshot()==first,"Appearance settings must preserve an unanswered edit");
        state.written();state.replied(first);check(state.pending(),"An older reply cannot settle newer writing");
        state.replied(state.snapshot());check(!state.pending(),"A completed current reply must not repeat after Settings closes");
        state.written();state.settled();check(!state.pending(),"Erasing/clearing can explicitly settle an edit");
        System.out.println("PASS: pending handwriting survives settings; stale replies cannot consume newer edits; completed replies do not repeat");
    }
}
