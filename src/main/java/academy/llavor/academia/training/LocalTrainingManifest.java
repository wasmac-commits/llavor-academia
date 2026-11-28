package academy.llavor.academia.training;
import jakarta.persistence.*;
import java.time.*;
@Entity @Cacheable(false) @Table(name="training_local_manifests",uniqueConstraints=@UniqueConstraint(columnNames={"local_classroom_id","revision"}))
public class LocalTrainingManifest {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="local_classroom_id",nullable=false,updatable=false) private Long classroom;
    @Column(nullable=false,updatable=false) private long revision;
    @Lob @Column(nullable=false,updatable=false,columnDefinition="LONGTEXT") private String payload;
    @Column(nullable=false,updatable=false,length=64) private String digest;
    @Column(name="installed_at",nullable=false,updatable=false) private LocalDateTime at;
    protected LocalTrainingManifest(){}
    public LocalTrainingManifest(Long classroom,long revision,String payload,String digest){this.classroom=classroom;this.revision=revision;this.payload=payload;this.digest=digest;at=LocalDateTime.now(ZoneOffset.UTC);}
    @PreUpdate @PreRemove private void immutable(){throw new IllegalStateException("Installed manifests are immutable");}
    public Long id(){return id;}public Long classroom(){return classroom;}public long revision(){return revision;}public String payload(){return payload;}public String digest(){return digest;}
}
