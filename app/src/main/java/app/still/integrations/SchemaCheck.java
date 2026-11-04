package app.still.integrations;
import org.json.*;
import java.util.*;
/** Strict subset used by Simplify's own schemas. Unsupported schema constructs fail closed. */
public final class SchemaCheck {
    public static void validate(JSONObject schema,Object value)throws JSONException{validate(schema,value,0);}
    private static void validate(JSONObject s,Object value,int depth)throws JSONException{
        Iterator<String> keywords=s.keys();while(keywords.hasNext())if(!Set.of("type","properties","required","additionalProperties","enum","minimum","maximum","maxItems","items","description","$schema","title").contains(keywords.next()))throw new IllegalArgumentException("Schema construct is not supported by this validator");
        if(depth>20)throw new IllegalArgumentException("Arguments are too deeply nested");String type=s.getString("type");boolean valid=switch(type){case "object"->value instanceof JSONObject;case "array"->value instanceof JSONArray;case "string"->value instanceof String;case "boolean"->value instanceof Boolean;case "number"->value instanceof Number&&Double.isFinite(((Number)value).doubleValue());case "integer"->value instanceof Number&&Double.isFinite(((Number)value).doubleValue())&&((Number)value).doubleValue()==Math.rint(((Number)value).doubleValue());default->false;};
        if(!valid)throw new IllegalArgumentException("Argument type does not match schema");
        if(s.has("enum")){boolean found=false;JSONArray values=s.getJSONArray("enum");for(int i=0;i<values.length();i++)if(values.get(i).equals(value))found=true;if(!found)throw new IllegalArgumentException("Unknown enumerated argument");}
        if(value instanceof Number){double number=((Number)value).doubleValue();if(s.has("minimum")&&number<s.getDouble("minimum")||s.has("maximum")&&number>s.getDouble("maximum"))throw new IllegalArgumentException("Argument is out of range");}
        if(value instanceof String&&((String)value).length()>12000)throw new IllegalArgumentException("Argument text is too long");
        if(value instanceof JSONObject){JSONObject object=(JSONObject)value,properties=s.optJSONObject("properties");if(properties==null)properties=new JSONObject();JSONArray required=s.optJSONArray("required");if(required!=null)for(int i=0;i<required.length();i++)if(!object.has(required.getString(i)))throw new IllegalArgumentException("Required argument missing");Iterator<String> keys=object.keys();while(keys.hasNext()){String key=keys.next();if(!properties.has(key))throw new IllegalArgumentException("Unexpected argument");validate(properties.getJSONObject(key),object.get(key),depth+1);}}
        if(value instanceof JSONArray){JSONArray array=(JSONArray)value;if(array.length()>s.optInt("maxItems",1000))throw new IllegalArgumentException("Too many array entries");for(int i=0;i<array.length();i++)validate(s.getJSONObject("items"),array.get(i),depth+1);}
    }
}
