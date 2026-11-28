package academy.llavor.academia.training;
import jakarta.persistence.*;
@Entity @Cacheable(false) @Table(name="training_local_heads")
public class LocalTrainingHead {
    @Id @Column(name="local_classroom_id") private Long classroom;
    @Column(nullable=false) private long revision=-1;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="manifest_id") private LocalTrainingManifest manifest;
    @Version private long version;
    protected LocalTrainingHead(){}
    public LocalTrainingHead(Long classroom){this.classroom=classroom;}
    public long revision(){return revision;}public LocalTrainingManifest manifest(){return manifest;}
    public void install(LocalTrainingManifest manifest){if(!classroom.equals(manifest.classroom())||manifest.revision()<=revision)throw new IllegalArgumentException("Invalid manifest transition");this.manifest=manifest;revision=manifest.revision();}
}
