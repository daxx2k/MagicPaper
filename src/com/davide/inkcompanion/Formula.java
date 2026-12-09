package com.davide.inkcompanion;

/** Small numeric grammar. No scripting engine, filesystem or arbitrary method execution. */
final class Formula {
    final String source;int index;double x;
    Formula(String source){if(source==null||source.length()>160)throw new IllegalArgumentException("Invalid formula");this.source=NotebookMath.plain(source.toLowerCase(java.util.Locale.ROOT));}
    double value(double x){this.x=x;index=0;double result=sum();space();if(index!=source.length())throw new IllegalArgumentException("Unsupported formula");return result;}
    void space(){while(index<source.length()&&Character.isWhitespace(source.charAt(index)))index++;}
    boolean take(char c){space();if(index<source.length()&&source.charAt(index)==c){index++;return true;}return false;}
    double sum(){double v=product();while(true){if(take('+'))v+=product();else if(take('-'))v-=product();else return v;}}
    double product(){double v=unary();while(true){if(take('*'))v*=unary();else if(take('/'))v/=unary();else return v;}}
    double unary(){if(take('+'))return unary();if(take('-'))return -unary();return power();}
    double power(){double v=atom();if(take('^'))v=Math.pow(v,unary());return v;}
    double atom(){
        if(take('(')){double v=sum();if(!take(')'))throw new IllegalArgumentException("Missing closing parenthesis");return v;}
        space();int start=index;
        if(index<source.length()&&(Character.isDigit(source.charAt(index))||source.charAt(index)=='.')){
            while(index<source.length()&&(Character.isDigit(source.charAt(index))||source.charAt(index)=='.'))index++;
            if(index<source.length()&&source.charAt(index)=='e'){index++;if(index<source.length()&&(source.charAt(index)=='+'||source.charAt(index)=='-'))index++;while(index<source.length()&&Character.isDigit(source.charAt(index)))index++;}
            return Double.parseDouble(source.substring(start,index));
        }
        while(index<source.length()&&Character.isLetter(source.charAt(index)))index++;
        String name=source.substring(start,index);if(name.equals("x"))return x;if(name.equals("pi"))return Math.PI;if(name.equals("e"))return Math.E;
        if(name.isEmpty()||!take('('))throw new IllegalArgumentException("Unsupported formula token");double a=sum();if(!take(')'))throw new IllegalArgumentException("Missing closing parenthesis");
        switch(name){case "sin":return Math.sin(a);case "cos":return Math.cos(a);case "tan":return Math.tan(a);case "sqrt":return Math.sqrt(a);case "abs":return Math.abs(a);case "exp":return Math.exp(a);case "log":case "ln":return Math.log(a);default:throw new IllegalArgumentException("Unsupported function: "+name);}
    }
}
