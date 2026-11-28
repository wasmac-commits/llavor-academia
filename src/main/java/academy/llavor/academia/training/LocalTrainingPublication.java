package academy.llavor.academia.training;
import academy.llavor.training.contract.*;
import jakarta.persistence.*;
import java.util.UUID;
@Entity @Cacheable(false) @Table(name="training_local_publications")
public class LocalTrainingPublication {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="portal_id",length=36,nullable=false,updatable=false) private String portal;
    @Column(name="course_id",length=36,nullable=false,updatable=false) private String course;
    @Column(name="publication_id",nullable=false,updatable=false) private long publicationId;
    @Column(name="publication_version",nullable=false,updatable=false) private long publicationVersion;
    @Column(length=64,nullable=false,updatable=false) private String digest;
    protected LocalTrainingPublication(){}
    public LocalTrainingPublication(UUID portal,TrainingBundle.Course course){this.portal=portal.toString();this.course=course.publication().courseId().toString();publicationId=course.publicationId();publicationVersion=course.publication().version();digest=course.digest();}
    public void require(UUID portal,TrainingBundle.Course course){if(!this.portal.equals(portal.toString())||!this.course.equals(course.publication().courseId().toString())||publicationId!=course.publicationId()||publicationVersion!=course.publication().version()||!digest.equals(course.digest()))throw TrainingJson.invalid();}
    @PreUpdate @PreRemove private void immutable(){throw new IllegalStateException("Installed publications are immutable");}
}
