package academy.llavor.academia.training;
import academy.llavor.academia.sso.TrainingHttpClient;
import academy.llavor.academia.sso.browser.HumanSession;
import academy.llavor.academia.i18n.web.AcademyLanguageBean;
import academy.llavor.training.contract.TrainingJson;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.*;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
@Named @RequestScoped
public class TrainingCatalogBean {
    @Inject TrainingOfferService offers;@Inject TrainingHttpClient exchange;@Inject AcademyLanguageBean language;
    private UUID unit,course,lesson;private TrainingOfferService.Offer offer;private TrainingOfferService.CoursePage page;private TrainingOfferService.Lesson content;private boolean failed,denied;
    private FacesContext faces(){return FacesContext.getCurrentInstance();}
    private HttpServletRequest request(){return (HttpServletRequest)faces().getExternalContext().getRequest();}
    private HumanSession human(){var session=request().getSession(false);if(session==null||!(session.getAttribute(HumanSession.ATTRIBUTE) instanceof HumanSession human))throw new SecurityException();return human;}
    private UUID parameter(String name){String value=request().getParameter(name);return value==null?null:TrainingJson.uuid(value);}
    @PostConstruct public void init(){
        try{var human=human();unit=parameter("unit");course=parameter("course");lesson=parameter("llpf");String tag=language.getLanguageTag();offer=offers.offer(human.authorization(),tag);
            if(unit!=null&&offer.units().stream().noneMatch(u->u.id().equals(unit.toString())))throw new SecurityException();
            if(course!=null){page=offers.course(human.authorization(),course,tag);if(unit!=null&&!page.course().unitId().equals(unit.toString()))throw new SecurityException();}
            if(lesson!=null){if(course==null)throw new SecurityException();content=offers.lesson(human.authorization(),course,lesson,tag);}
        }catch(SecurityException|IllegalArgumentException rejection){denied=true;faces().getExternalContext().setResponseStatus(403);}
        catch(RuntimeException unavailable){failed=true;faces().getExternalContext().setResponseStatus(503);}
    }
    public void refresh()throws java.io.IOException{
        var human=human();String token=request().getParameter("trainingCsrf");if(!"POST".equals(request().getMethod())||token==null||!MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),human.csrf().getBytes(StandardCharsets.UTF_8)))throw new SecurityException();
        try{exchange.refresh(human.authorization());faces().getExternalContext().getFlash().setKeepMessages(true);faces().addMessage(null,new FacesMessage(language.getText().get("academy.training.updated")));faces().getExternalContext().redirect(request().getContextPath()+"/training.xhtml");faces().responseComplete();}
        catch(RuntimeException unavailable){faces().addMessage(null,new FacesMessage(FacesMessage.SEVERITY_ERROR,language.getText().get("academy.training.sync_failed"),null));}
    }
    public boolean isFailed(){return failed;}public boolean isDenied(){return denied;}public boolean isShowUnits(){return unit==null&&course==null;}
    public boolean isSyncEnabled(){return exchange.enabled();}public String getCsrf(){return human().csrf();}
    public List<TrainingOfferService.UnitCard> getUnits(){return offer==null?List.of():offer.units();}
    public List<TrainingOfferService.CourseCard> getCourses(){return offer==null?List.of():offer.courses().stream().filter(c->unit==null||c.unitId().equals(unit.toString())).toList();}
    public TrainingOfferService.CoursePage getPage(){return page;}public TrainingOfferService.Lesson getContent(){return content;}
    public String imageUrl(String id){return id==null||id.isEmpty()?"":"/training/image?id="+TrainingJson.uuid(id);}
}
