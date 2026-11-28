package academy.llavor.academia.training;
import org.junit.jupiter.api.Test;
import jakarta.json.Json;
import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;
class TrainingViewSchemaTest {
 @Test void visibleLabelsBelongToExistingCentralI18nAndViewNeverBindsRawPublications()throws Exception{var path=Path.of("src/main/webapp/training.xhtml");var factory=DocumentBuilderFactory.newInstance();factory.setNamespaceAware(true);factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);var view=factory.newDocumentBuilder().parse(path.toFile());assertEquals(0,view.getElementsByTagName("iframe").getLength());String text=Files.readString(path);for(String forbidden:List.of(".payload",".json()",".publication()","escape=\"false\"","data-academy-panel"))assertFalse(text.contains(forbidden),forbidden);Set<String> keys=new HashSet<>();try(var reader=Json.createReader(Files.newInputStream(Path.of("src/main/resources/i18n/academy-initial-texts.json")))){for(var entry:reader.readObject().getJsonArray("texts"))keys.add(entry.asJsonObject().getString("key"));}var matcher=Pattern.compile("academy\\.training\\.[a-z_]+").matcher(text);while(matcher.find())assertTrue(keys.contains(matcher.group()),matcher.group());assertTrue(Files.readString(Path.of("src/main/webapp/WEB-INF/fragments/academy-sidebar.xhtml")).contains("/training.xhtml"));}
 @Test void localSchemaKeepsManifestsAndRejectsCrossClassroomHeadReferences()throws Exception{String sql=Files.readString(Path.of("database/migrations/V006__local_training_catalog.sql"));assertTrue(sql.contains("FOREIGN KEY(manifest_id,local_classroom_id) REFERENCES training_local_manifests(id,local_classroom_id)"));assertTrue(sql.contains("UNIQUE KEY uk_training_local_revision(local_classroom_id,revision)"));assertTrue(sql.contains("UNIQUE KEY uk_training_local_course_version(portal_id,course_id,publication_version)"));assertTrue(sql.contains("JSON_VALID(payload)"));assertFalse(sql.contains("CASCADE"));assertFalse(sql.contains("INSERT INTO"));}
}
