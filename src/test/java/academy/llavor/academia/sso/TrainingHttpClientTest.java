package academy.llavor.academia.sso;
import academy.llavor.academia.training.LocalTrainingService;
import academy.llavor.training.contract.*;
import org.junit.jupiter.api.*;
import java.net.*;
import java.net.http.*;
import java.time.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static academy.llavor.training.contract.TrainingFixture.*;
class TrainingHttpClientTest {
 TrainingHttpClient client;HttpClient http;HttpResponse<byte[]> response;SsoAuthorization human;HttpRequest sent;
 @BeforeEach @SuppressWarnings("unchecked") void setup(){client=new TrainingHttpClient();client.configuration=mock(SsoConfiguration.class);client.credentials=mock(SsoCredentialProvider.class);client.transport=mock(JdkSsoHttpTransport.class);client.local=mock(LocalTrainingService.class);http=mock(HttpClient.class);response=mock(HttpResponse.class);human=new SsoAuthorization(id(60),PORTAL,7,ACADEMY,CLASSROOM,Instant.now(),Instant.now().plusSeconds(600),"Test");when(client.configuration.loadEnabled(CLASSROOM)).thenReturn(new SsoSettings(ACADEMY,PORTAL,CLASSROOM,URI.create("https://portal.example.test/llavor-portal"),"S01",Duration.ofSeconds(2),Duration.ofSeconds(3)));when(client.credentials.load(ACADEMY,"S01")).thenAnswer(i->new SsoCredential(SsoConfigurationTest.SECRET));when(client.transport.client(any())).thenReturn(http);when(http.sendAsync(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any())).thenAnswer(i->{sent=i.getArgument(0);return CompletableFuture.completedFuture(response);});}
 void reply(int status,String payload,String hash){when(response.statusCode()).thenReturn(status);when(response.body()).thenReturn(payload.getBytes(StandardCharsets.UTF_8));when(response.headers()).thenReturn(HttpHeaders.of(Map.of("Content-Type",List.of("application/json; charset=UTF-8"),"X-Llavor-Training-Sha256",List.of(hash)),(k,v)->true));}
 @Test void disabledNeverContactsPortalOrLoadsTechnicalCredential(){assertThrows(SecurityException.class,()->client.refresh(human));verifyNoInteractions(client.credentials,client.configuration,client.transport,client.local);}
 @Test void explicitRefreshUsesExistingS01AndScopedPostBeforeInstallingLocally(){client.enabled=()->true;String payload=bundle(1,true).encode();reply(200,payload,TrainingJson.sha(payload));client.refresh(human);assertEquals("/llavor-portal/internal/v1/sso/training/catalog",sent.uri().getPath());assertEquals("POST",sent.method());assertEquals("S01",sent.headers().firstValue("X-Llavor-Sso-Key-Id").orElseThrow());assertEquals(ACADEMY.toString(),sent.headers().firstValue("X-Llavor-Academy-Id").orElseThrow());verify(client.local).install(human,payload,TrainingJson.sha(payload));}
 @Test void corruptionForeignScopeRedirectAndUnavailableRemoteNeverReachInstaller(){client.enabled=()->true;String good=bundle(1,false).encode();for(int status:List.of(302,400,401,403,500,503)){reply(status,good,TrainingJson.sha(good));assertThrows(RuntimeException.class,()->client.refresh(human));}reply(200,good,"0".repeat(64));assertThrows(RuntimeException.class,()->client.refresh(human));String foreign=good.replace(CLASSROOM.toString(),id(90).toString());reply(200,foreign,TrainingJson.sha(foreign));assertThrows(SecurityException.class,()->client.refresh(human));verifyNoInteractions(client.local);}
}
