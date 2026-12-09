package com.davide.inkcompanion;
/** A delayed autosave must never overwrite a newer explicit page save. */
final class PageSaveOrder {
 private long revision;
 synchronized long next(){return ++revision;}
 synchronized boolean current(long token){return token==revision;}
}
