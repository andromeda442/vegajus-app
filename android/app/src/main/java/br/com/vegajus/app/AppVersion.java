package br.com.vegajus.app;

/**
 * Versão única dos apps (VegaJus, VegaJus Admin e os de computador): mudou um, os quatro sobem juntos. O versionCode
 * sai da versão, {@code maior*10000 + menor*100 + correção}, calculado em {@code build.gradle}.
 */
final class AppVersion {

    private AppVersion() {}

    /** versionCode que corresponde à versão {@code maior.menor.correção}. */
    static int code(String version) {
        String[] parts = version.split("\\.", -1);
        if (parts.length != 3) throw new IllegalArgumentException("versão fora do formato: " + version);
        int major = Integer.parseInt(parts[0]);
        int minor = Integer.parseInt(parts[1]);
        int patch = Integer.parseInt(parts[2]);
        if (minor > 99 || patch > 99) throw new IllegalArgumentException("menor e correção vão até 99: " + version);
        return major * 10000 + minor * 100 + patch;
    }

    /** O que o app acrescenta ao user agent: {@code VegaJusApp/1.4.0} ou {@code VegaJusAdmin/1.4.0}. O site lê daí a versão. */
    static String userAgent() {
        return BuildConfig.NAVEGADOR + "/" + BuildConfig.VERSION_NAME;
    }
}
