package academy.llavor.academia.training;
import academy.llavor.academia.provisioning.config.ExpectedInstallationIdentity;
import academy.llavor.academia.sso.SsoAuthorization;
import academy.llavor.training.contract.*;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
@ApplicationScoped @Transactional(Transactional.TxType.REQUIRES_NEW)
public class LocalTrainingService {
    @Inject LocalTrainingRepository repository;@Inject ExpectedInstallationIdentity pin;
    private Long classroom(SsoAuthorization grant,boolean write){
        if(grant==null)throw new SecurityException();var own=repository.identity(write);pin.require(own.getInstanceId());
        if(!own.getInstanceId().equals(grant.academyId())||!own.getPortalInstanceId().equals(grant.portalId()))throw new SecurityException();
        return repository.classroom(grant.portalId(),grant.academyId(),grant.classroomId()).getId();
    }
    public boolean install(SsoAuthorization grant,String payload,String digest){
        var bundle=TrainingBundle.decode(payload,digest);bundle.requireScope(grant.portalId(),grant.academyId(),grant.classroomId());Long classroom=classroom(grant,true);var head=repository.head(classroom,true);
        if(head!=null){
            if(bundle.revision()<head.revision())throw TrainingJson.invalid();
            if(bundle.revision()==head.revision()){if(!digest.equals(head.manifest().digest())||!payload.equals(head.manifest().payload()))throw TrainingJson.invalid();return false;}
        }
        // Entire bundle and provenance are checked before any managed state changes.
        for(var course:bundle.courses())for(var known:repository.known(bundle.portal(),course))known.require(bundle.portal(),course);
        for(var course:bundle.courses())if(repository.known(bundle.portal(),course).isEmpty())repository.persist(new LocalTrainingPublication(bundle.portal(),course));
        var manifest=new LocalTrainingManifest(classroom,bundle.revision(),payload,digest);repository.persist(manifest);repository.flush();
        if(head==null){head=new LocalTrainingHead(classroom);head.install(manifest);repository.persist(head);}else head.install(manifest);
        repository.flush();return true;
    }
    public TrainingBundle snapshot(SsoAuthorization grant){
        Long classroom=classroom(grant,false);var head=repository.head(classroom,false);if(head==null)return null;
        var manifest=head.manifest();if(!classroom.equals(manifest.classroom())||head.revision()!=manifest.revision())throw new SecurityException();
        var bundle=TrainingBundle.decode(manifest.payload(),manifest.digest());bundle.requireScope(grant.portalId(),grant.academyId(),grant.classroomId());return bundle;
    }
}
