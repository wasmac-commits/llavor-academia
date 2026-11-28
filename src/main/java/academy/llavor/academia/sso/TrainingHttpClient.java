package academy.llavor.academia.sso;
import academy.llavor.academia.training.LocalTrainingService;
import academy.llavor.training.contract.*;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import java.net.URI;
import java.net.http.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;
import java.util.concurrent.*;
@ApplicationScoped @Transactional(Transactional.TxType.NOT_SUPPORTED)
public class TrainingHttpClient {
    @Inject SsoConfiguration configuration;@Inject SsoCredentialProvider credentials;@Inject JdkSsoHttpTransport transport;@Inject LocalTrainingService local;
    @Inject @ConfigProperty(name="llavor.training.exchange-enabled",defaultValue="false") jakarta.inject.Provider<Boolean> enabled;
    public boolean enabled(){return enabled!=null&&Boolean.TRUE.equals(enabled.get());}
    public boolean refresh(SsoAuthorization grant){
        if(!enabled()||grant==null)throw new SecurityException();var settings=configuration.loadEnabled(grant.classroomId());
        if(!settings.portalId().equals(grant.portalId())||!settings.academyId().equals(grant.academyId()))throw new SecurityException();
        String body=Json.createObjectBuilder().add("contractVersion",1).add("academyId",settings.academyId().toString()).add("classroomId",settings.classroomId().toString()).add("accessId",grant.accessId().toString()).build().toString();
        transport.validateEnvironment();String[] result=new String[2];
        try(var credential=credentials.load(settings.academyId(),settings.keyId())){credential.use(secret->{
            var request=HttpRequest.newBuilder(URI.create(settings.portalBaseUrl().toASCIIString()+"/internal/v1/sso/training/catalog")).timeout(settings.requestTimeout()).header("Content-Type","application/json; charset=UTF-8").header("Accept","application/json").header("Authorization","Bearer "+secret).header("X-Llavor-Sso-Key-Id",settings.keyId()).header("X-Llavor-Academy-Id",settings.academyId().toString()).POST(HttpRequest.BodyPublishers.ofString(body,StandardCharsets.UTF_8)).build();
            try(var http=transport.client(settings.connectTimeout())){
                var pending=http.sendAsync(request,info->new JdkSsoHttpTransport.LimitedBody(TrainingBundle.MAX_BYTES));
                try{
                    var response=pending.get(settings.requestTimeout().toMillis(),TimeUnit.MILLISECONDS);
                    var types=response.headers().allValues("Content-Type");var hashes=response.headers().allValues("X-Llavor-Training-Sha256");
                    if(response.statusCode()!=200||types.size()!=1||!types.getFirst().toLowerCase(Locale.ROOT).matches("application/json(?:\\s*;\\s*charset=utf-8)?")||hashes.size()!=1||response.headers().allValues("Content-Encoding").size()>1||!response.headers().firstValue("Content-Encoding").orElse("identity").equalsIgnoreCase("identity"))throw TrainingJson.invalid();
                    var bundle=TrainingBundle.decode(response.body(),hashes.getFirst());bundle.requireScope(settings.portalId(),settings.academyId(),settings.classroomId());
                    result[0]=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(response.body())).toString();result[1]=hashes.getFirst();return true;
                }catch(InterruptedException e){pending.cancel(true);Thread.currentThread().interrupt();throw new SsoClientFailure(SsoClientFailure.Code.REMOTE_UNAVAILABLE);}
                catch(ExecutionException|TimeoutException|CharacterCodingException e){pending.cancel(true);throw new SsoClientFailure(SsoClientFailure.Code.REMOTE_UNAVAILABLE);}
            }
        });}
        return local.install(grant,result[0],result[1]);
    }
}
