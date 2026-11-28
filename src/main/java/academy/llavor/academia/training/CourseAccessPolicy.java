package academy.llavor.academia.training;
import academy.llavor.academia.sso.SsoAuthorization;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.UUID;
/** Commercial authorization seam. Membership, academic role and technical credentials grant no acquisition. */
@ApplicationScoped
public class CourseAccessPolicy {
    public boolean acquired(SsoAuthorization human,UUID course,long publicationVersion){return false;}
    public void require(SsoAuthorization human,UUID course,long publicationVersion){if(!acquired(human,course,publicationVersion))throw new SecurityException("Course access required");}
}
