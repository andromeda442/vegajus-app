package br.com.vegajus.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.Test;

public class PendingReturnTest {

    private static final String LINK = "vegajus://google/entrar?code=c&state=desktop.s";
    private static final String PAGE = "https://app.vegajus.com.br/entrar/google/retorno?code=c&state=desktop.s";

    private final Disk disk = new Disk();
    private long now = 1_000_000;

    /** Cada tela nova lê o mesmo disco. */
    private PendingReturn screen() {
        return new PendingReturn(disk, new GoogleReturn("vegajus", "https://app.vegajus.com.br"), () -> now);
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

    /** Só o que PendingReturn usa. */
    private static final class Disk implements SharedPreferences, SharedPreferences.Editor {

        final Map<String, Object> values = new HashMap<>();

        @Override
        public String getString(String key, String fallback) {
            return (String) values.getOrDefault(key, fallback);
        }

        @Override
        public long getLong(String key, long fallback) {
            return (Long) values.getOrDefault(key, fallback);
        }

        @Override
        public Editor edit() {
            return this;
        }

        @Override
        public Editor putString(String key, String value) {
            values.put(key, value);
            return this;
        }

        @Override
        public Editor putLong(String key, long value) {
            values.put(key, value);
            return this;
        }

        @Override
        public Editor clear() {
            values.clear();
            return this;
        }

        @Override
        public boolean commit() {
            return true;
        }

        @Override
        public void apply() {}

        @Override
        public Map<String, ?> getAll() {
            return values;
        }

        @Override
        public boolean contains(String key) {
            return values.containsKey(key);
        }

        @Override
        public Set<String> getStringSet(String key, Set<String> fallback) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int getInt(String key, int fallback) {
            throw new UnsupportedOperationException();
        }

        @Override
        public float getFloat(String key, float fallback) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean getBoolean(String key, boolean fallback) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Editor putStringSet(String key, Set<String> value) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Editor putInt(String key, int value) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Editor putFloat(String key, float value) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Editor putBoolean(String key, boolean value) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Editor remove(String key) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {
            throw new UnsupportedOperationException();
        }
    }
}
