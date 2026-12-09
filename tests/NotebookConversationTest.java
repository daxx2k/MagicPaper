package com.davide.inkcompanion;
import org.json.*;
public class NotebookConversationTest {
 static void check(boolean value){if(!value)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  NotebookConversation conversation=new NotebookConversation("[]");
  String state=conversation.remember("Mi chiamo Davide","Ciao Davide!");
  conversation=new NotebookConversation(state);
  JSONArray messages=conversation.messages();
  check(messages.length()==2);
  check(messages.getJSONObject(0).getString("role").equals("user"));
  check(messages.getJSONObject(0).getString("content").equals("Mi chiamo Davide"));
  check(messages.getJSONObject(1).getString("content").equals("Ciao Davide!"));
  state=conversation.remember("Play Twenty Questions", "Think of something. 1. Is it alive?");
  for(int i=2;i<=20;i++){
   conversation=new NotebookConversation(state);
   state=conversation.remember(i%2==0?"Yes":"No",i+". Question "+i+"?");
  }
  messages=new NotebookConversation(state).messages();
  check(messages.length()==42);
  check(messages.getJSONObject(2).getString("content").equals("Play Twenty Questions"));
  check(messages.getJSONObject(41).getString("content").equals("20. Question 20?"));
  for(int i=0;i<55;i++)state=conversation.remember("user "+i,"reply "+i);
  messages=new NotebookConversation(state).messages();
  check(messages.length()==100);
  check(messages.getJSONObject(0).getString("content").equals("user 5"));
  check(messages.getJSONObject(99).getString("content").equals("reply 54"));
  conversation.remember("","Could you rewrite that?");
  check(conversation.messages().getJSONObject(98).getString("content").equals("[Unclear handwriting]"));
  System.out.println("Conversation checks passed: restart, full Twenty Questions history, 50-turn bound and unreadable input.");
 }
}
