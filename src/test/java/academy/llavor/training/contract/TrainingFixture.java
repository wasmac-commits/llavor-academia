package academy.llavor.training.contract;
import jakarta.json.*;
import java.util.*;
import java.io.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
/** Test-only academic data. Never installed, migrated or packaged in a WAR. */
public final class TrainingFixture {
 public static final UUID PORTAL=UUID.fromString("11111111-1111-4111-8111-111111111111"),ACADEMY=UUID.fromString("22222222-2222-4222-8222-222222222222"),CLASSROOM=UUID.fromString("33333333-3333-4333-8333-333333333333");
 public static final UUID UNIT=id(1),COURSE=id(2),WELCOME=id(3),MODULE=id(4),LLPF=id(5),VIDEO=id(6),MATERIAL=id(7),INTRO=id(8),IMAGE=id(9);
 public static UUID id(int n){return UUID.fromString("abcdef01-0000-4000-8000-"+String.format("%012d",n));}
 public static byte[] image(String format){try{var out=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(2,2,BufferedImage.TYPE_INT_RGB),format,out);return out.toByteArray();}catch(IOException e){throw new IllegalStateException(e);}}
 public static JsonObject item(UUID id,UUID parent,String kind,String code,int order){
  var text=Json.createObjectBuilder().add("title",kind+" title").add("description",Set.of("UNIT","COURSE").contains(kind)?"Public description":"PRIVATE_BODY_CANARY").add("guide","PRIVATE_GUIDE_CANARY");
  if(kind.equals("LLPF"))text.add("practice",Json.createObjectBuilder().add("main","PRIVATE_PRACTICE_CANARY").add("secondary","Second practice"));
  var ca=Json.createObjectBuilder().add("title",kind+" valencià");if(kind.equals("LLPF"))ca.add("practice",Json.createObjectBuilder());
  var row=Json.createObjectBuilder().add("id",id.toString()).add("kind",kind).add("code",code).add("order",order).add("active",true).add("texts",Json.createObjectBuilder().add("es",text).add("ca-ES-valencia",ca));
  if(parent!=null)row.add("parentId",parent.toString());if(kind.equals("VIDEO"))row.add("optional",true).add("durationText","2–4 min");if(kind.equals("LLPF"))row.add("evaluable",true).add("evaluationReference","future");return row.build();
 }
 public static String publication(int schema,long version,boolean image){
  var unit=Json.createObjectBuilder(item(UNIT,null,"UNIT","uf001",0));if(image)unit.add("imageId",IMAGE.toString()).add("imageDigest",TrainingJson.sha(image("png")));
  var rows=Json.createArrayBuilder().add(unit).add(item(COURSE,UNIT,"COURSE","uf001-c001",0)).add(item(WELCOME,COURSE,"MODULE","m000",0)).add(item(MODULE,COURSE,"MODULE","m001",1)).add(item(LLPF,MODULE,"LLPF","p001",0)).add(item(VIDEO,LLPF,"VIDEO","v001",0)).add(item(MATERIAL,LLPF,"MATERIAL","d001",0));
  if(schema==2)rows.add(item(INTRO,WELCOME,"VIDEO","v001",0));
  return Json.createObjectBuilder().add("schemaVersion",schema).add("catalogCode","training").add("courseId",COURSE.toString()).add("version",version).add("draftRevision",4).add("publishedAt","2026-11-20T00:00:00Z").add("baseLanguage","es").add("items",rows).build().toString();
 }
 public static TrainingBundle bundle(long revision,boolean image){String payload=publication(2,1,image);var course=TrainingBundle.Course.read(1,TrainingJson.sha(payload),payload);var images=image?Map.of(IMAGE,new TrainingBundle.Image(IMAGE,TrainingJson.sha(image("png")),"image/png",image("png"))):Map.<UUID,TrainingBundle.Image>of();return new TrainingBundle(PORTAL,ACADEMY,CLASSROOM,revision,List.of(course),images);}
}
