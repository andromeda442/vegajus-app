package br.com.vegajus.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PendingReturnTest {

    private static final String LINK = "vegajus://google/entrar?code=c&state=desktop.s";
    private static final String PAGE = "https://app.vegajus.com.br/entrar/google/retorno?code=c&state=desktop.s";

    private final Disk disk = new Disk();
    private final Disk trail = new Disk();
    private long now = 1_000_000;

    /** Cada tela nova lê o mesmo disco. */
    private PendingReturn screen() {
        return new PendingReturn(disk, new GoogleReturn("vegajus", "https://app.vegajus.com.br"), () -> now, new Trail(trail, () -> now));
    }

    @Test
    public void telaNovaEncontraORetornoQueAAnteriorNaoMostrou() {
        assertEquals(PAGE, screen().receive(LINK));
        assertEquals(PAGE, screen().page());
        // A segunda tela também pode ser refeita antes de mostrar.
        assertEquals(PAGE, screen().page());
    }

    @Test
    public void retornoMostradoNaoVolta() {
        PendingReturn screen = screen();
        screen.receive(LINK);
        screen.shown(PAGE);
        assertNull(screen.page());
        assertNull(screen().page());
    }

    @Test
    public void outraPaginaNaoConsomeORetorno() {
        PendingReturn screen = screen();
        screen.receive(LINK);
        screen.shown("https://app.vegajus.com.br/");
        screen.shown("https://app.vegajus.com.br/entrar/google/retorno?code=c&state=desktop.outro");
        screen.shown(null);
        assertEquals(PAGE, screen().page());
    }

    @Test
    public void venceComOStateDoServidor() {
        screen().receive(LINK);
        now += PendingReturn.VALIDITY_MS;
        assertEquals(PAGE, screen().page());
        now += 1;
        assertNull(screen().page());
        assertTrue(disk.values.isEmpty());
    }

    @Test
    public void relogioAtrasadoDepoisDaChegadaDescarta() {
        screen().receive(LINK);
        now -= 1;
        assertNull(screen().page());
    }

    @Test
    public void soGuardaRetornoValido() {
        for (String link : new String[] { null, "", "vegajus://google/entrar?code=c", "https://exemplo.com/", "vegajus://google/configuracoes?code=c&state=desktop.s" }) {
            assertNull(screen().receive(link));
        }
        assertTrue(disk.values.isEmpty());
        assertNull(screen().page());
    }

    @Test
    public void linkInvalidoNaoApagaOPendenteEUmNovoOSubstitui() {
        screen().receive(LINK);
        screen().receive("vegajus://google/entrar?code=x&state=forjado");
        assertEquals(PAGE, screen().page());
        screen().receive("vegajus://google/entrar?code=d&state=desktop.t");
        assertEquals("https://app.vegajus.com.br/entrar/google/retorno?code=d&state=desktop.t", screen().page());
    }

    @Test
    public void mesmoLinkNaMesmaTelaNaoAbreDeNovo() {
        PendingReturn screen = screen();
        assertEquals(PAGE, screen.receive(LINK));
        // Dois toques em "Abrir o VegaJus", antes e depois de a página aparecer.
        assertNull(screen.receive(LINK));
        screen.shown(PAGE);
        assertNull(screen.receive(LINK));
        // E não volta a ficar pendente para a próxima tela.
        assertNull(screen().page());
        assertEquals(PAGE.replace("code=c", "code=d"), screen.receive(LINK.replace("code=c", "code=d")));
    }

    @Test
    public void telaRefeitaComOPendenteAbertoIgnoraOMesmoLink() {
        screen().receive(LINK);
        PendingReturn refeita = screen();
        assertEquals(PAGE, refeita.page());
        assertNull(refeita.receive(LINK));
        assertEquals(PAGE, screen().page());
    }

    @Test
    public void paginaQueNaoAbriuAceitaOMesmoLinkDeNovo() {
        PendingReturn screen = screen();
        screen.receive(LINK);
        screen.lost();
        assertEquals(PAGE, screen.receive(LINK));
    }

    @Test
    public void rastroNaoGuardaCodeNemState() {
        String link = "vegajus://google/entrar?code=SEGREDO1&state=desktop.SEGREDO2";
        PendingReturn screen = screen();
        screen.receive(link);
        screen.receive(link);
        screen().page();
        for (String bad : new String[] { link + "&x=SEGREDO3", link + "#SEGREDO3", link + " SEGREDO3", "vegajus://SEGREDO3/entrar", "vegajus://google/SEGREDO3" }) screen.receive(bad);
        String text = new Trail(trail, () -> now).text();
        assertFalse(text, text.contains("SEGREDO") || text.contains("desktop"));
        assertEquals(text, 8, text.split("\n").length);
        assertTrue(text, text.contains("link aceito: /entrar/google/retorno"));
        assertTrue(text, text.contains("link repetido"));
        assertTrue(text, text.contains("link recusado: parâmetro fora do formato"));
    }
}
