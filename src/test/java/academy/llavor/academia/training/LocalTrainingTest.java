package academy.llavor.academia.training;
import academy.llavor.academia.installation.entity.AcademyInstance;
import academy.llavor.academia.classroom.entity.LocalClassroom;
import academy.llavor.academia.provisioning.config.ExpectedInstallationIdentity;
import academy.llavor.academia.sso.SsoAuthorization;
import academy.llavor.training.contract.*;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.*;
import java.time.Instant;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
import static academy.llavor.training.contract.TrainingFixture.*;
class LocalTrainingTest {
 LocalTrainingService service;LocalTrainingRepository repo;SsoAuthorization human;LocalTrainingHead head;List<LocalTrainingManifest> history=new ArrayList<>();List<LocalTrainingPublication> known=new ArrayList<>();
 @BeforeEach void setup(){service=new LocalTrainingService();repo=mock(LocalTrainingRepository.class);service.repository=repo;service.pin=mock(ExpectedInstallationIdentity.class);when(repo.identity(anyBoolean())).thenReturn(new AcademyInstance(ACADEMY,"TEST",PORTAL));var classroom=mock(LocalClassroom.class);when(classroom.getId()).thenReturn(1L);when(repo.classroom(PORTAL,ACADEMY,CLASSROOM)).thenReturn(classroom);when(repo.head(eq(1L),anyBoolean())).thenAnswer(i->head);when(repo.known(any(),any())).thenAnswer(i->List.copyOf(known));doAnswer(i->{Object row=i.getArgument(0);if(row instanceof LocalTrainingHead h)head=h;if(row instanceof LocalTrainingManifest m)history.add(m);if(row instanceof LocalTrainingPublication p)known.add(p);return null;}).when(repo).persist(any());human=new SsoAuthorization(id(70),PORTAL,7,ACADEMY,CLASSROOM,Instant.now(),Instant.now().plusSeconds(600),"Test");}
 boolean install(TrainingBundle bundle){String payload=bundle.encode();return service.install(human,payload,TrainingJson.sha(payload));}
 @Test void installIsIdempotentAndPreservesPreviousManifestsWithoutGrantingPurchases(){assertTrue(install(bundle(1,true)));assertFalse(install(bundle(1,true)));assertEquals(1,history.size());assertTrue(install(bundle(2,true)));assertEquals(2,history.size());assertEquals(1,known.size());assertEquals(2,service.snapshot(human).revision());assertEquals(Transactional.TxType.REQUIRES_NEW,LocalTrainingService.class.getAnnotation(Transactional.class).value());verify(repo,atLeastOnce()).identity(true);assertFalse(new CourseAccessPolicy().acquired(human,COURSE,1));}
 @Test void oldRevisionSameRevisionDifferentContentAndForeignScopeLeaveHeadUnchanged(){install(bundle(2,false));assertThrows(RuntimeException.class,()->install(bundle(1,false)));var empty=new TrainingBundle(PORTAL,ACADEMY,CLASSROOM,2,List.of(),Map.of());assertThrows(RuntimeException.class,()->install(empty));var foreign=new TrainingBundle(PORTAL,ACADEMY,id(99),3,List.of(),Map.of());assertThrows(SecurityException.class,()->install(foreign));assertEquals(2,head.revision());assertEquals(1,history.size());}
 @Test void corruptPublicationAndTransportDigestCannotReplaceLastValidCopy(){install(bundle(1,false));String payload=bundle(2,false).encode();assertThrows(RuntimeException.class,()->service.install(human,payload,"0".repeat(64)));String changed=publication(2,1,false).replace("PRIVATE_BODY_CANARY","CHANGED_PRIVATE_CANARY");var newCourse=TrainingBundle.Course.read(1,TrainingJson.sha(changed),changed);assertThrows(RuntimeException.class,()->install(new TrainingBundle(PORTAL,ACADEMY,CLASSROOM,2,List.of(newCourse),Map.of())));assertEquals(1,head.revision());assertEquals(1,history.size());}
 @Test void failureWhileStagingNeverAdvancesTheActiveHead(){install(bundle(1,false));doThrow(new IllegalStateException("storage")).when(repo).flush();assertThrows(IllegalStateException.class,()->install(bundle(2,false)));assertEquals(1,head.revision());}
 @Test void absenceIsEmptyAndWrongAcademyIdentityCannotReadLocalCatalog(){assertNull(service.snapshot(human));when(repo.identity(false)).thenReturn(new AcademyInstance(id(99),"OTHER",PORTAL));assertThrows(SecurityException.class,()->service.snapshot(human));}
}
