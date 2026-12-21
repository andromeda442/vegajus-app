package br.com.vegajus.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TrailTest {

    private final Disk disk = new Disk();
    private final Trail trail = new Trail(disk, () -> 0);

    @Test
    public void guardaSoOsUltimosNaOrdem() {
        for (int i = 1; i <= Trail.LIMIT + 5; i++) trail.add("evento " + i);
        String[] lines = new Trail(disk, () -> 0).text().split("\n");
        assertEquals(Trail.LIMIT, lines.length);
        assertTrue(lines[0], lines[0].endsWith(" evento 6"));
        assertTrue(lines[Trail.LIMIT - 1].endsWith(" evento " + (Trail.LIMIT + 5)));
    }

    @Test
    public void umEventoOcupaUmaLinha() {
        trail.add("a\nb");
        assertEquals(1, trail.text().split("\n").length);
    }

    @Test
    public void paginaSemParametrosNemCodigosDoCaminho() {
        String app = "https://app.vegajus.com.br";
        assertEquals("/", Trail.page(app));
        assertEquals("/", Trail.page(null));
        assertEquals("/login", Trail.page(app + "/login?sessao=expirada"));
        assertEquals("/entrar/google/retorno", Trail.page(app + "/entrar/google/retorno?code=c&state=desktop.s"));
        assertEquals("/integracoes/google/retorno", Trail.page(app + "/integracoes/google/retorno?code=a b"));
        assertEquals("/assinar/…", Trail.page(app + "/assinar/token-secreto"));
        assertEquals("/login/…", Trail.page(app + "/login/link#token"));
    }

    @Test
    public void saidaMostraSoOServidor() {
        assertEquals("accounts.google.com", Trail.site("https://accounts.google.com/o/oauth2/v2/auth?state=desktop.s"));
        assertEquals("tel", Trail.site("tel:+5521999999999"));
        assertEquals("mailto", Trail.site("mailto:ana@example.test"));
        assertEquals("?", Trail.site(null));
    }
}
