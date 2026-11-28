package academy.llavor.academia.training;
import academy.llavor.academia.installation.entity.AcademyInstance;
import academy.llavor.academia.classroom.entity.LocalClassroom;
import academy.llavor.training.contract.TrainingBundle;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.*;
import jakarta.transaction.Transactional;
import java.util.*;
@ApplicationScoped @Transactional(Transactional.TxType.MANDATORY)
public class LocalTrainingRepository {
    @PersistenceContext(unitName="LlavorAcademiaPU") EntityManager em;
    public AcademyInstance identity(boolean write){var lock=write?LockModeType.PESSIMISTIC_WRITE:LockModeType.PESSIMISTIC_READ;var row=em.find(AcademyInstance.class,1L,lock);if(row==null)throw new SecurityException();em.refresh(row,lock);return row;}
    public LocalClassroom classroom(UUID portal,UUID academy,UUID classroom){return em.createQuery("SELECT c FROM LocalClassroom c WHERE c.portalInstanceId=:portal AND c.technicalAcademyId=:academy AND c.portalClassroomId=:classroom",LocalClassroom.class).setParameter("portal",portal).setParameter("academy",academy).setParameter("classroom",classroom).setLockMode(LockModeType.PESSIMISTIC_READ).getResultStream().findFirst().orElseThrow(SecurityException::new);}
    public LocalTrainingHead head(Long classroom,boolean write){
        Number count=(Number)em.createNativeQuery("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name IN ('training_local_heads','training_local_manifests','training_local_publications')").getSingleResult();if(count.intValue()!=3)throw new IllegalStateException("Training schema unavailable");
        var lock=write?LockModeType.PESSIMISTIC_WRITE:LockModeType.PESSIMISTIC_READ;var row=em.find(LocalTrainingHead.class,classroom,lock);if(row!=null)em.refresh(row,lock);return row;
    }
    public List<LocalTrainingPublication> known(UUID portal,TrainingBundle.Course course){return em.createQuery("SELECT p FROM LocalTrainingPublication p WHERE p.portal=:portal AND (p.publicationId=:id OR (p.course=:course AND p.publicationVersion=:version))",LocalTrainingPublication.class).setParameter("portal",portal.toString()).setParameter("id",course.publicationId()).setParameter("course",course.publication().courseId().toString()).setParameter("version",course.publication().version()).setLockMode(LockModeType.PESSIMISTIC_READ).getResultList();}
    public void persist(Object row){em.persist(row);}public void flush(){em.flush();}
}
