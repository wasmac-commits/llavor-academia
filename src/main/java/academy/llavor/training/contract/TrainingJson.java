package academy.llavor.training.contract;

import jakarta.json.*;
import jakarta.json.stream.JsonParser;
import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.security.*;
import java.util.*;

/** Wire contract shared verbatim by the two independent WARs. No credentials or persistence. */
public final class TrainingJson {
    private TrainingJson(){}
    public static String sha(byte[] bytes){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
    public static String sha(String text){return sha(text.getBytes(StandardCharsets.UTF_8));}
    public static UUID uuid(String text){UUID id=UUID.fromString(text);if(!id.toString().equals(text)||id.equals(new UUID(0,0)))throw invalid();return id;}
    public static String digest(String text){if(text==null||!text.matches("[0-9a-f]{64}"))throw invalid();return text;}
    public static IllegalArgumentException invalid(){return new IllegalArgumentException("Invalid training catalog");}
    public static JsonObject object(String text,int limit){
        if(text==null||text.isEmpty()||text.charAt(0)=='\ufeff'||text.length()>limit||!StandardCharsets.UTF_8.newEncoder().canEncode(text)||text.getBytes(StandardCharsets.UTF_8).length>limit)throw invalid();
        record Frame(boolean object,Set<String> keys){}
        Deque<Frame> frames=new ArrayDeque<>();int roots=0,tokens=0;
        // Reject duplicates and multiple roots before JsonReader materializes them.
        try(var parser=Json.createParser(new StringReader(text))){
            while(parser.hasNext()){
                if(++tokens>500000)throw invalid();
                var event=parser.next();
                switch(event){
                    case START_OBJECT,START_ARRAY -> {if(frames.isEmpty()&&++roots!=1)throw invalid();if(frames.size()>=16)throw invalid();frames.push(new Frame(event==JsonParser.Event.START_OBJECT,new HashSet<>()));}
                    case END_OBJECT,END_ARRAY -> {if(frames.isEmpty())throw invalid();frames.pop();}
                    case KEY_NAME -> {if(frames.isEmpty()||!frames.peek().object()||!frames.peek().keys().add(parser.getString()))throw invalid();}
                    default -> {if(frames.isEmpty())throw invalid();}
                }
            }
        }
        if(roots!=1||!frames.isEmpty())throw invalid();
        try(var reader=Json.createReader(new StringReader(text))){return reader.readObject();}
    }
    public static JsonObject object(byte[] bytes,String digest,int limit){
        if(bytes==null||bytes.length>limit||!sha(bytes).equals(digest(digest)))throw invalid();
        try{return object(StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString(),limit);}catch(CharacterCodingException e){throw invalid();}
    }
    public static void keys(JsonObject object,Set<String> required,Set<String> optional){if(!object.keySet().containsAll(required)||!object.keySet().stream().allMatch(k->required.contains(k)||optional.contains(k)))throw invalid();}
    public static long number(JsonObject object,String key,long min){long value=object.getJsonNumber(key).longValueExact();if(value<min)throw invalid();return value;}
    public static String text(JsonObject object,String key,int max,boolean required){
        if(!object.containsKey(key)){if(required)throw invalid();return "";}String value=object.getString(key);if(value.length()>max||(required&&value.isBlank()))throw invalid();return value;
    }
}
