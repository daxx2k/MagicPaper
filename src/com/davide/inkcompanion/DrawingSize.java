package com.davide.inkcompanion;
/** Drawings are compact unless the user explicitly requested a larger drawing. */
final class DrawingSize {
 static float width(boolean annotated,boolean large,boolean small){return large?900:small?annotated?600:300:annotated?820:420;}
 static float height(boolean annotated,boolean large,boolean small){return large?480:small?annotated?300:180:annotated?400:260;}
 static float scale(float w,float h,boolean annotated,boolean large,boolean small){return Math.min(1,Math.min(width(annotated,large,small)/Math.max(1,w),height(annotated,large,small)/Math.max(1,h)));}
}
