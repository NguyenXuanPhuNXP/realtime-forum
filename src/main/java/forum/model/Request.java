package forum.model;
import java.util.Map;
public class Request { public String type; public String token; public Map<String,Object> data; public Request(){} public Request(String type,String token,Map<String,Object> data){this.type=type;this.token=token;this.data=data;} }
