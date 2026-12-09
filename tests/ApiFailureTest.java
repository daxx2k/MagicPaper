package com.davide.inkcompanion;
public class ApiFailureTest {
 static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
 public static void main(String[] args){
  String permission=ApiFailure.describe("Image API",401,"{\"error\":{\"code\":\"insufficient_permissions\",\"message\":\"Missing scopes: api.images.write\"}}");check(permission.contains("401")&&permission.contains("api.images.write"),"Actual endpoint-permission cause retained");check(!permission.contains("Invalid API key"),"401 must not always blame the key");
  String invalid=ApiFailure.describe("Image API",401,"{\"error\":{\"code\":\"invalid_api_key\",\"message\":\"Incorrect key: sk-proj-fakeSecret123\"}}");check(!invalid.contains("fakeSecret123")&&invalid.contains("invalid_api_key"),"Secret redacted but useful error code kept");
  check(!ApiFailure.safe("Authorization: Bearer pretendToken123").contains("pretendToken123"),"Bearer value redacted");
  String verification=ApiFailure.describe("Image API",403,"{\"error\":{\"message\":\"Your organization must be verified to use this model\"}}");check(verification.contains("must be verified"),"Verification guidance retained");
  check(ApiFailure.describe("Image API",500,"<html>upstream failure</html>").contains("500"),"Non-JSON errors retain status with safe fallback");
  System.out.println("API error tests passed: endpoint permissions, verification, HTTP status and secret redaction");
 }
}
