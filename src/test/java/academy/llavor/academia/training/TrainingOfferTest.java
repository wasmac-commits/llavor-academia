package academy.llavor.academia.training;
import academy.llavor.academia.sso.SsoAuthorization;
import academy.llavor.training.contract.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static academy.llavor.training.contract.TrainingFixture.*;
class TrainingOfferTest {
 private SsoAuthorization human(){return new SsoAuthorization(id(90),PORTAL,7,ACADEMY,CLASSROOM,java.time.Instant.now(),java.time.Instant.now().plusSeconds(600),"Test");}
 @Test void lockedDtoContainsOnlyPublicOfferAndNoPedagogicalCanaries(){var service=new TrainingOfferService();service.local=mock(LocalTrainingService.class);service.access=new CourseAccessPolicy();var human=human();when(service.local.snapshot(human)).thenReturn(bundle(1,true));var offer=service.offer(human,"ca-ES-valencia");assertEquals("COURSE valencià",offer.courses().getFirst().title());var page=service.course(human,COURSE,"es");assertEquals(2,page.modules().size());assertTrue(page.modules().getFirst().welcome());assertTrue(page.modules().stream().allMatch(m->m.lessons().isEmpty()&&m.videos().isEmpty()&&!m.accessible()));assertFalse(page.toString().contains("CANARY"));assertFalse(offer.toString().contains("CANARY"));assertThrows(SecurityException.class,()->service.lesson(human,COURSE,LLPF,"es"));assertThrows(SecurityException.class,()->service.course(human,id(90),"es"));assertNotNull(service.image(human,IMAGE));assertThrows(SecurityException.class,()->service.image(human,id(91)));}
 @Test void futureRealEntitlementSeamControlsLessonAndIntroductoryContent(){var service=new TrainingOfferService();service.local=mock(LocalTrainingService.class);service.access=mock(CourseAccessPolicy.class);var human=human();when(service.local.snapshot(human)).thenReturn(bundle(1,false));when(service.access.acquired(human,COURSE,1)).thenReturn(true);var page=service.course(human,COURSE,"es");assertEquals(1,page.modules().getFirst().videos().size());var lesson=service.lesson(human,COURSE,LLPF,"ca-ES-valencia");verify(service.access).require(human,COURSE,1);assertEquals("PRIVATE_PRACTICE_CANARY",lesson.practiceMain());assertEquals(1,lesson.videos().size());assertEquals(1,lesson.materials().size());assertTrue(lesson.evaluable());}
}
