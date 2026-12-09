package com.davide.inkcompanion;

/** Keep document edits distinct from cancellation of an asynchronous request. */
final class ReplyState {
    private long edit=0,completed=0;
    void written(){edit++;}
    boolean pending(){return edit>completed;}
    long snapshot(){return edit;}
    void replied(long snapshot){completed=Math.max(completed,snapshot);}
    void settled(){completed=edit;}
}
