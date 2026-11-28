package academy.llavor.training.contract;

import jakarta.json.*;
import java.time.Instant;
import java.util.*;
import static academy.llavor.training.contract.TrainingJson.*;

/** Immutable validated publication. Never bind this complete object to an unauthorized human view. */
public record TrainingPublication(int schema,UUID courseId,long version,Map<UUID,Item> items) {
    public TrainingPublication {items=Collections.unmodifiableMap(new LinkedHashMap<>(items));}
    public record Item(UUID id,UUID parent,String kind,String code,int order,boolean active,UUID imageId,String imageDigest,JsonObject json){
        public String text(String language,String field){
            JsonObject texts=json.getJsonObject("texts"),base=texts.getJsonObject("es"),chosen=texts.getJsonObject(language);
            String value=chosen==null?"":chosen.getString(field,"");return value.isBlank()?base.getString(field,""):value;
        }
        public String practice(String language,String field){
            JsonObject texts=json.getJsonObject("texts"),base=texts.getJsonObject("es").getJsonObject("practice"),chosen=texts.getJsonObject(language);
            JsonObject practice=chosen==null?null:chosen.getJsonObject("practice");String value=practice==null?"":practice.getString(field,"");return value.isBlank()?(base==null?"":base.getString(field,"")):value;
        }
    }
    public Item course(){return items.get(courseId);}
    public Item unit(){return items.get(course().parent());}
    public List<Item> children(UUID parent){return items.values().stream().filter(i->parent.equals(i.parent())).sorted(Comparator.comparing(Item::kind).thenComparingInt(Item::order)).toList();}
    public boolean visible(Item item){for(Item current=item;current!=null;current=items.get(current.parent()))if(!current.active())return false;return true;}
    public static TrainingPublication decode(String payload,String digest){
        if(!sha(payload).equals(digest(digest)))throw invalid();JsonObject root=object(payload,4*1024*1024);
        keys(root,Set.of("schemaVersion","catalogCode","courseId","version","draftRevision","publishedAt","baseLanguage","items"),Set.of());
        int schema=Math.toIntExact(number(root,"schemaVersion",1));if(schema!=1&&schema!=2||!root.getString("catalogCode").equals("training")||!root.getString("baseLanguage").equals("es"))throw invalid();
        UUID course=uuid(root.getString("courseId"));long version=number(root,"version",1);number(root,"draftRevision",0);
        Instant at=Instant.parse(root.getString("publishedAt"));if(at.isBefore(Instant.EPOCH)||at.isAfter(Instant.now().plusSeconds(300)))throw invalid();
        JsonArray rows=root.getJsonArray("items");if(rows.isEmpty()||rows.size()>5000)throw invalid();Map<UUID,Item> items=new LinkedHashMap<>();
        for(var value:rows){
            JsonObject row=value.asJsonObject();keys(row,Set.of("id","kind","code","order","active","texts"),Set.of("parentId","imageId","imageDigest","optional","durationText","evaluable","evaluationReference"));
            UUID id=uuid(row.getString("id")),parent=row.containsKey("parentId")?uuid(row.getString("parentId")):null;String kind=row.getString("kind"),code=row.getString("code");
            if(!Set.of("UNIT","COURSE","MODULE","LLPF","VIDEO","MATERIAL").contains(kind)||!code.matches("[a-z0-9][a-z0-9_.-]{0,79}"))throw invalid();
            int order=Math.toIntExact(number(row,"order",0));boolean active=row.getBoolean("active");UUID image=row.containsKey("imageId")?uuid(row.getString("imageId")):null;
            String imageDigest=image==null?null:digest(row.getString("imageDigest"));if(image==null&&row.containsKey("imageDigest")||image!=null&&!Set.of("UNIT","COURSE").contains(kind))throw invalid();
            if(kind.equals("VIDEO")){row.getBoolean("optional");text(row,"durationText",120,false);}else if(row.containsKey("optional")||row.containsKey("durationText"))throw invalid();
            if(kind.equals("LLPF")){boolean evaluable=row.getBoolean("evaluable");if(!evaluable&&row.containsKey("evaluationReference"))throw invalid();text(row,"evaluationReference",190,false);}else if(row.containsKey("evaluable")||row.containsKey("evaluationReference"))throw invalid();
            JsonObject texts=row.getJsonObject("texts");if(!texts.containsKey("es")||texts.size()>100)throw invalid();
            for(var entry:texts.entrySet()){
                if(!entry.getKey().matches("[a-z]{2,8}(?:-[A-Za-z0-9]{1,8})*")||entry.getKey().length()>63)throw invalid();JsonObject t=entry.getValue().asJsonObject();
                keys(t,Set.of("title"),Set.of("subtitle","description","guide","practice"));text(t,"title",190,true);text(t,"subtitle",500,false);text(t,"description",20000,false);text(t,"guide",20000,false);
                if(kind.equals("LLPF")){JsonObject practice=t.getJsonObject("practice");if(practice==null)throw invalid();keys(practice,Set.of(),Set.of("main","secondary"));text(practice,"main",20000,false);text(practice,"secondary",20000,false);}else if(t.containsKey("practice"))throw invalid();
            }
            if(items.putIfAbsent(id,new Item(id,parent,kind,code,order,active,image,imageDigest,row))!=null)throw invalid();
        }
        Item c=items.get(course);if(c==null||!c.kind().equals("COURSE"))throw invalid();Item unit=items.get(c.parent());if(unit==null||!unit.kind().equals("UNIT")||unit.parent()!=null)throw invalid();
        if(items.values().stream().filter(i->i.kind().equals("UNIT")).count()!=1||items.values().stream().filter(i->i.kind().equals("COURSE")).count()!=1)throw invalid();
        Map<String,Set<Integer>> orders=new HashMap<>();Set<String> codes=new HashSet<>();boolean welcome=false;
        for(Item item:items.values()){
            if(item==unit)continue;Item parent=items.get(item.parent());if(parent==null)throw invalid();
            boolean valid=switch(item.kind()){
                case "COURSE"->parent==unit;case "MODULE"->parent==c;case "LLPF"->parent.kind().equals("MODULE");
                case "VIDEO"->parent.kind().equals("LLPF")||schema==2&&parent.kind().equals("MODULE")&&parent.order()==0;
                case "MATERIAL"->parent.kind().equals("LLPF");default->false;};if(!valid)throw invalid();
            String scope=item.parent()+":"+item.kind();if(!orders.computeIfAbsent(scope,k->new TreeSet<>()).add(item.order())||!codes.add(scope+":"+item.code()))throw invalid();
            if(item.kind().equals("MODULE")&&item.order()==0){welcome=true;if(c.active()&&!item.active())throw invalid();}
        }
        if(!welcome||c.active()&&!unit.active())throw invalid();
        for(var entry:orders.entrySet())if(!entry.getKey().endsWith(":COURSE")){int n=0;for(int order:entry.getValue())if(order!=n++)throw invalid();}
        return new TrainingPublication(schema,course,version,items);
    }
}
