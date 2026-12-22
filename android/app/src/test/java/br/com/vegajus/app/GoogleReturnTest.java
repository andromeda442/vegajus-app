package br.com.vegajus.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GoogleReturnTest {

    private static final String APP = "https://app.vegajus.com.br";
    private final GoogleReturn google = new GoogleReturn("vegajus", APP);

    @Test
    public void levaCadaFluxoASuaPagina() {
        assertEquals(
            APP + "/entrar/google/retorno?code=4%2F0A-b_c&state=desktop.a.b",
            google.pageFor("vegajus://google/entrar?code=4%2F0A-b_c&state=desktop.a.b")
        );
        assertEquals(
            APP + "/integracoes/google/retorno?error=access_denied&state=desktop.ads.x",
            google.pageFor("vegajus://google/integracoes?error=access_denied&state=desktop.ads.x")
        );
    }

    @Test
    public void varianteLocalTemEsquemaProprio() {
        GoogleReturn local = new GoogleReturn("vegajus-dev", "http://localhost:5175");
        assertEquals(
            "http://localhost:5175/entrar/google/retorno?code=c&state=desktop.s",
            local.pageFor("vegajus-dev://google/entrar?code=c&state=desktop.s")
        );
        assertNull(local.pageFor("vegajus://google/entrar?code=c&state=desktop.s"));
    }

    @Test
    public void recusaOutroDestino() {
        String query = "?code=c&state=desktop.s";
        for (String start : new String[] {
            "https://google/entrar",
            "vegajus-dev://google/entrar",
            "vegajus://exemplo.com/entrar",
            "vegajus://google.exemplo.com/entrar",
            "vegajus://google:80/entrar",
            "vegajus://x@google/entrar",
            "vegajus://google@exemplo.com/entrar",
            "vegajus:/google/entrar",
            "vegajus:google/entrar",
            "vegajus://google",
            "vegajus://google/",
            "vegajus://google/entrar/",
            "vegajus://google/entrar/extra",
            "vegajus://google/entrar/../../configuracoes",
            "vegajus://google//entrar",
            "vegajus://google/%65ntrar",
            "vegajus://google/configuracoes"
        }) {
            assertNull(start, google.pageFor(start + query));
        }
        assertNull(google.pageFor("vegajus://google/entrar" + query + "#x"));
    }

    @Test
    public void recusaParametrosForaDoFormato() {
        for (String query : new String[] {
            "",
            "?",
            "?code=c",
            "?state=desktop.s",
            "?code=&state=desktop.s",
            "?code=c&state=s",
            "?code=c&state=desktop.",
            "?code=c&error=access_denied&state=desktop.s",
            "?code=c&state=desktop.s&returnTo=%2Fx",
            "?code=c&code=d&state=desktop.s",
            "?code=c&state=desktop.s&state=desktop.t",
            "?code=c&state=desktop.s&",
            "?code=c&state=desktop.s&state",
            "?c%6Fde=c&state=desktop.s",
            "?code=%zz&state=desktop.s",
            "?code=a%20b&state=desktop.s",
            "?code=a%0Ab&state=desktop.s",
            "?code=c%26x%3D1%23&state=desktop.s",
            "?code=c&state=desktop.%3Cscript%3E",
            "?error=Access%20Denied&state=desktop.s"
        }) {
            assertNull(query, google.pageFor("vegajus://google/entrar" + query));
        }
    }

    @Test
    public void recusaTamanhoExageradoEEnderecoInvalido() {
        assertNull(google.pageFor("vegajus://google/entrar?code=" + "c".repeat(513) + "&state=desktop.s"));
        assertNull(google.pageFor("vegajus://google/entrar?code=c&state=desktop." + "s".repeat(1501)));
        assertNull(google.pageFor("vegajus://google/entrar?code=c&state=desktop." + "s".repeat(100_000)));
        assertNull(google.pageFor("vegajus://google/entrar?code=a b&state=desktop.s"));
        assertNull(google.pageFor(""));
        assertNull(google.pageFor(null));
    }

    @Test
    public void explicaARecusaEReconheceOEsquema() {
        assertNull(google.refusal("vegajus://google/entrar?code=c&state=desktop.s"));
        assertEquals("sem state", google.refusal("vegajus://google/entrar?code=c"));
        assertEquals("página desconhecida", google.refusal("vegajus://google/x?code=c&state=desktop.s"));
        assertEquals("outro endereço", google.refusal("https://exemplo.com/"));
        assertTrue(google.isOurs("vegajus://google/qualquer"));
        assertFalse(google.isOurs("vegajus-dev://google/entrar"));
        assertFalse(google.isOurs(null));
    }

    @Test
    public void painelNaoTemVoltaDoGoogle() {
        GoogleReturn painel = new GoogleReturn("", "https://admin.vegajus.com.br");
        for (String link : new String[] { "vegajus://google/entrar?code=c&state=desktop.s", "://google/entrar?code=c&state=desktop.s", "//google/entrar?code=c&state=desktop.s" }) {
            assertNull(painel.pageFor(link));
            assertFalse(painel.isOurs(link));
        }
    }
}
