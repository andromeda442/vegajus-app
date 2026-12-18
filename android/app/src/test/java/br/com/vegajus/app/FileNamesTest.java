package br.com.vegajus.app;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FileNamesTest {

    @Test
    public void mantemONomeDoDocumento() {
        assertEquals("Petição inicial - João.pdf", FileNames.safe("Petição inicial - João.pdf", "pdf"));
    }

    @Test
    public void completaAExtensaoQueFalta() {
        assertEquals("Contrato.pdf", FileNames.safe("Contrato", "pdf"));
        assertEquals("arquivo", FileNames.safe("", null));
    }

    @Test
    public void naoDeixaSairDaPasta() {
        assertEquals("x.pdf", FileNames.safe("../x.pdf", "pdf").replace(" ", ""));
        assertEquals("a b.pdf", FileNames.safe("a/b.pdf", "pdf"));
    }

    @Test
    public void limitaNomesLongos() {
        assertEquals(124, FileNames.safe("a".repeat(400) + ".pdf", "pdf").length());
    }
}
