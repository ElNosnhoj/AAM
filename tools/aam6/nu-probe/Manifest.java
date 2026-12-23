import com.reandroid.arsc.chunk.xml.AndroidManifestBlock;
import java.nio.file.*;

public class Manifest {
    public static void main(String[] args) throws Exception {
        Path file = Paths.get(args[0]);
        AndroidManifestBlock manifest = AndroidManifestBlock.load(file.toFile());
        if (!"com.nuvio.app".equals(manifest.getPackageName())) throw new IllegalArgumentException();
        var provider = manifest.getApplicationElement().newElement("provider");
        provider.getOrCreateAndroidAttribute("name", 0x01010003).setValueAsString("dev.aam.diagnostics.Probe");
        provider.getOrCreateAndroidAttribute("authorities", 0x01010018).setValueAsString("com.nuvio.app.aam6probe");
        provider.getOrCreateAndroidAttribute("exported", 0x01010010).setValueAsBoolean(false);
        manifest.fixNamespaces();
        manifest.fixAttributeNames();
        manifest.refresh();
        Files.write(file, manifest.getBytes());
    }
}
