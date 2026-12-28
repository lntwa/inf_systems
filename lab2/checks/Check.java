import ru.itmo.dto.ImportBand;
import ru.itmo.controller.ImportController;
import com.fasterxml.jackson.databind.*;
import jakarta.validation.*;
public class Check {
 public static void main(String[] args) throws Exception {
  var c=new ImportController(null,null,new ObjectMapper().findAndRegisterModules());
  var f=c.getClass().getDeclaredField("reader");
  f.setAccessible(true);
  ObjectReader r=(ObjectReader)f.get(c);
  String s=java.nio.file.Files.readString(java.nio.file.Path.of("frontend/public/bands.json"));
  ImportBand[] rows=r.readValue(s);
  var v=Validation.buildDefaultValidatorFactory().getValidator();
  for(var row:rows) if(!v.validate(row).isEmpty())throw new AssertionError();
  for(String invalid:new String[]{s.replace("170","171"),s.replace("10}","0}"),s.replace("Алексей"," ")}) {
   ImportBand[] bad=r.readValue(invalid);
   if(java.util.Arrays.stream(bad).allMatch(b->v.validate(b).isEmpty()))throw new AssertionError();
  }
  for(String invalid:new String[]{s+"[]",s.replace("170","2.5"),s.replace("SOUL","POP"),s.replace("genre","extra")}) {
   try{r.readValue(invalid);throw new AssertionError();}catch(java.io.IOException ok){}
  }
  System.out.println("OK");
 }
}
