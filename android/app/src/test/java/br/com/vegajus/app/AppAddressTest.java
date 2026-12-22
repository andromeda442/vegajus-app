package br.com.vegajus.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import br.com.vegajus.app.AppAddress.Target;
import org.junit.Test;

public class AppAddressTest {

    private final AppAddress address = new AppAddress("https://app.vegajus.com.br", "api.vegajus.com.br");

    @Test
    public void mantemNaTelaOAppEAApi() {
        assertEquals(Target.INSIDE, address.targetOf("https://app.vegajus.com.br/casos?aba=1#x"));
        assertEquals(Target.INSIDE, address.targetOf("https://api.vegajus.com.br/api/files/1"));
        assertEquals(Target.INSIDE, address.targetOf("about:blank"));
        assertEquals(Target.INSIDE, address.targetOf("blob:https://app.vegajus.com.br/1-2"));
    }

    @Test
    public void mandaParaForaOsDemaisSites() {
        assertEquals(Target.OUTSIDE, address.targetOf("https://vegajus.com.br/termos.html"));
        assertEquals(Target.OUTSIDE, address.targetOf("https://admin.vegajus.com.br/"));
        assertEquals(Target.OUTSIDE, address.targetOf("https://wa.me/5521999999999?text=Olá, {nome}|x"));
        assertEquals(Target.OUTSIDE, address.targetOf("tel:+5521999999999"));
    }

    @Test
    public void naoConfundeEnderecosParecidos() {
        assertEquals(Target.OUTSIDE, address.targetOf("https://app.vegajus.com.br.exemplo.com/"));
        assertEquals(Target.OUTSIDE, address.targetOf("https://app.vegajus.com.br@exemplo.com/"));
        assertEquals(Target.OUTSIDE, address.targetOf("http://app.vegajus.com.br/"));
        assertEquals(Target.OUTSIDE, address.targetOf("https://app.vegajus.com.br:8443/"));
    }

    @Test
    public void recusaEsquemasPerigosos() {
        for (String url : new String[] { "intent://x#Intent;end", "file:///data/x", "content://x/y", "javascript:alert(1)", "", null }) {
            assertEquals(Target.BLOCKED, address.targetOf(url));
        }
    }

    @Test
    public void linkDeForaSoEntraSeForDoApp() {
        assertTrue(address.isApp("https://app.vegajus.com.br/entrar/google?code=a&state=b"));
        assertFalse(address.isApp("https://api.vegajus.com.br/x"));
        assertFalse(address.isApp("blob:https://app.vegajus.com.br/1"));
    }

    @Test
    public void noPainelSoOPainelEAApiFicamNaTela() {
        AppAddress painel = new AppAddress("https://admin.vegajus.com.br", "api.vegajus.com.br");
        assertEquals(Target.INSIDE, painel.targetOf("https://admin.vegajus.com.br/escritorios"));
        assertEquals(Target.INSIDE, painel.targetOf("https://api.vegajus.com.br/api/admin/offices"));
        assertEquals(Target.OUTSIDE, painel.targetOf("https://app.vegajus.com.br/casos"));
        assertEquals(Target.OUTSIDE, painel.targetOf("https://admin.vegajus.com.br.exemplo.com/"));
        assertTrue(painel.isApp("https://admin.vegajus.com.br/nao-fui-eu#token"));
        assertFalse(painel.isApp("https://app.vegajus.com.br/"));
    }

    @Test
    public void noPainelLocalAApiEAMesmaOrigem() {
        AppAddress painel = new AppAddress("http://admin.localhost:5175", "admin.localhost");
        assertEquals(Target.INSIDE, painel.targetOf("http://admin.localhost:5175/api/admin/audit"));
        assertEquals(Target.OUTSIDE, painel.targetOf("http://localhost:5175/"));
    }

    @Test
    public void downloadPublicoDosAppsAbreNoNavegador() {
        AppAddress app = new AppAddress("https://app.vegajus.com.br", "api.vegajus.com.br");
        assertEquals(Target.OUTSIDE, app.targetOf("https://api.vegajus.com.br/api/public/apps/android/download"));
        assertEquals(Target.OUTSIDE, app.targetOf("https://api.vegajus.com.br/api/public/apps/windows-x64/download"));
        // O link assinado do S3, para onde a API redireciona, também abre fora.
        assertEquals(Target.OUTSIDE, app.targetOf("https://bucket.s3.sa-east-1.amazonaws.com/user-app/android/1.4.0/VegaJus-1.4.0.apk?X-Amz-Signature=abc"));
        // O resto da API continua na tela (a lista de versões o site lê por fetch, que não passa por aqui).
        assertEquals(Target.INSIDE, app.targetOf("https://api.vegajus.com.br/api/public/visits"));
        assertEquals(Target.INSIDE, app.targetOf("https://api.vegajus.com.br/api/admin/platform-apps"));
        AppAddress local = new AppAddress("http://localhost:5175", "localhost");
        assertEquals(Target.OUTSIDE, local.targetOf("http://localhost:5175/api/public/apps/android/download"));
        assertEquals(Target.INSIDE, local.targetOf("http://localhost:5175/configuracoes"));
    }
}
