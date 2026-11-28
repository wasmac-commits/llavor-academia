package academy.llavor.academia.training;
import academy.llavor.academia.sso.SsoAuthorization;
import academy.llavor.training.contract.*;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.*;
/** Human DTO boundary. A locked offer never carries pedagogical bodies, guides or practice to JSF. */
@ApplicationScoped
public class TrainingOfferService {
    @Inject LocalTrainingService local;@Inject CourseAccessPolicy access;
    public record UnitCard(String id,String title,String description,String imageId){}
    public record CourseCard(String id,String unitId,String title,String description,String imageId,long version,boolean acquired){}
    public record LessonLink(String id,String title){}
    public record Resource(String kind,String title,String description,String guide,String duration,boolean optional){}
    public record ModuleCard(String id,int order,String title,String subtitle,boolean welcome,boolean accessible,List<LessonLink> lessons,List<Resource> videos){}
    public record CoursePage(CourseCard course,List<ModuleCard> modules){}
    public record Lesson(String title,String description,List<Resource> videos,List<Resource> materials,String practiceMain,String practiceSecondary,boolean evaluable){}
    public record Offer(List<UnitCard> units,List<CourseCard> courses,long revision){}
    private String picture(TrainingPublication.Item item){return item.imageId()==null?"":item.imageId().toString();}
    public Offer offer(SsoAuthorization human,String language){
        var bundle=local.snapshot(human);if(bundle==null)return new Offer(List.of(),List.of(),-1);
        Map<UUID,UnitCard> units=new LinkedHashMap<>();List<CourseCard> courses=new ArrayList<>();
        for(var row:bundle.courses()){var publication=row.publication();var unit=publication.unit();if(!publication.visible(publication.course()))continue;
            units.putIfAbsent(unit.id(),new UnitCard(unit.id().toString(),unit.text(language,"title"),unit.text(language,"description"),picture(unit)));courses.add(card(human,publication,language));}
        return new Offer(List.copyOf(units.values()),List.copyOf(courses),bundle.revision());
    }
    private CourseCard card(SsoAuthorization human,TrainingPublication publication,String language){var course=publication.course();return new CourseCard(course.id().toString(),course.parent().toString(),course.text(language,"title"),course.text(language,"description"),picture(course),publication.version(),access.acquired(human,course.id(),publication.version()));}
    private TrainingPublication publication(SsoAuthorization human,UUID course){var bundle=local.snapshot(human);if(bundle==null)throw new SecurityException();return bundle.courses().stream().map(TrainingBundle.Course::publication).filter(p->p.courseId().equals(course)&&p.visible(p.course())).findFirst().orElseThrow(SecurityException::new);}
    private Resource resource(TrainingPublication.Item item,String language){return new Resource(item.kind(),item.text(language,"title"),item.text(language,"description"),item.text(language,"guide"),item.json().getString("durationText",""),item.json().getBoolean("optional",false));}
    public CoursePage course(SsoAuthorization human,UUID id,String language){
        var publication=publication(human,id);var card=card(human,publication,language);List<ModuleCard> modules=new ArrayList<>();
        for(var module:publication.children(id))if(module.kind().equals("MODULE")&&publication.visible(module)){
            var children=card.acquired()?publication.children(module.id()).stream().filter(publication::visible).toList():List.<TrainingPublication.Item>of();
            var lessons=children.stream().filter(i->i.kind().equals("LLPF")).map(i->new LessonLink(i.id().toString(),i.text(language,"title"))).toList();
            var videos=children.stream().filter(i->i.kind().equals("VIDEO")).map(i->resource(i,language)).toList();
            modules.add(new ModuleCard(module.id().toString(),module.order(),module.text(language,"title"),module.text(language,"subtitle"),module.order()==0,card.acquired(),lessons,videos));
        }
        return new CoursePage(card,List.copyOf(modules));
    }
    public Lesson lesson(SsoAuthorization human,UUID course,UUID lesson,String language){
        var publication=publication(human,course);access.require(human,course,publication.version());var item=publication.items().get(lesson);
        if(item==null||!item.kind().equals("LLPF")||!publication.visible(item))throw new SecurityException();
        var children=publication.children(lesson).stream().filter(publication::visible).toList();
        return new Lesson(item.text(language,"title"),item.text(language,"description"),children.stream().filter(i->i.kind().equals("VIDEO")).map(i->resource(i,language)).toList(),children.stream().filter(i->i.kind().equals("MATERIAL")).map(i->resource(i,language)).toList(),item.practice(language,"main"),item.practice(language,"secondary"),item.json().getBoolean("evaluable",false));
    }
    public TrainingBundle.Image image(SsoAuthorization human,UUID id){var bundle=local.snapshot(human);if(bundle==null||!bundle.images().containsKey(id))throw new SecurityException();return bundle.images().get(id);}
}
