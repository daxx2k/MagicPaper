package com.davide.inkcompanion;
import org.json.*;
final class ApiFailure {
 static String safe(String raw){if(raw==null)return "";return MemoryBook.limit(raw.replaceAll("(?i)sk-[A-Za-z0-9_.*-]+","[redacted key]").replaceAll("(?i)Bearer\\s+[^\\s\"']+","Bearer [redacted]").replaceAll("[\\r\\n]+"," "),420);}
 static String describe(String service,int status,String body){String code="",message="";try{JSONObject error=new JSONObject(body).optJSONObject("error");if(error!=null){code=error.optString("code","");message=error.optString("message","");}}catch(Exception ignored){}
  String detail=safe(message),tag=safe(code);String prefix=service+" (HTTP "+status+(tag.isEmpty()?"":", "+tag)+"): ";
  if(!detail.isEmpty())return prefix+detail;
  return prefix+(status==401?"Authentication was not accepted. Check the key and endpoint permissions.":status==403?"Access denied. Check model permissions and organization verification.":status==429?"API limit or credit reached.":status==400||status==404?"Request or model unavailable. Check the configured model.":"The API request failed. Please retry.");
 }
}
