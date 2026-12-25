package forum.model;
public class Response { public boolean ok; public String message; public Object data; public Response(boolean ok,String message,Object data){this.ok=ok;this.message=message;this.data=data;} public static Response ok(Object d){return new Response(true,"OK",d);} public static Response error(String s){return new Response(false,s,null);} }
