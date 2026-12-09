package com.davide.inkcompanion;
import org.json.*;
/** Reuses the bounded notebook memory and serializes it with the page checkpoint. */
public final class NotebookConversation {
 private final MemoryBook book=new MemoryBook(50);
 public NotebookConversation(String state){
  try{
   JSONArray items=new JSONArray(state);
   for(int i=0;i<items.length();i++){
    JSONObject item=items.getJSONObject(i);
    book.accept(new MemoryBook.Turn(item.getString("user"),item.getString("reply"),"",0,true),"");
   }
  }catch(JSONException ignored){}
 }
 public JSONArray messages()throws JSONException{
  JSONArray result=new JSONArray();
  for(MemoryBook.Turn turn:book.recent){
   result.put(new JSONObject().put("role","user").put("content",turn.user));
   result.put(new JSONObject().put("role","assistant").put("content",turn.answer));
  }
  return result;
 }
 public String remember(String user,String reply)throws JSONException{
  book.accept(new MemoryBook.Turn(user.trim().isEmpty()?"[Unclear handwriting]":user,reply,"",0,true),"");
  JSONArray result=new JSONArray();
  for(MemoryBook.Turn turn:book.recent)result.put(new JSONObject().put("user",turn.user).put("reply",turn.answer));
  return result.toString();
 }
}
