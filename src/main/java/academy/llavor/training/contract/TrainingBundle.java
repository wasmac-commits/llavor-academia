package academy.llavor.training.contract;

import jakarta.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.imageio.ImageIO;
import static academy.llavor.training.contract.TrainingJson.*;

/** One scoped, bounded manifest containing immutable publications and only their images. */
public record TrainingBundle(UUID portal,UUID academy,UUID classroom,long revision,List<Course> courses,Map<UUID,Image> images){
    public static final int MAX_BYTES=24*1024*1024;
    public TrainingBundle {Objects.requireNonNull(portal);Objects.requireNonNull(academy);Objects.requireNonNull(classroom);if(revision<0||courses.size()>64)throw invalid();courses=List.copyOf(courses);images=Map.copyOf(images);}
    public record Course(long publicationId,String digest,String payload,TrainingPublication publication){
        public Course {if(publicationId<1)throw invalid();}
        public static Course read(long id,String digest,String payload){return new Course(id,digest,payload,TrainingPublication.decode(payload,digest));}
    }
    public record Image(UUID id,String digest,String contentType,byte[] data){
        public Image {data=data.clone();}
        @Override public byte[] data(){return data.clone();}
    }
    public String encode(){
        long estimate=4096;for(Course c:courses){estimate+=2L*c.payload().getBytes(StandardCharsets.UTF_8).length+256;if(estimate>MAX_BYTES)throw invalid();}
        for(Image i:images.values()){estimate+=4L*((i.data.length+2L)/3L)+256;if(estimate>MAX_BYTES)throw invalid();}
        var rows=Json.createArrayBuilder();for(Course c:courses)rows.add(Json.createObjectBuilder().add("publicationId",Long.toString(c.publicationId())).add("digest",c.digest()).add("payload",c.payload()));
        var pictures=Json.createArrayBuilder();images.values().stream().sorted(Comparator.comparing(i->i.id().toString())).forEach(i->pictures.add(Json.createObjectBuilder().add("id",i.id().toString()).add("digest",i.digest()).add("contentType",i.contentType()).add("data",Base64.getEncoder().encodeToString(i.data()))));
        String result=Json.createObjectBuilder().add("contractVersion",1).add("portalId",portal.toString()).add("academyId",academy.toString()).add("classroomId",classroom.toString()).add("revision",revision).add("courses",rows).add("images",pictures).build().toString();
        if(result.getBytes(StandardCharsets.UTF_8).length>MAX_BYTES)throw invalid();return result;
    }
    public static TrainingBundle decode(String payload,String hash){return decode(payload.getBytes(StandardCharsets.UTF_8),hash);}
    public static TrainingBundle decode(byte[] bytes,String hash){
        JsonObject root=object(bytes,hash,MAX_BYTES);keys(root,Set.of("contractVersion","portalId","academyId","classroomId","revision","courses","images"),Set.of());
        if(number(root,"contractVersion",1)!=1)throw invalid();UUID portal=uuid(root.getString("portalId")),academy=uuid(root.getString("academyId")),classroom=uuid(root.getString("classroomId"));long revision=number(root,"revision",0);
        var rows=root.getJsonArray("courses");if(rows.size()>64)throw invalid();List<Course> courses=new ArrayList<>();Set<UUID> courseIds=new HashSet<>();Set<Long> publicationIds=new HashSet<>();Map<UUID,String> needed=new HashMap<>();
        for(var value:rows){
            JsonObject row=value.asJsonObject();keys(row,Set.of("publicationId","digest","payload"),Set.of());String id=row.getString("publicationId");if(!id.matches("[1-9][0-9]{0,18}"))throw invalid();
            Course course=Course.read(Long.parseLong(id),row.getString("digest"),row.getString("payload"));
            if(!courseIds.add(course.publication().courseId())||!publicationIds.add(course.publicationId())||!course.publication().course().active())throw invalid();courses.add(course);
            for(var item:course.publication().items().values())if(item.imageId()!=null){String previous=needed.putIfAbsent(item.imageId(),item.imageDigest());if(previous!=null&&!previous.equals(item.imageDigest()))throw invalid();}
        }
        var pictures=root.getJsonArray("images");if(pictures.size()!=needed.size()||pictures.size()>128)throw invalid();Map<UUID,Image> images=new HashMap<>();
        for(var value:pictures){
            JsonObject row=value.asJsonObject();keys(row,Set.of("id","digest","contentType","data"),Set.of());UUID id=uuid(row.getString("id"));String digest=digest(row.getString("digest")),type=row.getString("contentType"),data=row.getString("data");
            if(!digest.equals(needed.get(id))||data.length()>2796204)throw invalid();byte[] binary=Base64.getDecoder().decode(data);
            validateImage(binary,type,digest);if(images.putIfAbsent(id,new Image(id,digest,type,binary))!=null)throw invalid();
        }
        if(!images.keySet().equals(needed.keySet()))throw invalid();return new TrainingBundle(portal,academy,classroom,revision,courses,images);
    }
    public void requireScope(UUID expectedPortal,UUID expectedAcademy,UUID expectedClassroom){if(!portal.equals(expectedPortal)||!academy.equals(expectedAcademy)||!classroom.equals(expectedClassroom))throw new SecurityException("Training scope mismatch");}
    public static void validateImage(byte[] data,String type,String hash){
        if(data.length<8||data.length>2097152||!sha(data).equals(digest(hash))||!Set.of("image/png","image/jpeg").contains(type))throw invalid();
        try(var input=ImageIO.createImageInputStream(new ByteArrayInputStream(data))){
            var readers=ImageIO.getImageReaders(input);if(!readers.hasNext())throw invalid();var reader=readers.next();
            try{reader.setInput(input,true,true);String actual=reader.getFormatName().equalsIgnoreCase("PNG")?"image/png":reader.getFormatName().equalsIgnoreCase("JPEG")?"image/jpeg":"";
                int width=reader.getWidth(0),height=reader.getHeight(0);if(!actual.equals(type)||width<1||height<1||width>6000||height>6000||(long)width*height>16000000||reader.read(0)==null)throw invalid();
            }finally{reader.dispose();}
        }catch(IOException e){throw invalid();}
    }
}
