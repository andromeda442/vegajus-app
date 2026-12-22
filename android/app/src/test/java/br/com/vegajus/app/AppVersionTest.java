package br.com.vegajus.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;

/** Roda em cada variante (producao, local, admin, adminLocal): todas precisam sair com a versão do package.json. */
public class AppVersionTest {

    @Test
    public void varianteUsaAVersaoUnicaDoPackageJson() throws Exception {
        String json = new String(Files.readAllBytes(new File("../../package.json").toPath()), StandardCharsets.UTF_8);
        Matcher version = Pattern.compile("^  \"version\": \"([^\"]+)\"", Pattern.MULTILINE).matcher(json);
        assertTrue(version.find());
        assertEquals(version.group(1), BuildConfig.VERSION_NAME);
        // Sem versão própria de variante nem versionCode escrito à mão.
        assertTrue(!json.contains("\"admin\"") && !json.contains("\"versionCode\""));
    }

    @Test
    public void versionCodeSaiDaVersao() {
        assertEquals(AppVersion.code(BuildConfig.VERSION_NAME), BuildConfig.VERSION_CODE);
        assertEquals(10400, AppVersion.code("1.4.0"));
        assertEquals(10401, AppVersion.code("1.4.1"));
        assertEquals(20000, AppVersion.code("2.0.0"));
        // Maior que o das versões já instaladas: VegaJus 1.3.4 (12) e VegaJus Admin 1.1.2 (4).
        assertTrue(BuildConfig.VERSION_CODE > 12);
        assertThrows(IllegalArgumentException.class, () -> AppVersion.code("1.100.0"));
        assertThrows(IllegalArgumentException.class, () -> AppVersion.code("1.4"));
    }

    @Test
    public void userAgentTrazAVersao() {
        String expected = (BuildConfig.APPLICATION_ID.startsWith("br.com.vegajus.admin") ? "VegaJusAdmin/" : "VegaJusApp/") + BuildConfig.VERSION_NAME;
        assertEquals(expected, AppVersion.userAgent());
    }
}
